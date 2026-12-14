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
fun HomeScreen(st: AppState, onWallet: () -> Unit, onTournaments: () -> Unit, onPractice: (String) -> Unit, onSettings: () -> Unit) {
    Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("🏆 Bravo Cup", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(t("welcome"), style = MaterialTheme.typography.bodySmall)
            }
            Text("⚙️", fontSize = 24.sp, modifier = Modifier.clickable { onSettings() }.padding(8.dp))
            Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.surfaceVariant) {
                Row(Modifier.padding(start = 12.dp, top = 4.dp, bottom = 4.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("🪙 ${st.balance}", fontWeight = FontWeight.Bold)
                    Spacer(Modifier.width(8.dp))
                    Box(
                        Modifier.size(30.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary).clickable { onWallet() },
                        contentAlignment = Alignment.Center
                    ) { Text("+", color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.Bold) }
                }
            }
        }

        Card(Modifier.fillMaxWidth().clickable { onWallet() }) {
            Box(Modifier.fillMaxWidth().background(Brush.horizontalGradient(listOf(Color(0xFF7C4DFF), Color(0xFFFF4081)))).padding(16.dp)) {
                Column {
                    Text("🔥 ${t("promo_t")}", color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(t("promo_d"), color = Color.White)
                }
            }
        }

        Card(Modifier.fillMaxWidth()) {
            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("🎁 ${t("daily")}", Modifier.weight(1f), fontWeight = FontWeight.Bold)
                Button(onClick = { if (st.dailyBonus()) Sound.ok() }, enabled = !st.bonusTaken) {
                    Text(if (st.bonusTaken) t("daily_got") else t("claim"))
                }
            }
        }

        val soon = st.contests.filter { !it.finished }.sortedBy { it.endsAt }.take(3)
        if (soon.isNotEmpty()) {
            Text(t("ending_soon"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            soon.forEach { c ->
                Card(Modifier.fillMaxWidth().clickable { onTournaments() }, border = BorderStroke(2.dp, gameColors(c.gameId).first)) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(gameOf(c.gameId).emoji, fontSize = 28.sp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(c.title, fontWeight = FontWeight.Bold)
                            Text("⏳ ${fmtLeft(c.endsAt - st.now)} · 🪙 ${c.net()}", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }

        Text(t("train"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        GameGrid(selected = null,
            sub = { g -> st.practice[g.id]?.let { "${t("record")}: $it" } ?: t("tap_train") },
            onPick = { Sound.click(); onPractice(it) })
        Spacer(Modifier.height(8.dp))
    }
}
