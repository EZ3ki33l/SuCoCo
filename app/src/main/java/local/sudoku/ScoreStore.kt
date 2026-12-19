package local.sudoku

import android.content.Context
import android.content.SharedPreferences

data class ScoreEntry(val score: Int, val difficulty: Difficulty, val date: Long, val seconds: Int = 0, val errors: Int = 0, val hints: Int = 0)

/** Dernier score + 10 meilleurs par niveau, en SharedPreferences ("score|difficulté|date|secondes|erreurs|indices" séparés par ';'). */
class ScoreStore(private val prefs: SharedPreferences) {
    constructor(context: Context) : this(context.getSharedPreferences("scores", Context.MODE_PRIVATE))

    // Série de victoires abandonnée : on purge la clé laissée par les anciennes versions.
    init { prefs.edit().remove("streak").apply() }

    fun last(): ScoreEntry? = prefs.getString("last", null)?.let(::parse)

    fun top(): List<ScoreEntry> =
        prefs.getString("top", "")!!.split(';').mapNotNull(::parse)

    /** Enregistre le score ; renvoie son rang (1-10) dans le classement de son niveau, ou null s'il n'y entre pas. */
    fun add(e: ScoreEntry): Int? {
        // sortedByDescending est stable : à score égal, l'ancien reste devant.
        val level = (top().filter { it.difficulty == e.difficulty } + e).sortedByDescending { it.score }.take(10)
        val all = top().filter { it.difficulty != e.difficulty } + level
        prefs.edit()
            .putString("last", format(e))
            .putString("top", all.joinToString(";", transform = ::format))
            .apply()
        val rank = level.indexOf(e)
        return if (rank >= 0) rank + 1 else null
    }

    fun theme(): AppTheme = AppTheme.entries.firstOrNull { it.name == prefs.getString("theme", null) } ?: AppTheme.CLAIR

    /** Réglage oui/non (« chrono », « vibrations ») ; en texte comme le reste, pour rester dans le même format. */
    fun flag(key: String, default: Boolean) = prefs.getString(key, null)?.let { it == "1" } ?: default

    fun saveFlag(key: String, v: Boolean) { prefs.edit().putString(key, if (v) "1" else "0").apply() }

    fun saveTheme(t: AppTheme) { prefs.edit().putString("theme", t.name).apply() }

    fun game(): SavedGame? = prefs.getString("game", null)?.let(SavedGame::decode)

    fun saveGame(g: SavedGame?) {
        prefs.edit().apply { if (g == null) remove("game") else putString("game", g.encode()) }.apply()
    }

    private fun format(e: ScoreEntry) = "${e.score}|${e.difficulty.name}|${e.date}|${e.seconds}|${e.errors}|${e.hints}"

    // Les anciennes entrées n'ont que 3 champs : les détails valent alors 0.
    private fun parse(s: String): ScoreEntry? = runCatching {
        val f = s.split('|')
        ScoreEntry(f[0].toInt(), Difficulty.valueOf(f[1]), f[2].toLong(), f.getOrNull(3)?.toInt() ?: 0, f.getOrNull(4)?.toInt() ?: 0, f.getOrNull(5)?.toInt() ?: 0)
    }.getOrNull()
}
