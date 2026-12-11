package kz.bravocup.app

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

val MEDALS = listOf("🥇", "🥈", "🥉", "4️⃣", "5️⃣")

fun errText(k: String) = if (k == "e_prize") "${t(k)} $MIN_PRIZE" else t(k)
fun money(d: Int) = (if (d > 0) "+" else "") + "$d ₸"

fun fmtLeft(ms: Long): String {
    val s = maxOf(0L, ms / 1000)
    val d = s / 86400
    val h = (s % 86400) / 3600
    val m = (s % 3600) / 60
    val sc = s % 60
    return when {
        d > 0 -> "$d${t("d")} $h${t("h")}"
        h > 0 -> "$h${t("h")} $m${t("m")}"
        else -> "$m${t("m")} $sc${t("sec")}"
    }
}

@Composable
fun App() {
    val st = remember { AppState() }
    var tab by remember { mutableStateOf(0) }
    var playing by remember { mutableStateOf<Contest?>(null) }
    var creating by remember { mutableStateOf(false) }
    var last by remember { mutableStateOf<Pair<Int, Int>?>(null) } // очки, id турнира

    LaunchedEffect(Unit) { while (true) { delay(1000); st.tick() } }

    Scaffold(
        bottomBar = {
            if (playing == null) NavigationBar {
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
            Card(
                Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Column(Modifier.padding(14.dp)) {
                    Text("🏆 Bravo Cup", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onPrimary)
                    Text("${t("balance")}: ${st.balance} ₸ (${t("demo")})", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onPrimary)
                }
            }
            Spacer(Modifier.height(12.dp))
            val p = playing
            when {
                p != null -> PlayScreen(p) { score ->
                    st.submit(p.id, score)
                    last = score to p.id
                    playing = null
                }
                tab == 0 && creating -> CreateScreen(st) { creating = false }
                tab == 0 -> ListScreen(st, onCreate = { creating = true }, onPlay = { playing = it })
                tab == 1 -> MessagesScreen(st)
                else -> SettingsScreen(st)
            }
        }
    }

    val l = last
    if (l != null) {
        val c = st.contests.firstOrNull { it.id == l.second }
        AlertDialog(
            onDismissRequest = { last = null },
            title = { Text(t("result")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("${t("your_score")}: ${l.first}")
                    if (c != null) {
                        Text("${t("my_best")}: ${c.myBest()}")
                        Text("${t("my_rank")}: ${c.myPlace()}/${c.players.size}")
                    }
                }
            },
            confirmButton = { TextButton(onClick = { last = null }) { Text("OK") } }
        )
    }
}
