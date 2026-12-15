package app.sofakat.launcher.home

import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.animateFloatAsState
import android.text.format.DateFormat
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import app.sofakat.launcher.R
import app.sofakat.launcher.apps.DockApp
import app.sofakat.launcher.apps.InstalledApp
import app.sofakat.launcher.media.Playback
import app.sofakat.launcher.settings.Choices
import app.sofakat.launcher.settings.DateStyle
import app.sofakat.launcher.settings.SettingsNav
import app.sofakat.launcher.settings.SettingsPage
import app.sofakat.launcher.settings.SettingsPanel
import app.sofakat.launcher.theme.Palette
import app.sofakat.launcher.weather.Weather
import app.sofakat.launcher.theme.Label
import app.sofakat.launcher.theme.LocalPalette
import app.sofakat.launcher.theme.color
import kotlinx.coroutines.delay
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit
import java.util.Locale

/*
 * Sizes: DESIGN.md gives px on a 1920 x 1080 screen; the box lays out 960 x 540 dp,
 * so every number here is the DESIGN.md value divided by 2.
 */

/** What the home screen can ask its host to do. The host is the activity now, the music overlay in Phase 4. */
interface HomeActions {
    fun launch(packageName: String)
    fun openAllApps()
    fun closeAllApps()
    /** Opens our settings panel, at [page]. Closes All apps, since settings take the dock's place. */
    fun openSettings(page: SettingsPage = SettingsPage.MAIN)
    fun openAndroidSettings()
    /** Shows the screensaver over Home until a key is pressed. */
    fun previewScreensaver()
    /** Asks for the pictures on the box, for custom wallpapers. */
    fun requestPhotoAccess()
    fun openNetworkSettings()
    /** Android's page for an app: force stop, clear cache, permissions. */
    fun openAppInfo(packageName: String)
    fun uninstall(packageName: String)
    fun playPause()
    fun nextTrack()
    fun previousTrack()
    fun seekBy(deltaMs: Long)
    /** Pauses a video left playing behind the overlay and goes to the normal home screen. */
    fun stopPlayback()
}

/** Where focus should go: a dock app's package or [ALL_APPS]. A new [key] applies it again. */
data class FocusTarget(val target: String, val key: Int)

const val ALL_APPS = "sofakat:all-apps"
const val SETTINGS = "sofakat:settings"

