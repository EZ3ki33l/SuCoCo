package local.sudoku

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.animateFloat
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.text.DateFormat
import java.text.NumberFormat
import java.util.Date
import java.util.Locale

// L'interface est en français quelle que soit la langue du téléphone : dates et nombres aussi.
private fun fmt(n: Int): String = NumberFormat.getIntegerInstance(Locale.FRANCE).format(n)
private fun plural(n: Int, word: String) = "$n $word${if (n > 1) "s" else ""}"
private fun fmtTime(s: Int) = "%02d:%02d".format(s / 60, s % 60)

private val DifficultyEmoji = mapOf(Difficulty.FACILE to "🌱", Difficulty.MOYEN to "🌸", Difficulty.DIFFICILE to "🔥", Difficulty.EXPERT to "🧠", Difficulty.IMPOSSIBLE to "👻")

/** Comme SpaceEvenly, mais avec au moins 8 dp entre deux blocs : sur un écran court, la page défile au lieu d'entasser les blocs. */
private val EvenlyAtLeast = object : Arrangement.Vertical {
    override val spacing = 8.dp
    override fun Density.arrange(totalSize: Int, sizes: IntArray, outPositions: IntArray) {
        val gap = maxOf(8.dp.roundToPx(), (totalSize - sizes.sum()) / (sizes.size + 1))
        var y = if (totalSize - sizes.sum() > 8.dp.roundToPx() * (sizes.size + 1)) gap else 0
        for (i in sizes.indices) { outPositions[i] = y; y += sizes[i] + gap }
    }
}

/** Largeur maximale du contenu : sur tablette, la page reste une colonne centrée et lisible. */
private val ContentWidth = 560.dp

/** Page secondaire (classement, règles, réglages) : colonne centrée de largeur limitée, marges de sécurité comprises. */
@Composable
private fun Page(content: @Composable ColumnScope.() -> Unit) {
    Box(Modifier.fillMaxSize().safeDrawingPadding(), contentAlignment = Alignment.TopCenter) {
        Column(Modifier.widthIn(max = 640.dp).fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp), content = content)
    }
}

@Composable
fun HomeScreen(vm: GameViewModel) {
    // Lancement différé tant que l'on n'a pas confirmé l'abandon de la partie sauvegardée.
    var pending by remember { mutableStateOf<(() -> Unit)?>(null) }
    val start: (() -> Unit) -> Unit = { go -> if (vm.saved != null) pending = go else go() }
    pending?.let { go ->
        ChibiDialog(
            "🙈", "Abandonner la partie en cours ?", "La partie sauvegardée sera perdue.",
            "Nouvelle partie", { pending = null; go() }, "Garder l'ancienne", { pending = null },
        )
    }
    // Trois mises en page : paysage (tablette) en deux colonnes ; portrait court (petit téléphone) ; portrait courant, qui s'élargit sur tablette.
    BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding()) {
        val landscape = maxWidth > maxHeight
        val short = maxHeight < 660.dp
        val tablet = maxWidth >= 600.dp
        val tight = maxHeight < 500.dp
        if (landscape) {
            Row(Modifier.fillMaxSize().padding(24.dp), horizontalArrangement = Arrangement.spacedBy(32.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f).widthIn(max = ContentWidth).fillMaxHeight().verticalScroll(rememberScrollState()), Arrangement.spacedBy(14.dp, Alignment.CenterVertically), Alignment.CenterHorizontally) {
                    HomeHero(small = tight, avatar = if (tight) 72.dp else 120.dp)
                    ResumeButton(vm)
                    if (tight) LinksRow(vm)
                }
                Column(Modifier.weight(1f).widthIn(max = ContentWidth).fillMaxHeight().verticalScroll(rememberScrollState()), Arrangement.spacedBy(14.dp, Alignment.CenterVertically), Alignment.CenterHorizontally) {
                    LevelCard(vm, start, if (tight) 52.dp else 56.dp)
                    if (!tight) LinksRow(vm)
                }
            }
        } else {
            Column(
                Modifier.align(Alignment.TopCenter).widthIn(max = ContentWidth).fillMaxWidth().heightIn(min = maxHeight).verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = if (short) 8.dp else 16.dp),
                // Sur tablette, les blocs restent groupés au centre au lieu de s'éparpiller sur toute la hauteur.
                verticalArrangement = if (tablet) Arrangement.spacedBy(28.dp, Alignment.CenterVertically) else EvenlyAtLeast,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                HomeHero(small = short, avatar = if (short) 72.dp else if (tablet) 140.dp else 112.dp, titleSize = if (tablet) 56.sp else 46.sp)
                ResumeButton(vm)
                LevelCard(vm, start, if (short) 52.dp else 60.dp)
                LinksRow(vm)
            }
        }
    }
}

