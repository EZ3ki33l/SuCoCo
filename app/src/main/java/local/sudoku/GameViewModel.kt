package local.sudoku

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface Screen {
    data object Home : Screen
    data object Game : Screen
    data object Leaderboard : Screen
    data object Rules : Screen
    data object Settings : Screen
    /** [relaxed] = mode détente (sans chrono) : hors classement. */
    data class Result(val entry: ScoreEntry, val rank: Int?, val seconds: Int, val errors: Int, val hints: Int, val relaxed: Boolean = false, val milestone: String? = null) : Screen
}

/** Indice pédagogique : la case [cell] et, si le raisonnement porte sur une ligne/colonne/bloc, ses cases [unit]. */
class Guide(val cell: Int, val unit: IntArray?, val text: String)

class GameViewModel(app: Application, private val store: ScoreStore) : AndroidViewModel(app) {
    constructor(app: Application) : this(app, ScoreStore(app)) // exigé par la fabrique par défaut d'Android

    var screen: Screen by mutableStateOf(Screen.Home); private set
    var last by mutableStateOf(store.last()); private set
    var top by mutableStateOf(store.top()); private set
    var saved by mutableStateOf(store.game()); private set
    var generating by mutableStateOf(false); private set
    var theme by mutableStateOf(store.theme()); private set
    /** Réglages pour les NOUVELLES parties : mode détente (sans chrono) et vibrations. */
    var relaxedNext by mutableStateOf(store.flag("relaxed", false)); private set
    var vibrate by mutableStateOf(store.flag("vibrate", true)); private set

    var difficulty = Difficulty.FACILE; private set
    private var puzzle: Puzzle? = null
    val board = mutableStateListOf<Int>()
    val notes = mutableStateListOf<Int>()
    private val history = ArrayDeque<Pair<IntArray, IntArray>>()
    var notesMode by mutableStateOf(false)
    var selected by mutableIntStateOf(-1)
    var errors by mutableIntStateOf(0); private set
    var hints by mutableIntStateOf(0); private set
    var seconds by mutableIntStateOf(0); private set
    var relaxed = false; private set
    /** Cases fausses révélées par « Vérifier » (niveaux où les erreurs ne se voient pas d'elles-mêmes). */
    var flagged by mutableStateOf(emptySet<Int>()); private set
    var guide by mutableStateOf<Guide?>(null); private set
    /** Phrase de Coco (encouragement, mine triste…) ; l'écran la retire au bout de quelques secondes. */
    var coco by mutableStateOf<String?>(null)
    private var run = 0 // bonnes réponses d'affilée
    private var m50 = false
    private var m90 = false
    /** Impossible : toutes les vies sont perdues, la partie est finie. */
    val lost get() = difficulty.lives?.let { errors >= it } == true

    /** Vrai quand l'app est en arrière-plan : le chrono s'arrête. */
    @Volatile var paused = false

    fun play(d: Difficulty) {
        if (generating) return
        generating = true
        viewModelScope.launch {
            val p = withContext(Dispatchers.Default) { generate(d) }
            load(SavedGame(d, p.grid, p.solution, p.grid.copyOf(), IntArray(81), 0, 0, 0, relaxedNext))
            generating = false
        }
    }

    fun chooseRelaxed(v: Boolean) { relaxedNext = v; store.saveFlag("relaxed", v) }
    fun chooseVibrate(v: Boolean) { vibrate = v; store.saveFlag("vibrate", v) }

    fun resume() { saved?.let(::load) }

    private fun load(g: SavedGame) {
        puzzle = Puzzle(g.grid, g.solution)
        difficulty = g.difficulty
        board.clear(); board.addAll(g.board.toList())
        notes.clear(); notes.addAll(g.notes.toList())
        history.clear()
        selected = -1; notesMode = false
        errors = g.errors; hints = g.hints; seconds = g.seconds
        relaxed = g.relaxed
        flagged = emptySet(); guide = null; coco = null; run = 0
        val f = filled(); m50 = f * 2 >= toFill(); m90 = f * 10 >= toFill() * 9
        screen = Screen.Game
        persist()
    }

    /** Sauvegarde la partie en cours (appelée à chaque coup, au retour menu et quand l'app passe en arrière-plan). */
    private fun persist() {
        val p = puzzle ?: return
        if (screen != Screen.Game || lost) return
        val g = SavedGame(difficulty, p.grid, p.solution, board.toIntArray(), notes.toIntArray(), errors, hints, seconds, relaxed)
        store.saveGame(g)
        saved = g
    }

