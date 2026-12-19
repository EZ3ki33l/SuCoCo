package local.sudoku

import kotlin.random.Random

/**
 * Un niveau et ses règles. [holes] = cases vidées (81 = autant que possible, grille minimale) ; [multiplier] pondère le score.
 * [lives] = erreurs permises avant la défaite (null = illimité) ; [hintCost] = points retirés (avant multiplicateur) par indice ;
 * [maxHints] = indices permis (null = illimité) ; [showErrors] = un chiffre faux devient rouge tout de suite (sinon seulement après « Vérifier ») ;
 * [autoNotes] = bouton « notes auto » ; [conflicts] = les cases en conflit avec un chiffre faux sont surlignées.
 */
enum class Difficulty(
    val label: String, val holes: Int, val multiplier: Int,
    val lives: Int? = null, val hintCost: Int = 150, val maxHints: Int? = null,
    val showErrors: Boolean = true, val autoNotes: Boolean = false, val conflicts: Boolean = false,
) {
    FACILE("Facile", 40, 1, hintCost = 50, autoNotes = true, conflicts = true),
    MOYEN("Moyen", 50, 2, hintCost = 100),
    DIFFICILE("Difficile", 56, 3, maxHints = 3, showErrors = false),
    EXPERT("Expert", 81, 4, maxHints = 2, showErrors = false),
    IMPOSSIBLE("Impossible", 81, 5, lives = 5, maxHints = 0, showErrors = false),
}

/** « Impossible » : au moins ce nombre de cases doivent rester bloquées pour les règles simples (mesuré : ~1 grille minimale sur 4). */
internal const val MIN_UNRESOLVED = 45
/** « Expert » : bloquée pour les règles simples (au moins ce nombre de cases), mais résolue en ajoutant les paires. */
internal const val MIN_STUCK = 6
private const val MAX_TRIES = 200

class Puzzle(val grid: IntArray, val solution: IntArray)

/** Score = multiplicateur × (1000 − secondes/5 − 100 × erreurs − coût × indices), plancher à 100 avant multiplication. */
fun computeScore(d: Difficulty, seconds: Int, errors: Int, hints: Int = 0): Int =
    d.multiplier * maxOf(100, 1000 - seconds / 5 - 100 * errors - d.hintCost * hints)

fun generate(d: Difficulty, rnd: Random = Random): Puzzle {
    if (d != Difficulty.IMPOSSIBLE && d != Difficulty.EXPERT) return dig(newSolution(rnd), d.holes, rnd)
    // Grilles minimales, tirées jusqu'à en trouver une du bon niveau ; à défaut, la plus dure vue.
    var best: Puzzle? = null
    var bestScore = -1
    repeat(MAX_TRIES) {
        val p = dig(newSolution(rnd), d.holes, rnd)
        val u = unresolvedBySingles(p.grid)
        if (d == Difficulty.IMPOSSIBLE) {
            if (u > bestScore) { best = p; bestScore = u }
            // Impossible : même les paires ne suffisent pas.
            if (u >= MIN_UNRESOLVED && unresolvedByPairs(p.grid) > 0) return p
        } else {
            // Expert : bloquée sans les paires (u élevé), débloquée avec (aucune case ne reste).
            val ok = unresolvedByPairs(p.grid) == 0
            if (ok && u >= MIN_STUCK) return p
            if (ok && u > bestScore) { best = p; bestScore = u }
        }
    }
    return best ?: dig(newSolution(rnd), d.holes, rnd)
}

private fun newSolution(rnd: Random) = IntArray(81).also { solve(it, 1, rnd) }

private fun dig(solution: IntArray, holes: Int, rnd: Random): Puzzle {
    val grid = solution.copyOf()
    var removed = 0
    for (i in (0 until 81).shuffled(rnd)) {
        if (removed == holes) break
        val v = grid[i]
        grid[i] = 0
        // On ne garde le trou que si la solution reste unique.
        if (solve(grid.copyOf(), 2, null) == 1) removed++ else grid[i] = v
    }
    return Puzzle(grid, solution)
}

private val UNITS: List<IntArray> = (0 until 9).flatMap { k ->
    listOf(
        IntArray(9) { k * 9 + it },
        IntArray(9) { it * 9 + k },
        IntArray(9) { (k / 3 * 3 + it / 3) * 9 + k % 3 * 3 + it % 3 },
    )
}

/** Cases que les seules règles « un seul candidat » (dans la case, ou dans sa ligne/colonne/bloc) ne résolvent pas. */
internal fun unresolvedBySingles(grid: IntArray) = reduce(grid, pairs = false)

/** Comme [unresolvedBySingles], avec en plus les paires nues (deux cases d'une unité qui n'ont que les deux mêmes candidats). */
internal fun unresolvedByPairs(grid: IntArray) = reduce(grid, pairs = true)

private fun reduce(grid: IntArray, pairs: Boolean): Int {
    val g = grid.copyOf()
    val cand = IntArray(81) { if (g[it] == 0) candidates(g, it) else 0 }
    fun place(i: Int, d: Int) {
        g[i] = d; cand[i] = 0
        for (u in UNITS) if (i in u) for (k in u) cand[k] = cand[k] and (1 shl d).inv()
    }
    do {
        var progress = false
        for (i in 0 until 81) if (g[i] == 0 && Integer.bitCount(cand[i]) == 1) { place(i, Integer.numberOfTrailingZeros(cand[i])); progress = true }
        for (u in UNITS) for (d in 1..9) {
            if (u.any { g[it] == d }) continue
            val spots = u.filter { cand[it] shr d and 1 == 1 }
            if (spots.size == 1) { place(spots[0], d); progress = true }
        }
        if (pairs && !progress) for (u in UNITS) {
            val two = u.filter { Integer.bitCount(cand[it]) == 2 }
            for (a in two) for (b in two) if (a < b && cand[a] == cand[b]) for (k in u) {
                if (k != a && k != b && cand[k] and cand[a] != 0) { cand[k] = cand[k] and cand[a].inv(); progress = true }
            }
        }
    } while (progress)
    return g.count { it == 0 }
}

/** Un coup logique simple : [cell] ne peut contenir que [digit], soit parce qu'il est seul candidat de la case ([unit] = null), soit seul de son [unit] (ligne, colonne ou bloc). */
class Single(val cell: Int, val digit: Int, val unit: IntArray?, val unitName: String?)

/** Cherche un coup simple dans [g] (0 = vide), en préférant la case [prefer]. */
internal fun findSingle(g: IntArray, prefer: Int): Single? {
    val empty = (0 until 81).filter { g[it] == 0 }.sortedBy { if (it == prefer) 0 else 1 }
    for (i in empty) {
        val m = candidates(g, i)
        if (Integer.bitCount(m) == 1) return Single(i, Integer.numberOfTrailingZeros(m), null, null)
    }
    for ((n, u) in UNITS.withIndex()) for (d in 1..9) {
        if (u.any { g[it] == d }) continue
        val spots = u.filter { g[it] == 0 && candidates(g, it) shr d and 1 == 1 }
        if (spots.size == 1) return Single(spots[0], d, u, listOf("cette ligne", "cette colonne", "ce bloc")[n % 3])
    }
    return null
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
