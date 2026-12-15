package app.sofakat.launcher.screensaver

import app.sofakat.launcher.home.Art
import app.sofakat.launcher.home.CoverBehind
import app.sofakat.launcher.home.rememberShownPlayback
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.AnimatedVisibility
import kotlinx.coroutines.launch
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Animatable
import android.text.format.DateFormat
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import app.sofakat.launcher.home.HomeLook
import app.sofakat.launcher.home.TintedIcon
import app.sofakat.launcher.home.Wallpapers
import app.sofakat.launcher.home.iconOf
import app.sofakat.launcher.media.MediaSessions
import app.sofakat.launcher.media.Playback
import app.sofakat.launcher.settings.Choices
import app.sofakat.launcher.settings.CustomWallpapers
import app.sofakat.launcher.settings.LauncherSettings
import app.sofakat.launcher.theme.Label
import app.sofakat.launcher.theme.LocalPalette
import app.sofakat.launcher.theme.SofakatTheme
import app.sofakat.launcher.theme.color
import app.sofakat.launcher.weather.Weather
import app.sofakat.launcher.weather.WeatherReports
import app.sofakat.launcher.weather.isShowable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

/** How long the home screen takes to step aside before music mode shows its wallpaper. */
private const val HOME_AWAY_MS = 750L

/** One sweep of the wallpaper's drift, there and back taking twice this. */
private const val DRIFT_MS = 180_000

/** How often the clock and the now-playing card step to a new spot. */
private const val SPOT_EVERY_MS = 3 * 60_000L

/**
 * DESIGN.md "Screensaver": the wallpaper drifting slowly, a large clock with the date and
 * weather, and what's playing. Nothing on it can be selected; any key ends it. Used by the
 * screensaver service, and over the home screen ([overHome]) while music plays ([alwaysShowSong])
 * or as a preview from settings.
 */
@Composable
fun ScreensaverContent(overHome: Boolean = false, alwaysShowSong: Boolean = false) {
    val context = LocalContext.current
    val saved by LauncherSettings.choices(context).collectAsState()
    val choices = saved ?: Choices()
    val fonts = remember { HomeLook.fonts(context) }

    // Starts on the chosen wallpaper, then steps through all of them if cycling is on.
    var wallpaperName by remember { mutableStateOf(choices.wallpaper) }
    LaunchedEffect(choices.saverCycleMinutes) {
        if (choices.saverCycleMinutes <= 0) return@LaunchedEffect
        while (true) {
            delay(choices.saverCycleMinutes * 60_000L)
            val all = Choices.BUILT_IN_WALLPAPERS + CustomWallpapers.list(context).value.orEmpty()
            wallpaperName = SaverOptions.nextWallpaper(all, wallpaperName)
        }
    }
    // The chosen wallpaper keeps the chosen colour; the others use their own default.
    val palette = remember(wallpaperName, choices.colour) {
        HomeLook.palettes(context, wallpaperName).pick(if (wallpaperName == choices.wallpaper) choices.colour else null)
    }
    val image by produceState<Pair<String, ImageBitmap>?>(null, wallpaperName) {
        // The home screen's own copy if it's the same picture, so music mode doesn't load it twice.
        val loaded = HomeLook.cachedWallpaper(wallpaperName)
            ?: withContext(Dispatchers.IO) { Wallpapers.load(context, wallpaperName)?.asImageBitmap() }
        if (loaded != null) value = wallpaperName to loaded
    }

    // How it arrives. The wallpaper starts exactly as Home shows it and zooms in slowly; the
    // clock and song float up into place. Over Home, the wallpaper waits until the home
    // screen has stepped aside, so the swap can't be seen.
    val zoomIn = remember { Animatable(0f) }
    val textIn = remember { Animatable(0f) }
    var showWallpaper by remember { mutableStateOf(!overHome) }
    LaunchedEffect(Unit) {
        if (overHome) delay(HOME_AWAY_MS)
        showWallpaper = true
        launch { zoomIn.animateTo(1f, tween(4_000, easing = FastOutSlowInEasing)) }
        delay(300)
        textIn.animateTo(1f, tween(1_200, easing = FastOutSlowInEasing))
    }
    val drift = rememberInfiniteTransition(label = "drift")
    val driftT by drift.animateFloat(
        0f, 1f,
        infiniteRepeatable(tween(DRIFT_MS, easing = LinearEasing), RepeatMode.Reverse),
        label = "drift t",
    )
    val floatIn = Modifier.graphicsLayer {
        alpha = textIn.value
        translationY = (1f - textIn.value) * 40.dp.toPx()
    }

    val playback by MediaSessions.playback.collectAsState()
    val weather by WeatherReports.weather.collectAsState()

    SofakatTheme(palette, fonts) {
        Box(Modifier.fillMaxSize().background(if (overHome) Color.Transparent else Color.Black)) {
            if (showWallpaper) {
                Crossfade(image, animationSpec = tween(2_000), label = "saver wallpaper") { shown ->
                    shown?.let { Drifting(it.second, { zoomIn.value }, { driftT }) }
                }
            }
            // A soft shade behind the text, so it reads on any picture.
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(300.dp)
                    .graphicsLayer { alpha = textIn.value }
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.55f)))),
            )

            val step by produceState(0L) {
                while (true) {
                    delay(SPOT_EVERY_MS)
                    value++
                }
            }
            val (dx, dy) = SaverOptions.spot(step)
            val x by animateDpAsState(dx.dp, tween(4_000), label = "spot x")
            val y by animateDpAsState(dy.dp, tween(4_000), label = "spot y")

            ClockBlock(
                showClock = choices.saverClock,
                weather = weather.takeIf { choices.saverWeather },
                modifier = Modifier.align(Alignment.BottomStart).padding(start = 64.dp, bottom = 52.dp).offset(x, y).then(floatIn),
            )
            // The last song that was playing stays up through the gap between songs.
            val shown = rememberShownPlayback(playback)
            var song by remember { mutableStateOf(shown?.takeIf { it.playing }) }
            LaunchedEffect(shown) {
                if (shown != null && shown.playing) {
                    song = shown
                } else {
                    delay(MusicMode.STOPPED_GRACE_MS)
                    song = null
                }
            }
            var lastSong by remember { mutableStateOf(song) }
            if (song != null) lastSong = song
            AnimatedVisibility(
                visible = song != null && (alwaysShowSong || choices.saverNowPlaying),
                enter = fadeIn(tween(600)),
                exit = fadeOut(tween(600)),
                modifier = Modifier.align(Alignment.BottomEnd).padding(end = 64.dp, bottom = 56.dp).offset(-x, y).then(floatIn),
            ) {
                lastSong?.let { NowPlayingLine(it, choices.cover, Modifier) }
            }
        }
    }
}

