package kz.bravocup.app

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun CardChip(c: Card, enabled: Boolean, selected: Boolean = false, onClick: () -> Unit) {
    Box(
        Modifier
            .size(52.dp, 74.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) Color(0xFFFFD54F) else Color.White)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(c.label(), color = if (c.isRed()) Color(0xFFD32F2F) else Color(0xFF212121), fontWeight = FontWeight.Bold)
    }
}

@Composable
fun DuelsScreen(onPlayDurak: () -> Unit) {
    Column {
        Text(t("duels"), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text(t("d_tip"), style = MaterialTheme.typography.bodySmall)
        Spacer(Modifier.height(8.dp))
        Card(Modifier.fillMaxWidth(), border = BorderStroke(2.dp, Color(0xFFAB47BC))) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("🃏 ${t("d_durak")}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(t("d_durak_d"), style = MaterialTheme.typography.bodySmall)
                Button(onClick = onPlayDurak, modifier = Modifier.fillMaxWidth()) { Text(t("d_play")) }
            }
        }
        Spacer(Modifier.height(10.dp))
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp)) {
                Text("♟ ${t("d_soon")}", fontWeight = FontWeight.Bold)
                Text(t("d_soon_d"), style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
fun DurakScreen(onExit: () -> Unit) {
    var game by remember { mutableStateOf(DurakGame()) }
    var tick by remember { mutableStateOf(0) }
    fun refresh() { tick++ }

    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onExit) { Text(t("dk_back")) }
            Text(t("d_durak"), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text("${t("dk_trump")}: ${listOf("♠", "♥", "♦", "♣")[game.trump]}")
        }
        Text("${t("dk_bot_cards")}: ${game.bot.size}   ${t("dk_deck")}: ${game.deck.size}")

        Text(t("dk_table"), style = MaterialTheme.typography.bodySmall)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(game.table) { (a, d) ->
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    CardChip(a, false) {}
                    if (d != null) CardChip(d, false) {}
                }
            }
        }

        Text(
            if (game.over) (if (game.youWon) t("dk_you_win") else t("dk_bot_win"))
            else if (game.myTurn) t("dk_your_turn") else game.log.ifEmpty { t("dk_your_turn") },
            fontWeight = FontWeight.Bold
        )

        Text("${t("dk_my")} (${game.my.size})", style = MaterialTheme.typography.bodySmall)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(game.my) { c ->
                val can = if (game.myTurn) game.canPlayAttack(c) && !game.over
                          else game.table.any { it.second == null && game.beats(it.first, c) }
                CardChip(c, can) {
                    val ok = if (game.myTurn) game.playMyAttack(c) else game.playMyDefend(c)
                    if (ok) Sound.tap() else Sound.bad()
                    refresh()
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (!game.myTurn && !game.over) Button(onClick = { game.myTake(); refresh() }) { Text(t("dk_take")) }
            if (game.myTurn && !game.over && game.table.isNotEmpty() && game.table.all { it.second != null })
                Button(onClick = { game.myDone(); refresh() }) { Text(t("dk_pass")) }
        }

        if (game.over) {
            Button(onClick = { game = DurakGame(); refresh() }, modifier = Modifier.fillMaxWidth()) {
                Text("🔄 " + t("d_play"))
            }
        }
    }
}
