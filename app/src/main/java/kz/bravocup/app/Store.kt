package kz.bravocup.app

import androidx.compose.runtime.*
import kotlin.random.Random

class AppState {
    var balance by mutableStateOf(20000)
    val contests = mutableStateListOf(
        Contest(1, "Классика литературы", 10000, 0, 10, 4),
        Contest(2, "Знаток книг", 5000, 500, 20, 7)
    )
    private var nextId = 3

    fun create(title: String, prize: Int, fee: Int, max: Int): String? {
        if (title.isBlank()) return "Введите название"
        if (prize < MIN_PRIZE) return "Минимальный приз $MIN_PRIZE ₸"
        if (max < 2) return "Минимум 2 участника"
        if (prize > balance) return "Не хватает денег на балансе"
        balance -= prize
        contests.add(0, Contest(nextId++, title, prize, fee, max, 0, mine = true))
        return null
    }

    fun join(c: Contest): String? {
        if (c.fee > balance) return "Не хватает денег на балансе"
        balance -= c.fee
        return null
    }

    fun finish(c: Contest, score: Int, seconds: Int): String {
        val bots = (1..maxOf(1, c.players)).map { Random.nextInt(0, QUESTIONS.size + 1) to Random.nextInt(5, 40) }
        val best = bots.maxWithOrNull(compareBy<Pair<Int, Int>>({ it.first }, { -it.second }))!!
        val won = score > best.first || (score == best.first && seconds < best.second)
        val pool = c.prize + c.fee * (c.players + 1)
        val payout = pool * (100 - COMMISSION) / 100
        val i = contests.indexOfFirst { it.id == c.id }
        contests[i] = c.copy(
            status = "finished",
            players = c.players + 1,
            winner = if (won) "Вы" else "Игрок #${Random.nextInt(100, 999)}"
        )
        return if (won) {
            balance += payout
            "Вы победили! Правильных: $score, время: $seconds с.\nПриз: $payout ₸ (комиссия $COMMISSION%)"
        } else {
            "Победил другой игрок. Ваш результат: $score, время: $seconds с."
        }
    }
}