/** Coco et le titre. Coco flotte doucement : le seul mouvement permanent de l'écran. */
@Composable
private fun HomeHero(small: Boolean, avatar: Dp, titleSize: TextUnit = 46.sp) {
    val bob by rememberInfiniteTransition(label = "bob").animateFloat(
        -5f, 5f, infiniteRepeatable(tween(1600, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "bob",
    )
    val face: @Composable () -> Unit = {
        Box(contentAlignment = Alignment.Center) {
            Avatar(avatar, Modifier.offset(y = bob.dp))
            Text("✨", Modifier.align(Alignment.TopEnd).offset(x = 12.dp, y = (-4).dp), fontSize = 26.sp)
            Text("💖", Modifier.align(Alignment.BottomStart).offset(x = (-10).dp, y = 4.dp), fontSize = 20.sp)
        }
    }
    val hello: @Composable () -> Unit = { Text("Bonjour $PROFILE_NAME !", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) }
    if (small) {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
            face()
            Column(horizontalAlignment = Alignment.CenterHorizontally) { ChibiTitle("SudoCoco", fontSize = 38.sp); hello() }
        }
    } else {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            face(); ChibiTitle("SudoCoco", fontSize = titleSize); hello()
        }
    }
}

@Composable
private fun ResumeButton(vm: GameViewModel) {
    vm.saved?.let { g ->
        ChibiButton(vm::resume, Modifier.fillMaxWidth(), enabled = !vm.generating, minHeight = 56.dp) {
            Text("▶")
            Text("Reprendre · ${g.difficulty.label}" + if (g.relaxed) "" else " · ${fmtTime(g.seconds)}", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** Les cinq niveaux, deux par ligne (le dernier prend toute la largeur). */
@Composable
private fun LevelCard(vm: GameViewModel, start: (() -> Unit) -> Unit, key: Dp) {
    val cs = MaterialTheme.colorScheme
    ChibiCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Nouvelle partie", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                if (vm.generating) {
                    CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 3.dp)
                    Text("Préparation de la grille…")
                }
            }
            for (row in Difficulty.entries.chunked(2)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    for (d in row) ChibiButton(
                        onClick = { start { vm.play(d) } },
                        modifier = Modifier.weight(1f),
                        enabled = !vm.generating,
                        container = cs.secondaryContainer, content = cs.onSecondaryContainer,
                        minHeight = key, padding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("${DifficultyEmoji.getValue(d)} ${d.label}", fontSize = 17.sp, maxLines = 1)
                            Text("×${d.multiplier}", fontSize = 14.sp)
                        }
                    }
                }
            }
        }
    }
}

/** Les écrans secondaires : un seul rang de trois boutons, pour que l'accueil reste aéré. */
@Composable
private fun LinksRow(vm: GameViewModel) {
    val cs = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Action("🏆", "Classement", vm::showLeaderboard, Modifier.weight(1f), 60.dp, cs.tertiaryContainer, cs.onTertiaryContainer)
        Action("📖", "Règles", vm::showRules, Modifier.weight(1f), 60.dp, cs.tertiaryContainer, cs.onTertiaryContainer)
        Action("⚙️", "Réglages", vm::showSettings, Modifier.weight(1f), 60.dp, cs.tertiaryContainer, cs.onTertiaryContainer)
    }
}

@Composable
fun SettingsScreen(vm: GameViewModel) = Page {
    ChibiCard(Modifier.fillMaxWidth()) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Avatar(56.dp)
            Text("Réglages", Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text("⚙️", fontSize = 30.sp)
        }
    }
    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SettingRow("🍃", "Sans chrono", "Pas de temps, mais la partie n'entre pas au classement. S'applique aux nouvelles parties.", vm.relaxedNext, vm::chooseRelaxed)
        SettingRow("📳", "Vibrations", "Une petite vibration à chaque erreur et à la victoire.", vm.vibrate, vm::chooseVibrate)
        ChibiCard(Modifier.fillMaxWidth(), radius = 24.dp) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("🎨 Thème", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    for (t in AppTheme.entries) ThemeChoice(t, selected = vm.theme == t, size = 48.dp) { vm.chooseTheme(t) }
                }
            }
        }
    }
    ChibiButton(vm::goHome, Modifier.fillMaxWidth()) { Text("←"); Text("Retour") }
}

