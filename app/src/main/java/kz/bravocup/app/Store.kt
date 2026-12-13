package kz.bravocup.app

import androidx.compose.runtime.*
import kotlin.random.Random

fun parseSplits(s: String): List<Int>? {
    val l = s.split(",").map { it.trim().toIntOrNull() }
    if (l.any { it == null || it <= 0 }) return null
    val r = l.filterNotNull()
    return if (r.size in 1..5 && r.sum() == 100) r else null
}

class AppState {
    var balance by mutableStateOf(20000)
    var unread by mutableStateOf(0)
    var notifOn by mutableStateOf(true)
    var bonusTaken by mutableStateOf(false)
    var now by mutableStateOf(System.currentTimeMillis())
    val history = mutableStateListOf<HistoryItem>()
    val notices = mutableStateListOf<Notice>()
    val txs = mutableStateListOf<Tx>()
    val practice = mutableStateMapOf<String, Int>()
    val contests = mutableStateListOf<Contest>()
    private var nextId = 3

    private fun stamp() = java.text.SimpleDateFormat("dd.MM HH:mm", java.util.Locale.getDefault()).format(java.util.Date())

    private fun note(type: String, title: String = "", a: Int = 0, b: Int = 0, c: Int = 0, d: Int = 0, e: Int = 0, f: Int = 0) {
        notices.add(0, Notice(stamp(), type, title, a, b, c, d, e, f))
        if (notifOn) unread++
    }

    private fun tx(kind: String, title: String, amount: Int, commission: Int = 0) {
        txs.add(0, Tx(stamp(), kind, title, amount, balance, commission))
    }

    private fun bots(g: Game, n: Int) = List(n) {
        Player("user${Random.nextInt(100, 999)}", Random.nextInt(g.bots.first, g.bots.last + 1))
    }

    init {
        val t0 = System.currentTimeMillis()
        contests.add(Contest(1, "Классика литературы", "quiz", 10000, 0, 10, t0 + 2 * 3600_000L, listOf(50, 30, 20), bots(gameOf("quiz"), 4)))
        contests.add(Contest(2, "Математический спринт", "math", 5000, 500, 20, t0 + 24 * 3600_000L, listOf(60, 40), bots(gameOf("math"), 7), password = "1234"))
    }

    fun topUp(coins: Int) {
        balance += coins
        tx("topup", "", coins)
        note("topup", a = coins, b = balance)
    }

    fun dailyBonus(): Boolean {
        if (bonusTaken) return false
        bonusTaken = true
        balance += 500
        tx("bonus", "", 500)
        note("bonus", a = 500, b = balance)
        return true
    }

    fun practiceScore(game: String, score: Int) {
        practice[game] = maxOf(practice[game] ?: 0, score)
    }

    // возвращает ключ ошибки или null
    fun create(title: String, gameId: String, prize: Int, fee: Int, max: Int, hours: Int, splitsText: String, password: String): String? {
        val name = title.trim()
        if (name.isBlank()) return "e_name"
        if (contests.any { it.title.trim().equals(name, ignoreCase = true) }) return "e_taken"
        if (prize < MIN_PRIZE) return "e_prize"
        if (max < 2) return "e_players"
        val sp = parseSplits(splitsText) ?: return "e_splits"
        if (password.isNotEmpty() && password.length < 4) return "e_pass"
        if (prize > balance) return "e_money"
        balance -= prize
        tx("create", name, -prize)
        note("created", name, prize)
        val n = minOf(max - 1, 5)
        contests.add(0, Contest(nextId++, name, gameId, prize, fee, max,
            System.currentTimeMillis() + hours * 3600_000L, sp, bots(gameOf(gameId), n),
            mine = true, password = password))
        return null
    }

    fun join(c: Contest, pass: String): String? {
        if (c.finished || c.endsAt <= System.currentTimeMillis()) return "e_closed"
        if (c.players.size >= c.maxPlayers) return "e_full"
        if (c.password.isNotEmpty() && pass != c.password) return "e_wrong"
        if (c.fee > balance) return "e_money"
        balance -= c.fee
        if (c.fee > 0) tx("fee", c.title, -c.fee)
        note("joined", c.title, c.fee)
        val i = contests.indexOfFirst { it.id == c.id }
        contests[i] = c.copy(joined = true, players = c.players + Player("", 0, true))
        return null
    }

    fun submit(id: Int, score: Int) {
        val i = contests.indexOfFirst { it.id == id }
        if (i < 0) return
        val c = contests[i]
        if (!c.joined || c.finished || c.attempts >= MAX_ATTEMPTS) return
        val nc = c.copy(
            attempts = c.attempts + 1,
            players = c.players.map { if (it.me) it.copy(best = maxOf(it.best, score)) else it }
        )
        contests[i] = nc
        note("attempt", c.title, score, nc.myBest(), nc.myPlace(), nc.players.size, nc.sorted().first().best)
    }

    fun tick() {
        now = System.currentTimeMillis()
        contests.filter { !it.finished && it.endsAt <= now }.forEach { finish(it.id) }
    }

    // Демо: завершает турнир и раздаёт призы. Потом это будет делать сервер.
    fun finish(id: Int) {
        val i = contests.indexOfFirst { it.id == id }
        if (i < 0) return
        val c = contests[i]
        if (c.finished) return
        val board = c.sorted()
        val net = c.net()
        val comm = c.prize + c.fee * c.players.size - net
        if (c.joined) {
            val place = board.indexOfFirst { it.me } + 1
            val payout = if (place <= c.splits.size) net * c.splits[place - 1] / 100 else 0
            balance += payout
            tx("prize", c.title, payout, comm)
            history.add(0, HistoryItem(stamp(), c.title, c.gameId, place, board.size,
                c.myBest(), payout - c.fee, balance, board, c.fee, payout, c.splits.map { net * it / 100 }))
            note("finished", c.title, place, board.size, c.myBest(), board.first().best, payout, c.splits.size)
            if (place == 1) Sound.win()
        } else if (c.mine) {
            tx("hosted", c.title, 0, comm)
        }
        contests[i] = c.copy(finished = true, players = board)
    }
}
