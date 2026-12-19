package local.sudoku

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.text.DateFormat
import java.text.NumberFormat
import java.util.Date

private fun fmt(n: Int): String = NumberFormat.getIntegerInstance().format(n)
private fun fmtTime(s: Int) = "%02d:%02d".format(s / 60, s % 60)
private fun ScoreEntry.describe() = "${fmt(score)} (${difficulty.label})"

@Composable
fun HomeScreen(vm: GameViewModel) {
    Column(
        Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("Sudoku", style = MaterialTheme.typography.displayMedium)
        Text(
            vm.last?.let { "Dernier score : ${it.describe()}" } ?: "Aucune partie terminée",
            style = MaterialTheme.typography.titleMedium,
        )
        Text("Choisis une difficulté", style = MaterialTheme.typography.bodyLarge)
        for (d in Difficulty.entries) {
            Button(onClick = { vm.play(d) }, enabled = !vm.generating, modifier = Modifier.fillMaxWidth()) {
                Text("${d.label} (×${d.multiplier})")
            }
        }
        OutlinedButton(onClick = vm::showLeaderboard, modifier = Modifier.fillMaxWidth()) { Text("Classement") }
    }
}

@Composable
fun LeaderboardScreen(vm: GameViewModel) {
    val date = remember { DateFormat.getDateInstance(DateFormat.SHORT) }
    Column(Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Top 10", style = MaterialTheme.typography.headlineMedium)
        if (vm.top.isEmpty()) {
            Text("Aucun score pour l'instant.", Modifier.weight(1f))
        } else {
            LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                itemsIndexed(vm.top) { i, e ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("#${i + 1}", Modifier.weight(0.15f), fontWeight = FontWeight.Bold)
                        Text(fmt(e.score), Modifier.weight(0.3f), fontWeight = FontWeight.Bold)
                        Text(e.difficulty.label, Modifier.weight(0.3f))
                        Text(date.format(Date(e.date)), Modifier.weight(0.25f), textAlign = TextAlign.End)
                    }
                }
            }
        }
        Button(onClick = vm::goHome, modifier = Modifier.fillMaxWidth()) { Text("Retour") }
    }
}

@Composable
fun GameScreen(vm: GameViewModel) {
    LaunchedEffect(Unit) { while (true) { delay(1000); vm.tick() } }
    Column(
        Modifier.fillMaxSize().safeDrawingPadding().padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(vm.difficulty.label, fontWeight = FontWeight.Bold)
            Text("Erreurs : ${vm.errors}")
            Text(fmtTime(vm.seconds))
        }
        Board(vm)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            for (n in 1..9) {
                OutlinedButton(
                    onClick = { vm.input(n) },
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(0.dp),
                ) { Text("$n", fontSize = 20.sp) }
            }
        }
        FilledTonalButton(onClick = { vm.input(0) }, modifier = Modifier.fillMaxWidth()) { Text("Effacer") }
    }
}

@Composable
private fun Board(vm: GameViewModel) {
    val cs = MaterialTheme.colorScheme
    val thick = cs.onSurface
    val thin = cs.outline
    BoxWithConstraints(Modifier.fillMaxWidth().aspectRatio(1f)) {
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
                            sel >= 0 && v != 0 && v == vm.board[sel] -> cs.secondaryContainer
                            sel >= 0 && (r == sel / 9 || c == sel % 9 ||
                                (r / 3 == sel / 27 && c / 3 == sel % 9 / 3)) -> cs.surfaceVariant
                            else -> cs.surface
                        }
                        Box(
                            Modifier.weight(1f).fillMaxHeight().background(bg)
                                .semantics { contentDescription = "Ligne ${r + 1}, colonne ${c + 1}, ${if (v == 0) "vide" else v}" }
                                .clickable { vm.selected = i },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (v != 0) {
                                Text(
                                    "$v",
                                    fontSize = fontSize,
                                    fontWeight = if (vm.isGiven(i)) FontWeight.Bold else FontWeight.Normal,
                                    color = when {
                                        vm.isWrong(i) -> cs.error
                                        vm.isGiven(i) -> cs.onSurface
                                        else -> cs.primary
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ResultScreen(vm: GameViewModel, r: Screen.Result) {
    var started by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { started = true }
    val shown by animateIntAsState(if (started) r.entry.score else 0, tween(1800), label = "score")
    val pop by animateFloatAsState(
        if (started) 1f else 0f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessLow), label = "pop",
    )
    Box(Modifier.fillMaxSize()) {
        Confetti(Modifier.fillMaxSize())
        Column(
            Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("Bravo !", Modifier.scale(pop), style = MaterialTheme.typography.displayMedium)
            Text(fmt(shown), Modifier.scale(pop), style = MaterialTheme.typography.displayLarge, fontWeight = FontWeight.Bold)
            Text("${r.entry.difficulty.label} · ${fmtTime(r.seconds)} · ${r.errors} erreur(s)")
            Text(
                when (r.rank) {
                    1 -> "Nouveau meilleur score !"
                    null -> "Hors du top 10"
                    else -> "${r.rank}e au classement"
                },
                style = MaterialTheme.typography.titleMedium,
            )
            Row(Modifier.fillMaxWidth().padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(onClick = vm::goHome, modifier = Modifier.weight(1f)) { Text("Menu") }
                Button(
                    onClick = { vm.play(r.entry.difficulty) },
                    enabled = !vm.generating,
                    modifier = Modifier.weight(1f),
                ) { Text("Rejouer") }
            }
        }
    }
}
