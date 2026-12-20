package kz.bravocup.app

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

private val FELT = Color(0xFF1B5E20)
private val RED = Color(0xFFD32F2F)
private val BLACK = Color(0xFF212121)

@Composable
fun PlayingCard(
    c: Card,
    w: Dp = 56.dp,
    h: Dp = 80.dp,
    dim: Boolean = false,
    highlight: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    val shape = RoundedCornerShape(8.dp)
    val col = if (c.isRed()) RED else BLACK
    val rankSp = (w.value * 0.30f).sp
    val smallSp = (w.value * 0.24f).sp
    var m = Modifier
        .size(w, h)
        .clip(shape)
        .background(Color.White)
        .border(if (highlight) 3.dp else 1.dp, if (highlight) Color(0xFFFFB300) else Color(0xFFBDBDBD), shape)
    if (onClick != null) m = m.clickable(onClick = onClick)
    Box(m) {
        Column(Modifier.align(Alignment.TopStart).padding(start = 4.dp, top = 2.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(c.rankLabel(), color = col, fontWeight = FontWeight.Bold, fontSize = rankSp, lineHeight = rankSp)
            Text(c.suitSymbol(), color = col, fontSize = smallSp, lineHeight = smallSp)
        }
        Text(c.suitSymbol(), Modifier.align(Alignment.Center), color = col, fontSize = (w.value * 0.55f).sp)
        Column(
            Modifier.align(Alignment.BottomEnd).padding(end = 4.dp, bottom = 2.dp).rotate(180f),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(c.rankLabel(), color = col, fontWeight = FontWeight.Bold, fontSize = rankSp, lineHeight = rankSp)
            Text(c.suitSymbol(), color = col, fontSize = smallSp, lineHeight = smallSp)
        }
        if (dim) Box(Modifier.matchParentSize().background(Color(0x77000000)))
    }
}

@Composable
fun CardBack(w: Dp = 40.dp, h: Dp = 58.dp) {
    val shape = RoundedCornerShape(7.dp)
    Box(
        Modifier.size(w, h).clip(shape).background(Color(0xFF1E3A8A)).border(2.dp, Color.White, shape).padding(4.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier.fillMaxSize().border(1.dp, Color(0xFF90CAF9), RoundedCornerShape(4.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text("B", color = Color(0xFF90CAF9), fontWeight = FontWeight.Bold, fontSize = (w.value * 0.4f).sp)
        }
    }
}

// Карты веером: если не помещаются в ширину, накладываются друг на друга
@Composable
fun <T> Fan(items: List<T>, cardW: Dp, cardH: Dp, content: @Composable (T) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth().height(cardH)) {
        val n = items.size
        val maxStep = cardW + 6.dp
        val step: Dp = if (n <= 1) 0.dp else minOf(maxStep, (maxWidth - cardW) / (n - 1))
        val total: Dp = if (n == 0) 0.dp else cardW + step * (n - 1)
        val start: Dp = (maxWidth - total) / 2
        items.forEachIndexed { i, item ->
            Box(Modifier.offset(x = start + step * i)) { content(item) }
        }
    }
}

@Composable
fun DuelsScreen(onPlayDurak: () -> Unit) {
    Column {
        Text(t("duels"), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text(t("d_tip"), style = MaterialTheme.typography.bodySmall)
        Spacer(Modifier.height(8.dp))
        Card(Modifier.fillMaxWidth(), border = BorderStroke(2.dp, Color(0xFFAB47BC))) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("🃏 ${t("d_durak")}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(t("d_durak_d"), style = MaterialTheme.typography.bodySmall)
                Button(onClick = onPlayDurak, modifier = Modifier.fillMaxWidth()) { Text(t("d_play")) }
            }
        }
        Spacer(Modifier.height(10.dp))
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp)) {
                Text("♟ ${t("d_soon")}", fontWeight = FontWeight.Bold)
                Text(t("d_soon_d"), style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
fun DurakScreen(onExit: () -> Unit) {
    var game by remember { mutableStateOf(DurakGame()) }
    var tick by remember { mutableStateOf(0) }
    val version = tick // читаем состояние, чтобы экран перерисовывался после каждого хода

    // Ходы бота с небольшими паузами, чтобы было видно, что происходит
    LaunchedEffect(version, game) {
        if (game.botPending()) {
            delay(900)
            game.botStep()
            tick++
        }
    }
    LaunchedEffect(game.over) { if (game.over && game.result == 1) Sound.win() }

    fun act(ok: Boolean) {
        if (ok) Sound.tap() else Sound.bad()
        tick++
    }

    val myTurnNow = !game.over && !game.botPending()
    val iDefend = !game.meAttack && !game.taking
    val showTake = !game.over && !game.meAttack && !game.taking && game.unbeaten() > 0
    val showDone = myTurnNow && game.meAttack && game.table.isNotEmpty() && (game.taking || game.allBeaten())

    Column(
        Modifier.fillMaxSize().clip(RoundedCornerShape(16.dp)).background(FELT).padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // верхняя строка
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onExit) { Text(t("dk_back"), color = Color.White) }
            Text(
                t("d_durak"), Modifier.weight(1f), color = Color.White, textAlign = TextAlign.Center,
                style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold
            )
            Box(Modifier.clip(RoundedCornerShape(10.dp)).background(Color.White).padding(horizontal = 10.dp, vertical = 2.dp)) {
                Text(
                    listOf("♠", "♥", "♦", "♣")[game.trump],
                    color = if (game.trump == 1 || game.trump == 2) RED else BLACK,
                    fontSize = 22.sp, fontWeight = FontWeight.Bold
                )
            }
        }

        // рука бота
        Text("🤖 ${t("dk_bot")} · ${game.bot.size}", color = Color.White, style = MaterialTheme.typography.bodySmall)
        Fan(List(game.bot.size) { it }, 40.dp, 58.dp) { CardBack(40.dp, 58.dp) }

        // колода + стол
        Row(Modifier.fillMaxWidth().weight(1f), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.width(92.dp).height(72.dp)) {
                if (game.deck.isNotEmpty()) {
                    Box(Modifier.offset(x = 30.dp, y = 5.dp).rotate(90f)) { PlayingCard(game.trumpCard, 44.dp, 62.dp) }
                    Box(Modifier.offset(x = 0.dp, y = 5.dp)) { CardBack(44.dp, 62.dp) }
                    Text(
                        "${game.deck.size}", Modifier.align(Alignment.TopStart).offset(x = 14.dp, y = 24.dp),
                        color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp
                    )
                } else {
                    Text(
                        game.trumpCard.suitSymbol(), Modifier.align(Alignment.Center),
                        color = Color.White, fontSize = 40.sp
                    )
                }
            }
            Column(
                Modifier.weight(1f).fillMaxHeight(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                for (rowPairs in game.table.toList().chunked(3)) {
                    Row(Modifier.padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        for (pair in rowPairs) {
                            Box(Modifier.size(54.dp + 14.dp, 78.dp + 14.dp)) {
                                PlayingCard(pair.first, 54.dp, 78.dp, highlight = pair.second == null && iDefend)
                                val d = pair.second
                                if (d != null) Box(Modifier.offset(x = 14.dp, y = 14.dp)) { PlayingCard(d, 54.dp, 78.dp) }
                            }
                        }
                    }
                }
            }
        }

        // статус
        Text(
            t(game.statusKey()), Modifier.fillMaxWidth(), color = Color.White, textAlign = TextAlign.Center,
            fontWeight = FontWeight.Bold, fontSize = 16.sp
        )

        // кнопки
        if (showTake || showDone) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                if (showTake) Button(
                    onClick = { act(game.take()) },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC62828))
                ) { Text(t("dk_take")) }
                if (showDone) Button(
                    onClick = { act(game.done()) },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFB300), contentColor = Color.Black)
                ) { Text(if (game.taking) t("dk_ready") else t("dk_pass")) }
            }
        }

        if (game.over) {
            Button(
                onClick = { game = DurakGame(); tick++ },
                modifier = Modifier.fillMaxWidth()
            ) { Text("🔄 " + t("d_play")) }
        }

        // рука игрока
        Text("${t("dk_my")} (${game.my.size})", color = Color.White, style = MaterialTheme.typography.bodySmall)
        Fan(game.my.toList(), 62.dp, 90.dp) { c ->
            val can = game.canPlay(c)
            PlayingCard(c, 62.dp, 90.dp, dim = !game.over && !can, highlight = false) {
                act(if (game.meAttack) game.attack(c) else game.defend(c))
            }
        }
    }
}
