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
fun SettingsScreen(st: AppState, onBack: () -> Unit) {
    var soundOn by remember { mutableStateOf(Sound.enabled) }
    var musicOn by remember { mutableStateOf(Music.enabled) }
    val wins = st.history.count { it.place == 1 }
    val net = st.history.sumOf { it.delta }

    Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("←") }
            Text(t("settings"), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        }
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("🕶 ${t("me_nick")}: ${st.myNick}", fontWeight = FontWeight.Bold)
                Text("🆔 ${t("me_id")}: ${st.myId}")
                Text(t("anon_note"), style = MaterialTheme.typography.bodySmall)
            }
        }
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("📊 ${t("stats")}", style = MaterialTheme.typography.titleMedium)
                Text("${t("games")}: ${st.history.size}")
                Text("${t("wins")}: $wins")
                Text("${t("total_net")}: ${money(net)}")
            }
        }
        Text(t("language"), style = MaterialTheme.typography.titleMedium)
        listOf("ru" to "Русский", "kk" to "Қазақша", "en" to "English").forEach { (code, name) ->
            Row(Modifier.fillMaxWidth().clickable { Lang.code = code }, verticalAlignment = Alignment.CenterVertically) {
                RadioButton(selected = Lang.code == code, onClick = { Lang.code = code })
                Text(name)
            }
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("🎵 ${t("music")}", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            Switch(checked = musicOn, onCheckedChange = {
                musicOn = it
                Music.enabled = it
                if (it) Music.start() else Music.stop()
            })
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("🔊 ${t("sound")}", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            Switch(checked = soundOn, onCheckedChange = { soundOn = it; Sound.enabled = it; if (it) Sound.click() })
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("🔔 ${t("notif")}", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            Switch(checked = st.notifOn, onCheckedChange = { st.notifOn = it })
        }
        Spacer(Modifier.height(8.dp))
    }
}
