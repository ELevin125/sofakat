package app.sofakat.launcher.home

import android.os.SystemClock
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import app.sofakat.launcher.screensaver.MusicMode
import app.sofakat.launcher.screensaver.ScreensaverContent
import kotlinx.coroutines.delay
import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import app.sofakat.launcher.apps.Apps
import app.sofakat.launcher.apps.InstalledApp
import app.sofakat.launcher.media.MediaSessions
import app.sofakat.launcher.settings.Choices
import app.sofakat.launcher.settings.CustomWallpapers
import app.sofakat.launcher.settings.LauncherSettings
import app.sofakat.launcher.settings.SettingsNav
import app.sofakat.launcher.theme.Palettes
import app.sofakat.launcher.theme.SofakatTheme
import app.sofakat.launcher.theme.WallpaperPalettes
import app.sofakat.launcher.theme.googleSansFlex
import app.sofakat.launcher.weather.WeatherReports
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Loads what the home screen shows and draws it. Used by both HomeActivity and the music
 * overlay. [refreshKey] reloads the app lists, e.g. after apps were installed.
 */
@Composable
fun HomeContent(
    refreshKey: Int,
    allAppsOpen: Boolean,
    appMenu: AppMenu,
    settings: SettingsNav,
    musicMode: MusicMode,
    focus: FocusTarget,
    actions: HomeActions,
) {
    val context = LocalContext.current
    val fonts = remember { HomeLook.fonts(context) }
    val saved by LauncherSettings.choices(context).collectAsState()
    val choices = saved ?: Choices()
    val colours = remember(choices.wallpaper) { HomeLook.palettes(context, choices.wallpaper) }

    // The old wallpaper stays up until the new one has loaded, so changing it never flashes black.
    var wallpaper by remember { mutableStateOf(HomeLook.cachedWallpaper(choices.wallpaper)) }
    LaunchedEffect(choices.wallpaper) {
        wallpaper = withContext(Dispatchers.IO) { HomeLook.wallpaper(context, choices.wallpaper) }
    }
    val allApps by produceState(emptyList<InstalledApp>(), refreshKey, choices.dock) {
        value = withContext(Dispatchers.Default) { Apps.installed(context, choices.dock) }
    }
    val dockApps by produceState(Apps.lastDock, refreshKey, choices.dock) {
        value = withContext(Dispatchers.Default) { Apps.installedDock(context, choices.dock) }
    }
    val custom by CustomWallpapers.list(context).collectAsState()
    val wallpapers = Choices.BUILT_IN_WALLPAPERS + custom.orEmpty()
    val playback by MediaSessions.playback.collectAsState()
    val weather by WeatherReports.weather.collectAsState()

    // Music on Home: keep the screen awake, so Android's screensaver never pauses it, and after
    // a quiet minute show Sofakat's own over the home screen instead (MusicMode).
    val playing = playback?.playing == true && musicMode.hostVisible
    val view = LocalView.current
    DisposableEffect(playing) {
        view.keepScreenOn = playing
        onDispose { view.keepScreenOn = false }
    }
    LaunchedEffect(playing, musicMode.lastKeyMs) {
        if (playing) {
            delay(musicMode.lastKeyMs + MusicMode.IDLE_MS - SystemClock.elapsedRealtime())
            musicMode.start()
        } else if (musicMode.active && !musicMode.preview) {
            delay(MusicMode.STOPPED_GRACE_MS)
            musicMode.stop()
        }
    }

    Box(Modifier.fillMaxSize()) {
    SofakatTheme(colours.pick(choices.colour), fonts) {
        HomeScreen(
            wallpaper = wallpaper,
            dockApps = dockApps,
            allApps = allApps,
            allAppsOpen = allAppsOpen,
            appMenu = appMenu,
            settings = settings,
            choices = choices,
            colourOptions = colours.options,
            wallpapers = wallpapers,
            focus = focus,
            playback = playback.takeIf { choices.nowPlaying },
            weather = weather.takeIf { choices.weather },
            actions = actions,
            resting = musicMode.active,
        )
    }
    // It brings itself in (ScreensaverContent), and fades out on a key press.
    AnimatedVisibility(musicMode.active, enter = EnterTransition.None, exit = fadeOut(tween(400))) {
        ScreensaverContent(overHome = true, alwaysShowSong = !musicMode.preview)
    }
    }
}

/** Colours, font and wallpaper, loaded once and kept, since the overlay may open often. */
internal object HomeLook {
    private var fonts: FontFamily? = null
    private var builtInPalettes: Map<String, WallpaperPalettes>? = null
    private val customPalettes = mutableMapOf<String, WallpaperPalettes>()

    /** Only one full-size wallpaper is kept: about 8 MB at 1920 x 1080. */
    private var cached: Pair<String, ImageBitmap>? = null

    fun fonts(context: Context): FontFamily = fonts ?: googleSansFlex(context.assets).also { fonts = it }

    fun palettes(context: Context, wallpaper: String): WallpaperPalettes {
        val builtIn = builtInPalettes ?: run {
            val json = context.assets.open("palettes.json").bufferedReader().use { it.readText() }
            Palettes.parse(json).also { builtInPalettes = it }
        }
        builtIn[wallpaper]?.let { return it }
        customPalettes[wallpaper]?.let { return it }
        // A picture's own schemes, saved when it was added. If they're lost, the default wallpaper's.
        return (CustomWallpapers.palettes(context, wallpaper) ?: builtIn.getValue(Choices.BUILT_IN_WALLPAPERS.first()))
            .also { customPalettes[wallpaper] = it }
    }

    fun cachedWallpaper(wallpaper: String): ImageBitmap? = cached?.takeIf { it.first == wallpaper }?.second

    fun wallpaper(context: Context, wallpaper: String): ImageBitmap? = cachedWallpaper(wallpaper)
        ?: Wallpapers.load(context.applicationContext, wallpaper)?.asImageBitmap()?.also { cached = wallpaper to it }
}
