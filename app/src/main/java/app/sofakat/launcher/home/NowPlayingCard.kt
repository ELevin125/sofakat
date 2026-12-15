package app.sofakat.launcher.home

import android.os.SystemClock
import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.sofakat.launcher.R
import app.sofakat.launcher.media.BackgroundPlay
import app.sofakat.launcher.media.Playback
import app.sofakat.launcher.media.SkipBlink
import app.sofakat.launcher.theme.Label
import app.sofakat.launcher.theme.LocalPalette
import app.sofakat.launcher.theme.Scallop
import app.sofakat.launcher.theme.color
import app.sofakat.launcher.theme.duotoneMatrix
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.sin

/** [latest] with the skip blink smoothed over: the last song stays up for a moment when the player goes quiet. */
@Composable
fun rememberShownPlayback(latest: Playback?): Playback? {
    var shown by remember { mutableStateOf<SkipBlink.Shown?>(null) }
    LaunchedEffect(latest) {
        shown = SkipBlink.next(shown, latest, SystemClock.elapsedRealtime())
        if (latest == null || latest.title.isBlank()) {
            delay(SkipBlink.HOLD_MS)
            shown = SkipBlink.next(shown, latest, SystemClock.elapsedRealtime())
        }
    }
    return shown?.playback
}

/**
 * DESIGN.md "Now playing": the cassette, title and artist, wavy progress, then previous,
 * play/pause and next, with the album cover tinted behind it all.
 */
@Composable
fun NowPlayingCard(playback: Playback, actions: HomeActions, showCover: Boolean = true, modifier: Modifier = Modifier) {
    val palette = LocalPalette.current

    // The position is worked out from the player's last report, once a second while playing.
    var now by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    LaunchedEffect(playback) {
        while (true) {
            now = SystemClock.elapsedRealtime()
            if (!playback.playing) break
            delay(1_000)
        }
    }
    val progress = if (playback.durationMs > 0) playback.positionAt(now).toFloat() / playback.durationMs else 0f

    Box(
        modifier
            .size(200.dp, 135.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(palette.secondaryContainer.color),
    ) {
        if (showCover) playback.art?.let { CoverBehind(it) }
        CardContent(playback, progress, actions)
    }
}

/**
 * The album cover across the whole card, in two close palette colours, so it can be recognised
 * without fighting the text or the rest of the screen. No blur needed: the contrast is ours.
 */
@Composable
internal fun CoverBehind(art: ImageBitmap, modifier: Modifier = Modifier.fillMaxSize()) {
    val palette = LocalPalette.current
    val dark = palette.secondaryContainer.color
    val light = lerp(dark, palette.onSecondaryContainer.color, COVER_STRENGTH)
    val filter = remember(dark, light) {
        ColorFilter.colorMatrix(ColorMatrix(duotoneMatrix(dark.rgb(), light.rgb())))
    }
    Image(art, null, modifier, contentScale = ContentScale.Crop, colorFilter = filter)
}

/** How far the cover's lightest parts go towards the text colour. Higher is louder. */
private const val COVER_STRENGTH = 0.18f

private fun Color.rgb() = floatArrayOf(red, green, blue)

@Composable
private fun CardContent(playback: Playback, progress: Float, actions: HomeActions) {
    val palette = LocalPalette.current
    val content = palette.onSecondaryContainer.color
    Column(Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.SpaceBetween) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Art()
            Column {
                Label(playback.title, 15.sp, content, weight = 700)
                Label(playback.artist, 12.5.sp, content.copy(alpha = 0.85f))
            }
        }
        WavyProgress(
            progress = progress,
            playing = playback.playing,
            color = palette.primary.color,
            onSeek = if (playback.durationMs > 0) actions::seekBy else null,
            modifier = Modifier.fillMaxWidth().height(11.dp),
        )
        if (BackgroundPlay.hasStop(playback.packageName)) {
            // Stop ends playback and leaves, so it sits apart from the music controls and is
            // quieter, where a stray press of Right won't land on it by accident.
            // Unfocused buttons are only icons, so the row can reach 6 dp into the card's padding
            // to make room. A focused highlight still clears the rounded corners.
            Row(
                Modifier.requiredWidth(188.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SkipButton(R.drawable.ic_skip_previous, 40.dp, actions::previousTrack)
                PlayButton(playback.playing, actions::playPause)
                SkipButton(R.drawable.ic_skip_next, 40.dp, actions::nextTrack)
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Box(Modifier.size(1.5.dp, 20.dp).background(content.copy(alpha = 0.3f)))
                }
                SkipButton(R.drawable.ic_stop, 40.dp, actions::stopPlayback, quiet = true)
            }
        } else {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SkipButton(R.drawable.ic_skip_previous, 46.dp, actions::previousTrack)
                PlayButton(playback.playing, actions::playPause)
                SkipButton(R.drawable.ic_skip_next, 46.dp, actions::nextTrack)
            }
        }
    }
}

/** Always the cassette on `tertiary`. The cover, if any, goes behind the card instead. */
@Composable
internal fun Art() {
    val palette = LocalPalette.current
    Box(
        Modifier.size(46.dp).clip(RoundedCornerShape(14.dp)).background(palette.tertiary.color),
        contentAlignment = Alignment.Center,
    ) {
        TintedIcon(R.drawable.ic_cassette, 34.dp, palette.onTertiary.color)
    }
}