/**
 * The wallpaper, zoomed in by [zoomIn] (0 is exactly as Home shows it) and then slowly
 * zooming and panning back and forth with [drift], so nothing stays on the same pixels.
 */
@Composable
private fun Drifting(image: ImageBitmap, zoomIn: () -> Float, drift: () -> Float) {
    val travel = with(LocalDensity.current) { 40.dp.toPx() }
    Image(
        image,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize().graphicsLayer {
            val t = drift()
            val k = zoomIn()
            // Scaled up enough that the edges never show while it moves.
            val scale = 1f + k * (0.07f + 0.05f * t)
            scaleX = scale
            scaleY = scale
            translationX = k * (t - 0.5f) * 2 * travel
            translationY = k * (0.5f - t) * travel
        },
    )
}

@Composable
private fun ClockBlock(showClock: Boolean, weather: Weather?, modifier: Modifier) {
    val palette = LocalPalette.current
    val context = LocalContext.current
    val now by produceState(LocalDateTime.now()) {
        while (true) {
            val current = LocalDateTime.now()
            value = current
            delay(java.time.Duration.between(current, current.truncatedTo(ChronoUnit.MINUTES).plusMinutes(1)).toMillis() + 50)
        }
    }
    val time = if (DateFormat.is24HourFormat(context)) "%02d:%02d".format(now.hour, now.minute)
    else "%d:%02d".format((now.hour + 11) % 12 + 1, now.minute)
    val shownWeather = weather?.takeIf { it.isShowable(System.currentTimeMillis()) }

    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (showClock) {
            Label(
                time, 116.sp, palette.onPrimaryContainer.color, weight = 800,
                style = TextStyle(letterSpacing = (-0.03).em, fontFeatureSettings = "tnum"),
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Label(now.format(DateTimeFormatter.ofPattern("EEEE d MMMM")), 22.sp, palette.onSurface.color, weight = 600)
            if (shownWeather != null) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TintedIcon(iconOf(shownWeather.condition.icon), 26.dp, palette.tertiary.color)
                    Label("${shownWeather.temperature}° ${shownWeather.condition.words}", 22.sp, palette.onSurface.color, weight = 500)
                }
            }
        }
    }
}

/** What's playing, on a card like the home one. No buttons: the first key press ends the screensaver. */
@Composable
private fun NowPlayingLine(playback: Playback, showCover: Boolean, modifier: Modifier) {
    val palette = LocalPalette.current
    // Like the home card: the cover in two palette colours behind the cassette and the text.
    Box(
        modifier
            .widthIn(min = 300.dp, max = 420.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(palette.secondaryContainer.color),
    ) {
        Crossfade(playback.art?.takeIf { showCover }, animationSpec = tween(800), modifier = Modifier.matchParentSize(), label = "saver cover") { art ->
            art?.let { CoverBehind(it, Modifier.fillMaxSize()) }
        }
        Row(
            Modifier.padding(start = 16.dp, end = 26.dp, top = 16.dp, bottom = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Art()
            Column {
                Label(playback.title, 18.sp, palette.onSecondaryContainer.color, weight = 700)
                if (playback.artist.isNotBlank()) {
                    Label(playback.artist, 14.sp, palette.onSecondaryContainer.color.copy(alpha = 0.85f))
                }
            }
        }
    }
}
