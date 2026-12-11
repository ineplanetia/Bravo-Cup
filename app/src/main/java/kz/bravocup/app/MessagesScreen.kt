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
                    Text("${gameOf(h.gameId).emoji} ${h.title}", style = MaterialTheme.typography.titleMedium)
                    Text(h.date, style = MaterialTheme.typography.bodySmall)
                    Text("${t("place")}: ${h.place}/${h.total}   ${t("score")}: ${h.score}")
                    Text(
                        "${t("money")}: ${money(h.delta)}",
                        fontWeight = FontWeight.Bold,
                        color = if (h.delta > 0) Color(0xFF2E7D32) else if (h.delta < 0) Color(0xFFC62828) else Color.Unspecified
                    )
                    Text("${t("bal_after")}: ${h.balanceAfter} ₸")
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