    fun pause() { paused = true; persist() }
    fun chooseTheme(t: AppTheme) { theme = t; store.saveTheme(t) }

    fun goHome() { persist(); screen = Screen.Home }
    fun showLeaderboard() { persist(); screen = Screen.Leaderboard }
    fun showRules() { persist(); screen = Screen.Rules }
    fun showSettings() { persist(); screen = Screen.Settings }

    fun isGiven(i: Int) = puzzle?.grid?.get(i) != 0
    fun isWrong(i: Int) = board[i] != 0 && board[i] != puzzle?.solution?.get(i)
    /** Case à afficher en rouge : tout de suite aux niveaux qui le permettent, sinon seulement après « Vérifier ». */
    fun showWrong(i: Int) = isWrong(i) && (difficulty.showErrors || i in flagged)
    /** Le chiffre de [i] est répété dans sa ligne, sa colonne ou son bloc : surligné en direct aux niveaux qui le permettent. */
    fun inConflict(i: Int) = difficulty.conflicts && board[i] != 0 && peers(i).any { board[it] == board[i] }
    private fun peers(i: Int) = (0 until 81).filter { it != i && sees(it, i) }
    private fun sees(k: Int, i: Int) = k / 9 == i / 9 || k % 9 == i % 9 || (k / 27 == i / 27 && k % 9 / 3 == i % 9 / 3)
    /** Les 9 exemplaires du chiffre sont posés (et justes, quand le niveau montre les erreurs) : son bouton se grise. */
    fun isDone(n: Int) = board.indices.count { board[it] == n && (!difficulty.showErrors || !isWrong(it)) } == 9
    /** Indices restants (null = illimité). */
    val hintsLeft get() = difficulty.maxHints?.let { it - hints }
    private fun toFill() = puzzle?.grid?.count { it == 0 } ?: 1
    private fun filled() = board.indices.count { puzzle?.grid?.get(it) == 0 && board[it] != 0 }

    fun tick() {
        if (paused || lost || relaxed || screen != Screen.Game) return
        seconds++
        if (seconds % 15 == 0) persist()
    }

    /** [n] de 1 à 9, ou 0 pour effacer. Les cases données et déjà justes sont verrouillées. */
    fun input(n: Int) {
        val p = puzzle ?: return
        val i = selected
        // Une case juste est verrouillée, sauf aux niveaux qui cachent les erreurs (sinon le verrou dirait qu'elle est juste).
        if (screen != Screen.Game || lost || i < 0 || isGiven(i) || (difficulty.showErrors && board[i] == p.solution[i])) return
        guide = null; flagged = flagged - i
        if (n == 0) {
            if (board[i] == 0 && notes[i] == 0) return
            snapshot(); board[i] = 0; notes[i] = 0
        } else if (notesMode) {
            if (board[i] != 0) return
            snapshot(); notes[i] = notes[i] xor (1 shl n)
        } else {
            if (board[i] == n) return
            snapshot(); place(i, n)
        }
        persist()
    }

    /** Annule le dernier coup (les erreurs déjà comptées ne sont pas rendues). */
    fun undo() {
        val (b, n) = history.removeLastOrNull() ?: return
        guide = null; flagged = emptySet()
        for (i in 0 until 81) { board[i] = b[i]; notes[i] = n[i] }
        persist()
    }

    /**
     * Indice : si un raisonnement simple s'applique, on le montre (case et unité en surbrillance, phrase de Coco) sans rien remplir ;
     * sinon on révèle la case choisie (ou une case au hasard). Compte pour un indice dans les deux cas.
     */
    fun hint() {
        val p = puzzle ?: return
        if (screen != Screen.Game || lost || hintsLeft?.let { it <= 0 } == true) return
        // Les chiffres faux du joueur sont ignorés : le raisonnement doit partir de ce qui est sûr.
        val sure = IntArray(81) { if (isWrong(it)) 0 else board[it] }
        val s = findSingle(sure, selected)
        if (s != null) {
            hints++; selected = s.cell; coco = null
            guide = Guide(s.cell, s.unit, if (s.unit == null) "Dans cette case, un seul chiffre est possible : le\u00A0${s.digit}."
                else "Dans ${s.unitName}, le ${s.digit} n'a qu'une seule place possible : ici.")
            persist(); return
        }
        val i = selected.takeIf { it >= 0 && board[it] != p.solution[it] }
            ?: (0 until 81).filter { board[it] != p.solution[it] }.randomOrNull() ?: return
        snapshot(); selected = i; hints++; guide = null; flagged = flagged - i
        coco = "Pas de raisonnement simple ici : je te révèle une case."
        place(i, p.solution[i])
        persist()
    }

