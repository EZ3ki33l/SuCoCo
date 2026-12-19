package local.sudoku

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.cos
import kotlin.math.sin

/*
 * Le kit « chibi » : tout est joufflu et en relief (boutons qui s'enfoncent, cartes autocollant, paillettes).
 * Aucune couleur n'est propre à ce fichier : tout vient du thème actif, donc Clair, Couleurs et Sombre gardent leur identité.
 */

private fun Color.deeper(f: Float = 0.3f) = lerp(this, Color.Black, f)

val ChibiRadius = 22.dp

/** Bouton « bonbon » : face colorée + tranche plus foncée dessous ; la face s'enfonce quand on appuie. */
@Composable
fun ChibiButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    container: Color = MaterialTheme.colorScheme.primary,
    content: Color = MaterialTheme.colorScheme.onPrimary,
    shape: Shape = RoundedCornerShape(ChibiRadius),
    minHeight: Dp = 52.dp,
    padding: PaddingValues = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
    border: Color? = null,
    label: String? = null,
    body: @Composable RowScope.() -> Unit,
) {
    val lip = 5.dp
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val dy by animateDpAsState(if (pressed && enabled) lip else 0.dp, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium), label = "press")
    Box(modifier.alpha(if (enabled) 1f else 0.45f).padding(bottom = lip), propagateMinConstraints = true) {
        Box(Modifier.matchParentSize().offset(y = lip).background(container.deeper(), shape))
        Box(
            Modifier.offset(y = dy).clip(shape).background(container)
                .then(if (border != null) Modifier.border(2.dp, border, shape) else Modifier)
                .clickable(src, null, enabled, label, Role.Button, onClick)
                .defaultMinSize(minHeight = minHeight - lip).padding(padding),
            contentAlignment = Alignment.Center,
        ) {
            CompositionLocalProvider(LocalContentColor provides content) {
                ProvideTextStyle(MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, fontSize = 18.sp)) {
                    Row(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically, content = body)
                }
            }
        }
    }
}

/** Carte « autocollant » : fond clair, contour franc, ombre pleine décalée vers le bas. */
@Composable
fun ChibiCard(modifier: Modifier = Modifier, radius: Dp = 28.dp, content: @Composable () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(radius)
    Box(
        modifier.padding(bottom = 6.dp)
            .drawBehind {
                drawRoundRect(cs.onBackground.copy(alpha = 0.22f), Offset(0f, 6.dp.toPx()), size, CornerRadius(radius.toPx()))
            }
            .clip(shape).background(cs.surfaceContainerHigh).border(2.5.dp, cs.outlineVariant, shape),
        propagateMinConstraints = true,
    ) { content() }
}

/** Petite pastille d'info (score, erreurs, chrono…). */
@Composable
fun ChibiChip(modifier: Modifier = Modifier, container: Color = MaterialTheme.colorScheme.surfaceContainerHigh, content: Color = MaterialTheme.colorScheme.onSurface, body: @Composable RowScope.() -> Unit) {
    val shape = RoundedCornerShape(50)
    Row(
        modifier.clip(shape).background(container).border(2.dp, MaterialTheme.colorScheme.outlineVariant, shape).padding(horizontal = 14.dp, vertical = 6.dp),
        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CompositionLocalProvider(LocalContentColor provides content) {
            ProvideTextStyle(MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, fontSize = 16.sp), content = { body() })
        }
    }
}

/** Fenêtre de confirmation aux couleurs du thème : emoji en tête, bouton principal « bonbon », choix de repli en texte. */
@Composable
fun ChibiDialog(emoji: String, title: String, text: String, confirm: String, onConfirm: () -> Unit, dismiss: String, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(32.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        icon = { Text(emoji, fontSize = 40.sp) },
        title = { Text(title, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center) },
        text = { Text(text, textAlign = TextAlign.Center) },
        confirmButton = { ChibiButton(onConfirm, minHeight = 48.dp) { Text(confirm) } },
        dismissButton = { TextButton(onDismiss) { Text(dismiss, fontWeight = FontWeight.Bold) } },
    )
}

private fun DrawScope.sparkle(c: Offset, r: Float, color: Color) {
    // Étoile à quatre branches aux flancs creux, la « paillette » des mangas.
    val p = Path()
    for (k in 0 until 8) {
        val a = k * Math.PI / 4 - Math.PI / 2
        val rad = if (k % 2 == 0) r else r * 0.32f
        val x = c.x + (rad * cos(a)).toFloat(); val y = c.y + (rad * sin(a)).toFloat()
        if (k == 0) p.moveTo(x, y) else p.lineTo(x, y)
    }
    p.close()
    drawPath(p, color)
}

/** Fond des écrans : bulles pastel et paillettes dispersées, toutes aux couleurs du thème, très discrètes pour ne pas gêner la lecture. */
@Composable
fun ChibiBackdrop(modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    val tint = listOf(cs.primaryContainer, cs.secondaryContainer, cs.tertiaryContainer)
    val twinkle by rememberInfiniteTransition(label = "twinkle").animateFloat(
        0.55f, 1f, infiniteRepeatable(tween(2200), RepeatMode.Reverse), label = "t",
    )
    Canvas(modifier.fillMaxSize()) {
        val w = size.width; val h = size.height
        // (x, y, rayon) en fractions de la largeur ; positions fixes pour que le fond ne « saute » pas d'un écran à l'autre.
        val bubbles = listOf(Triple(0.08f, 0.10f, 0.20f), Triple(0.95f, 0.30f, 0.16f), Triple(0.05f, 0.62f, 0.14f), Triple(0.92f, 0.90f, 0.24f), Triple(0.40f, 1.0f, 0.12f))
        bubbles.forEachIndexed { i, (x, y, r) -> drawCircle(tint[i % 3].copy(alpha = 0.32f), r * w, Offset(x * w, y * h)) }
        val stars = listOf(Triple(0.86f, 0.06f, 14f), Triple(0.14f, 0.30f, 10f), Triple(0.90f, 0.52f, 12f), Triple(0.10f, 0.80f, 15f), Triple(0.78f, 0.96f, 9f), Triple(0.50f, 0.03f, 8f))
        stars.forEachIndexed { i, (x, y, r) ->
            sparkle(Offset(x * w, y * h), r.dp.toPx() * (if (i % 2 == 0) twinkle else 1.55f - twinkle), cs.onBackground.copy(alpha = 0.28f))
        }
    }
}
