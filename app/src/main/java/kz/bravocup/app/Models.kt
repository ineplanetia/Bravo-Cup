package kz.bravocup.app

const val MIN_PRIZE = 5000
const val COMMISSION = 10
const val MAX_ATTEMPTS = 3
const val TIME_LIMIT = 7
const val QN = 5

// bots = диапазон очков соперников в демо
data class Game(val id: String, val emoji: String, val bots: IntRange)

val GAMES = listOf(
    Game("quiz", "📚", 150..520),
    Game("math", "➗", 30..90),
    Game("tap", "👆", 45..95),
    Game("memory", "🧠", 30..110),
    Game("colors", "🎨", 30..90),
    Game("react", "⚡", 900..2100),
    Game("pairs", "🃏", 100..320),
    Game("compare", "⚖️", 30..90),
    Game("order", "🔢", 100..220),
    Game("odd", "🔍", 30..90)
)

fun gameOf(id: String) = GAMES.first { it.id == id }

data class Question(val text: String, val options: List<String>, val correct: Int)

data class Player(val name: String, val best: Int, val me: Boolean = false)

data class Contest(
    val id: Int,
    val title: String,
    val gameId: String,
    val prize: Int,
    val fee: Int,
    val maxPlayers: Int,
    val endsAt: Long,
    val splits: List<Int>,
    val players: List<Player> = emptyList(),
    val attempts: Int = 0,
    val joined: Boolean = false,
    val mine: Boolean = false,
    val password: String = "",
    val finished: Boolean = false,
    val startsAt: Long = 0L,
    val canceled: Boolean = false
)

fun Contest.sorted() = players.sortedByDescending { it.best }
fun Contest.myPlace() = sorted().indexOfFirst { it.me } + 1
fun Contest.myBest() = players.firstOrNull { it.me }?.best ?: 0
fun Contest.payoutFor(place: Int) = if (place in 1..splits.size) net() * splits[place - 1] / 100 else 0
fun Contest.net() = (prize + fee * players.size) * (100 - COMMISSION) / 100

data class HistoryItem(
    val date: String,
    val title: String,
    val gameId: String,
    val place: Int,
    val total: Int,
    val score: Int,
    val delta: Int,
    val balanceAfter: Int,
    val board: List<Player>,
    val fee: Int,
    val payout: Int,
    val prizes: List<Int>
)

data class Notice(
    val date: String, val type: String, val title: String = "",
    val a: Int = 0, val b: Int = 0, val c: Int = 0, val d: Int = 0, val e: Int = 0, val f: Int = 0
)

data class Tx(val date: String, val kind: String, val title: String, val amount: Int, val after: Int, val commission: Int = 0)

// Вопрос на трёх языках: порядок ответов перемешивается при каждой игре
class QDef(val text: List<String>, val opts: List<List<String>>, val correct: Int) {
    fun get(): Question {
        val l = li()
        val order = opts[l].indices.shuffled()
        return Question(text[l], order.map { opts[l][it] }, order.indexOf(correct))
    }
}

private fun q(ru: String, kk: String, en: String, o: List<String>, oe: List<String>, c: Int, ok: List<String> = o) =
    QDef(listOf(ru, kk, en), listOf(o, ok, oe), c)

