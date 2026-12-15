package app.sofakat.launcher.home

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import app.sofakat.launcher.apps.Apps
import app.sofakat.launcher.apps.InstalledApp
import app.sofakat.launcher.media.MediaSessions
import app.sofakat.launcher.weather.WeatherReports
import app.sofakat.launcher.theme.Palette
import app.sofakat.launcher.theme.Palettes
import app.sofakat.launcher.theme.SofakatTheme
import app.sofakat.launcher.theme.googleSansFlex
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Loads what the home screen shows and draws it. Used by both HomeActivity and the music
 * overlay. [refreshKey] reloads the app lists, e.g. after apps were installed.
 */
@Composable
fun HomeContent(refreshKey: Int, allAppsOpen: Boolean, focus: FocusTarget, actions: HomeActions) {
    val context = LocalContext.current
    val look = remember { HomeLook.get(context) }
    val wallpaper by produceState(HomeLook.cachedWallpaper) {
        value = withContext(Dispatchers.IO) { HomeLook.wallpaper(context) }
    }
    val allApps by produceState(emptyList<InstalledApp>(), refreshKey) {
        value = withContext(Dispatchers.Default) { Apps.installed(context) }
    }
    val dockApps by produceState(Apps.dock, refreshKey) {
        value = withContext(Dispatchers.Default) { Apps.installedDock(context) }
    }
    val playback by MediaSessions.playback.collectAsState()
    val weather by WeatherReports.weather.collectAsState()

    SofakatTheme(look.palette, look.fonts) {
        HomeScreen(
            wallpaper = wallpaper,
            dockApps = dockApps,
            allApps = allApps,
            allAppsOpen = allAppsOpen,
            focus = focus,
            playback = playback,
            weather = weather,
            actions = actions,
        )
    }
}

/** Palette, font and wallpaper, loaded once and kept, since the overlay may open often. */
private object HomeLook {
    // Wallpaper and colour choice arrive with settings in Phase 3.
    private const val WALLPAPER = Wallpapers.DUSK_COAST

    class Look(val palette: Palette, val fonts: FontFamily)

    private var look: Look? = null
    var cachedWallpaper: ImageBitmap? = null
        private set

    fun get(context: Context): Look = look ?: run {
        val json = context.assets.open("palettes.json").bufferedReader().use { it.readText() }
        Look(Palettes.parse(json).getValue(WALLPAPER).pick(null), googleSansFlex(context.assets)).also { look = it }
    }

    /** About 8 MB at 1920 x 1080, so there's only ever one copy. */
    fun wallpaper(context: Context): ImageBitmap? = cachedWallpaper
        ?: Wallpapers.load(context.applicationContext, WALLPAPER)?.asImageBitmap()?.also { cachedWallpaper = it }
}
