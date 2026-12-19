package local.sudoku

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class EngineTest {
    private fun valid(s: IntArray): Boolean {
        val full = (1..9).toSet()
        return (0 until 9).all { k ->
            (0 until 9).map { s[k * 9 + it] }.toSet() == full &&
                (0 until 9).map { s[it * 9 + k] }.toSet() == full &&
                (0 until 9).map { s[(k / 3 * 3 + it / 3) * 9 + k % 3 * 3 + it % 3] }.toSet() == full
        }
    }

    @Test fun `chaque difficulte donne une solution valide, coherente et le bon nombre de trous`() {
        for (d in Difficulty.entries) {
            val p = generate(d, Random(42))
            assertTrue("solution invalide ($d)", valid(p.solution))
            if (d != Difficulty.IMPOSSIBLE && d != Difficulty.EXPERT) assertEquals(d.holes, p.grid.count { it == 0 })
            assertTrue(p.grid.indices.all { p.grid[it] == 0 || p.grid[it] == p.solution[it] })
        }
    }

    @Test fun `la grille generee a une solution unique`() {
        val p = generate(Difficulty.DIFFICILE, Random(7))
        // Résoudre par une autre voie aléatoire doit retomber sur la même solution.
        repeat(3) { seed ->
            val g = p.grid.copyOf()
            assertEquals(1, solve(g, 1, Random(seed)))
            assertTrue(g.contentEquals(p.solution))
        }
    }

    @Test fun `impossible est une grille minimale que les regles simples ne resolvent pas`() {
        val p = generate(Difficulty.IMPOSSIBLE, Random(5))
        assertTrue(p.grid.count { it == 0 } >= 54)
        assertTrue(unresolvedBySingles(p.grid) >= MIN_UNRESOLVED)
        assertEquals(1, solve(p.grid.copyOf(), 2, null)) // solution unique
        assertEquals(0, unresolvedBySingles(generate(Difficulty.FACILE, Random(5)).grid)) // le niveau facile reste simple
    }

    @Test fun `expert est bloque pour les regles simples mais resolu par les paires, impossible resiste aux paires`() {
        val e = generate(Difficulty.EXPERT, Random(11))
        assertTrue(unresolvedBySingles(e.grid) >= MIN_STUCK)
        assertEquals(0, unresolvedByPairs(e.grid))
        assertEquals(1, solve(e.grid.copyOf(), 2, null))
        assertTrue(unresolvedByPairs(generate(Difficulty.IMPOSSIBLE, Random(5)).grid) > 0)
    }

    @Test fun `findSingle donne un coup juste, en preferant la case demandee`() {
        val p = generate(Difficulty.FACILE, Random(2))
        val empty = p.grid.indices.filter { p.grid[it] == 0 }
        for (prefer in listOf(-1, empty.last())) {
            val s = findSingle(p.grid, prefer)!!
            assertEquals(p.solution[s.cell], s.digit)
            assertTrue(s.unit == null || s.cell in s.unit!!)
        }
        assertEquals(null, findSingle(IntArray(81), -1)) // grille vide : aucun raisonnement simple
    }

    @Test fun `score selon difficulte, temps et erreurs`() {
        assertEquals(1000, computeScore(Difficulty.FACILE, 0, 0))
        assertEquals(3 * (1000 - 40 - 100), computeScore(Difficulty.DIFFICILE, 200, 1))
        assertEquals(820, computeScore(Difficulty.FACILE, 900, 0)) // 15 min restent bien classées
        assertEquals(1000 - 50, computeScore(Difficulty.FACILE, 0, 0, hints = 1)) // indice bon marché à Facile
        assertEquals(3 * (1000 - 150), computeScore(Difficulty.DIFFICILE, 0, 0, hints = 1))
        assertEquals(2 * 100, computeScore(Difficulty.MOYEN, 99999, 9)) // plancher
    }

    @Test fun `sauvegarde aller-retour et texte corrompu`() {
        val p = generate(Difficulty.FACILE, Random(1))
        val notes = IntArray(81).also { it[0] = 0b1010 }
        val g = SavedGame(Difficulty.MOYEN, p.grid, p.solution, p.grid, notes, 2, 1, 345, relaxed = true)
        val r = SavedGame.decode(g.encode())!!
        assertEquals(Difficulty.MOYEN, r.difficulty)
        assertTrue(r.grid.contentEquals(p.grid) && r.solution.contentEquals(p.solution) && r.notes.contentEquals(notes))
        assertEquals(listOf(2, 1, 345), listOf(r.errors, r.hints, r.seconds))
        assertEquals(null, SavedGame.decode("n'importe quoi"))
        assertTrue(r.relaxed)
        val old = SavedGame.decode(g.encode().substringBeforeLast('|'))!! // ancien format, sans le réglage détente
        assertEquals(listOf(345, false), listOf(old.seconds, old.relaxed))
        val mid = SavedGame.decode(g.encode().substringBeforeLast('|') + "|100|1")!! // version intermédiaire : jour + détente
        assertTrue(mid.relaxed)
        assertEquals(null, SavedGame.decode(g.encode().substringBeforeLast('|').substringBeforeLast('|')))
    }
}
