package local.sudoku

import kotlin.random.Random

/** [holes] = cases vidées ; [multiplier] pondère le score. */
enum class Difficulty(val label: String, val holes: Int, val multiplier: Int) {
    FACILE("Facile", 40, 1),
    MOYEN("Moyen", 50, 2),
    DIFFICILE("Difficile", 56, 3),
}

class Puzzle(val grid: IntArray, val solution: IntArray)

/** Score = multiplicateur × (1000 − secondes − 100 × erreurs), plancher à 100 avant multiplication. */
fun computeScore(d: Difficulty, seconds: Int, errors: Int): Int =
    d.multiplier * maxOf(100, 1000 - seconds - 100 * errors)

fun generate(d: Difficulty, rnd: Random = Random): Puzzle {
    val solution = IntArray(81)
    solve(solution, 1, rnd)
    val grid = solution.copyOf()
    var removed = 0
    for (i in (0 until 81).shuffled(rnd)) {
        if (removed == d.holes) break
        val v = grid[i]
        grid[i] = 0
        // On ne garde le trou que si la solution reste unique.
        if (solve(grid.copyOf(), 2, null) == 1) removed++ else grid[i] = v
    }
    return Puzzle(grid, solution)
}

private fun candidates(g: IntArray, i: Int): Int {
    val r = i / 9
    val c = i % 9
    val br = r / 3 * 3
    val bc = c / 3 * 3
    var used = 0
    for (k in 0 until 9) {
        used = used or (1 shl g[r * 9 + k]) or (1 shl g[k * 9 + c]) or
            (1 shl g[(br + k / 3) * 9 + bc + k % 3])
    }
    return 0x3FE and used.inv() // bits 1..9 libres (le bit 0 = case vide est ignoré)
}

/**
 * Backtracking avec la case la plus contrainte d'abord. Compte les solutions jusqu'à [limit].
 * Si [rnd] est fourni, essaie les chiffres dans le désordre et laisse [g] rempli à la première solution.
 */
internal fun solve(g: IntArray, limit: Int, rnd: Random?): Int {
    var best = -1
    var bestMask = 0
    var bestCount = 10
    for (i in 0 until 81) {
        if (g[i] != 0) continue
        val m = candidates(g, i)
        val n = Integer.bitCount(m)
        if (n < bestCount) {
            best = i; bestMask = m; bestCount = n
            if (n <= 1) break
        }
    }
    if (best == -1) return 1
    if (bestCount == 0) return 0
    var digits = (1..9).filter { bestMask shr it and 1 == 1 }
    if (rnd != null) digits = digits.shuffled(rnd)
    var found = 0
    for (d in digits) {
        g[best] = d
        found += solve(g, limit - found, rnd)
        if (rnd != null && found > 0) return found
        g[best] = 0
        if (found >= limit) break
    }
    return found
}
