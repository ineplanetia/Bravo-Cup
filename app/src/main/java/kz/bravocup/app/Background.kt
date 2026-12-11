package kz.bravocup.app

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// Живой фон: цветные круги медленно плывут по экрану
@Composable
fun AnimatedBackground() {
    val tr = rememberInfiniteTransition(label = "bg")
    val p by tr.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(24000, easing = LinearEasing)),
        label = "p"
    )
    val base = MaterialTheme.colorScheme.background
    val cols = listOf(Color(0xFF7C4DFF), Color(0xFFFF4081), Color(0xFF00E5FF), Color(0xFFFFC857))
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
