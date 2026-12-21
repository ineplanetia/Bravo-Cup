package kz.bravocup.app

import androidx.activity.compose.BackHandler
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
    var chatId by remember { mutableStateOf<String?>(null) }
    var taskId by remember { mutableStateOf<Int?>(null) }
    var inDurak by remember { mutableStateOf(false) }
    var last by remember { mutableStateOf<Triple<Int, Int, String>?>(null) } // очки, id турнира, игра

    LaunchedEffect(Unit) { while (true) { delay(1000); st.tick() } }

    // Кнопка "Назад": сначала выходим из текущего экрана внутрь приложения,
    // и только с "Главной" передаём нажатие системе (закрытие приложения).
    BackHandler(enabled = playing != null || wallet || chatId != null || taskId != null || inDurak || tab != 0) {
        when {
            chatId != null -> chatId = null
            playing != null -> playing = null
            inDurak -> inDurak = false
            taskId != null -> taskId = null
            wallet -> wallet = false
            tab != 0 -> tab = 0
        }
    }

    fun go(i: Int) {
        tab = i
        wallet = false
        chatId = null
        taskId = null
        inDurak = false
        if (i == 5) st.unread = 0
    }

    val inGame = playing != null || inDurak
    // при входе в игру включается новая случайная мелодия
    LaunchedEffect(inGame) { if (inGame) Music.next() }

    Box(Modifier.fillMaxSize()) {
        AnimatedBackground(inGame)
        Scaffold(
            containerColor = Color.Transparent,
            contentColor = MaterialTheme.colorScheme.onBackground,
            bottomBar = {
                if (playing == null && chatId == null && !inDurak) NavigationBar {
                    NavigationBarItem(selected = tab == 0, onClick = { go(0) },
                        icon = { Text("🏠") }, label = { Text(t("home"), maxLines = 1) })
                    NavigationBarItem(selected = tab == 1, onClick = { go(1) },
                        icon = { Text("🏆") }, label = { Text(t("tournaments"), maxLines = 1) })
                    NavigationBarItem(selected = tab == 2, onClick = { go(2) }, alwaysShowLabel = false,
                        icon = {
                            Box(
                                Modifier.size(42.dp).clip(RoundedCornerShape(13.dp))
                                    .background(Brush.linearGradient(listOf(Color(0xFF7C4DFF), Color(0xFFFF4081)))),
                                contentAlignment = Alignment.Center
                            ) { Text("+", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold) }
                        })
                    NavigationBarItem(selected = tab == 3, onClick = { go(3) },
                        icon = { Text("📝") }, label = { Text(t("tasks"), maxLines = 1) })
                    NavigationBarItem(selected = tab == 4, onClick = { go(4) },
                        icon = { Text("🃏") }, label = { Text(t("duels"), maxLines = 1) })
                    NavigationBarItem(selected = tab == 5, onClick = { go(5) },
                        icon = {
                            val badge = st.unread + st.chats.sumOf { it.unread }
                            BadgedBox(badge = { if (badge > 0) Badge { Text("$badge") } }) { Text("✉️") }
                        },
                        label = { Text(t("messages"), maxLines = 1) })
                }
            }
        ) { pad ->
            Column(Modifier.padding(pad).padding(horizontal = 16.dp, vertical = 8.dp)) {
                val p = playing
                val ch = chatId
                val tk = taskId
                when {
                    p != null -> PlayScreen(p) { score ->
                        if (p.id < 0) st.practiceScore(p.gameId, score) else st.submit(p.id, score)
                        last = Triple(score, p.id, p.gameId)
                        playing = null
                    }
                    ch != null -> ChatScreen(st, ch) { chatId = null }
                    wallet -> WalletScreen(st) { wallet = false }
                    inDurak -> DurakScreen(st, onExit = { inDurak = false })
                    tk != null -> TaskDetailScreen(st, tk, onBack = { taskId = null }, onChat = { chatId = it })
                    tab == 0 -> HomeScreen(st, onWallet = { wallet = true }, onTournaments = { go(1) },
                        onPractice = { playing = practiceContest(it) }, onSettings = { go(6) })
                    tab == 1 -> ListScreen(st, onPlay = { playing = it })
                    tab == 2 -> CreateScreen(st, onDone = { go(1) }, onDoneTask = { go(3) })
                    tab == 3 -> TasksScreen(st, onOpen = { taskId = it })
                    tab == 4 -> DuelsScreen(onPlayDurak = { inDurak = true })
                    tab == 5 -> MessagesScreen(st, onOpenChat = { chatId = it })
                    else -> SettingsScreen(st, onBack = { go(0) })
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
                if (c != null) TextButton(onClick = { last = null; go(5) }) { Text(t("r_to_msgs")) }
            }
        )
    }
}
