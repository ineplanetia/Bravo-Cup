package kz.bravocup.app

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlin.random.Random

// Общий каркас: ровно N раундов, на каждый S секунд. Бесконечно жать нельзя.
@Composable
fun TimedRounds(rounds: Int, secs: Int, onDone: (Int) -> Unit, content: @Composable (Int, (Boolean) -> Unit) -> Unit) {
    var round by remember { mutableStateOf(0) }
    var left by remember { mutableStateOf(secs) }
    var ok by remember { mutableStateOf(0) }
    var bad by remember { mutableStateOf(0) }
    var done by remember { mutableStateOf(false) }

    fun answer(correct: Boolean?) {
        if (done) return
        if (correct == true) { ok++; Sound.ok() } else { if (correct == false) bad++; Sound.bad() }
        if (round + 1 >= rounds) {
            done = true
            onDone(maxOf(0, ok * 10 - bad * 5))
        } else {
            round++
            left = secs
        }
    }

    LaunchedEffect(round) {
        left = secs
        while (left > 0) { delay(1000); left-- }
        answer(null)
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("${t("question")} ${round + 1}/$rounds   ⏱ $left ${t("sec")}   ✅ $ok")
        content(round) { answer(it) }
    }
}

// ---------- Математика ----------
private fun makeMath(): Question {
    val a = Random.nextInt(2, 20)
    val b = Random.nextInt(2, 20)
    val (txt, ans) = when (Random.nextInt(3)) {
        0 -> "$a + $b" to (a + b)
        1 -> "${a + b} − $b" to a
        else -> {
            val x = Random.nextInt(2, 10)
            val y = Random.nextInt(2, 10)
            "$x × $y" to (x * y)
        }
    }
    val opts = mutableSetOf(ans)
    while (opts.size < 3) opts.add(ans + Random.nextInt(-6, 7))
    val list = opts.toList().shuffled()
    return Question("$txt = ?", list.map { it.toString() }, list.indexOf(ans))
}

@Composable
fun MathGame(onDone: (Int) -> Unit) {
    TimedRounds(10, 5, onDone) { round, answer ->
        val q = remember(round) { makeMath() }
        Text(q.text, style = MaterialTheme.typography.headlineMedium)
        q.options.forEachIndexed { idx, o ->
            Button(onClick = { answer(idx == q.correct) }, modifier = Modifier.fillMaxWidth()) { Text(o) }
        }
    }
}

// ---------- Цвета (тест Струпа) ----------
private val INK = listOf(Color(0xFFE53935), Color(0xFF1E88E5), Color(0xFF43A047), Color(0xFFFDD835))
private val INK_KEYS = listOf("c_red", "c_blue", "c_green", "c_yellow")

@Composable
fun ColorsGame(onDone: (Int) -> Unit) {
    TimedRounds(10, 5, onDone) { round, answer ->
        val pair = remember(round) { Random.nextInt(4) to Random.nextInt(4) }
        Text(
            t(INK_KEYS[pair.first]),
            style = MaterialTheme.typography.displaySmall,
            color = INK[pair.second],
            fontWeight = FontWeight.Bold
        )
        INK_KEYS.forEachIndexed { idx, key ->
            Button(onClick = { answer(idx == pair.second) }, modifier = Modifier.fillMaxWidth()) { Text(t(key)) }
        }
    }
}

// ---------- Сравни ----------
@Composable
fun CompareGame(onDone: (Int) -> Unit) {
    TimedRounds(10, 4, onDone) { round, answer ->
        val g = remember(round) {
            var v = List(4) { Random.nextInt(2, 13) }
            while (v[0] * v[1] == v[2] * v[3]) v = List(4) { Random.nextInt(2, 13) }
            v
        }
        val lv = g[0] * g[1]
        val rv = g[2] * g[3]
        Text(t("cmp_q"))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { answer(lv > rv) }, modifier = Modifier.weight(1f).height(100.dp)) {
                Text("${g[0]} × ${g[1]}", style = MaterialTheme.typography.headlineSmall)
            }
            Button(onClick = { answer(rv > lv) }, modifier = Modifier.weight(1f).height(100.dp)) {
                Text("${g[2]} × ${g[3]}", style = MaterialTheme.typography.headlineSmall)
            }
        }
    }
}