    /** « Vérifier » : montre en rouge les cases fausses. Coûte un indice, comme un oracle ne doit pas être gratuit. */
    fun check() {
        if (screen != Screen.Game || lost || hintsLeft?.let { it <= 0 } == true) return
        hints++; guide = null
        flagged = board.indices.filter { isWrong(it) }.toSet()
        coco = if (flagged.isEmpty()) "Tout ce que tu as posé est juste ! ✨" else "${flagged.size} case${if (flagged.size > 1) "s" else ""} à revoir : elle${if (flagged.size > 1) "s sont" else " est"} en rouge."
        persist()
    }

    /** Remplit chaque case vide avec les chiffres que sa ligne, sa colonne et son bloc n'excluent pas. */
    fun autoNotes() {
        if (screen != Screen.Game || lost || !difficulty.autoNotes) return
        snapshot(); guide = null
        for (i in 0 until 81) {
            if (board[i] != 0) continue
            var m = 0b1111111110
            for (k in 0 until 81) {
                if (board[k] != 0 && (k / 9 == i / 9 || k % 9 == i % 9 || (k / 27 == i / 27 && k % 9 / 3 == i % 9 / 3))) m = m and (1 shl board[k]).inv()
            }
            notes[i] = m
        }
        persist()
    }

    private fun snapshot() {
        history.addLast(board.toIntArray() to notes.toIntArray())
        if (history.size > 100) history.removeFirst()
    }

    private fun place(i: Int, n: Int) {
        val p = puzzle ?: return
        board[i] = n; notes[i] = 0
        if (n != p.solution[i]) {
            errors++; run = 0
            if (lost) { store.saveGame(null); saved = null } // partie perdue : plus rien à reprendre
            // Coco ne commente les erreurs que là où le niveau les montre (rouge, ou compteur de vies).
            else if (difficulty.showErrors || difficulty.lives != null) when {
                difficulty.lives == errors + 1 -> coco = "Attention, dernière vie ! 😰"
                errors == 3 -> coco = "Pas de panique, respire un coup 🥺"
            }
            return
        }
        run++
        // Chiffre juste : on le retire des notes de la ligne, de la colonne et du bloc.
        for (k in 0 until 81) {
            if ((k / 9 == i / 9 || k % 9 == i % 9 || (k / 27 == i / 27 && k % 9 / 3 == i % 9 / 3)) && notes[k] shr n and 1 == 1) {
                notes[k] = notes[k] and (1 shl n).inv()
            }
        }
        if (board.indices.all { board[it] == p.solution[it] }) { win(); return }
        val f = filled()
        when {
            board.none { it == 0 } -> coco = "La grille est pleine, mais il reste une erreur… 🤔"
            !m90 && f * 10 >= toFill() * 9 -> { m90 = true; m50 = true; coco = "Plus que quelques cases, tu y es presque ! ✨" }
            !m50 && f * 2 >= toFill() -> { m50 = true; coco = "Déjà la moitié ! Tu gères 💪" }
            difficulty.showErrors && run % 5 == 0 -> coco = "Bravo, $run bonnes réponses d'affilée ! 🎉"
        }
    }

    private fun win() {
        val entry = ScoreEntry(computeScore(difficulty, seconds, errors, hints), difficulty, System.currentTimeMillis(), seconds, errors, hints)
        // Mode détente : ni chrono ni classement, pour que le temps ne pèse pas sur les scores des autres parties.
        // Palier : première victoire classée du niveau (le top 10 ne se vide jamais, donc « aucune entrée » = jamais gagné).
        val first = !relaxed && store.top().none { it.difficulty == difficulty }
        val rank = if (relaxed) null else store.add(entry)
        store.saveGame(null); saved = null
        if (!relaxed) last = entry
        top = store.top()
        screen = Screen.Result(entry, rank, seconds, errors, hints, relaxed, if (first) "Première grille ${difficulty.label} réussie, bravo $PROFILE_NAME ! 🎉" else null)
    }
}
