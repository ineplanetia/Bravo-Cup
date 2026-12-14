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
fun ChatsTab(st: AppState, onOpen: (String) -> Unit) {
    var dialog by remember { mutableStateOf(false) }
    var idText by remember { mutableStateOf("") }
    var err by remember { mutableStateOf("") }

    Button(onClick = { dialog = true; idText = ""; err = "" }, modifier = Modifier.fillMaxWidth()) { Text("➕ ${t("c_new")}") }
    Text(tf("c_hint", st.myId), Modifier.padding(vertical = 6.dp), style = MaterialTheme.typography.bodySmall)
    if (st.chats.isEmpty()) {
        Text(t("c_empty"))
    } else {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(st.chats, key = { it.id }) { c ->
                Card(Modifier.fillMaxWidth().clickable { onOpen(c.id) }) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(if (c.kind == "dm") "👤" else "📝", fontSize = 26.sp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(c.title, fontWeight = FontWeight.Bold, maxLines = 1)
                            val last = c.messages.lastOrNull()
                            Text(if (last == null) "" else if (last.text.isEmpty()) "📎" else last.text,
                                style = MaterialTheme.typography.bodySmall, maxLines = 1)
                        }
                        if (c.unread > 0) Badge { Text("${c.unread}") }
                    }
                }
            }
        }
    }

    if (dialog) {
        AlertDialog(
            onDismissRequest = { dialog = false },
            title = { Text(t("c_new")) },
            text = {
                Column {
                    OutlinedTextField(
                        idText, { idText = it.filter { ch -> ch.isDigit() } }, singleLine = true,
                        label = { Text(t("c_id")) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                    if (err.isNotEmpty()) Text(err, color = MaterialTheme.colorScheme.error)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val cid = st.openDm(idText)
                    if (cid == null) err = t("e_user") else { dialog = false; onOpen(cid) }
                }) { Text(t("enter")) }
            },
            dismissButton = { TextButton(onClick = { dialog = false }) { Text(t("cancel")) } }
        )
    }
}

@Composable
fun MsgBubble(m: Msg, group: Boolean) {
    if (m.system) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Text(
                m.text, style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(Color(0x33808080)).padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
        return
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (m.mine) Arrangement.End else Arrangement.Start) {
        Surface(
            color = if (m.mine) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
            contentColor = if (m.mine) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.widthIn(max = 280.dp)
        ) {
            Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (!m.mine && group) Text(m.sender, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                if (m.uri.isNotEmpty()) Thumb(m.uri, m.video, 140.dp)
                if (m.text.isNotEmpty()) Text(m.text)
                Text(m.time, style = MaterialTheme.typography.bodySmall, modifier = Modifier.align(Alignment.End))
            }
        }
    }
}

@Composable
fun ChatScreen(st: AppState, chatId: String, onBack: () -> Unit) {
    val chat = st.chats.firstOrNull { it.id == chatId }
    if (chat == null) { TextButton(onClick = onBack) { Text("←") }; return }
    var text by remember { mutableStateOf("") }
    var uri by remember { mutableStateOf("") }
    var isVideo by remember { mutableStateOf(false) }
    var transferDialog by remember { mutableStateOf(false) }
    var amount by remember { mutableStateOf("") }
    var terr by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val pickPhoto = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { u ->
        if (u != null) { uri = u.toString(); isVideo = false }
    }
    val pickVideo = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { u ->
        if (u != null) { uri = u.toString(); isVideo = true }
    }

    LaunchedEffect(chat.messages.size) {
        chat.unread = 0
        if (chat.messages.isNotEmpty()) listState.animateScrollToItem(chat.messages.size - 1)
    }

    Column(Modifier.fillMaxSize()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("←") }
            Column(Modifier.weight(1f)) {
                Text(chat.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 1)
                Text(if (chat.kind == "dm") t("anon") else "👤 ${chat.peer}", style = MaterialTheme.typography.bodySmall)
            }
            if (chat.kind == "dm") Button(onClick = { transferDialog = true; amount = ""; terr = "" }) { Text("💸") }
        }
        LazyColumn(
            Modifier.weight(1f).fillMaxWidth(), state = listState,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(chat.messages) { m -> MsgBubble(m, chat.kind == "task") }
        }
        if (uri.isNotEmpty()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Thumb(uri, isVideo, 56.dp)
                TextButton(onClick = { uri = "" }) { Text("✕") }
            }
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = { pickPhoto.launch("image/*") }) { Text("📷") }
            TextButton(onClick = { pickVideo.launch("video/*") }) { Text("🎬") }
            OutlinedTextField(text, { text = it }, Modifier.weight(1f), placeholder = { Text(t("c_type")) }, maxLines = 3)
            Button(onClick = {
                if (text.isNotBlank() || uri.isNotEmpty()) {
                    st.say(chat, st.myNick, true, text.trim(), uri, isVideo)
                    text = ""
                    uri = ""
                    Sound.click()
                    scope.launch { delay(1200); st.botReply(chat) }
                }
            }) { Text("➤") }
        }
    }

    if (transferDialog) {
        AlertDialog(
            onDismissRequest = { transferDialog = false },
            title = { Text("💸 ${t("c_transfer")} → ${chat.peer}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        amount, { amount = it.filter { ch -> ch.isDigit() } }, singleLine = true,
                        label = { Text(t("c_amount")) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                    Text("${t("balance")}: ${st.balance} 🪙", style = MaterialTheme.typography.bodySmall)
                    if (terr.isNotEmpty()) Text(errText(terr), color = MaterialTheme.colorScheme.error)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val e = st.transfer(chat, amount.toIntOrNull() ?: 0)
                    if (e == null) {
                        Sound.ok()
                        transferDialog = false
                        scope.launch { delay(1200); st.say(chat, chat.peer, false, t("bot_thanks")) }
                    } else terr = e
                }) { Text(t("c_send")) }
            },
            dismissButton = { TextButton(onClick = { transferDialog = false }) { Text(t("cancel")) } }
        )
    }
}
