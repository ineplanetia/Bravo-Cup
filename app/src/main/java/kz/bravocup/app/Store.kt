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

    fun duelStake(amount: Int, title: String): Boolean {
        if (amount <= 0) return true
        if (amount > balance) return false
        balance -= amount
        tx("fee", title, -amount)
        return true
    }

    fun duelPayout(amount: Int, title: String, commission: Int = 0) {
        if (amount <= 0) return
        balance += amount
        tx("prize", title, amount, commission)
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
    fun create(title: String, gameId: String, prize: Int, fee: Int, max: Int, hours: Int, splitsText: String, password: String, startH: Int = 0): String? {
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
        val start = System.currentTimeMillis() + startH * 3600_000L
        contests.add(0, Contest(nextId++, name, gameId, prize, fee, max,
            start + hours * 3600_000L, sp, bots(gameOf(gameId), n),
            mine = true, password = password, startsAt = start))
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
        if (System.currentTimeMillis() < c.startsAt) return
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
        tickTasks()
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

    // ---------- Анонимность, чаты, переводы, задания ----------
    val myNick = listOf("Fox", "Wolf", "Tiger", "Eagle", "Bear", "Lion", "Falcon", "Panda").random() + Random.nextInt(1000, 9999)
    val myId = Random.nextInt(200000, 999999).toString()
    val users = mapOf("100001" to "Wolf1024", "100002" to "Tiger7788", "100003" to "Eagle3141")
    val chats = mutableStateListOf<Chat>()
    val tasks = mutableStateListOf<Task>()
    private val reviews = mutableListOf<Pair<Int, Long>>()
    private var nextTaskId = 3

    init {
        val t0 = System.currentTimeMillis()
        tasks.add(Task(1, "Сфотографируй закат",
            "Сделай фото заката в своём городе и отправь его как доказательство. На фото должно быть видно небо, а на телефоне — сегодняшнюю дату.",
            5000, 0, 10, t0 + 2 * 86400_000L, listOf(60, 40), "Wolf1024", false, 3, approvedBefore = 1))
        tasks.add(Task(2, "Перескажи главу книги",
            "Прочитай любую главу из «Қара сөздер» Абая и запиши видео до 1 минуты, где своими словами рассказываешь, о чём она.",
            8000, 300, 20, t0 + 86400_000L, listOf(50, 30, 20), "Tiger7788", false, 6, approvedBefore = 2))
    }

    private fun hm() = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault()).format(java.util.Date())

    fun chatFor(id: String, title: String, kind: String, peer: String): Chat =
        chats.firstOrNull { it.id == id } ?: Chat(id, title, kind, peer).also { chats.add(0, it) }

    fun say(c: Chat, sender: String, mine: Boolean, text: String, uri: String = "", video: Boolean = false, system: Boolean = false) {
        c.messages.add(Msg(sender, mine, text, uri, video, hm(), system))
        if (!mine && !system) c.unread++
    }

    fun openDm(userId: String): String? {
        val id = userId.trim()
        val nick = users[id] ?: return null
        return chatFor("dm$id", nick, "dm", nick).id
    }

    // Демо: собеседник отвечает автоматически. Потом тут будут настоящие люди.
    fun botReply(c: Chat) {
        say(c, c.peer, false, t(if (c.kind == "dm") "bot_dm" else "bot_task"))
    }

    fun transfer(c: Chat, amount: Int): String? {
        if (amount < 10) return "e_min10"
        if (amount > balance) return "e_money"
        balance -= amount
        tx("transfer", c.peer, -amount)
        note("transfer", c.peer, amount, balance)
        say(c, "", true, "💸 " + tf("m_sent", amount), system = true)
        return null
    }

    private fun upd(id: Int, f: (Task) -> Task) {
        val i = tasks.indexOfFirst { it.id == id }
        if (i >= 0) tasks[i] = f(tasks[i])
    }

    private fun taskChat(tk: Task): Chat =
        chatFor("task" + tk.id, tk.title, "task", if (tk.mine) (tk.subs.firstOrNull()?.user ?: "Fox0000") else tk.owner)

    fun createTask(title: String, desc: String, prize: Int, fee: Int, max: Int, hours: Int, splitsText: String, startH: Int = 0): String? {
        val name = title.trim()
        if (name.isBlank()) return "e_name"
        if (tasks.any { it.title.trim().equals(name, ignoreCase = true) } ||
            contests.any { it.title.trim().equals(name, ignoreCase = true) }) return "e_taken"
        if (desc.trim().length < 20) return "e_desc"
        if (prize < MIN_PRIZE) return "e_prize"
        if (max < 2) return "e_players"
        val sp = parseSplits(splitsText) ?: return "e_splits"
        if (prize > balance) return "e_money"
        balance -= prize
        tx("create", name, -prize)
        note("created", name, prize)
        val subs = listOf(
            Submission("Wolf" + Random.nextInt(1000, 9999), "Готово, вот доказательство", false, 0),
            Submission("Bear" + Random.nextInt(1000, 9999), "Сделал, смотрите видео", true, 0),
            Submission("Lion" + Random.nextInt(1000, 9999), "Всё выполнено", false, 0)
        )
        val start = System.currentTimeMillis() + startH * 3600_000L
        val tk = Task(nextTaskId++, name, desc.trim(), prize, fee, max,
            start + hours * 3600_000L, sp, myNick, true, 3, subs = subs, startsAt = start)
        tasks.add(0, tk)
        taskChat(tk)
        return null
    }

    fun takeTask(id: Int): String? {
        val tk = tasks.firstOrNull { it.id == id } ?: return "e_closed"
        if (tk.finished || tk.endsAt <= System.currentTimeMillis()) return "e_closed"
        if (tk.takers >= tk.maxTakers) return "e_full"
        if (tk.fee > balance) return "e_money"
        balance -= tk.fee
        if (tk.fee > 0) tx("fee", tk.title, -tk.fee)
        note("task_taken", tk.title, tk.fee)
        upd(id) { it.copy(state = 1, takers = it.takers + 1) }
        say(taskChat(tk), "", true, "📝 " + tf("c_took", myNick), system = true)
        return null
    }

    fun submitProof(id: Int, uri: String, video: Boolean, comment: String): String? {
        val tk = tasks.firstOrNull { it.id == id } ?: return "e_closed"
        if (tk.finished || (tk.state != 1 && tk.state != 4)) return "e_closed"
        if (System.currentTimeMillis() < tk.startsAt) return "e_notstarted"
        upd(id) { it.copy(state = 2, proofs = it.proofs + Proof(uri, video, comment.trim(), stamp())) }
        note("task_proof", tk.title)
        say(taskChat(tk), myNick, true, comment.trim(), uri, video)
        reviews.add(id to System.currentTimeMillis() + 5000)
        return null
    }

    // Организатор принимает или отклоняет доказательство участника
    fun decide(id: Int, idx: Int, accept: Boolean) {
        upd(id) { tk ->
            if (idx !in tk.subs.indices || tk.subs[idx].status != 0) tk
            else tk.copy(
                subs = tk.subs.mapIndexed { i, s -> if (i == idx) s.copy(status = if (accept) 1 else 2) else s },
                accepted = if (accept) tk.accepted + tk.subs[idx].user else tk.accepted
            )
        }
    }

    private fun tickTasks() {
        val nowMs = System.currentTimeMillis()
        val due = reviews.filter { it.second <= nowMs }
        reviews.removeAll(due)
        due.forEach { (id, _) ->
            val tk = tasks.firstOrNull { it.id == id } ?: return@forEach
            if (tk.state == 2 && !tk.finished) {
                upd(id) { it.copy(state = 3) }
                note("task_ok", tk.title, tk.approvedBefore + 1)
                say(taskChat(tk), tk.owner, false, t("bot_approved"))
            }
        }
        tasks.filter { !it.finished && it.endsAt <= nowMs }.forEach { finishTask(it.id) }
    }

    fun finishTask(id: Int) {
        val tk = tasks.firstOrNull { it.id == id } ?: return
        if (tk.finished) return
        val net = tk.net()
        val comm = tk.prize + tk.fee * tk.takers - net
        if (tk.mine) {
            tx("hosted", tk.title, 0, comm)
            note("task_host", tk.title, tk.accepted.size, minOf(tk.accepted.size, tk.splits.size))
        } else if (tk.state >= 1) {
            val place = if (tk.state == 3) tk.approvedBefore + 1 else 0
            val payout = if (place in 1..tk.splits.size) net * tk.splits[place - 1] / 100 else 0
            balance += payout
            tx("prize", tk.title, payout, comm)
            note("task_end", tk.title, place, tk.state, 0, 0, payout, tk.splits.size)
            if (payout > 0) Sound.win()
        }
        chats.firstOrNull { it.id == "task" + id }?.let { say(it, "", true, "🏁 " + t("t_ended"), system = true) }
        upd(id) { it.copy(finished = true) }
    }

    // Организатор может отменить турнир до начала: призовой фонд возвращается на баланс
    fun cancelContest(id: Int): String? {
        val i = contests.indexOfFirst { it.id == id }
        if (i < 0) return "e_closed"
        val c = contests[i]
        if (!c.mine || c.finished) return "e_closed"
        if (System.currentTimeMillis() >= c.startsAt) return "e_started"
        balance += c.prize
        tx("refund", c.title, c.prize)
        note("canceled", c.title, c.prize)
        contests[i] = c.copy(finished = true, canceled = true)
        return null
    }

    fun cancelTask(id: Int): String? {
        val tk = tasks.firstOrNull { it.id == id } ?: return "e_closed"
        if (!tk.mine || tk.finished) return "e_closed"
        if (System.currentTimeMillis() >= tk.startsAt) return "e_started"
        balance += tk.prize
        tx("refund", tk.title, tk.prize)
        note("canceled", tk.title, tk.prize)
        upd(id) { it.copy(finished = true, canceled = true) }
        return null
    }
}
