package kz.bravocup.app

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun ModeCard(icon: String, label: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Card(
        modifier = modifier.clickable { onClick() },
        border = if (selected) BorderStroke(3.dp, MaterialTheme.colorScheme.primary) else null
    ) {
        Column(Modifier.fillMaxWidth().padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(icon, fontSize = 30.sp)
            Text(label, fontWeight = FontWeight.Bold, maxLines = 1)
        }
    }
}

@Composable
fun CreateScreen(st: AppState, onDone: () -> Unit, onDoneTask: () -> Unit) {
    var mode by remember { mutableStateOf(0) }
    var title by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var gameId by remember { mutableStateOf("quiz") }
    var hours by remember { mutableStateOf(24) }
    var startH by remember { mutableStateOf(0) }
    var prize by remember { mutableStateOf("5000") }
    var fee by remember { mutableStateOf("0") }
    var max by remember { mutableStateOf("10") }
    var splits by remember { mutableStateOf("50,30,20") }
    var password by remember { mutableStateOf("") }
    var err by remember { mutableStateOf("") }
    val num = KeyboardOptions(keyboardType = KeyboardType.Number)
    val presets = listOf("100", "60,40", "50,30,20", "40,25,15,10,10")

    Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(t("create"), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ModeCard("🏆", t("mode_game"), mode == 0, Modifier.weight(1f)) { mode = 0; err = "" }
            ModeCard("📝", t("mode_task"), mode == 1, Modifier.weight(1f)) { mode = 1; err = "" }
        }
        OutlinedTextField(title, { title = it }, label = { Text(t("f_title")) }, modifier = Modifier.fillMaxWidth())

        if (mode == 0) {
            Text(t("game_l"), style = MaterialTheme.typography.titleSmall)
            GameGrid(selected = gameId, sub = { "" }, onPick = { gameId = it; Sound.click() })
            Text(t("gd_" + gameId), style = MaterialTheme.typography.bodySmall)
        } else {
            OutlinedTextField(desc, { desc = it }, label = { Text(t("f_desc")) }, minLines = 4, modifier = Modifier.fillMaxWidth())
            Text(t("f_desc_hint"), style = MaterialTheme.typography.bodySmall)
        }

        Text(t("dur"), style = MaterialTheme.typography.titleSmall)
        Row(Modifier.horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.CenterVertically) {
            listOf(1, 6, 24, 72, 168).forEach { h ->
                RadioButton(selected = hours == h, onClick = { hours = h })
                Text(if (h < 24) "$h ${t("h")}" else "${h / 24} ${t("d")}", Modifier.padding(end = 8.dp))
            }
        }

        Text(t("start_l"), style = MaterialTheme.typography.titleSmall)
        Row(Modifier.horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.CenterVertically) {
            listOf(0, 1, 6, 24).forEach { h ->
                RadioButton(selected = startH == h, onClick = { startH = h })
                Text(if (h == 0) t("start_now") else "+$h ${t("h")}", Modifier.padding(end = 8.dp))
            }
        }
        Text(t("cancel_note"), style = MaterialTheme.typography.bodySmall)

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
            Text("${t("payouts")}: " + sp.mapIndexed { i, p -> "${MEDALS[i]} ${net * p / 100} 🪙" }.joinToString("  "),
                style = MaterialTheme.typography.bodySmall)
        }

        if (mode == 0) {
            OutlinedTextField(password, { password = it }, label = { Text(t("f_pass")) }, modifier = Modifier.fillMaxWidth())
        }
        if (err.isNotEmpty()) Text(errText(err), color = MaterialTheme.colorScheme.error)
        Button(onClick = {
            val p = prize.toIntOrNull() ?: 0
            val f = fee.toIntOrNull() ?: 0
            val m = max.toIntOrNull() ?: 0
            val e = if (mode == 0) st.create(title, gameId, p, f, m, hours, splits, password, startH)
                    else st.createTask(title, desc, p, f, m, hours, splits, startH)
            if (e == null) { Sound.ok(); if (mode == 0) onDone() else onDoneTask() } else err = e
        }, modifier = Modifier.fillMaxWidth()) { Text(t("make")) }
        Spacer(Modifier.height(8.dp))
    }
}
