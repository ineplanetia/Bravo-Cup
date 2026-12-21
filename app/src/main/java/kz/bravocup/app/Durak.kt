package kz.bravocup.app

import kotlin.random.Random

data class Card(val suit: Int, val rank: Int) // suit: 0♠ 1♥ 2♦ 3♣, rank: 2..14 (11=J 12=Q 13=K 14=A)

fun Card.rankLabel(): String = when (rank) { 11 -> "J"; 12 -> "Q"; 13 -> "K"; 14 -> "A"; else -> "$rank" }
fun Card.suitSymbol(): String = listOf("♠", "♥", "♦", "♣")[suit]
fun Card.label(): String = rankLabel() + suitSymbol()
fun Card.isRed() = suit == 1 || suit == 2

fun L(ru: String, kk: String, en: String): String = when (li()) { 0 -> ru; 1 -> kk; else -> en }

data class CheatMark(val player: Int, val idx: Int, val defense: Boolean, val card: Card)

data class DurakSettings(val players: Int, val stake: Int, val transfer: Boolean, val cheat: Boolean = false)

data class HumanInfo(val name: String, val face: String)

// Действие игрока: play / take / pass / cheat / catch
data class DAct(val kind: String, val card: Card? = null)

fun deckTotal(players: Int): Int = when {
    players <= 5 -> 36
    players == 6 -> 52
    else -> 72 // две колоды по 36
}

private val BOT_NAMES = listOf("Алмас", "Айгерим", "Тимур", "Диана", "Ерлан", "Мадина", "Данияр")
private val BOT_FACES = listOf("🧔", "👩", "👨‍🦱", "👧", "👴", "👩‍🦰", "🧑")

// Всё, что нужно экрану, чтобы нарисовать стол с точки зрения одного игрока.
// Такой снимок хост отправляет по сети остальным игрокам.
data class DurakView(
    val n: Int, val me: Int,
    val names: List<String>, val faces: List<String>,
    val counts: List<Int>, val outs: List<Boolean>,
    val hand: List<Card>, val playable: List<Boolean>,
    val table: List<Pair<Card, Card?>>,
    val deckSize: Int, val trumpCard: Card,
    val attacker: Int, val defender: Int, val taking: Boolean,
    val over: Boolean, val result: Int, // 1 - вы не дурак, 2 - вы дурак, 3 - ничья
    val acting: Int, val canPass: Boolean, val showTake: Boolean, val canCatch: Boolean,
    val event: String, val transfer: Boolean, val cheat: Boolean, val stake: Int,
    val unbeaten: Int, val gameId: Int
) {
    val trump: Int get() = trumpCard.suit
}

fun statusOf(v: DurakView): String {
    if (v.over) return when (v.result) {
        1 -> L("Вы победили! 🎉", "Сіз жеңдіңіз! 🎉", "You won! 🎉")
        2 -> L("Вы остались в дураках 🤡", "Сіз ақымақ болып қалдыңыз 🤡", "You are the durak 🤡")
        else -> L("Ничья 🤝", "Тең ойын 🤝", "Draw 🤝")
    }
    val d = v.names[v.defender]
    val a = v.names[v.attacker]
    return when {
        v.table.isEmpty() -> if (v.attacker == v.me) L("Ваш ход: выберите карту", "Сіздің кезегіңіз: карта таңдаңыз", "Your move: pick a card")
            else L("Ходит $a...", "$a жүріп жатыр...", "$a is attacking...")
        v.taking -> when {
            v.defender == v.me -> L("Вы берёте карты. Остальные подкидывают...", "Сіз карта аласыз. Басқалар тастап жатыр...", "You take the cards. Others add more...")
            v.canPass -> L("$d берёт карты. Подкиньте ещё или нажмите «Готово»", "$d карта алады. Тағы тастаңыз немесе «Дайын» басыңыз", "$d takes the cards. Add more or tap Done")
            else -> L("$d берёт карты", "$d карта алады", "$d is taking the cards")
        }
        v.unbeaten > 0 -> if (v.defender == v.me) {
            if (v.playable.any { it }) L("Отбейтесь, переведите или нажмите «Беру»", "Қайтарыңыз, аударыңыз немесе «Аламын» басыңыз", "Beat, transfer or tap Take")
            else L("Нечем бить: нажмите «Беру»", "Қайтаратын карта жоқ: «Аламын» басыңыз", "Nothing to beat with: tap Take")
        } else L("$d отбивается...", "$d қайтарып жатыр...", "$d is defending...")
        else -> if (v.canPass) L("Отбито! Подкиньте карту или нажмите «Бито»", "Қайтарылды! Карта тастаңыз немесе «Бито» басыңыз", "Beaten! Add a card or tap Done")
            else L("Отбито!", "Қайтарылды!", "Beaten!")
    }
}