/** Une ligne de réglage : intitulé, explication, interrupteur ; toute la ligne est cliquable. */
@Composable
private fun SettingRow(emoji: String, title: String, text: String, on: Boolean, onChange: (Boolean) -> Unit) {
    ChibiCard(Modifier.fillMaxWidth(), radius = 24.dp) {
        Row(
            Modifier.toggleable(on, role = Role.Switch, onValueChange = onChange).padding(14.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("$emoji $title", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(text, fontSize = 14.sp)
            }
            Switch(checked = on, onCheckedChange = null)
        }
    }
}

/** Pastille du thème (fond, bouton secondaire, bouton principal) et son nom ; un anneau marque le thème actif. */
@Composable
private fun ThemeChoice(t: AppTheme, selected: Boolean, size: Dp, onClick: () -> Unit) {
    val c = t.scheme
    val swatch = Brush.horizontalGradient(
        0f to c.background, 0.34f to c.background,
        0.34f to c.secondaryContainer, 0.67f to c.secondaryContainer,
        0.67f to c.primary, 1f to c.primary,
    )
    Column(
        Modifier.selectable(selected, role = Role.RadioButton, onClick = onClick).padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Box(
            Modifier.size(size).clip(CircleShape).background(swatch)
                .border(if (selected) 4.dp else 1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline, CircleShape),
        )
        Text(if (selected) "✓ ${t.label}" else t.label, fontSize = 14.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal)
    }
}

@Composable
fun LeaderboardScreen(vm: GameViewModel) {
    val cs = MaterialTheme.colorScheme
    val date = remember { DateFormat.getDateInstance(DateFormat.SHORT, Locale.FRANCE) }
    var level by remember { mutableStateOf(vm.last?.difficulty ?: Difficulty.FACILE) }
    val top = vm.top.filter { it.difficulty == level }.sortedByDescending { it.score }
    Page {
        ChibiCard(Modifier.fillMaxWidth()) {
            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Avatar(56.dp)
                Text("Les records de $PROFILE_NAME", Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text("🏆", fontSize = 30.sp)
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            for (d in Difficulty.entries) ChibiButton(
                { level = d }, Modifier.weight(1f),
                container = if (d == level) cs.primary else cs.surfaceContainerHigh,
                content = if (d == level) cs.onPrimary else cs.onSurface,
                border = if (d == level) null else cs.outlineVariant,
                minHeight = 56.dp, padding = PaddingValues(1.dp),
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(DifficultyEmoji.getValue(d), fontSize = 20.sp)
                    Text(d.label, fontSize = 11.sp, maxLines = 1)
                }
            }
        }
        if (top.isEmpty()) {
            Column(Modifier.weight(1f).fillMaxWidth(), Arrangement.spacedBy(8.dp, Alignment.CenterVertically), Alignment.CenterHorizontally) {
                Text("🌟", fontSize = 56.sp)
                Text("Aucun score en ${level.label}.", style = MaterialTheme.typography.titleMedium)
                Text("Termine une grille pour entrer au classement !", textAlign = TextAlign.Center)
            }
        } else {
            LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                itemsIndexed(top) { i, e ->
                    // Le podium (1-3) a sa médaille ; les autres un numéro.
                    ChibiCard(Modifier.fillMaxWidth(), radius = 20.dp) {
                        Row(Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(listOf("🥇", "🥈", "🥉").getOrNull(i) ?: "#${i + 1}", Modifier.width(44.dp), fontSize = if (i < 3) 28.sp else 18.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                            Column(Modifier.weight(1f)) {
                                Text(fmt(e.score), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = cs.primary)
                                // Les scores d'avant l'enregistrement du détail n'ont pas de temps.
                                if (e.seconds > 0) Text("⏱ ${fmtTime(e.seconds)} · 💔 ${e.errors} · 💡 ${e.hints}", fontSize = 14.sp)
                            }
                            Text(date.format(Date(e.date)), color = cs.onSurfaceVariant)
                        }
                    }
                }
            }
        }
        ChibiButton(vm::goHome, Modifier.fillMaxWidth()) { Text("←"); Text("Retour") }
    }
}

/** Ce que chaque niveau change, déduit de [Difficulty] pour que l'écran ne mente jamais. */
private fun Difficulty.rules(): List<String> = buildList {
    add(when {
        showErrors -> "Un chiffre faux devient rouge tout de suite."
        maxHints == 0 -> "Les erreurs ne sont jamais signalées : à toi de vérifier."
        else -> "Les erreurs ne se voient pas : utilise 🔍 Vérifier."
    })
    lives?.let { add("$it vies : chaque chiffre faux en coûte une, sans que la case fautive soit signalée. À la ${it}e, la partie est perdue.") }
    add(when (maxHints) {
        null -> "Indices illimités (${fmt(hintCost * multiplier)} points chacun)."
        0 -> "Aucun indice."
        else -> "${plural(maxHints, "indice")} au maximum (${fmt(hintCost * multiplier)} points chacun)."
    })
    if (autoNotes) add("Bouton ✨ Auto : remplit les notes à ta place.")
    if (conflicts) add("Un chiffre répété dans une ligne, une colonne ou un bloc est surligné.")
}

private fun Difficulty.tagline() = when (this) {
    Difficulty.FACILE -> "Pour s'échauffer : la logique de base suffit."
    Difficulty.MOYEN -> "Moins de chiffres au départ."
    Difficulty.DIFFICILE -> "Grille presque minimale : concentration requise."
    Difficulty.EXPERT -> "Les règles simples ne suffisent plus : il faut repérer des paires."
    Difficulty.IMPOSSIBLE -> "Grille minimale, très bloquée. Aucune erreur n'est signalée : seules tes vies te préviennent. Bonne chance !"
}

@Composable
fun RulesScreen(vm: GameViewModel) {
    val cs = MaterialTheme.colorScheme
    @Composable fun Section(emoji: String, title: String, vararg lines: String) = ChibiCard(Modifier.fillMaxWidth(), radius = 24.dp) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("$emoji $title", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = cs.primary)
            for (l in lines) Text(l)
        }
    }
    Page {
        ChibiCard(Modifier.fillMaxWidth()) {
            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Avatar(56.dp)
                Text("Les règles", Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text("📖", fontSize = 30.sp)
            }
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Section("🎯", "Le but", "Remplis la grille avec les chiffres de 1 à 9 : chaque ligne, chaque colonne et chaque bloc de 3 × 3 doit contenir tous les chiffres, une seule fois.")
            Section(
                "👆", "Jouer",
                "Touche une case, puis un chiffre. Les chiffres foncés sont donnés, les tiens sont d'une autre couleur.",
                "✏️ Notes : note les chiffres possibles en petit dans une case, sans compter d'erreur.",
                "↶ Annuler reprend le dernier coup (une erreur déjà comptée reste comptée). Effacer vide la case.",
                "Quand un chiffre est posé 9 fois, son bouton se grise.",
            )
            Section(
                "⭐", "Le score",
                "Ton score = multiplicateur du niveau × (1000 − temps en secondes ÷ 5 − 100 par erreur − coût des indices).",
                "Il ne descend jamais sous 100 × le multiplicateur. Plus le niveau est dur, plus il rapporte.",
            )
            Section(
                "💡", "Les indices",
                "Un indice te montre où regarder : la case et sa ligne, colonne ou bloc s'allument, et Coco explique le raisonnement. S'il n'y en a pas de simple, la case est révélée.",
                "🔍 Vérifier (niveaux à erreurs cachées) passe en rouge les cases fausses, et compte comme un indice.",
            )
            for (d in Difficulty.entries) Section(DifficultyEmoji.getValue(d), "${d.label} · ×${d.multiplier}", d.tagline(), *d.rules().toTypedArray())
            Section(
                "🍃", "Sans chrono et vibrations",
                "Sans chrono : pas de temps, mais la partie n'entre pas au classement. Active-le dans les Réglages avant de lancer une partie.",
                "Les vibrations marquent une erreur et la victoire ; tu peux les couper dans les Réglages.",
            )
        }
        ChibiButton(vm::goHome, Modifier.fillMaxWidth()) { Text("←"); Text("Retour") }
    }
}

