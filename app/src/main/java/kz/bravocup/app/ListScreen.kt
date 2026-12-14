package kz.bravocup.app

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

@Composable
fun ListScreen(st: AppState, onPlay: (Contest) -> Unit) {
    var filter by remember { mutableStateOf(0) }
    var query by remember { mutableStateOf("") }
    var target by remember { mutableStateOf<Contest?>(null) }
    var pass by remember { mutableStateOf("") }
    var dialogErr by remember { mutableStateOf("") }
    var err by remember { mutableStateOf("") }
    var open by remember { mutableStateOf(-1) }
    var cancelTarget by remember { mutableStateOf<Contest?>(null) }

    Text(t("tournaments"), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
    Text(t("tip"), style = MaterialTheme.typography.bodySmall)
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
        val f = when (filter) { 0 -> true; 1 -> it.joined; else -> it.mine }
        f && it.title.contains(query.trim(), ignoreCase = true)
    }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
        items(shown, key = { it.id }) { c ->
            val g = gameOf(c.gameId)
            Card(Modifier.fillMaxWidth().clickable { open = if (open == c.id) -1 else c.id }, border = BorderStroke(2.dp, gameColors(c.gameId).first)) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    val lock = if (c.password.isNotEmpty()) "🔒 " else ""
                    Text(lock + c.title, style = MaterialTheme.typography.titleMedium)
                    Text("${g.emoji} ${t("g_" + g.id)}")
                    if (c.joined) Text("✅ ${t("you_played")}", color = Color(0xFF2E7D32))
                    if (c.mine) Text("👑 ${t("you_host")}")
                    Text("${t("pool")}: ${c.net()} 🪙")
                    Text(c.splits.mapIndexed { i, p -> "${MEDALS[i]} ${c.net() * p / 100} 🪙" }.joinToString("   "))
                    Text("${t("entry")}: " + if (c.fee == 0) t("free") else "${c.fee} 🪙")
                    Text("${t("players")}: ${c.players.size}/${c.maxPlayers}")
                    if (c.canceled) {
                        Text("❌ ${t("canceled")}")
                    } else if (c.finished) {
                        val w = c.players.firstOrNull()
                        Text("${t("finished")} · ${t("winner")}: " + if (w == null) "-" else if (w.me) t("you") else w.name)
                    } else {
                        if (st.now < c.startsAt) Text("🕒 ${t("starts_in")}: ${fmtLeft(c.startsAt - st.now)}")
                        Text("⏳ ${t("time_left")}: ${fmtLeft(c.endsAt - st.now)}")
                    }
                    if (c.joined) Text("${t("my_rank")}: ${c.myPlace()}/${c.players.size} · ${t("my_best")}: ${c.myBest()}", fontWeight = FontWeight.Bold)
                    if (!c.finished) {
                        if (!c.joined && !c.mine) {
                            Button(onClick = {
                                err = ""
                                if (c.password.isNotEmpty()) { pass = ""; dialogErr = ""; target = c }
                                else { val e = st.join(c, ""); if (e != null) err = e }
                            }) { Text(t("join")) }
                        }
                        if (c.joined) {
                            if (st.now < c.startsAt) Text("🕒 ${t("starts_in")}: ${fmtLeft(c.startsAt - st.now)}")
                            else if (c.attempts < MAX_ATTEMPTS)
                                Button(onClick = { Sound.click(); onPlay(c) }) { Text("${t("play")} (${MAX_ATTEMPTS - c.attempts})") }
                            else Text(t("no_attempts"))
                        }
                        if (c.mine && st.now < c.startsAt) TextButton(onClick = { cancelTarget = c }) { Text("↩️ ${t("cancel_t")}") }
                        TextButton(onClick = { st.finish(c.id) }) { Text(t("end_now")) }
                    }
                    if (open == c.id) {
                        Spacer(Modifier.height(6.dp))
                        Text(t("board"), fontWeight = FontWeight.Bold)
                        c.sorted().take(10).forEachIndexed { i, p ->
                            Text("${i + 1}. ${if (p.me) t("you") else p.name} — ${p.best}",
                                fontWeight = if (p.me) FontWeight.Bold else null)
                        }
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
                    val e = st.join(tg, pass)
                    if (e == null) target = null else dialogErr = e
                }) { Text(t("enter")) }
            },
            dismissButton = { TextButton(onClick = { target = null }) { Text(t("cancel")) } }
        )
    }

    val ct = cancelTarget
    if (ct != null) {
        AlertDialog(
            onDismissRequest = { cancelTarget = null },
            title = { Text(t("cancel_t")) },
            text = { Text(tf("cancel_q", ct.prize)) },
            confirmButton = { TextButton(onClick = { st.cancelContest(ct.id); cancelTarget = null }) { Text("OK") } },
            dismissButton = { TextButton(onClick = { cancelTarget = null }) { Text(t("cancel")) } }
        )
    }
}