// Подкидной / переводной дурак на 2-8 игроков.
// Первые места (0..humans.size-1) занимают живые игроки, остальные - боты.
class DurakGame(
    val cfg: DurakSettings,
    humans: List<HumanInfo> = listOf(HumanInfo(L("Вы", "Сіз", "You"), "😎")),
    val gameId: Int = 1,
    seed: Long = Random.nextLong()
) {
    private val rnd = Random(seed)
    val n = cfg.players
    val humanSeats: MutableSet<Int> = (0 until minOf(humans.size, cfg.players)).toMutableSet()
    val names: List<String> = List(n) { if (it < humans.size) humans[it].name else BOT_NAMES[(it - humans.size) % BOT_NAMES.size] }
    val faces: List<String> = List(n) { if (it < humans.size) humans[it].face else BOT_FACES[(it - humans.size) % BOT_FACES.size] }
    val hands = List(n) { mutableListOf<Card>() }
    val deck = mutableListOf<Card>()
    val trumpCard: Card
    val trump: Int
    val table = mutableListOf<Pair<Card, Card?>>() // атака, отбой
    var attacker = 0
    var defender = 1
    var taking = false
    var over = false
    var durak = -1
    var lastCheat: CheatMark? = null
    var event = ""
    private var defStart = 6
    private val passed = mutableSetOf<Int>()
    private val outOrder = mutableListOf<Int>()

    init {
        val total = deckTotal(n)
        val lo = if (total == 52) 2 else 6
        val copies = if (total == 72) 2 else 1
        repeat(copies) { for (s in 0..3) for (r in lo..14) deck.add(Card(s, r)) }
        deck.shuffle(rnd)
        trumpCard = deck.last()
        trump = trumpCard.suit
        for (p in 0 until n) repeat(6) { hands[p].add(deck.removeAt(0)) }
        var best = 99
        var first = rnd.nextInt(n)
        for (p in 0 until n) {
            val m = hands[p].filter { it.suit == trump }.minOfOrNull { it.rank } ?: 99
            if (m < best) { best = m; first = p }
        }
        attacker = first
        defender = nextActive(attacker)
        for (p in humanSeats) sortHand(hands[p])
        defStart = hands[defender].size
    }

    fun isHuman(p: Int) = p in humanSeats
    fun hasBots() = (0 until n).any { !isHuman(it) && !isOut(it) }
    // игрок вышел из сети: дальше за него ходит бот
    fun dropHuman(p: Int) { humanSeats.remove(p) }

    private fun sortHand(h: MutableList<Card>) { h.sortWith(compareBy({ if (it.suit == trump) 1 else 0 }, { it.suit }, { it.rank })) }
    private fun cost(c: Card) = if (c.suit == trump) 100 + c.rank else c.rank
    fun isOut(p: Int) = p in outOrder
    private fun nextActive(i: Int): Int {
        for (k in 1..n) { val j = (i + k) % n; if (!isOut(j)) return j }
        return -1
    }
    fun unbeaten() = table.count { it.second == null }
    fun beats(a: Card, d: Card): Boolean = if (d.suit == a.suit) d.rank > a.rank else d.suit == trump && a.suit != trump

    private fun throwers(): List<Int> {
        val r = mutableListOf<Int>()
        for (k in 0 until n) { val p = (attacker + k) % n; if (p != defender && !isOut(p)) r.add(p) }
        return r
    }

    fun canAdd(c: Card): Boolean {
        if (over || table.size >= minOf(6, defStart)) return false
        return table.isEmpty() || table.any { it.first.rank == c.rank || it.second?.rank == c.rank }
    }
    private fun canAddAny(h: List<Card>) = h.any { canAdd(it) }

    fun canTransfer(c: Card): Boolean {
        if (!cfg.transfer || taking || unbeaten() == 0 || over) return false
        if (!table.all { it.second == null && it.first.rank == c.rank }) return false
        val nx = nextActive(defender)
        return nx >= 0 && nx != defender && hands[nx].size >= table.size + 1
    }

    // кто сейчас должен ходить: номер игрока, -1 - раунд надо закончить, -2 - игра окончена
    fun actor(): Int {
        if (over) return -2
        if (table.isEmpty()) return attacker
        if (unbeaten() > 0 && !taking) return defender
        for (p in throwers()) {
            if (p in passed) continue
            if (!canAddAny(hands[p]) && !(cfg.cheat && !isHuman(p) && hands[p].isNotEmpty() && table.size < minOf(6, defStart))) continue
            return p
        }
        return -1
    }

    fun botPending(): Boolean { val a = actor(); return a == -1 || (a >= 0 && !isHuman(a)) }

    fun canPlay(p: Int, c: Card): Boolean {
        if (over || isOut(p)) return false
        if (defender == p) {
            return !taking && unbeaten() > 0 && (table.any { it.second == null && beats(it.first, c) } || canTransfer(c))
        }
        if (table.isEmpty()) return attacker == p && canAdd(c)
        if (unbeaten() > 0 && !taking) return false
        return p !in passed && canAdd(c)
    }

    fun canPass(p: Int): Boolean = !over && !isOut(p) && defender != p && table.isNotEmpty() &&
        (taking || unbeaten() == 0) && p !in passed && canAddAny(hands[p])

    // --- действия живых игроков ---
    fun play(p: Int, c: Card): Boolean {
        if (!canPlay(p, c) || !hands[p].contains(c)) return false
        lastCheat = null; event = ""
        if (defender == p) {
            val idx = table.indexOfFirst { it.second == null && beats(it.first, c) }
            if (idx >= 0) {
                hands[p].remove(c)
                table[idx] = table[idx].first to c
            } else {
                doTransfer(p, c)
            }
        } else {
            hands[p].remove(c)
            table.add(c to null)
            passed.clear()
        }
        return true
    }

    fun take(p: Int): Boolean {
        if (over || defender != p || taking || unbeaten() == 0) return false
        taking = true
        passed.clear()
        return true
    }

    fun pass(p: Int): Boolean {
        if (!canPass(p)) return false
        passed.add(p)
        return true
    }

    private fun doTransfer(p: Int, c: Card) {
        lastCheat = null; event = ""
        val nx = nextActive(defender)
        hands[p].remove(c)
        table.add(c to null)
        if (nx == attacker) attacker = p
        defender = nx
        defStart = hands[nx].size
        passed.clear()
    }

    // --- жульничество ---
    fun cheatByHuman() = lastCheat?.let { isHuman(it.player) } == true
    fun cheatByBot() = lastCheat?.let { !isHuman(it.player) } == true

    private fun penalty(p: Int) {
        if (deck.isNotEmpty()) hands[p].add(deck.removeAt(0))
        if (isHuman(p)) sortHand(hands[p])
    }

    // игрок кладёт карту не по правилам (если подходит по правилам, ход обычный)
    fun cheatPlay(p: Int, c: Card): Boolean {
        if (!cfg.cheat || over || isOut(p) || !hands[p].contains(c)) return false
        if (canPlay(p, c)) return play(p, c)
        if (defender == p) {
            if (taking || unbeaten() == 0) return false
            val idx = table.indexOfFirst { it.second == null }
            hands[p].remove(c)
            table[idx] = table[idx].first to c
            lastCheat = CheatMark(p, idx, true, c); event = ""
            return true
        }
        if (table.isEmpty() || (unbeaten() > 0 && !taking)) return false
        if (table.size >= minOf(6, defStart)) return false
        hands[p].remove(c)
        table.add(c to null)
        passed.clear()
        lastCheat = CheatMark(p, table.size - 1, false, c); event = ""
        return true
    }

    // "Поймал!": если кто-то правда сжульничал, карта возвращается со штрафом, иначе штраф получает обвинитель
    fun callCatch(catcher: Int) {
        val ch = lastCheat
        if (ch != null && ch.player != catcher && ch.idx < table.size) {
            if (ch.defense) table[ch.idx] = table[ch.idx].first to null else table.removeAt(ch.idx)
            hands[ch.player].add(ch.card)
            penalty(ch.player)
            lastCheat = null
            passed.clear()
            event = L("Поймано! ${names[ch.player]} жульничал: карта возвращена + штрафная",
                "Ұсталды! ${names[ch.player]} алдады: карта қайтарылды + айып картасы",
                "Caught! ${names[ch.player]} cheated: card returned + penalty card")
        } else {
            if (ch != null && ch.idx >= table.size) lastCheat = null
            penalty(catcher)
            event = L("Ложное обвинение! ${names[catcher]} получает штрафную карту",
                "Жалған айыптау! ${names[catcher]} айып картасын алады",
                "False accusation! ${names[catcher]} gets a penalty card")
        }
    }

    fun catchCall(p: Int): Boolean {
        if (!cfg.cheat || over || isOut(p) || table.isEmpty()) return false
        callCatch(p)
        return true
    }

    // боты замечают жульничество живого игрока не всегда
    fun botCatchTry() {
        val ch = lastCheat ?: return
        if (!isHuman(ch.player)) return
        val catchers = (0 until n).filter { !isHuman(it) && !isOut(it) }
        if (catchers.isNotEmpty() && rnd.nextInt(100) < 55) callCatch(catchers.random(rnd))
        else { lastCheat = null; event = L("Не заметили 😏", "Байқамады 😏", "Nobody noticed 😏") }
    }

    // --- ходы ботов: по одному шагу, чтобы в экране были паузы ---
    fun botStep() {
        val a = actor()
        if (a == -2 || (a >= 0 && isHuman(a))) return
        if (a == -1) { if (taking) finishTake() else finishBeaten(); return }
        when {
            table.isEmpty() -> botOpen(a)
            unbeaten() > 0 && !taking -> botDefend(a)
            else -> botThrow(a)
        }
    }

    private fun botOpen(a: Int) {
        val c = hands[a].minByOrNull { cost(it) } ?: return
        lastCheat = null; event = ""
        hands[a].remove(c)
        table.add(c to null)
        passed.clear()
    }

    private fun botDefend(p: Int) {
        val h = hands[p]
        val idx = table.indexOfFirst { it.second == null }
        val atk = table[idx].first
        val best = h.filter { beats(atk, it) }.minByOrNull { cost(it) }
        val tr = h.filter { canTransfer(it) }.minByOrNull { cost(it) }
        if (tr != null && (best == null || rnd.nextInt(100) < 60)) { doTransfer(p, tr); return }
        val wasteTrump = best != null && best.suit == trump && atk.suit != trump && atk.rank <= 10 && deck.size > 8
        if (best == null && cfg.cheat && h.isNotEmpty() && rnd.nextInt(100) < 30) {
            val cc = h.random(rnd)
            h.remove(cc)
            table[idx] = atk to cc
            lastCheat = CheatMark(p, idx, true, cc); event = ""
        } else if (best == null || wasteTrump) {
            taking = true
            passed.clear()
        } else {
            lastCheat = null; event = ""
            h.remove(best)
            table[idx] = atk to best
        }
    }

    private fun botThrow(p: Int) {
        val c = hands[p].filter {
            canAdd(it) && (it.suit != trump || deck.isEmpty()) && (p == attacker || taking || it.rank <= 10)
        }.minByOrNull { it.rank }
        if (c != null) {
            lastCheat = null; event = ""
            hands[p].remove(c)
            table.add(c to null)
            passed.clear()
        } else if (cfg.cheat && hands[p].isNotEmpty() && table.size < minOf(6, defStart) && rnd.nextInt(100) < 15) {
            val cc = hands[p].random(rnd)
            hands[p].remove(cc)
            table.add(cc to null)
            passed.clear()
            lastCheat = CheatMark(p, table.size - 1, false, cc); event = ""
        } else passed.add(p)
    }

    // --- конец раунда ---
    private fun refill() {
        val order = mutableListOf<Int>()
        for (k in 0 until n) { val p = (attacker + k) % n; if (!isOut(p) && p != defender) order.add(p) }
        if (!isOut(defender)) order.add(defender)
        for (p in order) while (hands[p].size < 6 && deck.isNotEmpty()) hands[p].add(deck.removeAt(0))
        for (p in humanSeats) sortHand(hands[p])
        if (deck.isEmpty()) for (p in 0 until n) if (!isOut(p) && hands[p].isEmpty()) outOrder.add(p)
    }

    private fun finishBeaten() {
        val d = defender
        table.clear(); passed.clear(); taking = false; lastCheat = null
        refill()
        if (checkEnd()) return
        attacker = if (!isOut(d)) d else nextActive(d)
        defender = nextActive(attacker)
        defStart = hands[defender].size
    }

    private fun finishTake() {
        val d = defender
        hands[d].addAll(table.flatMap { listOfNotNull(it.first, it.second) })
        table.clear(); passed.clear(); taking = false; lastCheat = null
        refill()
        if (checkEnd()) return
        attacker = nextActive(d)
        defender = nextActive(attacker)
        defStart = hands[defender].size
    }

    private fun checkEnd(): Boolean {
        val alive = (0 until n).filter { !isOut(it) }
        if (alive.size > 1) return false
        over = true
        durak = alive.firstOrNull() ?: -1
        return true
    }

    private fun resultFor(me: Int) = if (!over) 0 else when (durak) { -1 -> 3; me -> 2; else -> 1 }

    fun viewFor(me: Int): DurakView {
        val h = hands[me].toList()
        return DurakView(
            n, me, names, faces, hands.map { it.size }, (0 until n).map { isOut(it) },
            h, h.map { canPlay(me, it) }, table.toList(), deck.size, trumpCard,
            attacker, defender, taking, over, resultFor(me),
            actor(), canPass(me), !over && defender == me && !taking && unbeaten() > 0,
            cfg.cheat && !over && !isOut(me) && table.isNotEmpty(),
            event, cfg.transfer, cfg.cheat, cfg.stake, unbeaten(), gameId
        )
    }
}
