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
fun TaskDetailScreen(st: AppState, id: Int, onBack: () -> Unit, onChat: (String) -> Unit) {
    val tk = st.tasks.firstOrNull { it.id == id }
    if (tk == null) { TextButton(onClick = onBack) { Text("←") }; return }
    var err by remember { mutableStateOf("") }
    var uri by remember { mutableStateOf("") }
    var isVideo by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf("") }
    var confirmCancel by remember { mutableStateOf(false) }
    val pickPhoto = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { u ->
        if (u != null) { uri = u.toString(); isVideo = false }
    }
    val pickVideo = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { u ->
        if (u != null) { uri = u.toString(); isVideo = true }
    }

    Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("←") }
            Text(tk.title, Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        }
        Text("👤 ${t("t_owner")}: ${tk.owner}" + if (tk.mine) " (${t("you")})" else "")
        Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(12.dp)) { Text(tk.desc) } }
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("${t("pool")}: ${tk.net()} 🪙", fontWeight = FontWeight.Bold)
                Text(tk.splits.mapIndexed { i, p -> "${MEDALS[i]} ${tk.net() * p / 100} 🪙" }.joinToString("   "))
                Text("${t("entry")}: " + if (tk.fee == 0) t("free") else "${tk.fee} 🪙")
                Text("${t("t_takers")}: ${tk.takers}/${tk.maxTakers}")
                if (tk.canceled) Text("❌ ${t("canceled")}")
                else if (tk.finished) Text("🏁 ${t("t_ended")}")
                else if (st.now < tk.startsAt) Text("🕒 ${t("starts_in")}: ${fmtLeft(tk.startsAt - st.now)}")
                else Text("⏳ ${t("time_left")}: ${fmtLeft(tk.endsAt - st.now)}")
            }
        }

        if (tk.mine) {
            Button(onClick = { onChat("task" + tk.id) }, modifier = Modifier.fillMaxWidth()) { Text(t("t_chat")) }
            if (!tk.finished && st.now < tk.startsAt) {
                OutlinedButton(onClick = { confirmCancel = true }, modifier = Modifier.fillMaxWidth()) { Text("↩️ ${t("cancel_t")}") }
            }
            Text(t("t_admin"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(t("t_admin_rule"), style = MaterialTheme.typography.bodySmall)
            tk.subs.forEachIndexed { i, s ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("👤 ${s.user}  ${if (s.video) "🎬" else "📷"}", fontWeight = FontWeight.Bold)
                        Text(s.note)
                        when (s.status) {
                            0 -> if (!tk.finished) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(onClick = { st.decide(tk.id, i, true); Sound.ok() }) { Text(t("t_accept")) }
                                    OutlinedButton(onClick = { st.decide(tk.id, i, false) }) { Text(t("t_reject")) }
                                }
                            } else Text(t("t_sub_pending"))
                            1 -> Text("✅ ${t("t_sub_ok")} #${tk.accepted.indexOf(s.user) + 1}", color = Color(0xFF2E7D32))
                            else -> Text("❌ ${t("t_sub_no")}", color = Color(0xFFC62828))
                        }
                    }
                }
            }
        } else {
            Text(stateText(tk.state), fontWeight = FontWeight.Bold)
            if (tk.state == 0 && !tk.finished) {
                Text(tf("t_fee_note", if (tk.fee == 0) t("free") else "${tk.fee} 🪙"), style = MaterialTheme.typography.bodySmall)
                Button(onClick = {
                    val e = st.takeTask(tk.id)
                    err = e ?: ""
                    if (e == null) Sound.ok()
                }, modifier = Modifier.fillMaxWidth()) { Text(t("t_take")) }
            }
            if (tk.state >= 1) {
                Button(onClick = { onChat("task" + tk.id) }, modifier = Modifier.fillMaxWidth()) { Text(t("t_chat")) }
            }
            if ((tk.state == 1 || tk.state == 4) && !tk.finished && st.now >= tk.startsAt) {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(t("t_proof"), style = MaterialTheme.typography.titleMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { pickPhoto.launch("image/*") }) { Text(t("t_photo")) }
                            OutlinedButton(onClick = { pickVideo.launch("video/*") }) { Text(t("t_video")) }
                        }
                        if (uri.isNotEmpty()) Thumb(uri, isVideo)
                        OutlinedTextField(note, { note = it }, label = { Text(t("t_note")) }, modifier = Modifier.fillMaxWidth())
                        Button(onClick = {
                            val e = st.submitProof(tk.id, uri, isVideo, note)
                            err = e ?: ""
                            if (e == null) { Sound.ok(); uri = ""; note = "" }
                        }, enabled = uri.isNotEmpty(), modifier = Modifier.fillMaxWidth()) { Text(t("t_send")) }
                        Text(t("t_demo_note"), style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            tk.proofs.forEach { p ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Thumb(p.uri, p.video, 64.dp)
                    Column {
                        Text("${t("t_proof")} · ${p.date}", style = MaterialTheme.typography.bodySmall)
                        if (p.note.isNotEmpty()) Text(p.note)
                    }
                }
            }
        }
        if (err.isNotEmpty()) Text(errText(err), color = MaterialTheme.colorScheme.error)
        if (!tk.finished) TextButton(onClick = { st.finishTask(tk.id) }) { Text(t("end_now")) }
        Spacer(Modifier.height(8.dp))
    }

    if (confirmCancel) {
        AlertDialog(
            onDismissRequest = { confirmCancel = false },
            title = { Text(t("cancel_t")) },
            text = { Text(tf("cancel_q", tk.prize)) },
            confirmButton = { TextButton(onClick = { st.cancelTask(tk.id); confirmCancel = false }) { Text("OK") } },
            dismissButton = { TextButton(onClick = { confirmCancel = false }) { Text(t("cancel")) } }
        )
    }
}
