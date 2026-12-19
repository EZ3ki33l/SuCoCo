package local.sudoku

/** Partie en cours, sérialisée en une ligne : difficulté|grille|solution|plateau|notes|erreurs|indices|secondes|détente. */
class SavedGame(
    val difficulty: Difficulty,
    val grid: IntArray,
    val solution: IntArray,
    val board: IntArray,
    val notes: IntArray, // masque de bits par case : bit n = chiffre n noté
    val errors: Int,
    val hints: Int,
    val seconds: Int,
    val relaxed: Boolean = false, // mode détente : sans chrono, hors classement
) {
    fun encode() = listOf(
        difficulty.name, grid.joinToString(""), solution.joinToString(""), board.joinToString(""),
        notes.joinToString(","), errors, hints, seconds, if (relaxed) 1 else 0,
    ).joinToString("|")

    companion object {
        /** Renvoie null si le texte est corrompu : on repart alors sans partie sauvegardée. */
        fun decode(s: String): SavedGame? = runCatching {
            val f = s.split('|')
            fun digits(x: String) = IntArray(x.length) { x[it].digitToInt() }.also { require(it.size == 81) }
            SavedGame(
                Difficulty.valueOf(f[0]), digits(f[1]), digits(f[2]), digits(f[3]),
                f[4].split(',').map { it.toInt() }.toIntArray().also { require(it.size == 81) },
                f[5].toInt(), f[6].toInt(), f[7].toInt(),
                f.size > 8 && f.last() == "1", // absent des plus anciennes sauvegardes ; le champ « jour » d'une version intermédiaire est ignoré
            )
        }.getOrNull()
    }
}