// ---------- Найди лишнего ----------
private val ODD_SETS = listOf(
    listOf("😀" to "😃", "🙂" to "😊", "😺" to "😸"),
    listOf("🍎" to "🍅", "🍊" to "🍑", "🍇" to "🫐"),
    listOf("🐶" to "🐕", "🐱" to "🐈", "🐭" to "🐹"),
    listOf("🌕" to "🌝", "⭐" to "✨", "🔵" to "🔘"),
    listOf("❤️" to "🧡", "💙" to "💜", "💚" to "🤍")
)

@Composable
fun OddGame(onDone: (Int) -> Unit) {
    val rounds = 12
    TimedRounds(rounds, 5, onDone) { round, answer ->
        val stage = round / 3
        val gridSize = minOf(16, 9 + stage * 4)
        val cols = if (gridSize <= 9) 3 else 4
        val setup = remember(round) {
            val pair = ODD_SETS.random().random()
            Triple(pair, Random.nextInt(gridSize), Random.nextBoolean())
        }
        val pos = setup.second
        val main = if (setup.third) setup.first.first else setup.first.second
        val odd = if (setup.third) setup.first.second else setup.first.first
        for (r in 0 until (gridSize + cols - 1) / cols) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for (c in 0 until cols) {
                    val i = r * cols + c
                    if (i >= gridSize) { Spacer(Modifier.weight(1f)); continue }
                    Button(
                        onClick = { answer(i == pos) },
                        modifier = Modifier.weight(1f).height(58.dp),
                        contentPadding = PaddingValues(0.dp)
                    ) { Text(if (i == pos) odd else main, fontSize = 22.sp) }
                }
            }
        }
    }
}

// ---------- По порядку (размер растёт с каждым уровнем) ----------
@Composable
fun OrderGame(onDone: (Int) -> Unit) {
    var size by remember { mutableStateOf(9) }
    var nums by remember { mutableStateOf((1..9).shuffled()) }
    var next by remember { mutableStateOf(1) }
    var wrong by remember { mutableStateOf(0) }
    var cleared by remember { mutableStateOf(0) }
    var left by remember { mutableStateOf(60) }
    var done by remember { mutableStateOf(false) }
    val start = remember { System.currentTimeMillis() }

    fun nextLevel() {
        cleared++
        size = minOf(16, size + 3)
        nums = (1..size).shuffled()
        next = 1
    }

    fun finish() {
        if (done) return
        done = true
        val sec = ((System.currentTimeMillis() - start) / 1000).toInt()
        val bonus = maxOf(0, 60 - sec)
        onDone(maxOf(0, cleared * 60 + (next - 1) * 8 + bonus - wrong * 5))
    }

    LaunchedEffect(Unit) {
        while (left > 0) { delay(1000); left-- }
        finish()
    }

    val cols = if (size <= 9) 3 else 4
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("⏱ $left ${t("sec")}   ${t("level")} ${cleared + 1}   🔢 $next/$size   ❌ $wrong")
        for (r in 0 until (size + cols - 1) / cols) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (c in 0 until cols) {
                    val idx = r * cols + c
                    if (idx >= size) { Spacer(Modifier.weight(1f)); continue }
                    val n = nums[idx]
                    val got = n < next
                    Button(
                        onClick = {
                            if (n == next) {
                                next++; Sound.tap()
                                if (next > size) { if (size >= 16) finish() else nextLevel() }
                            } else { wrong++; Sound.bad() }
                        },
                        enabled = !got,
                        modifier = Modifier.weight(1f).height(60.dp),
                        contentPadding = PaddingValues(0.dp)
                    ) { Text(if (got) "✓" else "$n", fontSize = 20.sp) }
                }
            }
        }
    }
}
