package local.sudoku

import android.app.Application
import android.content.SharedPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import kotlin.random.Random

/** SharedPreferences en mémoire : seules les opérations utilisées par ScoreStore sont réelles. */
private class FakePrefs : SharedPreferences {
    val map = mutableMapOf<String, String>()
    override fun getString(k: String, d: String?) = map[k] ?: d
    override fun edit() = object : SharedPreferences.Editor {
        val pending = mutableMapOf<String, String?>()
        override fun putString(k: String, v: String?) = apply { pending[k] = v }
        override fun remove(k: String) = apply { pending[k] = null }
        override fun apply() { pending.forEach { (k, v) -> if (v == null) map.remove(k) else map[k] = v } }
        override fun commit() = true.also { apply() }
        override fun putStringSet(k: String, v: MutableSet<String>?) = TODO()
        override fun putInt(k: String, v: Int) = TODO()
        override fun putLong(k: String, v: Long) = TODO()
        override fun putFloat(k: String, v: Float) = TODO()
        override fun putBoolean(k: String, v: Boolean) = TODO()
        override fun clear() = TODO()
    }
    override fun getAll() = TODO()
    override fun getStringSet(k: String, d: MutableSet<String>?) = TODO()
    override fun getInt(k: String, d: Int) = TODO()
    override fun getLong(k: String, d: Long) = TODO()
    override fun getFloat(k: String, d: Float) = TODO()
    override fun getBoolean(k: String, d: Boolean) = TODO()
    override fun contains(k: String) = TODO()
    override fun registerOnSharedPreferenceChangeListener(l: SharedPreferences.OnSharedPreferenceChangeListener) = TODO()
    override fun unregisterOnSharedPreferenceChangeListener(l: SharedPreferences.OnSharedPreferenceChangeListener) = TODO()
}

class GameViewModelTest {
    private lateinit var prefs: FakePrefs
    private lateinit var puzzle: Puzzle
    private lateinit var vm: GameViewModel

    private fun newVm() = GameViewModel(Application(), ScoreStore(prefs))
    private fun firstEmpty() = puzzle.grid.indexOfFirst { it == 0 }
    private fun wrongDigit(i: Int) = if (puzzle.solution[i] == 9) 1 else puzzle.solution[i] + 1

    /** Démarre une partie (sans passer par play(), qui a besoin du thread principal Android). */
    @Before fun setUp() {
        prefs = FakePrefs()
        puzzle = generate(Difficulty.FACILE, Random(3))
        ScoreStore(prefs).saveGame(SavedGame(Difficulty.FACILE, puzzle.grid, puzzle.solution, puzzle.grid, IntArray(81), 0, 0, 0))
        vm = newVm()
        vm.resume()
    }

    private fun fillAllExcept(skip: Int) {
        for (i in 0 until 81) if (i != skip && puzzle.grid[i] == 0) { vm.selected = i; vm.input(puzzle.solution[i]) }
    }

    @Test fun `une mauvaise reponse compte une erreur et reste corrigeable`() {
        val i = firstEmpty(); vm.selected = i
        vm.input(wrongDigit(i))
        assertEquals(1, vm.errors); assertTrue(vm.isWrong(i))
        vm.input(0)
        assertEquals(0, vm.board[i]); assertEquals(1, vm.errors)
    }

    @Test fun `une case juste ou donnee est verrouillee`() {
        val i = firstEmpty(); vm.selected = i
        vm.input(puzzle.solution[i]); vm.input(wrongDigit(i))
        assertEquals(puzzle.solution[i], vm.board[i]); assertEquals(0, vm.errors)
        val g = puzzle.grid.indexOfFirst { it != 0 }; vm.selected = g
        vm.input(0); assertEquals(puzzle.grid[g], vm.board[g])
    }

    @Test fun `les notes se basculent, ne comptent pas d'erreur et disparaissent chez les voisins`() {
        val i = firstEmpty(); vm.selected = i
        vm.notesMode = true
        vm.input(5); vm.input(7); vm.input(5)
        assertEquals(1 shl 7, vm.notes[i]); assertEquals(0, vm.errors)
        // Un voisin de ligne vide note le chiffre que l'on va poser juste dans la case i.
        val n = puzzle.solution[i]
        val j = (0 until 81).first { it != i && puzzle.grid[it] == 0 && it / 9 == i / 9 }
        vm.selected = j; vm.input(n)
        vm.notesMode = false
        vm.selected = i; vm.input(n)
        assertEquals(0, vm.notes[j] shr n and 1)
        assertEquals(0, vm.notes[i])
    }

    @Test fun `annuler restaure le plateau mais pas l'erreur`() {
        val i = firstEmpty(); vm.selected = i
        vm.input(wrongDigit(i)); vm.undo()
        assertEquals(0, vm.board[i]); assertEquals(1, vm.errors)
        vm.undo() // pile vide : sans effet
        assertEquals(0, vm.board[i])
    }

