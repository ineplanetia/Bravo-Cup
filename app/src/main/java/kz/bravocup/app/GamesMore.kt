package kz.bravocup.app

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random

// ---------- Реакция ----------
@Composable
fun ReactionGame(onDone: (Int) -> Unit) {
    var round by remember { mutableStateOf(0) }
    var phase by remember { mutableStateOf(0) } // 0 ждём, 1 жми, 2 результат
    var startAt by remember { mutableStateOf(0L) }
    var total by remember { mutableStateOf(0) }
    var lastMs by remember { mutableStateOf(0) }

    LaunchedEffect(round) {
        phase = 0
        delay(Random.nextLong(1500, 4000))
        if (phase == 0) { startAt = System.currentTimeMillis(); phase = 1; Sound.click() }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("${t("level")} ${round + 1}/3")
        if (phase == 2) {
            Text(
                if (lastMs < 0) t("r_early") else "$lastMs ms",
                style = MaterialTheme.typography.headlineMedium
            )
            Button(onClick = { if (round >= 2) onDone(total) else round++ }, modifier = Modifier.fillMaxWidth()) {
                Text(t("r_next"))
            }
        } else {
            Button(
                onClick = {
                    if (phase == 1) {
                        val ms = (System.currentTimeMillis() - startAt).toInt()
                        lastMs = ms
                        total += maxOf(0, 1000 - ms)
                        Sound.ok()
                    } else {
                        lastMs = -1
                        Sound.bad()
                    }
                    phase = 2
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (phase == 1) Color(0xFF43A047) else Color(0xFFE53935)
                ),
                modifier = Modifier.fillMaxWidth().height(200.dp)
            ) {
                Text(if (phase == 1) t("r_go") else t("r_wait"), style = MaterialTheme.typography.headlineMedium)
            }
        }
    }
}

// ---------- Найди пару ----------
private val EMO = listOf("🍎", "🚀", "⚽", "🎸", "🐱", "🌙")

@Composable
fun PairsGame(onDone: (Int) -> Unit) {
    val cards = remember { (EMO + EMO).shuffled() }
    var open by remember { mutableStateOf(listOf<Int>()) }
    var matched by remember { mutableStateOf(setOf<Int>()) }
    var moves by remember { mutableStateOf(0) }
    val start = remember { System.currentTimeMillis() }
    val scope = rememberCoroutineScope()

    fun tapCard(i: Int) {
        if (open.size >= 2 || i in open || i in matched) return
        Sound.tap()
        val now = open + i
        open = now
        if (now.size == 2) {
            moves++
            if (cards[now[0]] == cards[now[1]]) {
                matched = matched + now
                open = emptyList()
                Sound.ok()
                if (matched.size == cards.size) {
                    val sec = ((System.currentTimeMillis() - start) / 1000).toInt()
                    onDone(maxOf(0, 400 - moves * 15 - sec * 2))
                }
            } else {
                scope.launch { delay(700); open = emptyList() }
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("🃏 $moves")
        for (r in 0 until 4) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (c in 0 until 3) {
                    val i = r * 3 + c
                    val shown = i in open || i in matched
                    Button(
                        onClick = { tapCard(i) },
                        modifier = Modifier.weight(1f).height(72.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (i in matched) Color(0xFF43A047) else MaterialTheme.colorScheme.primary
                        )
                    ) { Text(if (shown) cards[i] else "❓", style = MaterialTheme.typography.headlineSmall) }
                }
            }
        }
    }
}
