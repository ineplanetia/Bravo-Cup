package kz.bravocup.app

import androidx.compose.runtime.*
import kotlin.random.Random

class AppState {
    var balance by mutableStateOf(20000)
    var unread by mutableStateOf(0)
    var notifOn by mutableStateOf(true)
    val history = mutableStateListOf<HistoryItem>()
    val contests = mutableStateListOf(
        Contest(1, "Классика литературы", 10000, 0, 10, 4),
        Contest(2, "Знаток книг", 5000, 500, 20, 7, password = "1234")
    )
    private var nextId = 3

    // возвращает ключ ошибки или null
    fun create(title: String, prize: Int, fee: Int, max: Int, password: String): String? {
        val name = title.trim()
        if (name.isBlank()) return "e_name"
        if (contests.any { it.title.trim().equals(name, ignoreCase = true) }) return "e_taken"
        if (prize < MIN_PRIZE) return "e_prize"
        if (max < 2) return "e_players"
        if (password.isNotEmpty() && password.length < 4) return "e_pass"
        if (prize > balance) return "e_money"
        balance -= prize
        contests.add(0, Contest(nextId++, name, prize, fee, max, 0, mine = true, password = password))
        return null
    }

    fun join(c: Contest, pass: String): String? {
        if (c.password.isNotEmpty() && pass != c.password) return "e_wrong"
        if (c.fee > balance) return "e_money"
        balance -= c.fee
        return null
    }

    // Демо: соперники имитируются. Позже это будет делать сервер.
    fun finish(c: Contest, score: Int, seconds: Int): HistoryItem {
        val n = minOf(maxOf(1, c.players), 9)
        val bots = List(n) { Entry("user${Random.nextInt(100, 999)}", Random.nextInt(0, QN + 1), Random.nextInt(8, 40), false) }
        val board = (bots + Entry("", score, seconds, true))
            .sortedWith(compareByDescending<Entry> { it.score }.thenBy { it.time })
        val place = board.indexOfFirst { it.me } + 1
        val won = place == 1
        val pool = c.prize + c.fee * (c.players + 1)
        val payout = pool * (100 - COMMISSION) / 100
        if (won) balance += payout
        val i = contests.indexOfFirst { it.id == c.id }
        contests[i] = c.copy(
            status = "finished",
            players = c.players + 1,
            winner = if (won) "ME" else board[0].name,
            played = true
        )
        val date = java.text.SimpleDateFormat("dd.MM HH:mm", java.util.Locale.getDefault()).format(java.util.Date())
        val item = HistoryItem(date, c.title, place, board.size, score, seconds,
            (if (won) payout else 0) - c.fee, balance, board)
        history.add(0, item)
        if (notifOn) unread++
        return item
    }
}
