package kz.bravocup.app

import kotlin.random.Random

data class Card(val suit: Int, val rank: Int) // suit: 0♠ 1♥ 2♦ 3♣, rank: 6..14 (11=J 12=Q 13=K 14=A)

fun Card.label(): String {
    val r = when (rank) { 11 -> "J"; 12 -> "Q"; 13 -> "K"; 14 -> "A"; else -> "$rank" }
    val s = listOf("♠", "♥", "♦", "♣")[suit]
    return "$r$s"
}
fun Card.isRed() = suit == 1 || suit == 2

// Простая версия "Дурака" против бота. Онлайн-версия с другим игроком появится вместе с сервером.
class DurakGame(seed: Long = Random.nextLong()) {
    private val rnd = Random(seed)
    val trump: Int
    var deck = mutableListOf<Card>()
    val my = mutableListOf<Card>()
    val bot = mutableListOf<Card>()
    val table = mutableListOf<Pair<Card, Card?>>() // атака, отбив
    var myTurn: Boolean
    var over = false
    var youWon = false
    var log = ""

    init {
        for (s in 0..3) for (r in 6..14) deck.add(Card(s, r))
        deck.shuffle(rnd)
        trump = deck.last().suit
        repeat(6) { my.add(deck.removeAt(0)) }
        repeat(6) { bot.add(deck.removeAt(0)) }
        myTurn = my.minOf { if (it.suit == trump) it.rank else 99 } < bot.minOf { if (it.suit == trump) it.rank else 99 }
        sortHand(my)
        sortHand(bot)
    }

    private fun sortHand(h: MutableList<Card>) { h.sortWith(compareBy({ if (it.suit == trump) 1 else 0 }, { it.suit }, { it.rank })) }

    fun beats(a: Card, d: Card): Boolean {
        if (d.suit == a.suit) return d.rank > a.rank
        return d.suit == trump && a.suit != trump
    }

    private fun refill() {
        val order = if (myTurn) listOf(my, bot) else listOf(bot, my)
        for (h in order) while (h.size < 6 && deck.isNotEmpty()) h.add(deck.removeAt(0))
        sortHand(my)
    }

    fun canPlayAttack(c: Card) = table.isEmpty() || table.any { it.first.rank == c.rank || it.second?.rank == c.rank }

    fun playMyAttack(c: Card): Boolean {
        if (!myTurn || over || !canPlayAttack(c) || table.size >= 6) return false
        my.remove(c); table.add(c to null); log = ""
        botDefendStep()
        return true
    }

    fun playMyDefend(c: Card): Boolean {
        if (myTurn || over) return false
        val open = table.indexOfFirst { it.second == null }
        if (open < 0) return false
        val atk = table[open].first
        if (!beats(atk, c)) return false
        my.remove(c); table[open] = atk to c
        if (table.all { it.second != null }) botAttackMore()
        return true
    }

    fun myTake() {
        if (myTurn || over) return
        my.addAll(table.flatMap { listOfNotNull(it.first, it.second) })
        table.clear()
        refill()
        myTurn = false
        log = t("dk_bot_turn")
        botFreeAttack()
    }

    fun myDone() {
        if (!myTurn || over || table.isEmpty() || table.any { it.second == null }) return
        table.clear()
        refill()
        checkEnd()
        if (!over) { myTurn = false; botFreeAttack() }
    }

    private fun botDefendStep() {
        val atk = table.last().first
        val def = bot.filter { beats(atk, it) }.minByOrNull { if (it.suit == trump) 100 + it.rank else it.rank }
        if (def != null) {
            bot.remove(def)
            table[table.size - 1] = atk to def
        } else {
            bot.addAll(table.flatMap { listOfNotNull(it.first, it.second) })
            table.clear()
            refill()
            checkEnd()
            if (!over) log = t("dk_your_turn")
            return
        }
        if (my.isEmpty()) { table.clear(); refill(); checkEnd() }
    }

    private fun botAttackMore() {
        val ranks = table.flatMap { listOfNotNull(it.first.rank, it.second?.rank) }.toSet()
        val more = bot.filter { it.rank in ranks }
        if (more.isNotEmpty() && table.size < 6 && my.isNotEmpty()) {
            val c = more.first()
            bot.remove(c)
            table.add(c to null)
        }
    }

    private fun botFreeAttack() {
        if (over) return
        val c = bot.minByOrNull { if (it.suit == trump) 100 + it.rank else it.rank }
        if (c == null) { checkEnd(); return }
        bot.remove(c)
        table.add(c to null)
    }

    private fun checkEnd() {
        if (deck.isEmpty() && (my.isEmpty() || bot.isEmpty())) {
            over = true
            youWon = my.isEmpty()
        }
    }
}
