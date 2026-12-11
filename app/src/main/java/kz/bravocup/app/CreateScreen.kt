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
fun CreateScreen(st: AppState, onBack: () -> Unit) {
    var title by remember { mutableStateOf("") }
    var gameId by remember { mutableStateOf("quiz") }
    var hours by remember { mutableStateOf(24) }
    var prize by remember { mutableStateOf("5000") }
    var fee by remember { mutableStateOf("0") }
    var max by remember { mutableStateOf("10") }
    var splits by remember { mutableStateOf("50,30,20") }
    var password by remember { mutableStateOf("") }
    var err by remember { mutableStateOf("") }
    val num = KeyboardOptions(keyboardType = KeyboardType.Number)
    val presets = listOf("100", "60,40", "50,30,20", "40,25,15,10,10")

    Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(title, { title = it }, label = { Text(t("f_title")) }, modifier = Modifier.fillMaxWidth())

        Text(t("game_l"), style = MaterialTheme.typography.titleSmall)
        GAMES.forEach { g ->
            Row(Modifier.fillMaxWidth().clickable { gameId = g.id }, verticalAlignment = Alignment.CenterVertically) {
                RadioButton(selected = gameId == g.id, onClick = { gameId = g.id })
                Text("${g.emoji} ${t("g_" + g.id)}")
            }
        }

        Text(t("dur"), style = MaterialTheme.typography.titleSmall)
        Row(Modifier.horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.CenterVertically) {
            listOf(1, 6, 24, 72, 168).forEach { h ->
                RadioButton(selected = hours == h, onClick = { hours = h })
                Text(if (h < 24) "$h ${t("h")}" else "${h / 24} ${t("d")}", Modifier.padding(end = 8.dp))
            }
        }

        OutlinedTextField(prize, { prize = it }, label = { Text("${t("f_prize")} (≥ $MIN_PRIZE)") }, keyboardOptions = num, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(fee, { fee = it }, label = { Text(t("f_fee")) }, keyboardOptions = num, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(max, { max = it }, label = { Text(t("f_max")) }, keyboardOptions = num, modifier = Modifier.fillMaxWidth())

        OutlinedTextField(splits, { splits = it }, label = { Text(t("splits")) }, modifier = Modifier.fillMaxWidth())
        Row(Modifier.horizontalScroll(rememberScrollState())) {
            presets.forEach { p -> TextButton(onClick = { splits = p }) { Text(p) } }
        }
        val sp = parseSplits(splits)
        val net = (prize.toIntOrNull() ?: 0) * (100 - COMMISSION) / 100
        if (sp != null) {
            Text("${t("payouts")}: " + sp.mapIndexed { i, p -> "${MEDALS[i]} ${net * p / 100} ₸" }.joinToString("  "),
                style = MaterialTheme.typography.bodySmall)
        }

        OutlinedTextField(password, { password = it }, label = { Text(t("f_pass")) }, modifier = Modifier.fillMaxWidth())
        if (err.isNotEmpty()) Text(errText(err), color = MaterialTheme.colorScheme.error)
        Button(onClick = {
            val e = st.create(title, gameId, prize.toIntOrNull() ?: 0, fee.toIntOrNull() ?: 0,
                max.toIntOrNull() ?: 0, hours, splits, password)
            if (e == null) onBack() else err = e
        }, modifier = Modifier.fillMaxWidth()) { Text(t("make")) }
        TextButton(onClick = onBack) { Text(t("back")) }
    }
}