@Composable
fun GameScreen(vm: GameViewModel) {
    val cs = MaterialTheme.colorScheme
    var askHint by remember { mutableStateOf(false) }
    var askCheck by remember { mutableStateOf(false) }
    var askNew by remember { mutableStateOf(false) }
    // Le chrono s'arrête tant qu'une boîte de dialogue est ouverte : réfléchir à un indice ne coûte rien.
    LaunchedEffect(Unit) { while (true) { delay(1000); if (!askHint && !askCheck && !askNew) vm.tick() } }
    // Phrase de Coco : disparaît toute seule (l'indice pédagogique, lui, reste jusqu'au prochain coup).
    LaunchedEffect(vm.coco) { if (vm.coco != null) { delay(4500); vm.coco = null } }
    val haptic = LocalHapticFeedback.current
    var seenErrors by remember { mutableIntStateOf(vm.errors) }
    LaunchedEffect(vm.errors) {
        if (vm.errors > seenErrors && vm.vibrate) haptic.performHapticFeedback(HapticFeedbackType.Reject)
        seenErrors = vm.errors
    }
    val cost = fmt(vm.difficulty.hintCost * vm.difficulty.multiplier)
    val left = vm.hintsLeft?.let { " Il t'en reste ${plural(it, "indice")}." } ?: ""
    if (askHint) {
        ChibiDialog(
            "💡", "Un indice ?", "Je te montre où regarder, ou je révèle une case s'il n'y a pas de raisonnement simple. Ça coûte $cost points.$left",
            "Oui", { askHint = false; vm.hint() }, "Non", { askHint = false },
        )
    }
    if (askCheck) {
        ChibiDialog(
            "🔍", "Vérifier la grille ?", "Les cases fausses passeront en rouge. Ça compte comme un indice : $cost points.$left",
            "Vérifier", { askCheck = false; vm.check() }, "Non", { askCheck = false },
        )
    }
    if (vm.lost) {
        ChibiDialog(
            "😵", "Plus de vies !", "Tu as fait ${vm.difficulty.lives} erreurs. Courage, on retente avec une autre grille ?",
            "Nouvelle grille", { vm.play(vm.difficulty) }, "Menu", vm::goHome,
        )
    }
    if (askNew) {
        ChibiDialog(
            "🔄", "Recommencer avec une nouvelle grille ?", "La grille en cours sera abandonnée.",
            "Nouvelle grille", { askNew = false; vm.play(vm.difficulty) }, "Non, continuer", { askNew = false },
        )
    }
    // Trois mises en page : paysage (tablette) = grille à gauche, commandes à droite ; portrait court (petit téléphone) = tout resserré,
    // la grille rétrécit pour que le pavé reste visible ; portrait courant = colonne centrée, élargie sur tablette.
    BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding()) {
        val landscape = maxWidth > maxHeight
        val neutral = cs.surfaceContainerHigh
        @Composable fun TopBar(h: Dp) {
            val pad = PaddingValues(horizontal = 18.dp, vertical = if (h < 48.dp) 6.dp else 10.dp)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                ChibiButton(vm::goHome, container = neutral, content = cs.onSurface, border = cs.outlineVariant, minHeight = h, padding = pad) { Text("←"); Text("Menu") }
                ChibiButton({ askNew = true }, enabled = !vm.generating, container = neutral, content = cs.onSurface, border = cs.outlineVariant, minHeight = h, padding = pad) {
                    if (vm.generating) { Spinner(); Text("Préparation…", maxLines = 1) } else { Text("↻"); Text("Nouvelle grille", maxLines = 1) }
                }
            }
        }
        // Pastilles. Quand Coco parle, sa bulle les remplace sur toute la hauteur du bandeau (rien ne bouge, rien ne dépasse),
        // en gardant le compteur de vies ou d'erreurs à droite : c'est lui qui compte le plus à ce moment-là.
        @Composable fun Strip(h: Dp) {
            val lives = vm.difficulty.lives
            // Les vies restantes se voient ; le nombre d'erreurs, lui, ne se voit que là où le niveau montre les erreurs.
            val counter: (@Composable () -> Unit)? = when {
                lives != null -> { { ChibiChip(Modifier.semantics { contentDescription = "Vies restantes : ${lives - vm.errors} sur $lives" }) { Text("❤️"); Text("${lives - vm.errors}/$lives") } } }
                vm.difficulty.showErrors -> { { ChibiChip(Modifier.semantics { contentDescription = "Erreurs : ${vm.errors}" }) { Text("💔"); Text("${vm.errors}") } } }
                else -> null
            }
            val say = vm.guide?.text ?: vm.coco
            BoxWithConstraints(Modifier.fillMaxWidth().height(h)) {
            // Paysage sur petit écran : niveau + vies + chrono ne tiennent pas côte à côte → le niveau se réduit à son emoji.
            val narrow = maxWidth < 340.dp
            Row(Modifier.fillMaxSize(), horizontalArrangement = if (say == null) Arrangement.SpaceEvenly else Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                if (say == null) {
                    ChibiChip(Modifier.semantics { contentDescription = "Niveau ${vm.difficulty.label}" }, container = cs.secondaryContainer, content = cs.onSecondaryContainer) {
                        Text(DifficultyEmoji.getValue(vm.difficulty)); if (!narrow) Text(vm.difficulty.label, softWrap = false)
                    }
                    counter?.invoke()
                    if (vm.relaxed) ChibiChip { Text("🍃"); Text("Détente", softWrap = false) } else ChibiChip { Text("⏱"); Text(fmtTime(vm.seconds), softWrap = false) }
                } else {
                    Avatar(40.dp)
                    ChibiCard(Modifier.weight(1f), radius = 20.dp) {
                        Text(say, Modifier.padding(horizontal = 12.dp, vertical = 4.dp), fontSize = 14.sp, lineHeight = 17.sp, maxLines = 2)
                    }
                    counter?.invoke()
                }
            }
            }
        }
        @Composable fun Actions(h: Dp) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Action("↶", "Annuler", vm::undo, Modifier.weight(1f), h, neutral, cs.onSurface, cs.outlineVariant)
                if (vm.notesMode) Action("✏️", "Notes ✓", { vm.notesMode = false }, Modifier.weight(1f), h, cs.primary, cs.onPrimary)
                else Action("✏️", "Notes", { vm.notesMode = true }, Modifier.weight(1f), h, neutral, cs.onSurface, cs.outlineVariant)
                if (vm.difficulty.autoNotes) Action("✨", "Auto", vm::autoNotes, Modifier.weight(1f), h, neutral, cs.onSurface, cs.outlineVariant)
                val hintsLeft = vm.hintsLeft
                // « Vérifier » n'existe que là où les erreurs sont cachées ET où il reste des indices à y dépenser (pas à Impossible).
                if (!vm.difficulty.showErrors && vm.difficulty.maxHints != 0) Action("🔍", "Vérifier", { askCheck = true }, Modifier.weight(1f), h, neutral, cs.onSurface, cs.outlineVariant, enabled = hintsLeft != 0)
                if (vm.difficulty.maxHints != 0) Action("💡", if (hintsLeft == null) "Indice" else "Indice ($hintsLeft)", { askHint = true }, Modifier.weight(1f), h, cs.tertiaryContainer, cs.onTertiaryContainer, enabled = hintsLeft != 0)
            }
        }
        if (landscape) {
            val tight = maxHeight < 480.dp
            val key = if (tight) 40.dp else 56.dp
            val side = minOf(maxHeight - 32.dp, maxWidth * 0.55f)
            Row(Modifier.fillMaxSize().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Board(vm, Modifier.width(side))
                Column(
                    Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically), horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    TopBar(40.dp); Strip(52.dp); Actions(key); Keypad(vm, key, if (tight) 5 else 3) // très bas : 5 + 4 (deux rangées) au lieu de 3 × 3
                }
            }
        } else {
            val compact = maxHeight < 700.dp
            val tablet = maxWidth >= 600.dp
            val gap = if (compact) 8.dp else 12.dp
            val pad = if (compact) 8.dp else 12.dp
            val key = if (compact) 48.dp else if (tablet) 72.dp else 64.dp
            val bar = if (compact) 40.dp else 48.dp
            val strip = if (compact) 52.dp else 56.dp
            val contentW = minOf(maxWidth, ContentWidth)
            // La grille prend la largeur, sauf si la hauteur manque : alors elle rétrécit (jusqu'à 250 dp) pour que tout tienne sans défiler.
            val boardSide = (maxHeight - (pad * 2 + bar + strip + key * 3 + gap * 4 + 6.dp + 34.dp)).coerceIn(250.dp, contentW)
            Column(
                Modifier.align(Alignment.TopCenter).widthIn(max = contentW).fillMaxWidth().heightIn(min = maxHeight).verticalScroll(rememberScrollState()).padding(pad),
                verticalArrangement = Arrangement.spacedBy(gap, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                TopBar(bar); Strip(strip)
                Board(vm, Modifier.widthIn(max = boardSide + 16.dp))
                Actions(key); Keypad(vm, key, 5)
            }
        }
    }
}