    @Test fun `l'indice explique un raisonnement sans remplir la case`() {
        val i = firstEmpty(); vm.selected = i
        vm.hint()
        val g = vm.guide!!
        assertEquals(0, vm.board[g.cell]); assertEquals(1, vm.hints); assertEquals(0, vm.errors)
        assertEquals(g.cell, vm.selected)
        assertTrue(g.text.contains(puzzle.solution[g.cell].toString())) // la phrase donne le bon chiffre
        vm.input(puzzle.solution[g.cell]); assertNull(vm.guide) // jouer efface l'indice
    }

    @Test fun `sans raisonnement simple l'indice revele une case`() {
        val empty = IntArray(81)
        ScoreStore(prefs).saveGame(SavedGame(Difficulty.MOYEN, empty, puzzle.solution, empty, IntArray(81), 0, 0, 0))
        val v = newVm(); v.resume(); v.selected = 40
        v.hint()
        assertNull(v.guide); assertEquals(puzzle.solution[40], v.board[40]); assertEquals(1, v.hints)
    }

    @Test fun `un chiffre pose neuf fois est termine`() {
        val n = puzzle.solution[firstEmpty()]
        assertFalse(vm.isDone(n))
        for (i in 0 until 81) if (puzzle.solution[i] == n && puzzle.grid[i] == 0) { vm.selected = i; vm.input(n) }
        assertTrue(vm.isDone(n))
    }

    @Test fun `terminer la grille affiche le resultat, classe le score et efface la sauvegarde`() {
        val last = firstEmpty()
        fillAllExcept(last)
        vm.selected = last; vm.hint(); vm.input(puzzle.solution[last]) // une partie avec 1 indice : 1000 - 50
        val r = vm.screen as Screen.Result
        assertEquals(950, r.entry.score); assertEquals(1, r.rank); assertEquals(1, r.hints)
        assertTrue(r.milestone!!.contains("Première grille"))
        assertNull(vm.saved); assertNull(ScoreStore(prefs).game())
        assertEquals(950, ScoreStore(prefs).top().single().score)
    }

    @Test fun `le chrono est suspendu en pause et hors partie`() {
        vm.tick(); assertEquals(1, vm.seconds)
        vm.pause(); vm.tick(); assertEquals(1, vm.seconds)
        vm.paused = false; vm.goHome(); vm.tick(); assertEquals(1, vm.seconds)
    }

    @Test fun `la partie est sauvegardee a chaque coup et reprise telle quelle par un nouveau modele`() {
        val i = firstEmpty(); vm.selected = i
        vm.input(wrongDigit(i)); vm.notesMode = true
        val j = (0 until 81).first { it != i && puzzle.grid[it] == 0 }; vm.selected = j; vm.input(4)
        repeat(3) { vm.tick() }; vm.goHome()

        val vm2 = newVm()
        val g = assertNotNull(vm2.saved).let { vm2.saved!! }
        assertEquals(wrongDigit(i), g.board[i]); assertEquals(1 shl 4, g.notes[j]); assertEquals(3, g.seconds); assertEquals(1, g.errors)
        vm2.resume()
        assertEquals(Screen.Game, vm2.screen); assertEquals(wrongDigit(i), vm2.board[i]); assertEquals(3, vm2.seconds)
    }

    @Test fun `les notes auto excluent les chiffres de la ligne, de la colonne et du bloc`() {
        val i = firstEmpty()
        vm.autoNotes()
        val m = vm.notes[i]
        assertTrue(m shr puzzle.solution[i] and 1 == 1) // la bonne réponse reste toujours candidate
        for (k in 0 until 81) if (puzzle.grid[k] != 0 && (k / 9 == i / 9 || k % 9 == i % 9)) assertEquals(0, m shr puzzle.grid[k] and 1)
        vm.undo(); assertEquals(0, vm.notes[i])
    }

    @Test fun `en Impossible la cinquieme erreur perd la partie et efface la sauvegarde`() {
        val hard = generate(Difficulty.IMPOSSIBLE, Random(5))
        ScoreStore(prefs).saveGame(SavedGame(Difficulty.IMPOSSIBLE, hard.grid, hard.solution, hard.grid, IntArray(81), 0, 0, 0))
        val v = newVm(); v.resume()
        val empties = hard.grid.indices.filter { hard.grid[it] == 0 }.take(6)
        for ((n, i) in empties.withIndex()) {
            v.selected = i; v.input(if (hard.solution[i] == 9) 1 else hard.solution[i] + 1)
            assertFalse(v.showWrong(i)) // Impossible ne montre jamais les erreurs
            assertEquals(n >= 4, v.lost)
        }
        assertEquals(5, v.errors) // le 6e coup est ignoré
        assertNull(v.saved); assertNull(ScoreStore(prefs).game())
        v.tick(); assertEquals(0, v.seconds)
    }

    private fun startLevel(d: Difficulty, relaxed: Boolean = false): Puzzle {
        val p = generate(d, Random(9))
        ScoreStore(prefs).saveGame(SavedGame(d, p.grid, p.solution, p.grid, IntArray(81), 0, 0, 0, relaxed))
        vm = newVm(); vm.resume(); puzzle = p
        return p
    }

