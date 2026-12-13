package kz.bravocup.app

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlin.random.Random

@Composable
fun PlayScreen(c: Contest, onDone: (Int) -> Unit) {
    val g = gameOf(c.gameId)
    var started by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("${g.emoji} ${t("g_" + g.id)} — ${c.title}", style = MaterialTheme.typography.titleMedium)
        if (!started) {
            Text(t("gd_" + g.id))
            if (c.id >= 0) Text("${t("attempts")}: ${MAX_ATTEMPTS - c.attempts}")
            Button(onClick = { started = true }, modifier = Modifier.fillMaxWidth()) { Text(t("start")) }
        } else when (g.id) {
            "quiz" -> QuizGame(onDone)
            "math" -> MathGame(onDone)
            "tap" -> TapGame(onDone)
            "colors" -> ColorsGame(onDone)
            "react" -> ReactionGame(onDone)
            "pairs" -> PairsGame(onDone)
            "compare" -> CompareGame(onDone)
            "order" -> OrderGame(onDone)
            "odd" -> OddGame(onDone)
            else -> MemoryGame(onDone)
        }
    }
}

@Composable
fun QuizGame(onDone: (Int) -> Unit) {
    val qs = remember { QDEFS.shuffled().take(QN).map { it.get() } }
    var i by remember { mutableStateOf(0) }
    var correct by remember { mutableStateOf(0) }
    var left by remember { mutableStateOf(TIME_LIMIT) }
    val start = remember { System.currentTimeMillis() }
    val q = qs[i]

    fun answer(idx: Int) {
        if (idx == q.correct) Sound.ok() else Sound.bad()
        val s = correct + if (idx == q.correct) 1 else 0
        if (i + 1 < qs.size) { correct = s; i++; left = TIME_LIMIT }
        else {
            val sec = ((System.currentTimeMillis() - start) / 1000).toInt()
            onDone(s * 100 + maxOf(0, 35 - sec))
        }
    }

    LaunchedEffect(i) {
        left = TIME_LIMIT
        while (left > 0) { delay(1000); left-- }
        answer(-1)
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("${t("question")} ${i + 1}/${qs.size}   ⏱ $left ${t("sec")}")
        Text(q.text, style = MaterialTheme.typography.titleLarge)
        q.options.forEachIndexed { idx, o ->
            Button(onClick = { answer(idx) }, modifier = Modifier.fillMaxWidth()) { Text(o) }
        }
    }
}

@Composable
fun TapGame(onDone: (Int) -> Unit) {
    var left by remember { mutableStateOf(10) }
    var taps by remember { mutableStateOf(0) }
    var lastTap by remember { mutableStateOf(0L) }

    LaunchedEffect(Unit) {
        while (left > 0) { delay(1000); left-- }
        onDone(taps)
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("⏱ $left ${t("sec")}   👆 $taps")
        Button(onClick = { val ms = System.currentTimeMillis(); if (ms - lastTap >= 80) { lastTap = ms; taps++; Sound.tap() } }, modifier = Modifier.fillMaxWidth().height(160.dp)) {
            Text(t("tap_btn"), style = MaterialTheme.typography.headlineLarge)
        }
    }
}

@Composable
fun MemoryGame(onDone: (Int) -> Unit) {
    var level by remember { mutableStateOf(1) }
    var phase by remember { mutableStateOf(0) }
    var input by remember { mutableStateOf("") }
    val num = remember(level) { (1..level + 2).joinToString("") { Random.nextInt(10).toString() } }

    LaunchedEffect(level) {
        phase = 0
        input = ""
        delay(1500L + 300L * level)
        phase = 1
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("${t("level")} $level")
        if (phase == 0) {
            Text(num, style = MaterialTheme.typography.displayMedium)
        } else {
            OutlinedTextField(
                input, { input = it.filter { ch -> ch.isDigit() } },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth()
            )
            Button(onClick = {
                if (input == num) { level++; Sound.ok() } else { Sound.bad(); onDone((level - 1) * 10) }
            }, modifier = Modifier.fillMaxWidth()) { Text(t("check")) }
        }
    }
}
