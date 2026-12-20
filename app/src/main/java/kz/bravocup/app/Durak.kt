package kz.bravocup.app

import kotlin.random.Random

data class Card(val suit: Int, val rank: Int) // suit: 0♠ 1♥ 2♦ 3♣, rank: 6..14 (11=J 12=Q 13=K 14=A)

fun Card.rankLabel(): String = when (rank) { 11 -> "J"; 12 -> "Q"; 13 -> "K"; 14 -> "A"; else -> "$rank" }
fun Card.suitSymbol(): String = listOf("♠", "♥", "♦", "♣")[suit]
fun Card.label(): String = rankLabel() + suitSymbol()
fun Card.isRed() = suit == 1 || suit == 2

// "Подкидной дурак" против бота, 36 карт, по классическим правилам.
// Онлайн-версия с другим игроком появится вместе с сервером.
class DurakGame(seed: Long = Random.nextLong()) {
    private val rnd = Random(seed)
    val trump: Int
    val trumpCard: Card
    val deck = mutableListOf<Card>()
    val my = mutableListOf<Card>()
    val bot = mutableListOf<Card>()
    val table = mutableListOf<Pair<Card, Card?>>() // атака, отбой
    var meAttack: Boolean = true      // кто сейчас атакует
    var taking: Boolean = false       // защитник решил взять карты
    private var defStart = 6          // сколько карт было у защитника в начале раунда
    var over = false
    var result = 0                    // 1 - победа, 2 - поражение, 3 - ничья

    init {
        for (s in 0..3) for (r in 6..14) deck.add(Card(s, r))
        deck.shuffle(rnd)
        trumpCard = deck.last()
        trump = trumpCard.suit
        repeat(6) { my.add(deck.removeAt(0)) }
        repeat(6) { bot.add(deck.removeAt(0)) }
        val a = lowTrump(my)
        val b = lowTrump(bot)
        meAttack = if (a == b) rnd.nextBoolean() else a < b
        sortHand(my)
        defStart = defenderHand().size
    }

    private fun lowTrump(h: List<Card>) = h.filter { it.suit == trump }.minOfOrNull { it.rank } ?: 99
    private fun sortHand(h: MutableList<Card>) { h.sortWith(compareBy({ if (it.suit == trump) 1 else 0 }, { it.suit }, { it.rank })) }
    private fun cost(c: Card) = if (c.suit == trump) 100 + c.rank else c.rank
    private fun attackerHand() = if (meAttack) my else bot
    private fun defenderHand() = if (meAttack) bot else my

    fun unbeaten() = table.count { it.second == null }
    fun allBeaten() = table.isNotEmpty() && unbeaten() == 0

    fun beats(a: Card, d: Card): Boolean {
        if (d.suit == a.suit) return d.rank > a.rank
        return d.suit == trump && a.suit != trump
    }

    // можно ли добавить карту на стол (подкинуть / походить)
    fun canAdd(c: Card): Boolean {
        if (over || table.size >= minOf(6, defStart)) return false
        return table.isEmpty() || table.any { it.first.rank == c.rank || it.second?.rank == c.rank }
    }
    private fun canAddAny(h: List<Card>) = h.any { canAdd(it) }

    // можно ли игроку сейчас сыграть этой картой
    fun canPlay(c: Card): Boolean {
        if (over) return false
        return if (meAttack) !(unbeaten() > 0 && !taking) && canAdd(c)
        else !taking && table.any { it.second == null && beats(it.first, c) }
    }

    // --- действия игрока ---
    fun attack(c: Card): Boolean {
        if (over || !meAttack || !my.contains(c)) return false
        if (unbeaten() > 0 && !taking) return false
        if (!canAdd(c)) return false
        my.remove(c)
        table.add(c to null)
        return true
    }

    fun defend(c: Card): Boolean {
        if (over || meAttack || taking || !my.contains(c)) return false
        val idx = table.indexOfFirst { it.second == null && beats(it.first, c) }
        if (idx < 0) return false
        my.remove(c)
        table[idx] = table[idx].first to c
        return true
    }

    fun take(): Boolean {
        if (over || meAttack || taking || unbeaten() == 0) return false
        taking = true
        return true
    }

    fun done(): Boolean {
        if (over || !meAttack || table.isEmpty()) return false
        if (taking) { finishTake(); return true }
        if (allBeaten()) { finishBeaten(); return true }
        return false
    }

    // --- ходы бота (по одному шагу, чтобы в экране были паузы) ---
    fun botPending(): Boolean {
        if (over) return false
        return if (meAttack) {
            when {
                table.isEmpty() -> false
                taking -> !canAddAny(my)
                unbeaten() > 0 -> true
                else -> !canAddAny(my)
            }
        } else {
            when {
                table.isEmpty() -> true
                taking -> true
                unbeaten() > 0 -> false
                else -> true
            }
        }
    }

    fun botStep() {
        if (over || !botPending()) return
        if (meAttack) {
            when {
                taking -> finishTake()
                unbeaten() > 0 -> botDefend()
                else -> finishBeaten()
            }
        } else {
            if (table.isEmpty()) botOpen()
            else {
                val c = botAddCandidate()
                if (c != null) { bot.remove(c); table.add(c to null) }
                else if (taking) finishTake() else finishBeaten()
            }
        }
    }

    private fun botDefend() {
        val idx = table.indexOfFirst { it.second == null }
        val atk = table[idx].first
        val best = bot.filter { beats(atk, it) }.minByOrNull { cost(it) }
        val wasteTrump = best != null && best.suit == trump && atk.suit != trump && atk.rank <= 10 && deck.size > 8
        if (best == null || wasteTrump) {
            taking = true
        } else {
            bot.remove(best)
            table[idx] = atk to best
        }
    }

    private fun botOpen() {
        val c = bot.minByOrNull { cost(it) } ?: return
        bot.remove(c)
        table.add(c to null)
    }

    private fun botAddCandidate(): Card? =
        bot.filter { canAdd(it) && (it.suit != trump || deck.isEmpty()) }.minByOrNull { it.rank }

    // --- завершение раунда ---
    private fun refill() {
        for (h in listOf(attackerHand(), defenderHand())) {
            while (h.size < 6 && deck.isNotEmpty()) h.add(deck.removeAt(0))
        }
        sortHand(my)
    }

    private fun finishBeaten() {
        table.clear()
        refill()
        meAttack = !meAttack
        taking = false
        defStart = defenderHand().size
        checkEnd()
    }

    private fun finishTake() {
        defenderHand().addAll(table.flatMap { listOfNotNull(it.first, it.second) })
        table.clear()
        refill()
        taking = false
        defStart = defenderHand().size
        checkEnd()
    }

    private fun checkEnd() {
        if (deck.isEmpty() && (my.isEmpty() || bot.isEmpty())) {
            over = true
            result = when {
                my.isEmpty() && bot.isEmpty() -> 3
                my.isEmpty() -> 1
                else -> 2
            }
        }
    }

    fun statusKey(): String = when {
        over -> when (result) { 1 -> "dk_you_win"; 2 -> "dk_bot_win"; else -> "dk_draw" }
        taking && meAttack -> if (botPending()) "dk_bot_takes" else "dk_bot_takes_add"
        taking -> "dk_you_take"
        meAttack -> when {
            table.isEmpty() -> "dk_your_turn"
            unbeaten() > 0 -> "dk_thinking"
            botPending() -> "dk_beaten_auto"
            else -> "dk_beaten"
        }
        else -> when {
            table.isEmpty() -> "dk_bot_turn"
            unbeaten() > 0 -> "dk_defend_hint"
            else -> "dk_thinking"
        }
    }
}
