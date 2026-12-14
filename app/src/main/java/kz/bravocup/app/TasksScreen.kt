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

fun stateText(s: Int) = t("t_state$s")

@Composable
fun TasksScreen(st: AppState, onOpen: (Int) -> Unit) {
    var filter by remember { mutableStateOf(0) }
    Text(t("tasks"), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
    Text(t("t_tip"), style = MaterialTheme.typography.bodySmall)
    ScrollableTabRow(selectedTabIndex = filter, edgePadding = 0.dp) {
        listOf("all", "t_taken", "created").forEachIndexed { i, k ->
            Tab(selected = filter == i, onClick = { filter = i }, text = { Text(t(k), maxLines = 1) })
        }
    }
    val shown = st.tasks.filter { when (filter) { 0 -> true; 1 -> it.state >= 1; else -> it.mine } }
    if (shown.isEmpty()) { Text(t("t_none"), Modifier.padding(top = 16.dp)); return }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
        items(shown, key = { it.id }) { tk ->
            Card(Modifier.fillMaxWidth().clickable { onOpen(tk.id) }, border = BorderStroke(2.dp, Color(0xFFFF7043))) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("📝 ${tk.title}", style = MaterialTheme.typography.titleMedium)
                    Text("👤 ${t("t_owner")}: ${tk.owner}" + if (tk.mine) " (${t("you")})" else "")
                    Text("${t("pool")}: ${tk.net()} 🪙")
                    Text(tk.splits.mapIndexed { i, p -> "${MEDALS[i]} ${tk.net() * p / 100} 🪙" }.joinToString("   "))
                    Text("${t("entry")}: " + if (tk.fee == 0) t("free") else "${tk.fee} 🪙")
                    Text("${t("t_takers")}: ${tk.takers}/${tk.maxTakers}")
                    if (tk.canceled) Text("❌ ${t("canceled")}")
                    else if (tk.finished) Text("🏁 ${t("t_ended")}")
                    else if (st.now < tk.startsAt) Text("🕒 ${t("starts_in")}: ${fmtLeft(tk.startsAt - st.now)}")
                    else Text("⏳ ${t("time_left")}: ${fmtLeft(tk.endsAt - st.now)}")
                    if (!tk.mine && tk.state > 0) Text(stateText(tk.state), fontWeight = FontWeight.Bold, color = Color(0xFF2E7D32))
                }
            }
        }
    }
}
