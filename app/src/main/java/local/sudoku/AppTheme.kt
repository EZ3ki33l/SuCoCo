package local.sudoku

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

/**
 * Les trois thèmes. Les couleurs de départ servent aux fonds et aux boutons ; quand elles étaient trop claires ou
 * trop pâles pour du texte (rose, sarcelle, or, orange, turquoise), le texte utilise une version assombrie ou éclaircie.
 * Les contrastes sont vérifiés par ThemeContrastTest : toute nouvelle couleur doit le passer.
 *
 * Rôles dans la grille : fond = surface, case choisie = primaryContainer, même chiffre = tertiaryContainer,
 * ligne/colonne/bloc = surfaceVariant ; chiffres posés = tertiary, chiffres faux = error, notes = onSurfaceVariant.
 */
enum class AppTheme(val label: String, val scheme: ColorScheme) {
    /** Crème, rose #FF78AC (boutons), sarcelle #A8D5E3 (case choisie) ; accents sarcelle foncé pour rester lisibles. */
    CLAIR(
        "Clair",
        lightColorScheme(
            primary = Color(0xFF155B70), onPrimary = Color.White,
            primaryContainer = Color(0xFFA8D5E3), onPrimaryContainer = Color(0xFF1F1A24),
            secondary = Color(0xFF155B70), onSecondary = Color.White,
            secondaryContainer = Color(0xFFFF78AC), onSecondaryContainer = Color(0xFF2B0F1D),
            tertiary = Color(0xFF155B70), onTertiary = Color.White,
            tertiaryContainer = Color(0xFFFFC9DF), onTertiaryContainer = Color(0xFF1F1A24),
            error = Color(0xFFA5151B), onError = Color.White,
            background = Color(0xFFF2F0EA), onBackground = Color(0xFF1F1A24),
            surface = Color(0xFFF2F0EA), onSurface = Color(0xFF1F1A24),
            surfaceVariant = Color(0xFFDDEBEE), onSurfaceVariant = Color(0xFF4A4350),
            outline = Color(0xFF6F6776), outlineVariant = Color(0xFF6F6776), // contour des boutons = outlineVariant
            surfaceContainerHigh = Color(0xFFFBF9F4),
        ),
    ),

    /**
     * Fond rose #FDA1A2, grille crème, boutons cassis #1D1842 et rouge foncé #8E0D3C, case choisie orangée (orange #EF3B33 éclairci).
     * Très différent du thème Clair : c'est la page qui est rose, pas la grille.
     */
    COULEURS(
        "Couleurs",
        lightColorScheme(
            primary = Color(0xFF8E0D3C), onPrimary = Color.White,
            primaryContainer = Color(0xFFFFB38A), onPrimaryContainer = Color(0xFF1D1842),
            secondary = Color(0xFF8E0D3C), onSecondary = Color.White,
            secondaryContainer = Color(0xFF1D1842), onSecondaryContainer = Color(0xFFFDA1A2),
            tertiary = Color(0xFF00594F), onTertiary = Color.White, // sarcelle : teinte nette face au bleu nuit des chiffres donnés
            tertiaryContainer = Color(0xFFFFD0D0), onTertiaryContainer = Color(0xFF1D1842),
            error = Color(0xFF8C1010), onError = Color.White,
            background = Color(0xFFFDA1A2), onBackground = Color(0xFF1D1842),
            surface = Color(0xFFFFF4F0), onSurface = Color(0xFF1D1842),
            surfaceVariant = Color(0xFFFFE3DA), onSurfaceVariant = Color(0xFF4A3F63),
            outline = Color(0xFF6B4A58), outlineVariant = Color(0xFF8E0D3C),
            surfaceContainerHigh = Color(0xFFFFF4F0),
        ),
    ),

    /** Bleu marine #0A1828 (fond), or #BFA181 (boutons, texte), turquoise #178582 assombri (boutons secondaires). */
    SOMBRE(
        "Sombre",
        darkColorScheme(
            primary = Color(0xFFBFA181), onPrimary = Color(0xFF0A1828),
            primaryContainer = Color(0xFF0E4A49), onPrimaryContainer = Color(0xFFF3EDE0),
            secondary = Color(0xFFBFA181), onSecondary = Color(0xFF0A1828),
            secondaryContainer = Color(0xFF127270), onSecondaryContainer = Color.White,
            tertiary = Color(0xFFD8C09B), onTertiary = Color(0xFF0A1828),
            tertiaryContainer = Color(0xFF15405A), onTertiaryContainer = Color(0xFFF3EDE0),
            error = Color(0xFFFF9E96), onError = Color(0xFF0A1828),
            background = Color(0xFF0A1828), onBackground = Color(0xFFF3EDE0),
            surface = Color(0xFF0A1828), onSurface = Color(0xFFF3EDE0),
            surfaceVariant = Color(0xFF12263B), onSurfaceVariant = Color(0xFFB9B3A6),
            outline = Color(0xFF8798A8), outlineVariant = Color(0xFF8798A8),
            surfaceContainerHigh = Color(0xFF12263B),
        ),
    ),
}
