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

@Composable
fun MessagesScreen(st: AppState, onOpenChat: (String) -> Unit) {
    var sub by remember { mutableStateOf(0) }
    Text(t("messages"), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
    ScrollableTabRow(selectedTabIndex = sub, edgePadding = 0.dp) {
        listOf("m_notif", "m_chats", "m_hist", "m_bal").forEachIndexed { i, k ->
            Tab(selected = sub == i, onClick = { sub = i }, text = { Text(t(k), maxLines = 1) })
        }
    }
    Spacer(Modifier.height(8.dp))
    when (sub) {
        0 -> NoticesTab(st)
        1 -> ChatsTab(st, onOpenChat)
        2 -> HistoryTab(st)
        else -> BalanceTab(st)
    }
}

fun noticeText(n: Notice): String = when (n.type) {
    "joined" -> tf("n_joined", n.title, if (n.a == 0) t("free") else "${n.a} 🪙", MAX_ATTEMPTS)
    "created" -> tf("n_created", n.title, n.a)
    "attempt" -> tf("n_attempt", n.title, n.a, n.b, n.c, n.d, n.e)
    "finished" -> tf("n_finished", n.title, n.a, n.b, n.c, n.d, n.e,
        if (n.a <= n.f) t("n_fin_in") else tf("n_fin_out", n.f))
    "task_taken" -> tf("n_task_taken", n.title, if (n.a == 0) t("free") else "${n.a} 🪙")
    "task_proof" -> tf("n_task_proof", n.title)
    "task_ok" -> tf("n_task_ok", n.title, n.a)
    "task_end" -> tf("n_task_end", n.title, when {
        n.a in 1..n.f && n.e > 0 -> tf("n_task_win", n.a, n.e)
        n.b == 3 -> tf("n_task_full", n.f)
        else -> t("n_task_none")
    })
    "task_host" -> tf("n_task_host", n.title, n.a, n.b)
    "transfer" -> tf("n_transfer", n.title, n.a, n.b)
    "canceled" -> tf("n_canceled", n.title, n.a)
    "topup" -> tf("n_topup", n.a, n.b)
    else -> tf("n_bonus", n.a, n.b)
}

@Composable
fun NoticesTab(st: AppState) {
    if (st.notices.isEmpty()) { Text(t("empty")); return }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        items(st.notices) { n ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(noticeText(n))
                    Text(n.date, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
fun HistoryTab(st: AppState) {
    var open by remember { mutableStateOf(-1) }
    if (st.history.isEmpty()) { Text(t("empty")); return }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        itemsIndexed(st.history) { idx, h ->
            val winner = h.board.firstOrNull()?.best ?: 0
            Card(Modifier.fillMaxWidth().clickable { open = if (open == idx) -1 else idx },
                border = BorderStroke(2.dp, gameColors(h.gameId).first)) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("${gameOf(h.gameId).emoji} ${h.title}", style = MaterialTheme.typography.titleMedium)
                    Text(h.date, style = MaterialTheme.typography.bodySmall)
                    Text("🏁 " + tf("h_head", h.place, h.total), fontWeight = FontWeight.Bold)
                    Text(tf("h_score", h.score, winner))
                    Text(
                        tf("h_money", if (h.fee == 0) t("free") else "${h.fee} 🪙", h.payout, money(h.delta)),
                        fontWeight = FontWeight.Bold,
                        color = if (h.delta > 0) Color(0xFF2E7D32) else if (h.delta < 0) Color(0xFFC62828) else Color.Unspecified
                    )
                    if (h.place > h.prizes.size) Text(tf("n_fin_out", h.prizes.size), style = MaterialTheme.typography.bodySmall)
                    Text(if (open == idx) "▲" else "▼ ${t("board")}", style = MaterialTheme.typography.bodySmall)
                    if (open == idx) {
                        Spacer(Modifier.height(4.dp))
                        h.board.forEachIndexed { i, p ->
                            val prize = h.prizes.getOrNull(i)
                            Text(
                                "${i + 1}. ${if (p.me) t("you") else p.name} — ${p.best}" +
                                    (if (prize != null) "   ${MEDALS[i]} +$prize 🪙" else ""),
                                fontWeight = if (p.me) FontWeight.Bold else null
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BalanceTab(st: AppState) {
    val inc = st.txs.filter { it.kind == "topup" || it.kind == "bonus" }.sumOf { it.amount }
    val won = st.txs.filter { it.kind == "prize" }.sumOf { it.amount }
    val spent = -st.txs.filter { it.kind == "fee" }.sumOf { it.amount }
    val pools = -st.txs.filter { it.kind == "create" }.sumOf { it.amount }
    val comm = st.txs.sumOf { it.commission }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        item {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("${t("bal_now")}: ${st.balance} 🪙", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("${t("bal_in")}: +$inc 🪙")
                    Text("${t("bal_won")}: +$won 🪙")
                    Text("${t("bal_spent")}: -$spent 🪙")
                    Text("${t("bal_pools")}: -$pools 🪙")
                    Text("${t("bal_comm")}: $comm 🪙")
                }
            }
        }
        if (st.txs.isEmpty()) item { Text(t("no_tx")) }
        items(st.txs) { x ->
            Card(Modifier.fillMaxWidth()) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(t("k_" + x.kind) + if (x.title.isEmpty()) "" else ": ${x.title}")
                        Text(x.date, style = MaterialTheme.typography.bodySmall)
                        if (x.commission > 0) Text("${t("bal_comm")}: ${x.commission} 🪙", style = MaterialTheme.typography.bodySmall)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            money(x.amount), fontWeight = FontWeight.Bold,
                            color = if (x.amount > 0) Color(0xFF2E7D32) else if (x.amount < 0) Color(0xFFC62828) else Color.Unspecified
                        )
                        Text("→ ${x.after}", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}
