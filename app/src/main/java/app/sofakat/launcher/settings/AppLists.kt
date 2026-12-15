package app.sofakat.launcher.settings

/** Saved lists of apps, such as hidden apps, by package name. Plain rules, so they can be tested. */
object AppLists {
    /** Adds [app] if it's missing, otherwise takes it out. */
    fun toggle(apps: List<String>, app: String): List<String> = if (app in apps) apps - app else apps + app

    fun save(apps: List<String>): String = apps.joinToString(",")

    /** Null (never saved) gives [default]; an empty string is a list someone emptied. */
    fun load(saved: String?, default: List<String>): List<String> =
        saved?.split(',')?.filter { it.isNotBlank() }?.distinct() ?: default
}
