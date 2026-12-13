package kz.bravocup.app

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

val MEDALS = listOf("🥇", "🥈", "🥉", "4️⃣", "5️⃣")

fun errText(k: String) = if (k == "e_prize") "${t(k)} $MIN_PRIZE" else t(k)
fun money(d: Int) = (if (d > 0) "+" else "") + "$d 🪙"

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
    var wallet by remember { mutableStateOf(false) }
    var last by remember { mutableStateOf<Triple<Int, Int, String>?>(null) } // очки, id турнира, игра

    LaunchedEffect(Unit) { while (true) { delay(1000); st.tick() } }

    fun go(i: Int) {
        tab = i
        wallet = false
        if (i == 3) st.unread = 0
    }

    Box(Modifier.fillMaxSize()) {
        AnimatedBackground()
        Scaffold(
            containerColor = Color.Transparent,
            contentColor = MaterialTheme.colorScheme.onBackground,
            bottomBar = {
                if (playing == null) NavigationBar {
                    NavigationBarItem(selected = tab == 0, onClick = { go(0) },
                        icon = { Text("🏠") }, label = { Text(t("home"), maxLines = 1) })
                    NavigationBarItem(selected = tab == 1, onClick = { go(1) },
                        icon = { Text("🏆") }, label = { Text(t("tournaments"), maxLines = 1) })
                    NavigationBarItem(selected = tab == 2, onClick = { go(2) }, alwaysShowLabel = false,
                        icon = {
                            Box(
                                Modifier.size(46.dp).clip(RoundedCornerShape(14.dp))
                                    .background(Brush.linearGradient(listOf(Color(0xFF7C4DFF), Color(0xFFFF4081)))),
                                contentAlignment = Alignment.Center
                            ) { Text("+", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold) }
                        })
                    NavigationBarItem(selected = tab == 3, onClick = { go(3) },
                        icon = { BadgedBox(badge = { if (st.unread > 0) Badge { Text("${st.unread}") } }) { Text("✉️") } },
                        label = { Text(t("messages"), maxLines = 1) })
                    NavigationBarItem(selected = tab == 4, onClick = { go(4) },
                        icon = { Text("⚙️") }, label = { Text(t("settings"), maxLines = 1) })
                }
            }
        ) { pad ->
            Column(Modifier.padding(pad).padding(horizontal = 16.dp, vertical = 8.dp)) {
                val p = playing
                when {
                    p != null -> PlayScreen(p) { score ->
                        if (p.id < 0) st.practiceScore(p.gameId, score) else st.submit(p.id, score)
                        last = Triple(score, p.id, p.gameId)
                        playing = null
                    }
                    wallet -> WalletScreen(st) { wallet = false }
                    tab == 0 -> HomeScreen(st, onWallet = { wallet = true }, onTournaments = { go(1) },
                        onPractice = { playing = practiceContest(it) })
                    tab == 1 -> ListScreen(st, onPlay = { playing = it })
                    tab == 2 -> CreateScreen(st) { go(1) }
                    tab == 3 -> MessagesScreen(st)
                    else -> SettingsScreen(st)
                }
            }
        }
    }

    val l = last
    if (l != null) {
        val c = st.contests.firstOrNull { it.id == l.second }
        AlertDialog(
            onDismissRequest = { last = null },
            title = { Text(if (c != null) "✅ ${t("r_saved")}" else "🏋️ ${t("practice")}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (c != null) {
                        Text("${gameOf(c.gameId).emoji} ${c.title}", fontWeight = FontWeight.Bold)
                        Text("${t("r_this")}: ${l.first}")
                        Text("${t("r_best")}: ${c.myBest()}")
                        Text("${t("r_rank")}: ${c.myPlace()}/${c.players.size}")
                        Text("${t("r_leader")}: ${c.sorted().first().best}")
                        Text("${t("r_ifnow")}: ${c.payoutFor(c.myPlace())} 🪙")
                        Text("${t("attempts")}: ${MAX_ATTEMPTS - c.attempts}")
                        Text(t("r_where"), style = MaterialTheme.typography.bodySmall)
                    } else {
                        Text("${t("r_this")}: ${l.first}")
                        Text("${t("record")}: ${st.practice[l.third] ?: l.first}")
                        Text(t("r_practice"), style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = { TextButton(onClick = { last = null }) { Text("OK") } },
            dismissButton = {
                if (c != null) TextButton(onClick = { last = null; go(3) }) { Text(t("r_to_msgs")) }
            }
        )
    }
}