/** The whole home screen. Knows nothing about activities or windows, so the overlay can reuse it. */
@Composable
fun HomeScreen(
    wallpaper: ImageBitmap?,
    dockApps: List<DockApp>,
    allApps: List<InstalledApp>,
    allAppsOpen: Boolean,
    appMenu: AppMenu,
    settings: SettingsNav,
    choices: Choices,
    colourOptions: List<Palette>,
    wallpapers: List<String>,
    focus: FocusTarget,
    playback: Playback?,
    weather: Weather?,
    actions: HomeActions,
    /** Music mode is over it: the home screen steps aside. */
    resting: Boolean = false,
) {
    val palette = LocalPalette.current
    val shownPlayback = rememberShownPlayback(playback)
    val shownWeather = rememberShowableWeather(weather)
    Box(Modifier.fillMaxSize().background(Color.Black)) {
        Crossfade(wallpaper, animationSpec = tween(400), label = "wallpaper") { shown ->
            if (shown != null) {
                Image(shown, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            }
        }

        // Music mode: everything but the wallpaper sinks and fades, and the screensaver takes over
        // the same picture (DESIGN.md "Music mode").
        val away by animateFloatAsState(if (resting) 1f else 0f, tween(if (resting) 700 else 400), label = "home away")
        Box(
            Modifier.fillMaxSize().graphicsLayer {
                alpha = 1f - away
                translationY = away * 60.dp.toPx()
            },
        ) {
            if (allAppsOpen) {
                Box(Modifier.fillMaxSize().background(palette.surfaceContainer.color.copy(alpha = 0.62f)))
                AllAppsSheet(
                    apps = allApps.filterNot { it.packageName in choices.hidden },
                    onLaunch = actions::launch,
                    onHold = appMenu::open,
                    onClose = actions::closeAllApps,
                    modifier = Modifier.align(Alignment.BottomCenter).padding(start = 48.dp, end = 48.dp, bottom = 27.dp),
                )
            } else {
                ClockAndDate(
                    refreshKey = focus.key,
                    showClock = choices.clock,
                    date = choices.date,
                    modifier = Modifier.padding(start = 48.dp, top = 34.dp),
                )
                // Weather is anchored just above the dock and music appears above it, so neither
                // moves when the other comes or goes (DESIGN.md). An empty one leaves its space empty.
                AnimatedVisibility(
                    visible = shownWeather != null,
                    enter = fadeIn(tween(220)),
                    exit = fadeOut(tween(180)),
                    modifier = Modifier.align(Alignment.TopEnd).padding(top = 313.dp, end = 48.dp),
                ) {
                    shownWeather?.let { WeatherCard(it, showTown = choices.weatherTown) }
                }
                // The card fades in and out;
                // while it fades out it keeps showing the last song.
                var lastShown by remember { mutableStateOf(shownPlayback) }
                if (shownPlayback != null) lastShown = shownPlayback
                // If the card had focus when it goes, hand focus to the dock straight away. Otherwise
                // Android picks the first thing it finds, the status pill, for a frame.
                var cardHasFocus by remember { mutableStateOf(false) }
                var dockRefocus by remember { mutableIntStateOf(0) }
                LaunchedEffect(shownPlayback == null) {
                    if (shownPlayback == null && cardHasFocus) dockRefocus++
                }
                AnimatedVisibility(
                    visible = shownPlayback != null,
                    enter = fadeIn(tween(220)) + scaleIn(tween(220), initialScale = 0.94f),
                    exit = fadeOut(tween(180)) + scaleOut(tween(180), targetScale = 0.94f),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 168.dp, end = 48.dp)
                        .onFocusChanged { cardHasFocus = it.hasFocus },
                ) {
                    lastShown?.let { NowPlayingCard(playback = it, actions = actions, showCover = choices.cover) }
                }
                // Settings take the dock's place, as in the Wallpaper & style screenshot.
                if (settings.isOpen) {
                    SettingsPanel(
                        nav = settings,
                        choices = choices,
                        colourOptions = colourOptions,
                        wallpapers = wallpapers,
                        dockApps = dockApps,
                        allApps = allApps,
                        actions = actions,
                        modifier = Modifier.align(Alignment.BottomStart).padding(start = 240.dp, bottom = 27.dp),
                    )
                } else {
                    Dock(
                        apps = dockApps,
                        focus = focus,
                        refocus = dockRefocus,
                        actions = actions,
                        modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 27.dp),
                    )
                }
            }

            appMenu.app?.let { AppMenuCard(it, appMenu, actions) }

            StatusPill(
                onClick = actions::openNetworkSettings,
                modifier = Modifier.align(Alignment.TopEnd).padding(top = 34.dp, end = 48.dp),
            )
        }
    }
}

/** The current time, updated on the minute. A new [refreshKey] re-reads it, e.g. after the box wakes up. */
@Composable
private fun rememberNow(refreshKey: Any): LocalDateTime {
    val now by produceState(LocalDateTime.now(), refreshKey) {
        while (true) {
            val current = LocalDateTime.now()
            value = current
            val nextMinute = current.truncatedTo(ChronoUnit.MINUTES).plusMinutes(1)
            delay(Duration.between(current, nextMinute).toMillis() + 50)
        }
    }
    return now
}

