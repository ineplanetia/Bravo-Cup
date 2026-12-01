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

@Composable
fun App() {
    val st = remember { AppState() }
    var screen by remember { mutableStateOf("list") }
    var current by remember { mutableStateOf<Contest?>(null) }
    var info by remember { mutableStateOf("") }

    Surface(Modifier.fillMaxSize()) {
        Column(Modifier.statusBarsPadding().padding(16.dp)) {
            Text("Bravo Cup (демо)", style = MaterialTheme.typography.headlineSmall)
            Text("Баланс: ${st.balance} ₸ (демо-деньги)", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(12.dp))
            when (screen) {
                "list" -> ListScreen(st, info, onCreate = { info = ""; screen = "create" }) { c ->
                    val err = st.join(c)
                    if (err != null) info = err else { info = ""; current = c; screen = "quiz" }
                }
                "create" -> CreateScreen(st) { screen = "list" }
                "quiz" -> QuizScreen { score, sec ->
                    info = st.finish(current!!, score, sec)
                    screen = "list"
                }
            }
        }
    }
}

@Composable
fun ListScreen(st: AppState, info: String, onCreate: () -> Unit, onJoin: (Contest) -> Unit) {
    Button(onClick = onCreate, modifier = Modifier.fillMaxWidth()) { Text("Создать соревнование") }
    if (info.isNotEmpty()) Text(info, Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.primary)
    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
        items(st.contests) { c ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Text(c.title + if (c.mine) " (моё)" else "", style = MaterialTheme.typography.titleMedium)
                    Text("Приз: ${c.prize} ₸")
                    Text("Вход: " + if (c.fee == 0) "бесплатно" else "${c.fee} ₸")
                    Text("Участники: ${c.players}/${c.maxPlayers}")
                    if (c.status == "finished") Text("Победитель: ${c.winner}")
                    else if (!c.mine && c.players < c.maxPlayers)
                        Button(onClick = { onJoin(c) }) { Text("Участвовать") }
                }
            }
        }
    }
}

@Composable
fun CreateScreen(st: AppState, onBack: () -> Unit) {
    var title by remember { mutableStateOf("") }
    var prize by remember { mutableStateOf("5000") }
    var fee by remember { mutableStateOf("0") }
    var max by remember { mutableStateOf("10") }
    var err by remember { mutableStateOf("") }
    val num = KeyboardOptions(keyboardType = KeyboardType.Number)

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(title, { title = it }, label = { Text("Название") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(prize, { prize = it }, label = { Text("Приз, ₸ (от $MIN_PRIZE)") }, keyboardOptions = num, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(fee, { fee = it }, label = { Text("Цена входа, ₸ (0 = бесплатно)") }, keyboardOptions = num, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(max, { max = it }, label = { Text("Макс. участников") }, keyboardOptions = num, modifier = Modifier.fillMaxWidth())
        if (err.isNotEmpty()) Text(err, color = MaterialTheme.colorScheme.error)
        Button(onClick = {
            val e = st.create(title, prize.toIntOrNull() ?: 0, fee.toIntOrNull() ?: 0, max.toIntOrNull() ?: 0)
            if (e == null) onBack() else err = e
        }, modifier = Modifier.fillMaxWidth()) { Text("Создать") }
        TextButton(onClick = onBack) { Text("Назад") }
    }
}

@Composable
fun QuizScreen(onDone: (Int, Int) -> Unit) {
    var i by remember { mutableStateOf(0) }
    var score by remember { mutableStateOf(0) }
    val start = remember { System.currentTimeMillis() }
    val q = QUESTIONS[i]

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Вопрос ${i + 1}/${QUESTIONS.size}")
        Text(q.text, style = MaterialTheme.typography.titleLarge)
        q.options.forEachIndexed { idx, o ->
            Button(onClick = {
                val s = score + if (idx == q.correct) 1 else 0
                if (i + 1 < QUESTIONS.size) { score = s; i++ }
                else onDone(s, ((System.currentTimeMillis() - start) / 1000).toInt())
            }, modifier = Modifier.fillMaxWidth()) { Text(o) }
        }
    }
}