/** Pavé de chiffres : 5 + 4 (et « Effacer ») en portrait, 3 × 3 puis « Effacer » en paysage. */
@Composable
private fun Keypad(vm: GameViewModel, key: Dp, columns: Int) {
    val rows = (1..9).chunked(columns)
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        for ((r, digits) in rows.withIndex()) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            for (n in digits) Digit(vm, n, key)
            if (r == rows.lastIndex && digits.size < columns) Eraser(vm, key)
        }
        if (rows.last().size == columns) Row(Modifier.fillMaxWidth()) { Eraser(vm, key) }
    }
}

@Composable
private fun RowScope.Eraser(vm: GameViewModel, key: Dp) {
    val cs = MaterialTheme.colorScheme
    ChibiButton(
        { vm.input(0) }, Modifier.weight(1f), container = cs.secondaryContainer, content = cs.onSecondaryContainer,
        minHeight = key, padding = PaddingValues(0.dp), shape = RoundedCornerShape(18.dp),
    ) { Text("Effacer", fontSize = 14.sp) }
}

@Composable
private fun Spinner() = CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)

/** Bouton d'action sous la grille : emoji au-dessus, libellé dessous (quatre tiennent sur un petit écran). */
@Composable
private fun Action(emoji: String, label: String, onClick: () -> Unit, modifier: Modifier, height: Dp, container: Color, content: Color, border: Color? = null, enabled: Boolean = true) {
    ChibiButton(onClick, modifier, enabled, container = container, content = content, border = border, minHeight = height, padding = PaddingValues(2.dp), label = label) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(emoji, fontSize = 20.sp)
            Text(label, fontSize = 13.sp, maxLines = 1)
        }
    }
}