@Composable
private fun ClockAndDate(refreshKey: Any, showClock: Boolean, date: DateStyle, modifier: Modifier) {
    val palette = LocalPalette.current
    val now = rememberNow(refreshKey)
    val is24Hour = DateFormat.is24HourFormat(LocalContext.current)
    val hour = if (is24Hour) "%02d".format(now.hour) else ((now.hour + 11) % 12 + 1).toString()

    // The date sits centred under the clock.
    Column(
        modifier,
        verticalArrangement = Arrangement.spacedBy(15.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Label(
            text = "$hour\n%02d".format(now.minute),
            size = 124.sp,
            // Off keeps the clock's space, so the date stays where it was (DESIGN.md).
            modifier = Modifier.trimVertical(0.21f).alpha(if (showClock) 1f else 0f),
            color = palette.onPrimaryContainer.color,
            weight = 800,
            style = TextStyle(
                lineHeight = 0.82.em,
                letterSpacing = (-0.04).em,
                fontFeatureSettings = "tnum", // equal-width digits, so the clock doesn't jiggle
                lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.Both),
            ),
        )
        when (date) {
            DateStyle.DAY -> DayPill(now.toLocalDate())
            DateStyle.WEEK -> WeekStrip(now.toLocalDate())
            DateStyle.MONTH -> MonthGrid(now.toLocalDate())
            DateStyle.OFF -> Unit
        }
    }
}

/**
 * With line height below 1, Compose leaves about 0.21 em more room above the first line and
 * below the last than the browser mockup does. This trims it so the clock sits where the
 * screenshots put it. [em] is a fraction of the text's font size (124 sp here).
 */
private fun Modifier.trimVertical(em: Float) = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints)
    val trim = (124.sp.toPx() * em).toInt()
    layout(placeable.width, placeable.height - 2 * trim) { placeable.place(0, -trim) }
}

/** The default date style: the day's number in a circle, then the day's name. */
@Composable
private fun DayPill(day: LocalDate) {
    val palette = LocalPalette.current
    Row(
        Modifier
            .height(30.dp)
            .clip(RoundedCornerShape(15.dp))
            .background(palette.surfaceContainer.color)
            .padding(start = 4.dp, end = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Box(
            Modifier.size(23.dp).clip(CircleShape).background(palette.primary.color),
            contentAlignment = Alignment.Center,
        ) {
            Label(day.dayOfMonth.toString(), 12.sp, palette.onPrimary.color, weight = 700)
        }
        val name = day.dayOfWeek.getDisplayName(java.time.format.TextStyle.FULL, Locale.getDefault())
        Label(name, 14.sp, palette.onSurface.color, weight = 500)
    }
}

/**
 * How the box is online (Wi-Fi, a cable, or nothing), plus Bluetooth while headphones or a
 * speaker are playing the sound. Selecting it opens network settings (DECISIONS.md).
 */
@Composable
private fun StatusPill(onClick: () -> Unit, modifier: Modifier) {
    val palette = LocalPalette.current
    val connections = rememberConnections()
    var focused by remember { mutableStateOf(false) }
    val background by animateColorAsState(
        if (focused) palette.primary.color else palette.surfaceContainer.color, tween(220), label = "status bg",
    )
    val content by animateColorAsState(
        if (focused) palette.onPrimary.color else palette.onSurface.color, tween(220), label = "status fg",
    )
    Row(
        modifier
            .height(30.dp)
            .clip(RoundedCornerShape(15.dp))
            .background(background)
            .onFocusChanged { focused = it.isFocused }
            .clickable(remember { MutableInteractionSource() }, indication = null, onClick = onClick)
            .padding(horizontal = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(11.dp),
    ) {
        val linkIcon = when (connections.link) {
            Link.WIFI -> R.drawable.ic_wifi
            Link.ETHERNET -> R.drawable.ic_ethernet
            Link.NONE -> R.drawable.ic_wifi_off
        }
        TintedIcon(linkIcon, 16.dp, content)
        if (connections.bluetoothAudio) TintedIcon(R.drawable.ic_bluetooth, 15.dp, content)
    }
}

/** One of our vector icons in a given colour. */
@Composable
fun TintedIcon(@DrawableRes res: Int, size: Dp, color: Color, modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(res),
        contentDescription = null,
        modifier = modifier.size(size),
        colorFilter = ColorFilter.tint(color),
    )
}
