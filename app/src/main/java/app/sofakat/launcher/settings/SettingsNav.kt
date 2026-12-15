package app.sofakat.launcher.settings

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

enum class SettingsPage { MAIN, STYLE, PICK_WALLPAPER, DOCK, ADD_TO_DOCK, SCREENSAVER, WEATHER, MUSIC, HIDDEN_APPS }

/**
 * Which settings page is open, if any. Held by the host (the activity or the overlay) because
 * Back reaches the host first: it goes up one page, then closes.
 */
class SettingsNav {
    var page by mutableStateOf<SettingsPage?>(null)
        private set

    val isOpen get() = page != null

    /** Bumped by the host when a permission answer comes back, so the page checks again. */
    var accessKey by mutableIntStateOf(0)

    fun open(to: SettingsPage = SettingsPage.MAIN) {
        page = to
    }

    fun close() {
        page = null
    }

    /** Returns false if settings were already closed, so the host can handle Back itself. */
    fun back(): Boolean {
        page = when (page ?: return false) {
            SettingsPage.MAIN -> null
            SettingsPage.STYLE -> SettingsPage.MAIN
            SettingsPage.PICK_WALLPAPER -> SettingsPage.STYLE
            SettingsPage.DOCK, SettingsPage.SCREENSAVER, SettingsPage.WEATHER, SettingsPage.MUSIC,
            SettingsPage.HIDDEN_APPS -> SettingsPage.MAIN
            SettingsPage.ADD_TO_DOCK -> SettingsPage.DOCK
        }
        return true
    }
}
