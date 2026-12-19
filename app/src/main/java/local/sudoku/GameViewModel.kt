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
    data class Result(val entry: ScoreEntry, val rank: Int?, val seconds: Int, val errors: Int) : Screen
}

class GameViewModel(app: Application) : AndroidViewModel(app) {
    private val store = ScoreStore(app)

    var screen: Screen by mutableStateOf(Screen.Home); private set
    var last by mutableStateOf(store.last()); private set
    var top by mutableStateOf(store.top()); private set
    var generating by mutableStateOf(false); private set

    var difficulty = Difficulty.FACILE; private set
    private var puzzle: Puzzle? = null
    val board = mutableStateListOf<Int>()
    var selected by mutableIntStateOf(-1)
    var errors by mutableIntStateOf(0); private set
    var seconds by mutableIntStateOf(0); private set

    /** Vrai quand l'app est en arrière-plan : le chrono s'arrête. */
    @Volatile var paused = false

    fun play(d: Difficulty) {
        if (generating) return
        generating = true
        viewModelScope.launch {
            val p = withContext(Dispatchers.Default) { generate(d) }
            puzzle = p
            difficulty = d
            board.clear(); board.addAll(p.grid.toList())
            selected = -1; errors = 0; seconds = 0
            screen = Screen.Game
            generating = false
        }
    }

    fun goHome() { screen = Screen.Home }
    fun showLeaderboard() { screen = Screen.Leaderboard }

    fun isGiven(i: Int) = puzzle?.grid?.get(i) != 0
    fun isWrong(i: Int) = board[i] != 0 && board[i] != puzzle?.solution?.get(i)

    fun tick() { if (!paused && screen == Screen.Game) seconds++ }

    /** [n] de 1 à 9, ou 0 pour effacer. Les cases données et déjà justes sont verrouillées. */
    fun input(n: Int) {
        val p = puzzle ?: return
        val i = selected
        if (screen != Screen.Game || i < 0 || isGiven(i) || board[i] == p.solution[i] || board[i] == n) return
        board[i] = n
        if (n != 0 && n != p.solution[i]) errors++
        if (board.toIntArray().contentEquals(p.solution)) win()
    }

    private fun win() {
        val entry = ScoreEntry(computeScore(difficulty, seconds, errors), difficulty, System.currentTimeMillis())
        val rank = store.add(entry)
        last = entry
        top = store.top()
        screen = Screen.Result(entry, rank, seconds, errors)
    }
}