@Composable
private fun RowScope.Digit(vm: GameViewModel, n: Int, height: Dp) {
    val cs = MaterialTheme.colorScheme
    ChibiButton(
        onClick = { vm.input(n) },
        enabled = !vm.isDone(n),
        modifier = Modifier.weight(1f),
        container = cs.surfaceContainerHigh, content = cs.primary, border = cs.outlineVariant,
        minHeight = height, padding = PaddingValues(0.dp), shape = RoundedCornerShape(18.dp),
    ) { Text("$n", fontSize = 28.sp, fontWeight = FontWeight.Bold) }
}

/** Petits chiffres 3×3 d'une case : le chiffre n est à sa place s'il est dans [mask]. */
@Composable
private fun Notes(mask: Int, size: TextUnit, color: Color) {
    Column(Modifier.fillMaxSize()) {
        for (r in 0..2) Row(Modifier.weight(1f).fillMaxWidth()) {
            for (c in 0..2) {
                val n = r * 3 + c + 1
                Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.Center) {
                    if (mask shr n and 1 == 1) Text("$n", fontSize = size, lineHeight = size, color = color)
                }
            }
        }
    }
}

@Composable
private fun Board(vm: GameViewModel, modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    val thick = cs.onSurface
    val thin = cs.outline
    ChibiCard(modifier.fillMaxWidth()) { Box(Modifier.padding(8.dp)) {
    BoxWithConstraints(Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(14.dp)).border(3.dp, thick, RoundedCornerShape(14.dp))) {
        val fontSize = with(LocalDensity.current) { (maxWidth / 9 * 0.55f).toSp() }
        Column(
            Modifier.fillMaxSize().drawWithContent {
                drawContent()
                val cell = size.width / 9
                for (k in 0..9) {
                    val w = (if (k % 3 == 0) 3.dp else 1.dp).toPx()
                    val c = if (k % 3 == 0) thick else thin
                    drawLine(c, Offset(k * cell, 0f), Offset(k * cell, size.height), w)
                    drawLine(c, Offset(0f, k * cell), Offset(size.width, k * cell), w)
                }
            },
        ) {
            for (r in 0 until 9) {
                Row(Modifier.weight(1f).fillMaxWidth()) {
                    for (c in 0 until 9) {
                        val i = r * 9 + c
                        val v = vm.board[i]
                        val sel = vm.selected
                        val bg = when {
                            i == sel -> cs.primaryContainer
                            vm.inConflict(i) -> cs.errorContainer
                            vm.guide?.unit?.contains(i) == true -> cs.tertiaryContainer
                            sel >= 0 && v != 0 && v == vm.board[sel] -> cs.tertiaryContainer
                            sel >= 0 && (r == sel / 9 || c == sel % 9 ||
                                (r / 3 == sel / 27 && c / 3 == sel % 9 / 3)) -> cs.surfaceVariant
                            else -> cs.surface
                        }
                        Box(
                            Modifier.weight(1f).fillMaxHeight().background(bg)
                                .then(if (i == sel) Modifier.border(3.dp, cs.primary) else Modifier)
                                .semantics { contentDescription = "Ligne ${r + 1}, colonne ${c + 1}, ${if (v == 0) "vide" else v}" }
                                .clickable { vm.selected = i },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (v == 0 && vm.notes[i] != 0) {
                                Notes(vm.notes[i], fontSize * 0.52f, cs.onSurfaceVariant)
                            } else if (v != 0) {
                                Text(
                                    "$v",
                                    fontSize = fontSize,
                                    fontWeight = if (vm.isGiven(i)) FontWeight.Bold else FontWeight.Medium,
                                    color = when {
                                        vm.showWrong(i) -> cs.error
                                        vm.isGiven(i) -> cs.onSurface
                                        else -> cs.tertiary
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
    } }
}

@Composable
fun ResultScreen(vm: GameViewModel, r: Screen.Result) {
    var started by remember { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current
    LaunchedEffect(Unit) { started = true; if (vm.vibrate) haptic.performHapticFeedback(HapticFeedbackType.Confirm) }
    val shown by animateIntAsState(if (started) r.entry.score else 0, tween(1800), label = "score")
    val pop by animateFloatAsState(
        if (started) 1f else 0f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessLow), label = "pop",
    )
    val cs = MaterialTheme.colorScheme
    BoxWithConstraints(Modifier.fillMaxSize()) {
        Confetti(Modifier.fillMaxSize())
        val landscape = maxWidth > maxHeight
        // Le trio prend la largeur, sans dépasser ~40 % de la hauteur (portrait) ou 60 % (paysage) : il ne déborde jamais d'un écran court ou large.
        val trioW = if (landscape) minOf(maxWidth * 0.42f, maxHeight * 0.62f * 1.15f) else minOf(maxWidth, ContentWidth, maxHeight * 0.4f * 1.15f)
        @Composable fun Hero() = Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ChibiTitle("Victoire !", Modifier.scale(pop))
            // Le trio qui applaudit, un peu plus petit et derrière ; Coco devant. Largeur totale ≈ 1,15 × la hauteur de Coco.
            BoxWithConstraints(Modifier.width(trioW).aspectRatio(1.15f).scale(pop), contentAlignment = Alignment.BottomCenter) {
                val h = maxHeight
                Row(horizontalArrangement = Arrangement.spacedBy(-h * 0.2f), verticalAlignment = Alignment.Bottom) {
                    Image(
                        painterResource(R.drawable.coco_victoire_fans),
                        contentDescription = "Trois personnes applaudissent $PROFILE_NAME",
                        modifier = Modifier.height(h * 0.8f),
                    )
                    Image(
                        painterResource(R.drawable.coco_victoire),
                        contentDescription = "$PROFILE_NAME brandit sa coupe",
                        modifier = Modifier.height(h),
                    )
                }
            }
        }
        @Composable fun Score() = Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ChibiCard(Modifier.scale(pop)) {
                Column(Modifier.padding(horizontal = 32.dp, vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    // En mode sans chrono il n'y a pas de score : on ne montre pas le maximum théorique.
                    Text(if (r.relaxed) "Bravo !" else fmt(shown), style = MaterialTheme.typography.displayLarge, fontWeight = FontWeight.Bold, color = cs.primary)
                    Text(
                        when (r.rank) {
                            null -> if (r.relaxed) "🍃 Mode détente · hors classement" else "Hors du top 10"
                            1 -> "🏆 Nouveau meilleur score !"
                            else -> "${r.rank}e en ${r.entry.difficulty.label}"
                        },
                        style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
                    )
                }
            }
            @OptIn(ExperimentalLayoutApi::class)
            FlowRow(Modifier.padding(horizontal = 16.dp), Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), Arrangement.spacedBy(6.dp)) {
                ChibiChip { Text(DifficultyEmoji.getValue(r.entry.difficulty)); Text(r.entry.difficulty.label) }
                if (!r.relaxed) ChibiChip { Text("⏱"); Text(fmtTime(r.seconds)) }
                ChibiChip { Text("💔"); Text(plural(r.errors, "erreur")) }
                ChibiChip { Text("💡"); Text(plural(r.hints, "indice")) }
            }
            r.milestone?.let { m ->
                ChibiCard(Modifier.padding(horizontal = 16.dp).scale(pop)) {
                    Row(Modifier.padding(8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Avatar(40.dp)
                        Text(m, fontWeight = FontWeight.Bold, fontSize = 15.sp, modifier = Modifier.weight(1f, fill = false))
                    }
                }
            }
            if (r.relaxed) Text("Le mode sans chrono reste actif : tu peux le couper dans les Réglages.", Modifier.padding(horizontal = 24.dp), fontSize = 14.sp, textAlign = TextAlign.Center)
        }
        @Composable fun Buttons(modifier: Modifier) = Row(modifier, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ChibiButton(vm::goHome, Modifier.weight(1f), container = cs.surfaceContainerHigh, content = cs.onSurface, border = cs.outlineVariant) { Text("Menu") }
            ChibiButton({ vm.play(r.entry.difficulty) }, Modifier.weight(1f), enabled = !vm.generating) {
                if (vm.generating) { Spinner(); Text("Préparation…") } else { Text("🔁"); Text("Rejouer") }
            }
        }
        if (landscape) {
            Row(Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp), horizontalArrangement = Arrangement.spacedBy(24.dp), verticalAlignment = Alignment.CenterVertically) {
                Hero()
                Column(Modifier.weight(1f), Arrangement.spacedBy(16.dp, Alignment.CenterVertically), Alignment.CenterHorizontally) {
                    Score()
                    Buttons(Modifier.fillMaxWidth())
                }
            }
        } else {
            Column(Modifier.align(Alignment.TopCenter).widthIn(max = ContentWidth).fillMaxSize().safeDrawingPadding().padding(vertical = 24.dp)) {
                // Titre, personnages et score forment un bloc centré : pas de grand vide entre eux.
                Column(Modifier.weight(1f).fillMaxWidth(), Arrangement.spacedBy(8.dp, Alignment.CenterVertically), Alignment.CenterHorizontally) {
                    Hero(); Score()
                }
                Buttons(Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 16.dp))
            }
        }
    }
}

/** Titre « autocollant » façon chibi : police ronde (Fredoka), contour violet et blanc, dégradé doré, un peu penché. */
@Composable
private fun ChibiTitle(text: String, modifier: Modifier = Modifier, fontSize: TextUnit = 60.sp) {
    val base = TextStyle(fontFamily = ChibiFont, fontSize = fontSize, fontWeight = FontWeight.Bold)
    val (outer, inner) = with(LocalDensity.current) { 10.dp.toPx() to 4.dp.toPx() }
    Box(modifier.rotate(-4f)) {
        Text(text, style = base.copy(color = Color(0xFF5B2A86), drawStyle = Stroke(outer, join = StrokeJoin.Round)))
        Text(text, style = base.copy(color = Color.White, drawStyle = Stroke(inner, join = StrokeJoin.Round)))
        Text(text, style = base.copy(brush = Brush.verticalGradient(listOf(Color(0xFFFFE066), Color(0xFFFF8A00)))))
    }
}
