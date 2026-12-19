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
            assertEquals(d.holes, p.grid.count { it == 0 })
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

    @Test fun `score selon difficulte, temps et erreurs`() {
        assertEquals(1000, computeScore(Difficulty.FACILE, 0, 0))
        assertEquals(3 * 700, computeScore(Difficulty.DIFFICILE, 200, 1))
        assertEquals(2 * 100, computeScore(Difficulty.MOYEN, 99999, 9)) // plancher
    }
}
