package kz.bravocup.app

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun SettingsScreen(st: AppState) {
    var soundOn by remember { mutableStateOf(Sound.enabled) }
    val wins = st.history.count { it.place == 1 }
    val net = st.history.sumOf { it.delta }

    Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
            Text("🔊 ${t("sound")}", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            Switch(checked = soundOn, onCheckedChange = { soundOn = it; Sound.enabled = it; if (it) Sound.click() })
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("🔔 ${t("notif")}", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            Switch(checked = st.notifOn, onCheckedChange = { st.notifOn = it })
        }
        Text(t("q_note"), style = MaterialTheme.typography.bodySmall)
    }
}
