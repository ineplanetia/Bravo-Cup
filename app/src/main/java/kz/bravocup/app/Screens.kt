package kz.bravocup.app

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

@Composable
fun App() {
    val st = remember { AppState() }
    var screen by remember { mutableStateOf("list") }
    var current by remember { mutableStateOf<Contest?>(null) }
    var result by remember { mutableStateOf("") }

    Surface(Modifier.fillMaxSize()) {
        Column(Modifier.statusBarsPadding().padding(16.dp)) {
            Text("Bravo Cup (демо)", style = MaterialTheme.typography.headlineSmall)
            Text("Баланс: ${st.balance} ₸ (демо-деньги)", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(12.dp))
            when (screen) {
                "list" -> ListScreen(st, onCreate = { screen = "create" }) { c, pass ->
                    val err = st.join(c, pass)
                    if (err == null) { current = c; screen = "quiz" }
                    err
                }
                "create" -> CreateScreen(st) { screen = "list" }
                "quiz" -> QuizScreen { score, sec ->
                    result = st.finish(current!!, score, sec)
                    screen = "list"
                }
            }
        }
        if (result.isNotEmpty()) {
            AlertDialog(
                onDismissRequest = { result = "" },
                title = { Text("Итог") },
                text = { Text(result) },
                confirmButton = { TextButton(onClick = { result = "" }) { Text("OK") } }
            )
        }
    }
}

@Composable
fun ListScreen(st: AppState, onCreate: () -> Unit, onJoin: (Contest, String) -> String?) {
    var tab by remember { mutableStateOf(0) }
    var query by remember { mutableStateOf("") }
    var target by remember { mutableStateOf<Contest?>(null) }
    var pass by remember { mutableStateOf("") }
    var dialogErr by remember { mutableStateOf("") }
    var err by remember { mutableStateOf("") }

    Button(onClick = onCreate, modifier = Modifier.fillMaxWidth()) { Text("Создать соревнование") }
    OutlinedTextField(
        query, { query = it }, singleLine = true,
        label = { Text("Поиск по названию") },
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
    )
    TabRow(selectedTabIndex = tab) {
        Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Все") })
        Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Мои") })
    }
    if (err.isNotEmpty()) Text(err, Modifier.padding(top = 8.dp), color = MaterialTheme.colorScheme.error)

    val shown = st.contests.filter {
        (tab == 0 || it.mine) && it.title.contains(query.trim(), ignoreCase = true)
    }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
        items(shown, key = { it.id }) { c ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    val lock = if (c.password.isNotEmpty()) "🔒 " else ""
                    Text(lock + c.title + if (c.mine) " (моё)" else "", style = MaterialTheme.typography.titleMedium)
                    Text("Приз: ${c.prize} ₸")
                    Text("Вход: " + if (c.fee == 0) "бесплатно" else "${c.fee} ₸")
                    Text("Участники: ${c.players}/${c.maxPlayers}")
                    if (c.status == "finished") Text("Победитель: ${c.winner}")
                    else if (!c.mine && c.players < c.maxPlayers)
                        Button(onClick = {
                            err = ""
                            if (c.password.isNotEmpty()) { pass = ""; dialogErr = ""; target = c }
                            else { val e = onJoin(c, ""); if (e != null) err = e }
                        }) { Text("Участвовать") }
                }
            }
        }
    }

    val t = target
    if (t != null) {
        AlertDialog(
            onDismissRequest = { target = null },
            title = { Text("Введите пароль") },
            text = {
                Column {
                    OutlinedTextField(pass, { pass = it }, singleLine = true, label = { Text("Пароль") })
                    if (dialogErr.isNotEmpty()) Text(dialogErr, color = MaterialTheme.colorScheme.error)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val e = onJoin(t, pass)
                    if (e == null) target = null else dialogErr = e
                }) { Text("Войти") }
            },
            dismissButton = { TextButton(onClick = { target = null }) { Text("Отмена") } }
        )
    }
}

@Composable
fun CreateScreen(st: AppState, onBack: () -> Unit) {
    var title by remember { mutableStateOf("") }
    var prize by remember { mutableStateOf("5000") }
    var fee by remember { mutableStateOf("0") }
    var max by remember { mutableStateOf("10") }
    var password by remember { mutableStateOf("") }
    var err by remember { mutableStateOf("") }
    val num = KeyboardOptions(keyboardType = KeyboardType.Number)

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(title, { title = it }, label = { Text("Название (уникальное)") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(prize, { prize = it }, label = { Text("Приз, ₸ (от $MIN_PRIZE)") }, keyboardOptions = num, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(fee, { fee = it }, label = { Text("Цена входа, ₸ (0 = бесплатно)") }, keyboardOptions = num, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(max, { max = it }, label = { Text("Макс. участников") }, keyboardOptions = num, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(password, { password = it }, label = { Text("Пароль (необязательно)") }, modifier = Modifier.fillMaxWidth())
        if (err.isNotEmpty()) Text(err, color = MaterialTheme.colorScheme.error)
        Button(onClick = {
            val e = st.create(title, prize.toIntOrNull() ?: 0, fee.toIntOrNull() ?: 0, max.toIntOrNull() ?: 0, password)
            if (e == null) onBack() else err = e
        }, modifier = Modifier.fillMaxWidth()) { Text("Создать") }
        TextButton(onClick = onBack) { Text("Назад") }
    }
}

@Composable
fun QuizScreen(onDone: (Int, Int) -> Unit) {
    var i by remember { mutableStateOf(0) }
    var score by remember { mutableStateOf(0) }
    var left by remember { mutableStateOf(TIME_LIMIT) }
    val start = remember { System.currentTimeMillis() }
    val q = QUESTIONS[i]

    fun answer(idx: Int) {
        val s = score + if (idx == q.correct) 1 else 0
        if (i + 1 < QUESTIONS.size) { score = s; i++; left = TIME_LIMIT }
        else onDone(s, ((System.currentTimeMillis() - start) / 1000).toInt())
    }

    LaunchedEffect(i) {
        left = TIME_LIMIT
        while (left > 0) { delay(1000); left-- }
        answer(-1)
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Вопрос ${i + 1}/${QUESTIONS.size}   ⏱ $left с")
        Text(q.text, style = MaterialTheme.typography.titleLarge)
        q.options.forEachIndexed { idx, o ->
            Button(onClick = { answer(idx) }, modifier = Modifier.fillMaxWidth()) { Text(o) }
        }
    }
}
