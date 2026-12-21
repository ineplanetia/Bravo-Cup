package kz.bravocup.app

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateColorAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private val PALETTES = listOf(
    listOf(Color(0xFF7C4DFF), Color(0xFFFF4081), Color(0xFF00E5FF), Color(0xFFFFC857)),
    listOf(Color(0xFF00BFA5), Color(0xFF2979FF), Color(0xFF69F0AE), Color(0xFF00E5FF)),
    listOf(Color(0xFFFF6E40), Color(0xFFFFAB40), Color(0xFFFF4081), Color(0xFFE040FB)),
    listOf(Color(0xFF3D5AFE), Color(0xFF651FFF), Color(0xFF18FFFF), Color(0xFF64FFDA)),
    listOf(Color(0xFF76FF03), Color(0xFF00C853), Color(0xFFFFEA00), Color(0xFF00B8D4)),
    listOf(Color(0xFFD500F9), Color(0xFFFF5252), Color(0xFFFFD740), Color(0xFF448AFF))
)

// Живой фон: цветные круги плывут по экрану, а цвета плавно меняются со временем.
// При входе в игру палитра меняется на новую.
@Composable
fun AnimatedBackground(inGame: Boolean = false) {
    var idx by remember { mutableStateOf(Random.nextInt(PALETTES.size)) }
    LaunchedEffect(Unit) { while (true) { delay(40_000); idx = (idx + 1) % PALETTES.size } }
    LaunchedEffect(inGame) { if (inGame) idx = (idx + 1 + Random.nextInt(PALETTES.size - 1)) % PALETTES.size }
    val pal = PALETTES[idx]
    val c0 by animateColorAsState(pal[0], tween(9000), label = "c0")
    val c1 by animateColorAsState(pal[1], tween(9000), label = "c1")
    val c2 by animateColorAsState(pal[2], tween(9000), label = "c2")
    val c3 by animateColorAsState(pal[3], tween(9000), label = "c3")

    val tr = rememberInfiniteTransition(label = "bg")
    val p by tr.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(24000, easing = LinearEasing)),
        label = "p"
    )
    val base = MaterialTheme.colorScheme.background
    val cols = listOf(c0, c1, c2, c3)
    Canvas(Modifier.fillMaxSize()) {
        drawRect(base)
        for (i in 0 until 7) {
            val a = (p + i / 7f) * 2f * PI.toFloat()
            val cx = size.width * (0.5f + 0.45f * sin(a * (1 + i % 3) + i))
            val cy = size.height * (0.5f + 0.45f * cos(a * (1 + (i + 1) % 2) + i * 2))
            drawCircle(
                color = cols[i % 4].copy(alpha = 0.16f),
                radius = size.minDimension * (0.18f + 0.05f * (i % 3)),
                center = Offset(cx, cy)
            )
        }
    }
}
