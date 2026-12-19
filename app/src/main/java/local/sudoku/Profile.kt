package local.sudoku

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** SudoCoco n'a qu'un seul profil, celui de sa joueuse : pas de compte, pas de saisie. */
const val PROFILE_NAME = "Coco"

@Composable
fun Avatar(size: Dp, modifier: Modifier = Modifier) {
    Image(
        painterResource(R.drawable.coco_profil),
        contentDescription = "Photo de $PROFILE_NAME",
        modifier = modifier.size(size).clip(CircleShape).background(Color(0xFFFFE2B8))
            .border(3.dp, MaterialTheme.colorScheme.primary, CircleShape),
        contentScale = ContentScale.Crop,
    )
}
