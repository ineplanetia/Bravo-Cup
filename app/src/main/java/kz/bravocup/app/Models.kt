package kz.bravocup.app

const val MIN_PRIZE = 5000
const val COMMISSION = 10
const val TIME_LIMIT = 15
const val QN = 5 // вопросов в одной игре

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
    val password: String = "",
    val played: Boolean = false
)

data class Entry(val name: String, val score: Int, val time: Int, val me: Boolean)

data class HistoryItem(
    val date: String,
    val title: String,
    val place: Int,
    val total: Int,
    val score: Int,
    val seconds: Int,
    val delta: Int,
    val balanceAfter: Int,
    val board: List<Entry>
)

val QUESTIONS = listOf(
    Question("Кто написал «Войну и мир»?", listOf("Достоевский", "Толстой", "Чехов"), 1),
    Question("Кто автор «Абай жолы»?", listOf("Мухтар Ауэзов", "Абай Кунанбаев", "Сакен Сейфуллин"), 0),
    Question("Кто написал «Мастера и Маргариту»?", listOf("Булгаков", "Горький", "Пушкин"), 0),
    Question("Кто написал «Преступление и наказание»?", listOf("Толстой", "Достоевский", "Гоголь"), 1),
    Question("Кто автор «Евгения Онегина»?", listOf("Лермонтов", "Пушкин", "Тургенев"), 1),
    Question("Кто написал книги о Гарри Поттере?", listOf("Дж. Р. Р. Толкин", "Дж. К. Роулинг", "К. С. Льюис"), 1),
    Question("Какой город является столицей Казахстана?", listOf("Алматы", "Астана", "Шымкент"), 1),
    Question("Какое озеро Казахстана наполовину пресное, наполовину солёное?", listOf("Балхаш", "Зайсан", "Алаколь"), 0),
    Question("Сколько планет в Солнечной системе?", listOf("7", "8", "9"), 1),
    Question("Какой океан самый большой?", listOf("Атлантический", "Тихий", "Индийский"), 1),
    Question("Какая химическая формула воды?", listOf("H2O", "CO2", "O2"), 0),
    Question("В каком году человек впервые полетел в космос?", listOf("1957", "1961", "1969"), 1),
    Question("Кто написал «Маленького принца»?", listOf("Антуан де Сент-Экзюпери", "Жюль Верн", "Виктор Гюго"), 0),
    Question("Кто написал «Отцы и дети»?", listOf("Тургенев", "Гоголь", "Бунин"), 0),
    Question("Какой город был столицей Казахстана до Астаны?", listOf("Алматы", "Караганда", "Шымкент"), 0)
)