/**
 * DESIGN.md "Wavy progress": a wave up to the position, a playhead, then a straight line at
 * 30% for the rest. The wave travels while playing and flattens when paused.
 * 3 dp stroke, 3 dp amplitude, about 17 dp wavelength.
 */
@Composable
private fun WavyProgress(
    progress: Float,
    playing: Boolean,
    color: Color,
    onSeek: ((Long) -> Unit)?,
    modifier: Modifier,
) {
    // Selectable when the player allows seeking: Left and Right jump 10 seconds.
    var focused by remember { mutableStateOf(false) }
    val knob by animateFloatAsState(if (focused) 1f else 0f, tween(220), label = "playhead knob")
    val seekable = if (onSeek == null) Modifier else Modifier
        .onFocusChanged { focused = it.isFocused }
        .onKeyEvent { event ->
            val delta = when (event.key) {
                Key.DirectionLeft -> -SEEK_STEP_MS
                Key.DirectionRight -> SEEK_STEP_MS
                else -> return@onKeyEvent false
            }
            if (event.type == KeyEventType.KeyDown) onSeek(delta)
            true
        }
        .focusable()
    val amplitude by animateFloatAsState(if (playing) 1f else 0f, tween(260), label = "wave height")
    // Only animates while playing, so a paused card costs nothing to keep on screen.
    var phase by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(playing) {
        if (!playing) return@LaunchedEffect
        val startPhase = phase
        val startTime = withFrameMillis { it }
        while (true) {
            withFrameMillis { now ->
                // Kept within one turn, so it stays precise however long the music plays.
                phase = (startPhase + (now - startTime) / WAVE_PERIOD_MS * 2 * PI.toFloat()) % (2 * PI.toFloat())
            }
        }
    }
    Canvas(modifier.then(seekable)) {
        val stroke = 3.dp.toPx()
        val start = stroke / 2
        val end = size.width - stroke / 2
        // The gaps open up as the knob grows, so neither line runs into it.
        val gap = 5.dp.toPx() + 3.dp.toPx() * knob
        val head = start + (end - start) * progress.coerceIn(0f, 1f)
        val mid = size.height / 2
        val waveHeight = 3.dp.toPx() * amplitude
        val wavelength = 2.75.dp.toPx() // the mockup's sin(x / 5.5) at half scale

        val waveEnd = head - gap
        if (waveEnd > start) {
            val wave = Path().apply {
                moveTo(start, mid + waveHeight * sin(-phase))
                var x = start
                while (x < waveEnd) {
                    x = minOf(x + 1.dp.toPx(), waveEnd)
                    lineTo(x, mid + waveHeight * sin((x - start) / wavelength - phase))
                }
            }
            drawPath(wave, color, style = Stroke(stroke, cap = StrokeCap.Round))
        }
        // The playhead stands a little taller than the wave. Selected, it shrinks into a knob.
        val headHalf = 7.dp.toPx() * (1f - knob)
        if (headHalf > 0f) drawLine(color, Offset(head, mid - headHalf), Offset(head, mid + headHalf), stroke, StrokeCap.Round)
        if (knob > 0f) drawCircle(color, radius = 5.dp.toPx() * knob, center = Offset(head, mid))
        val restStart = head + gap
        if (restStart < end) {
            drawLine(color.copy(alpha = 0.3f), Offset(restStart, mid), Offset(end, mid), stroke, StrokeCap.Round)
        }
    }
}

private const val SEEK_STEP_MS = 10_000L

/** One wavelength of travel takes this long. */
private const val WAVE_PERIOD_MS = 1_400f

/** Previous, next and stop: just an icon until focused, then a `primary` pill. */
@Composable
private fun SkipButton(@DrawableRes icon: Int, width: Dp, onClick: () -> Unit, quiet: Boolean = false) {
    val palette = LocalPalette.current
    var focused by remember { mutableStateOf(false) }
    val background by animateColorAsState(
        if (focused) palette.primary.color else Color.Transparent, tween(220), label = "skip bg",
    )
    val content by animateColorAsState(
        when {
            focused -> palette.onPrimary.color
            quiet -> palette.onSecondaryContainer.color.copy(alpha = 0.7f)
            else -> palette.onSecondaryContainer.color
        },
        tween(220),
        label = "skip fg",
    )
    Box(
        Modifier
            .size(width, 36.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(background)
            .onFocusChanged { focused = it.isFocused }
            .clickable(remember { MutableInteractionSource() }, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        TintedIcon(icon, 17.dp, content)
    }
}

/** Play/pause on a `primary` scallop, which grows a little when focused. */
@Composable
private fun PlayButton(playing: Boolean, onClick: () -> Unit) {
    val palette = LocalPalette.current
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (focused) 1.16f else 1f, tween(220), label = "play scale")
    Box(
        Modifier
            .size(46.dp, 42.dp)
            .onFocusChanged { focused = it.isFocused }
            .clickable(remember { MutableInteractionSource() }, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .requiredSize(46.dp)
                .graphicsLayer { scaleX = scale; scaleY = scale }
                .clip(Scallop)
                .background(palette.primary.color),
            contentAlignment = Alignment.Center,
        ) {
            TintedIcon(if (playing) R.drawable.ic_pause else R.drawable.ic_play, 19.dp, palette.onPrimary.color)
        }
    }
}
