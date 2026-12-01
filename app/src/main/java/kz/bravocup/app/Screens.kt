package kz.bravocup.app

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

fun errText(k: String) = if (k == "e_prize") "${t(k)} $MIN_PRIZE" else t(k)
fun money(d: Int) = (if (d > 0) "+" else "") + "$d ₸"

@Composable
fun App() {
    val st = remember { AppState() }
    var tab by remember { mutableStateOf(0) }
    var quiz by remember { mutableStateOf<Contest?>(null) }
    var creating by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<HistoryItem?>(null) }

    Scaffold(
        bottomBar = {
            if (quiz == null) NavigationBar {
                NavigationBarItem(selected = tab == 0, onClick = { tab = 0; creating = false },
                    icon = { Text("🏆") }, label = { Text(t("tournaments"), maxLines = 1) })
                NavigationBarItem(selected = tab == 1, onClick = { tab = 1; st.unread = 0 },
                    icon = { BadgedBox(badge = { if (st.unread > 0) Badge { Text("${st.unread}") } }) { Text("✉️") } },
                    label = { Text(t("messages"), maxLines = 1) })
                NavigationBarItem(selected = tab == 2, onClick = { tab = 2 },
                    icon = { Text("⚙️") }, label = { Text(t("settings"), maxLines = 1) })
            }
        }
    ) { pad ->
        Column(Modifier.padding(pad).padding(16.dp)) {
            Text("Bravo Cup", style = MaterialTheme.typography.headlineSmall)
            Text("${t("balance")}: ${st.balance} ₸ (${t("demo")})", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(12.dp))
            val q = quiz
            when {
                q != null -> QuizScreen(q) { score, sec ->
                    result = st.finish(q, score, sec)
                    quiz = null
                }
                tab == 0 && creating -> CreateScreen(st) { creating = false }
                tab == 0 -> ListScreen(st, onCreate = { creating = true }) { c, pass ->
                    val err = st.join(c, pass)
                    if (err == null) quiz = c
                    err
                }
                tab == 1 -> MessagesScreen(st)
                else -> SettingsScreen(st)
            }
        }
    }

    val r = result
    if (r != null) {
        AlertDialog(
            onDismissRequest = { result = null },
            title = { Text(t("result")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("${t("place")}: ${r.place}/${r.total}" + if (r.place == 1) " 🏆" else "")
                    Text("${t("correct")}: ${r.score}/$QN")
                    Text("${t("time")}: ${r.seconds} ${t("sec")}")
                    Text("${t("money")}: ${money(r.delta)}")
                    Text("${t("bal_after")}: ${r.balanceAfter} ₸")
                }
            },
            confirmButton = { TextButton(onClick = { result = null }) { Text("OK") } }
        )
    }
}

