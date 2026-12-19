package local.sudoku

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import kotlin.math.sin
import kotlin.random.Random

private val colors = listOf(
    Color(0xFFE53935), Color(0xFFFB8C00), Color(0xFFFDD835), Color(0xFF43A047),
    Color(0xFF1E88E5), Color(0xFF8E24AA), Color(0xFFD81B60),
)

private class Piece {
    val x = Random.nextFloat()
    val y0 = Random.nextFloat()
    val speed = Random.nextFloat() * 160 + 100 // dp/s
    val sway = Random.nextFloat() * 30 + 10 // dp
    val freq = Random.nextFloat() * 3 + 1
    val phase = Random.nextFloat() * 6.28f
    val spin = (Random.nextFloat() - 0.5f) * 720 // °/s
    val size = Random.nextFloat() * 8 + 8 // dp
    val color = colors.random()
}

/** Confettis qui tombent en boucle ; l'état animé n'est lu que pendant le dessin (pas de recomposition). */
@Composable
fun Confetti(modifier: Modifier = Modifier) {
    val pieces = remember { List(120) { Piece() } }
    var t by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        var prev = androidx.compose.runtime.withFrameNanos { it }
        while (true) {
            val now = androidx.compose.runtime.withFrameNanos { it }
            t += (now - prev) / 1e9f
            prev = now
        }
    }
    Canvas(modifier) {
        val margin = 30.dp.toPx()
        val span = size.height + 2 * margin
        for (p in pieces) {
            val y = (p.y0 * span + p.speed.dp.toPx() * t) % span - margin
            val x = p.x * size.width + sin(t * p.freq + p.phase) * p.sway.dp.toPx()
            val s = p.size.dp.toPx()
            rotate(p.spin * t + p.phase * 57f, Offset(x, y)) {
                drawRect(p.color, Offset(x - s / 2, y - s / 4), Size(s, s / 2))
            }
        }
    }
}