val QDEFS = listOf(
    q("Кто написал «Войну и мир»?", "«Соғыс және бейбітшілік» кітабын кім жазған?", "Who wrote “War and Peace”?",
        listOf("Достоевский", "Толстой", "Чехов"), listOf("Dostoevsky", "Tolstoy", "Chekhov"), 1),
    q("Кто автор «Абай жолы»?", "«Абай жолы» романының авторы кім?", "Who is the author of “Abai Zholy”?",
        listOf("Мухтар Ауэзов", "Абай Кунанбаев", "Сакен Сейфуллин"), listOf("Mukhtar Auezov", "Abai Kunanbaiuly", "Saken Seifullin"), 0,
        listOf("Мұхтар Әуезов", "Абай Құнанбайұлы", "Сәкен Сейфуллин")),
    q("Кто написал «Мастера и Маргариту»?", "«Мастер мен Маргарита» романын кім жазған?", "Who wrote “The Master and Margarita”?",
        listOf("Булгаков", "Горький", "Пушкин"), listOf("Bulgakov", "Gorky", "Pushkin"), 0),
    q("Кто написал «Преступление и наказание»?", "«Қылмыс пен жаза» кітабын кім жазған?", "Who wrote “Crime and Punishment”?",
        listOf("Толстой", "Достоевский", "Гоголь"), listOf("Tolstoy", "Dostoevsky", "Gogol"), 1),
    q("Кто автор «Евгения Онегина»?", "«Евгений Онегин» авторы кім?", "Who wrote “Eugene Onegin”?",
        listOf("Лермонтов", "Пушкин", "Тургенев"), listOf("Lermontov", "Pushkin", "Turgenev"), 1),
    q("Кто написал книги о Гарри Поттере?", "Гарри Поттер туралы кітаптарды кім жазған?", "Who wrote the Harry Potter books?",
        listOf("Дж. Р. Р. Толкин", "Дж. К. Роулинг", "К. С. Льюис"), listOf("J. R. R. Tolkien", "J. K. Rowling", "C. S. Lewis"), 1),
    q("Какой город является столицей Казахстана?", "Қазақстанның астанасы қай қала?", "What is the capital of Kazakhstan?",
        listOf("Алматы", "Астана", "Шымкент"), listOf("Almaty", "Astana", "Shymkent"), 1),
    q("Какое озеро Казахстана наполовину пресное, наполовину солёное?", "Қазақстандағы қай көлдің жартысы тұщы, жартысы тұзды?", "Which lake in Kazakhstan is half fresh, half salty?",
        listOf("Балхаш", "Зайсан", "Алаколь"), listOf("Balkhash", "Zaysan", "Alakol"), 0,
        listOf("Балқаш", "Зайсан", "Алакөл")),
    q("Сколько планет в Солнечной системе?", "Күн жүйесінде қанша планета бар?", "How many planets are in the Solar System?",
        listOf("7", "8", "9"), listOf("7", "8", "9"), 1),
    q("Какой океан самый большой?", "Ең үлкен мұхит қайсы?", "Which ocean is the largest?",
        listOf("Атлантический", "Тихий", "Индийский"), listOf("Atlantic", "Pacific", "Indian"), 1,
        listOf("Атлант", "Тынық", "Үнді")),
    q("Какая химическая формула воды?", "Судың химиялық формуласы қандай?", "What is the chemical formula of water?",
        listOf("H2O", "CO2", "O2"), listOf("H2O", "CO2", "O2"), 0),
    q("В каком году человек впервые полетел в космос?", "Адам алғаш рет қай жылы ғарышқа ұшты?", "In what year did a human first fly to space?",
        listOf("1957", "1961", "1969"), listOf("1957", "1961", "1969"), 1),
    q("Кто написал «Маленького принца»?", "«Кішкентай ханзада» кітабын кім жазған?", "Who wrote “The Little Prince”?",
        listOf("Антуан де Сент-Экзюпери", "Жюль Верн", "Виктор Гюго"), listOf("Antoine de Saint-Exupéry", "Jules Verne", "Victor Hugo"), 0),
    q("Кто написал «Отцы и дети»?", "«Әкелер мен балалар» кітабын кім жазған?", "Who wrote “Fathers and Sons”?",
        listOf("Тургенев", "Гоголь", "Бунин"), listOf("Turgenev", "Gogol", "Bunin"), 0),
    q("Какой город был столицей Казахстана до Астаны?", "Астанаға дейін Қазақстанның астанасы қай қала болған?", "Which city was the capital of Kazakhstan before Astana?",
        listOf("Алматы", "Караганда", "Шымкент"), listOf("Almaty", "Karaganda", "Shymkent"), 0,
        listOf("Алматы", "Қарағанды", "Шымкент"))
)

data class Proof(val uri: String, val video: Boolean, val note: String, val date: String)

// status: 0 ждёт проверки, 1 принято, 2 отклонено
data class Submission(val user: String, val note: String, val video: Boolean, val status: Int)

// state (моё состояние): 0 не взял, 1 взял, 2 на проверке, 3 принято, 4 отклонено
data class Task(
    val id: Int,
    val title: String,
    val desc: String,
    val prize: Int,
    val fee: Int,
    val maxTakers: Int,
    val endsAt: Long,
    val splits: List<Int>,
    val owner: String,
    val mine: Boolean,
    val takers: Int,
    val state: Int = 0,
    val proofs: List<Proof> = emptyList(),
    val approvedBefore: Int = 0,
    val subs: List<Submission> = emptyList(),
    val accepted: List<String> = emptyList(),
    val finished: Boolean = false,
    val startsAt: Long = 0L,
    val canceled: Boolean = false
)

fun Task.net() = (prize + fee * takers) * (100 - COMMISSION) / 100

data class Msg(
    val sender: String,
    val mine: Boolean,
    val text: String,
    val uri: String = "",
    val video: Boolean = false,
    val time: String = "",
    val system: Boolean = false
)