@Composable
fun ListScreen(st: AppState, onCreate: () -> Unit, onJoin: (Contest, String) -> String?) {
    var filter by remember { mutableStateOf(0) }
    var query by remember { mutableStateOf("") }
    var target by remember { mutableStateOf<Contest?>(null) }
    var pass by remember { mutableStateOf("") }
    var dialogErr by remember { mutableStateOf("") }
    var err by remember { mutableStateOf("") }

    Text(t("tip"), style = MaterialTheme.typography.bodySmall)
    Button(onClick = onCreate, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) { Text(t("create")) }
    OutlinedTextField(
        query, { query = it }, singleLine = true,
        label = { Text(t("search")) },
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
    )
    ScrollableTabRow(selectedTabIndex = filter, edgePadding = 0.dp) {
        listOf("all", "played", "created").forEachIndexed { i, k ->
            Tab(selected = filter == i, onClick = { filter = i }, text = { Text(t(k), maxLines = 1) })
        }
    }
    if (err.isNotEmpty()) Text(errText(err), Modifier.padding(top = 8.dp), color = MaterialTheme.colorScheme.error)

    val shown = st.contests.filter {
        val f = when (filter) { 0 -> true; 1 -> it.played; else -> it.mine }
        f && it.title.contains(query.trim(), ignoreCase = true)
    }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
        items(shown, key = { it.id }) { c ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    val lock = if (c.password.isNotEmpty()) "🔒 " else ""
                    Text(lock + c.title, style = MaterialTheme.typography.titleMedium)
                    if (c.played) Text("✅ ${t("you_played")}", color = Color(0xFF2E7D32))
                    if (c.mine) Text("👑 ${t("you_host")}")
                    Text("${t("prize")}: ${c.prize} ₸")
                    Text("${t("entry")}: " + if (c.fee == 0) t("free") else "${c.fee} ₸")
                    Text("${t("players")}: ${c.players}/${c.maxPlayers}")
                    if (c.status == "finished") {
                        Text("${t("winner")}: " + if (c.winner == "ME") t("you") else c.winner)
                    } else if (!c.mine && !c.played && c.players < c.maxPlayers) {
                        Button(onClick = {
                            err = ""
                            if (c.password.isNotEmpty()) { pass = ""; dialogErr = ""; target = c }
                            else { val e = onJoin(c, ""); if (e != null) err = e }
                        }) { Text(t("join")) }
                    }
                }
            }
        }
    }

    val tg = target
    if (tg != null) {
        AlertDialog(
            onDismissRequest = { target = null },
            title = { Text(t("enter_pass")) },
            text = {
                Column {
                    OutlinedTextField(pass, { pass = it }, singleLine = true, label = { Text(t("pass")) })
                    if (dialogErr.isNotEmpty()) Text(errText(dialogErr), color = MaterialTheme.colorScheme.error)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val e = onJoin(tg, pass)
                    if (e == null) target = null else dialogErr = e
                }) { Text(t("enter")) }
            },
            dismissButton = { TextButton(onClick = { target = null }) { Text(t("cancel")) } }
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
        OutlinedTextField(title, { title = it }, label = { Text(t("f_title")) }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(prize, { prize = it }, label = { Text("${t("f_prize")} (≥ $MIN_PRIZE)") }, keyboardOptions = num, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(fee, { fee = it }, label = { Text(t("f_fee")) }, keyboardOptions = num, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(max, { max = it }, label = { Text(t("f_max")) }, keyboardOptions = num, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(password, { password = it }, label = { Text(t("f_pass")) }, modifier = Modifier.fillMaxWidth())
        if (err.isNotEmpty()) Text(errText(err), color = MaterialTheme.colorScheme.error)
        Button(onClick = {
            val e = st.create(title, prize.toIntOrNull() ?: 0, fee.toIntOrNull() ?: 0, max.toIntOrNull() ?: 0, password)
            if (e == null) onBack() else err = e
        }, modifier = Modifier.fillMaxWidth()) { Text(t("make")) }
        TextButton(onClick = onBack) { Text(t("back")) }
    }
}

@Composable
fun QuizScreen(c: Contest, onDone: (Int, Int) -> Unit) {
    val qs = remember { QUESTIONS.shuffled().take(QN) }
    var i by remember { mutableStateOf(0) }
    var score by remember { mutableStateOf(0) }
    var left by remember { mutableStateOf(TIME_LIMIT) }
    val start = remember { System.currentTimeMillis() }
    val q = qs[i]

    fun answer(idx: Int) {
        val s = score + if (idx == q.correct) 1 else 0
        if (i + 1 < qs.size) { score = s; i++; left = TIME_LIMIT }
        else onDone(s, ((System.currentTimeMillis() - start) / 1000).toInt())
    }

    LaunchedEffect(i) {
        left = TIME_LIMIT
        while (left > 0) { delay(1000); left-- }
        answer(-1)
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("${t("contest")}: ${c.title}", style = MaterialTheme.typography.titleMedium)
        Text("${t("question")} ${i + 1}/${qs.size}   ⏱ $left ${t("sec")}")
        Text(q.text, style = MaterialTheme.typography.titleLarge)
        q.options.forEach { o ->
            Button(onClick = { answer(q.options.indexOf(o)) }, modifier = Modifier.fillMaxWidth()) { Text(o) }
        }
    }
}

@Composable
fun MessagesScreen(st: AppState) {
    var open by remember { mutableStateOf(-1) }
    Text(
        "${t("games")}: ${st.history.size}   ${t("wins")}: ${st.history.count { it.place == 1 }}   ${t("balance")}: ${st.balance} ₸",
        style = MaterialTheme.typography.titleSmall
    )
    if (st.history.isEmpty()) {
        Text(t("empty"), Modifier.padding(top = 16.dp))
        return
    }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
        itemsIndexed(st.history) { idx, h ->
            Card(Modifier.fillMaxWidth().clickable { open = if (open == idx) -1 else idx }) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("${t("contest")}: ${h.title}", style = MaterialTheme.typography.titleMedium)
                    Text(h.date, style = MaterialTheme.typography.bodySmall)
                    Text("${t("place")}: ${h.place}/${h.total}   ${t("correct")}: ${h.score}/$QN   ${t("time")}: ${h.seconds} ${t("sec")}")
                    Text(
                        "${t("money")}: ${money(h.delta)}",
                        fontWeight = FontWeight.Bold,
                        color = if (h.delta > 0) Color(0xFF2E7D32) else if (h.delta < 0) Color(0xFFC62828) else Color.Unspecified
                    )
                    Text("${t("bal_after")}: ${h.balanceAfter} ₸")
                    if (open == idx) {
                        Spacer(Modifier.height(6.dp))
                        Text(t("board"), fontWeight = FontWeight.Bold)
                        h.board.forEachIndexed { i, e ->
                            Text(
                                "${i + 1}. ${if (e.me) t("you") else e.name} — ${e.score}/$QN, ${e.time} ${t("sec")}",
                                fontWeight = if (e.me) FontWeight.Bold else null
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(st: AppState) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(t("language"), style = MaterialTheme.typography.titleMedium)
        listOf("ru" to "Русский", "kk" to "Қазақша", "en" to "English").forEach { (code, name) ->
            Row(Modifier.fillMaxWidth().clickable { Lang.code = code }, verticalAlignment = Alignment.CenterVertically) {
                RadioButton(selected = Lang.code == code, onClick = { Lang.code = code })
                Text(name)
            }
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(t("notif"), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            Switch(checked = st.notifOn, onCheckedChange = { st.notifOn = it })
        }
        Text(t("q_note"), style = MaterialTheme.typography.bodySmall)
    }
}
