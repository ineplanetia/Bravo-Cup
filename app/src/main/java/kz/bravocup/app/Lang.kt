package kz.bravocup.app

import androidx.compose.runtime.*

object Lang { var code by mutableStateOf("ru") }

// порядок: русский, казахский, английский
private val S = mapOf(
    "tournaments" to listOf("Турниры", "Жарыстар", "Tournaments"),
    "messages" to listOf("Сообщения", "Хабарлар", "Messages"),
    "settings" to listOf("Настройки", "Баптаулар", "Settings"),
    "balance" to listOf("Баланс", "Баланс", "Balance"),
    "demo" to listOf("демо-деньги", "демо-ақша", "demo money"),
    "tip" to listOf(
        "Нажмите «Участвовать», чтобы сыграть. Ваши игры и места смотрите во вкладке «Сообщения».",
        "Ойнау үшін «Қатысу» батырмасын басыңыз. Ойындарыңыз бен орындарыңызды «Хабарлар» қойындысынан көріңіз.",
        "Tap Join to play. See your games and places in the Messages tab."
    ),
    "create" to listOf("Создать соревнование", "Жарыс құру", "Create tournament"),
    "search" to listOf("Поиск по названию", "Атауы бойынша іздеу", "Search by name"),
    "all" to listOf("Все", "Барлығы", "All"),
    "played" to listOf("Мои игры", "Менің ойындарым", "My games"),
    "created" to listOf("Созданные мной", "Мен құрғандар", "Created by me"),
    "prize" to listOf("Приз", "Жүлде", "Prize"),
    "entry" to listOf("Вход", "Кіру құны", "Entry"),
    "free" to listOf("бесплатно", "тегін", "free"),
    "players" to listOf("Участники", "Қатысушылар", "Players"),
    "winner" to listOf("Победитель", "Жеңімпаз", "Winner"),
    "join" to listOf("Участвовать", "Қатысу", "Join"),
    "you_played" to listOf("Вы участвовали", "Сіз қатыстыңыз", "You played"),
    "you_host" to listOf("Вы организатор", "Сіз ұйымдастырушысыз", "You are the host"),
    "open" to listOf("Идёт набор", "Қабылдау ашық", "Open"),
    "finished" to listOf("Завершён", "Аяқталды", "Finished"),
    "you" to listOf("Вы", "Сіз", "You"),
    "e_name" to listOf("Введите название", "Атауын енгізіңіз", "Enter a name"),
    "e_taken" to listOf("Такое название уже занято", "Бұл атау бос емес", "This name is already taken"),
    "e_prize" to listOf("Минимальный приз, ₸:", "Ең төмен жүлде, ₸:", "Minimum prize, ₸:"),
    "e_players" to listOf("Минимум 2 участника", "Кемінде 2 қатысушы", "At least 2 players"),
    "e_pass" to listOf("Пароль минимум 4 символа", "Құпиясөз кемінде 4 таңба", "Password: at least 4 characters"),
    "e_money" to listOf("Не хватает денег на балансе", "Балансыңызда қаражат жеткіліксіз", "Not enough balance"),
    "e_wrong" to listOf("Неверный пароль", "Құпиясөз қате", "Wrong password"),
    "f_title" to listOf("Название (уникальное)", "Атауы (бірегей)", "Name (unique)"),
    "f_prize" to listOf("Приз, ₸", "Жүлде, ₸", "Prize, ₸"),
    "f_fee" to listOf("Цена входа, ₸ (0 = бесплатно)", "Кіру құны, ₸ (0 = тегін)", "Entry fee, ₸ (0 = free)"),
    "f_max" to listOf("Макс. участников", "Қатысушылар саны (макс.)", "Max players"),
    "f_pass" to listOf("Пароль (необязательно)", "Құпиясөз (міндетті емес)", "Password (optional)"),
    "make" to listOf("Создать", "Құру", "Create"),
    "back" to listOf("Назад", "Артқа", "Back"),
    "enter_pass" to listOf("Введите пароль", "Құпиясөзді енгізіңіз", "Enter password"),
    "pass" to listOf("Пароль", "Құпиясөз", "Password"),
    "enter" to listOf("Войти", "Кіру", "Enter"),
    "cancel" to listOf("Отмена", "Болдырмау", "Cancel"),
    "contest" to listOf("Турнир", "Жарыс", "Tournament"),
    "question" to listOf("Вопрос", "Сұрақ", "Question"),
    "sec" to listOf("с", "с", "s"),
    "result" to listOf("Итог", "Нәтиже", "Result"),
    "place" to listOf("Место", "Орын", "Place"),
    "correct" to listOf("Правильных", "Дұрыс жауап", "Correct"),
    "time" to listOf("Время", "Уақыт", "Time"),
    "money" to listOf("Изменение баланса", "Баланс өзгерісі", "Balance change"),
    "bal_after" to listOf("Баланс после", "Кейінгі баланс", "Balance after"),
    "empty" to listOf("Пока пусто. Сыграйте в турнире!", "Әзірше бос. Жарысқа қатысыңыз!", "Nothing yet. Play a tournament!"),
    "board" to listOf("Таблица результатов", "Нәтижелер кестесі", "Leaderboard"),
    "games" to listOf("Игр", "Ойын", "Games"),
    "wins" to listOf("Побед", "Жеңіс", "Wins"),
    "language" to listOf("Язык", "Тіл", "Language"),
    "notif" to listOf("Уведомления", "Хабарландырулар", "Notifications"),
    "q_note" to listOf(
        "Вопросы пока только на русском",
        "Сұрақтар әзірге тек орысша",
        "Questions are in Russian for now"
    )
)

fun t(k: String): String {
    val i = when (Lang.code) { "kk" -> 1; "en" -> 2; else -> 0 }
    return S[k]?.get(i) ?: k
}
