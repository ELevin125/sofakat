package app.sofakat.launcher.settings

/** The dock's apps, by package name, in order. Plain list rules, so they can be tested. */
object DockOrder {
    /** The first-run dock (docs/DECISIONS.md). Missing apps are skipped on screen. */
    val DEFAULT = listOf(
        "com.google.android.youtube.tv",
        "com.google.android.youtube.tvmusic",
        "com.crunchyroll.crunchyroid",
        "com.amazon.amazonvideo.livingroom",
    )

    /** More than this and the dock no longer fits across the screen with one app open. */
    const val MAX = 7

    fun isFull(dock: List<String>) = dock.size >= MAX

    /** Adds to the end. Already there, or full: unchanged. */
    fun pin(dock: List<String>, app: String) = if (app in dock || isFull(dock)) dock else dock + app

    fun unpin(dock: List<String>, app: String) = dock - app

    /** Moves [app] [by] places (negative is left), stopping at the ends. */
    fun move(dock: List<String>, app: String, by: Int): List<String> {
        val from = dock.indexOf(app)
        if (from < 0) return dock
        val to = (from + by).coerceIn(0, dock.lastIndex)
        if (to == from) return dock
        return dock.toMutableList().apply { removeAt(from); add(to, app) }
    }

    fun save(dock: List<String>) = dock.joinToString(",")

    /** Null (never saved) means the default dock; an empty string is a dock the user emptied. */
    fun load(saved: String?): List<String> =
        saved?.split(',')?.map { it.trim() }?.filter { it.isNotEmpty() }?.distinct()?.take(MAX) ?: DEFAULT
}
