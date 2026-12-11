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
fun MessagesScreen(st: AppState) {
    var sub by remember { mutableStateOf(0) }
    Text(t("messages"), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
    TabRow(selectedTabIndex = sub) {
        listOf("m_notif", "m_hist", "m_bal").forEachIndexed { i, k ->
            Tab(selected = sub == i, onClick = { sub = i }, text = { Text(t(k), maxLines = 1) })
        }
    }
    Spacer(Modifier.height(8.dp))
    when (sub) {
        0 -> NoticesTab(st)
        1 -> HistoryTab(st)
        else -> BalanceTab(st)
    }
}

fun noticeText(n: Notice): String = when (n.type) {
    "joined" -> "✅ ${t("n_joined")}: ${n.title}"
    "created" -> "🛠 ${t("n_created")}: ${n.title}"
    "attempt" -> "🎯 ${n.title}: ${t("score")} ${n.a}, ${t("place")} ${n.b}"
    "finished" -> "🏁 ${n.title}: ${t("place")} ${n.a}, ${t("n_payout")} ${n.b} 🪙"
    "topup" -> "💳 ${t("k_topup")}: +${n.a} 🪙"
    else -> "🎁 ${t("k_bonus")}: +${n.a} 🪙"
}

@Composable
fun NoticesTab(st: AppState) {
    if (st.notices.isEmpty()) { Text(t("empty")); return }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        items(st.notices) { n ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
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
    Text("${t("games")}: ${st.history.size}   ${t("wins")}: ${st.history.count { it.place == 1 }}", style = MaterialTheme.typography.titleSmall)
    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
        itemsIndexed(st.history) { idx, h ->
            Card(Modifier.fillMaxWidth().clickable { open = if (open == idx) -1 else idx }, border = BorderStroke(2.dp, gameColors(h.gameId).first)) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("${gameOf(h.gameId).emoji} ${h.title}", style = MaterialTheme.typography.titleMedium)
                    Text(h.date, style = MaterialTheme.typography.bodySmall)
                    Text("${t("place")}: ${h.place}/${h.total}   ${t("score")}: ${h.score}")
                    Text(
                        "${t("money")}: ${money(h.delta)}",
                        fontWeight = FontWeight.Bold,
                        color = if (h.delta > 0) Color(0xFF2E7D32) else if (h.delta < 0) Color(0xFFC62828) else Color.Unspecified
                    )
                    Text("${t("bal_after")}: ${h.balanceAfter} 🪙")
                    if (open == idx) {
                        Spacer(Modifier.height(6.dp))
                        Text(t("board"), fontWeight = FontWeight.Bold)
                        h.board.forEachIndexed { i, p ->
                            Text("${i + 1}. ${if (p.me) t("you") else p.name} — ${p.best}",
                                fontWeight = if (p.me) FontWeight.Bold else null)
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
