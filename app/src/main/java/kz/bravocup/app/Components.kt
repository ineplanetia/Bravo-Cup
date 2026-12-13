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

fun gameColors(id: String): Pair<Color, Color> = when (id) {
    "quiz" -> Color(0xFF7C4DFF) to Color(0xFF3F51B5)
    "math" -> Color(0xFF26C6DA) to Color(0xFF0277BD)
    "tap" -> Color(0xFFFF7043) to Color(0xFFE53935)
    "memory" -> Color(0xFFAB47BC) to Color(0xFF6A1B9A)
    "colors" -> Color(0xFF66BB6A) to Color(0xFF2E7D32)
    "react" -> Color(0xFFFF4081) to Color(0xFFC2185B)
    "compare" -> Color(0xFF8D6E63) to Color(0xFF4E342E)
    "order" -> Color(0xFF42A5F5) to Color(0xFF1565C0)
    "odd" -> Color(0xFFFFB300) to Color(0xFFF57C00)
    else -> Color(0xFF26A69A) to Color(0xFF00695C)
}

fun practiceContest(g: String) = Contest(-1, t("practice"), g, 0, 0, 0, 0L, listOf(100))

@Composable
fun GameTile(g: Game, sub: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val (c1, c2) = gameColors(g.id)
    val shape = RoundedCornerShape(20.dp)
    Box(
        modifier
            .aspectRatio(1f)
            .clip(shape)
            .background(Brush.linearGradient(listOf(c1, c2)))
            .then(if (selected) Modifier.border(3.dp, Color.White, shape) else Modifier)
            .clickable(onClick = onClick)
            .padding(10.dp)
    ) {
        Text(g.emoji, fontSize = 48.sp, modifier = Modifier.align(Alignment.Center))
        Column(Modifier.align(Alignment.BottomStart)) {
            Text(t("g_" + g.id), color = Color.White, fontWeight = FontWeight.Bold, maxLines = 1)
            if (sub.isNotEmpty()) Text(sub, color = Color(0xCCFFFFFF), style = MaterialTheme.typography.bodySmall, maxLines = 1)
        }
    }
}

@Composable
fun GameGrid(selected: String?, sub: (Game) -> String, onPick: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        GAMES.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { g ->
                    GameTile(g, sub(g), selected == g.id, Modifier.weight(1f)) { onPick(g.id) }
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}
