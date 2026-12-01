package kz.bravocup.app

const val MIN_PRIZE = 5000
const val COMMISSION = 10
const val TIME_LIMIT = 15

data class Question(val text: String, val options: List<String>, val correct: Int)

data class Contest(
    val id: Int,
    val title: String,
    val prize: Int,
    val fee: Int,
    val maxPlayers: Int,
    val players: Int,
    val status: String = "open",
    val winner: String = "",
    val mine: Boolean = false,
    val password: String = ""
)

val QUESTIONS = listOf(
    Question("Кто написал «Войну и мир»?", listOf("Достоевский", "Толстой", "Чехов"), 1),
    Question("Кто автор «Абай жолы»?", listOf("Мухтар Ауэзов", "Абай Кунанбаев", "Сакен Сейфуллин"), 0),
    Question("Кто написал «Мастера и Маргариту»?", listOf("Булгаков", "Горький", "Пушкин"), 0)
)
