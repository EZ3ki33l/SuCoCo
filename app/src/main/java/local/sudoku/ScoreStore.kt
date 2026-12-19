package local.sudoku

import android.content.Context

data class ScoreEntry(val score: Int, val difficulty: Difficulty, val date: Long)

/** Dernier score + 10 meilleurs, en SharedPreferences ("score|difficulté|date" séparés par ';'). */
class ScoreStore(context: Context) {
    private val prefs = context.getSharedPreferences("scores", Context.MODE_PRIVATE)

    fun last(): ScoreEntry? = prefs.getString("last", null)?.let(::parse)

    fun top(): List<ScoreEntry> =
        prefs.getString("top", "")!!.split(';').mapNotNull(::parse)

    /** Enregistre le score ; renvoie son rang (1-10) dans le classement, ou null s'il n'y entre pas. */
    fun add(e: ScoreEntry): Int? {
        // sortedByDescending est stable : à score égal, l'ancien reste devant.
        val top = (top() + e).sortedByDescending { it.score }.take(10)
        prefs.edit()
            .putString("last", format(e))
            .putString("top", top.joinToString(";", transform = ::format))
            .apply()
        val rank = top.indexOf(e)
        return if (rank >= 0) rank + 1 else null
    }

    private fun format(e: ScoreEntry) = "${e.score}|${e.difficulty.name}|${e.date}"

    private fun parse(s: String): ScoreEntry? = runCatching {
        val (score, diff, date) = s.split('|')
        ScoreEntry(score.toInt(), Difficulty.valueOf(diff), date.toLong())
    }.getOrNull()
}
