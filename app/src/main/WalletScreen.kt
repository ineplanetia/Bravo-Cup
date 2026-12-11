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
fun WalletScreen(st: AppState, onBack: () -> Unit) {
    var pick by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    val packs = listOf(Triple(1, 1000, 0), Triple(5, 5500, 10), Triple(10, 12000, 20), Triple(25, 32500, 30))

    Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("←") }
            Text(t("wallet"), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        }
        Card(Modifier.fillMaxWidth()) {
            Box(Modifier.fillMaxWidth().background(Brush.horizontalGradient(listOf(Color(0xFF7C4DFF), Color(0xFFFF4081)))).padding(16.dp)) {
                Column {
                    Text("🪙 ${st.balance}", color = Color.White, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    Text(t("rate"), color = Color.White)
                    Text("🔥 ${t("promo_t")}", color = Color.White)
                }
            }
        }
        packs.forEach { (usd, coins, bonus) ->
            Card(Modifier.fillMaxWidth().clickable { pick = usd to coins }) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("🪙", fontSize = 30.sp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("$coins 🪙", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        if (bonus > 0) Text("🔥 +$bonus% ${t("bonus_word")}", color = MaterialTheme.colorScheme.secondary)
                    }
                    Button(onClick = { pick = usd to coins }) { Text("\$$usd") }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
    }

    val p = pick
    if (p != null) {
        AlertDialog(
            onDismissRequest = { pick = null },
            title = { Text(t("confirm")) },
            text = { Text("${t("get_label")}: ${p.second} 🪙\n\n${t("demo_pay")}") },
            confirmButton = {
                TextButton(onClick = { st.topUp(p.second); Sound.ok(); pick = null }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { pick = null }) { Text(t("cancel")) } }
        )
    }
}