    @Test fun `a Difficile les erreurs restent cachees jusqu'a Verifier, qui coute un indice`() {
        startLevel(Difficulty.DIFFICILE)
        val i = firstEmpty(); vm.selected = i
        vm.input(wrongDigit(i))
        assertTrue(vm.isWrong(i)); assertFalse(vm.showWrong(i))
        vm.check()
        assertTrue(vm.showWrong(i)); assertEquals(1, vm.hints)
        vm.input(puzzle.solution[i]) // une case fausse reste modifiable, et n'est plus rouge
        assertFalse(vm.showWrong(i)); assertEquals(puzzle.solution[i], vm.board[i])
    }

    @Test fun `les indices sont limites a Difficile et interdits a Impossible`() {
        startLevel(Difficulty.DIFFICILE)
        repeat(5) { vm.hint(); vm.check() }
        assertEquals(3, vm.hints)
        startLevel(Difficulty.IMPOSSIBLE)
        vm.hint(); vm.check(); assertEquals(0, vm.hints)
    }

    @Test fun `a Facile un chiffre repete est signale, pas aux autres niveaux`() {
        val i = firstEmpty(); vm.selected = i
        val twin = (0 until 81).first { it != i && puzzle.grid[it] != 0 && it / 9 == i / 9 }
        vm.input(puzzle.grid[twin])
        assertTrue(vm.inConflict(i)); assertTrue(vm.inConflict(twin))
        startLevel(Difficulty.MOYEN)
        val j = firstEmpty(); vm.selected = j
        vm.input(puzzle.grid[(0 until 81).first { it != j && puzzle.grid[it] != 0 && it / 9 == j / 9 }])
        assertFalse(vm.inConflict(j))
    }

    @Test fun `les notes auto n'existent qu'a Facile`() {
        startLevel(Difficulty.MOYEN)
        vm.autoNotes(); assertTrue(vm.notes.all { it == 0 })
    }

    @Test fun `le mode detente n'a ni chrono ni classement`() {
        startLevel(Difficulty.FACILE, relaxed = true)
        vm.tick(); assertEquals(0, vm.seconds)
        fillAllExcept(-1)
        val r = vm.screen as Screen.Result
        assertTrue(r.relaxed); assertNull(r.rank); assertNull(r.milestone)
        assertTrue(ScoreStore(prefs).top().isEmpty()); assertNull(vm.last)
    }

    @Test fun `Coco encourage a la troisieme erreur et aux paliers, pas quand les erreurs sont cachees`() {
        val i = firstEmpty(); vm.selected = i
        repeat(3) { vm.input(wrongDigit(i)); vm.input(0) }
        assertTrue(vm.coco!!.contains("Pas de panique"))
        startLevel(Difficulty.DIFFICILE)
        val j = firstEmpty(); vm.selected = j
        repeat(3) { vm.input(wrongDigit(j)); vm.input(0) }
        assertNull(vm.coco)
    }

    @Test fun `les autres niveaux n'ont pas de limite d'erreurs`() {
        val i = firstEmpty(); vm.selected = i
        repeat(6) { vm.input(wrongDigit(i)); vm.input(0) ; vm.input(wrongDigit(i)) }
        assertFalse(vm.lost)
    }

    @Test fun `le classement garde dix scores par niveau avec leur detail`() {
        val s = ScoreStore(prefs)
        repeat(10) { s.add(ScoreEntry(5000 - it, Difficulty.IMPOSSIBLE, 0L)) }
        assertEquals(1, s.add(ScoreEntry(100, Difficulty.FACILE, 1L, seconds = 90, errors = 2, hints = 1)))
        assertEquals(11, s.top().size)
        assertEquals(ScoreEntry(100, Difficulty.FACILE, 1L, 90, 2, 1), s.top().first { it.difficulty == Difficulty.FACILE })
        assertNull(s.add(ScoreEntry(10, Difficulty.IMPOSSIBLE, 2L)))
        prefs.map["top"] = "300|MOYEN|5" // ancien format à 3 champs
        assertEquals(ScoreEntry(300, Difficulty.MOYEN, 5L), s.top().single())
    }

    @Test fun `l'ecran des regles garde la partie en cours et revient a l'accueil`() {
        vm.showRules(); assertEquals(Screen.Rules, vm.screen); assertNotNull(vm.saved)
        vm.showSettings(); assertEquals(Screen.Settings, vm.screen); assertNotNull(vm.saved)
        vm.goHome(); assertEquals(Screen.Home, vm.screen)
    }

    @Test fun `le theme choisi est memorise et le theme clair est le defaut`() {
        assertEquals(AppTheme.CLAIR, vm.theme)
        vm.chooseTheme(AppTheme.SOMBRE)
        assertEquals(AppTheme.SOMBRE, newVm().theme)
        prefs.map["theme"] = "n'importe quoi"
        assertEquals(AppTheme.CLAIR, newVm().theme)
    }

    @Test fun `une sauvegarde corrompue est ignoree`() {
        prefs.map["game"] = "abc|def"
        assertNull(newVm().saved)
    }
}
