package local.sudoku

import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight

/** Fredoka (licence OFL, design/fonts) : lettres rondes et joufflues, dans l'esprit chibi. Un seul fichier variable pour toutes les graisses. */
@OptIn(ExperimentalTextApi::class)
val ChibiFont = FontFamily(
    listOf(400, 500, 600, 700).map { w ->
        Font(R.font.fredoka, FontWeight(w), variationSettings = FontVariation.Settings(FontVariation.weight(w)))
    },
)

/** Les styles de Material gardent leurs tailles, seule la police change. */
val ChibiTypography: Typography = Typography().let {
    it.copy(
        displayLarge = it.displayLarge.copy(fontFamily = ChibiFont), displayMedium = it.displayMedium.copy(fontFamily = ChibiFont),
        displaySmall = it.displaySmall.copy(fontFamily = ChibiFont), headlineLarge = it.headlineLarge.copy(fontFamily = ChibiFont),
        headlineMedium = it.headlineMedium.copy(fontFamily = ChibiFont), headlineSmall = it.headlineSmall.copy(fontFamily = ChibiFont),
        titleLarge = it.titleLarge.copy(fontFamily = ChibiFont), titleMedium = it.titleMedium.copy(fontFamily = ChibiFont),
        titleSmall = it.titleSmall.copy(fontFamily = ChibiFont), bodyLarge = it.bodyLarge.copy(fontFamily = ChibiFont),
        bodyMedium = it.bodyMedium.copy(fontFamily = ChibiFont), bodySmall = it.bodySmall.copy(fontFamily = ChibiFont),
        labelLarge = it.labelLarge.copy(fontFamily = ChibiFont), labelMedium = it.labelMedium.copy(fontFamily = ChibiFont),
        labelSmall = it.labelSmall.copy(fontFamily = ChibiFont),
    )
}
