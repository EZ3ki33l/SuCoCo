package local.sudoku

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.pow

/** Contrastes WCAG des couleurs réellement utilisées par l'appli, pour chaque thème : texte >= 4,5 ; traits >= 3. */
class ThemeContrastTest {
    private fun lin(c: Float) = if (c <= 0.04045f) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
    private fun lum(c: Color) = 0.2126 * lin(c.red) + 0.7152 * lin(c.green) + 0.0722 * lin(c.blue)
    private fun ratio(a: Color, b: Color) = (maxOf(lum(a), lum(b)) + 0.05) / (minOf(lum(a), lum(b)) + 0.05)

    @Test fun `tous les themes respectent les contrastes`() {
        val fails = mutableListOf<String>()
        fun check(theme: AppTheme, label: String, fg: Color, bg: Color, min: Double = 4.5) {
            val r = ratio(fg, bg)
            if (r < min) fails += "${theme.label} : $label = %.2f (min $min)".format(r)
        }
        for (t in AppTheme.entries) {
            val c = t.scheme
            val cells = mapOf("fond" to c.surface, "case choisie" to c.primaryContainer, "même chiffre" to c.tertiaryContainer, "ligne/colonne" to c.surfaceVariant)
            for ((bgName, bg) in cells) {
                check(t, "chiffre donné sur $bgName", c.onSurface, bg)
                check(t, "chiffre posé sur $bgName", c.tertiary, bg)
                check(t, "chiffre faux sur $bgName", c.error, bg)
                check(t, "notes sur $bgName", c.onSurfaceVariant, bg)
            }
            check(t, "texte sur le fond de la page", c.onBackground, c.background)
            check(t, "bouton contour / texte sur le fond", c.primary, c.background)
            check(t, "contour des boutons sur le fond", c.outlineVariant, c.background, 3.0)
            check(t, "anneau du thème actif sur le fond", c.primary, c.background, 3.0)
            check(t, "trait fin sur case choisie", c.outline, c.primaryContainer, 3.0)
            check(t, "bouton plein", c.onPrimary, c.primary)
            check(t, "bouton secondaire", c.onSecondaryContainer, c.secondaryContainer)
            check(t, "texte courant", c.onSurface, c.surface)
            check(t, "fenêtre : titre", c.onSurface, c.surfaceContainerHigh)
            check(t, "fenêtre : texte", c.onSurfaceVariant, c.surfaceContainerHigh)
            check(t, "fenêtre : boutons", c.primary, c.surfaceContainerHigh)
            check(t, "trait fin de la grille", c.outline, c.surface, 3.0)
            check(t, "trait fin sur ligne/colonne", c.outline, c.surfaceVariant, 3.0)
            check(t, "bouton sur contour : texte", c.onSecondaryContainer, c.secondaryContainer)
            check(t, "bouton classement / indice", c.onTertiaryContainer, c.tertiaryContainer)
            check(t, "touches : chiffre sur carte", c.primary, c.surfaceContainerHigh)
            check(t, "touches : contour sur carte", c.outlineVariant, c.surfaceContainerHigh, 3.0)
            check(t, "cartes : texte", c.onSurface, c.surfaceContainerHigh)
            check(t, "cartes : texte secondaire", c.onSurfaceVariant, c.surfaceContainerHigh)
            check(t, "trait épais de la grille", c.onSurface, c.surface, 3.0)
        }
        // Chiffres posés et chiffres donnés doivent se distinguer à l'œil, pas seulement par la graisse du trait.
        for (t in AppTheme.entries) {
            val a = t.scheme.tertiary; val b = t.scheme.onSurface
            val d = Math.sqrt((((a.red - b.red) * 255).toDouble()).pow(2) + (((a.green - b.green) * 255).toDouble()).pow(2) + (((a.blue - b.blue) * 255).toDouble()).pow(2))
            if (d < 60) fails += "${t.label} : chiffre posé trop proche du chiffre donné (écart %.0f, min 60)".format(d)
        }
        assertTrue("Contrastes insuffisants :\n" + fails.joinToString("\n"), fails.isEmpty())
    }
}
