package app.sofakat.launcher.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.sofakat.launcher.home.HomeActions
import app.sofakat.launcher.home.tryFocus
import androidx.compose.ui.Alignment
import app.sofakat.launcher.screensaver.AndroidScreensaver
import app.sofakat.launcher.screensaver.SaverOptions
import app.sofakat.launcher.theme.Label
import app.sofakat.launcher.theme.LocalPalette
import app.sofakat.launcher.theme.color

/**
 * Whether Sofakat is the screensaver and when it starts (both Android's own settings), how
 * often it changes wallpaper, and what it shows. Preview shows it over Home until a key is pressed.
 */
@Composable
fun ScreensaverPage(choices: Choices, actions: HomeActions) {
    val context = LocalContext.current
    val palette = LocalPalette.current
    val update = { change: (Choices) -> Choices -> LauncherSettings.update(context, change) }
    val allowed = remember { AndroidScreensaver.canChange(context) }
    var ours by remember { mutableStateOf(AndroidScreensaver.isOurs(context)) }
    var startAfter by remember {
        mutableStateOf(SaverOptions.nearest(SaverOptions.START_AFTER_MINUTES, AndroidScreensaver.startAfterMinutes(context)))
    }
    var problem by remember { mutableStateOf<String?>(null) }
    val first = remember { FocusRequester() }
    LaunchedEffect(Unit) { first.tryFocus() }
    fun onOff(on: Boolean) = if (on) "On" else "Off"

    Column {
        Row {
            Toggle("Sofakat screensaver", onOff(ours), ours, Modifier.weight(1f).focusRequester(first)) {
                if (!allowed) {
                    problem = "Needs the permission from step 6 of the install guide"
                } else if (AndroidScreensaver.setOurs(context, !ours)) {
                    ours = !ours
                    problem = null
                } else {
                    problem = "Android didn't allow the change"
                }
            }
            Toggle("Starts after", SaverOptions.label(startAfter), true, Modifier.weight(1f)) {
                val next = SaverOptions.next(SaverOptions.START_AFTER_MINUTES, startAfter)
                if (AndroidScreensaver.setStartAfterMinutes(context, next)) {
                    startAfter = next
                    problem = null
                } else {
                    problem = "Android didn't allow the change"
                }
            }
        }
        Row {
            Toggle("Change wallpaper", SaverOptions.cycleLabel(choices.saverCycleMinutes), choices.saverCycleMinutes > 0, Modifier.weight(1f)) {
                update { it.copy(saverCycleMinutes = SaverOptions.next(SaverOptions.CYCLE_MINUTES, it.saverCycleMinutes)) }
            }
            Toggle("Clock", onOff(choices.saverClock), choices.saverClock, Modifier.weight(1f)) {
                update { it.copy(saverClock = !it.saverClock) }
            }
        }
        Row {
            Toggle("Weather", onOff(choices.saverWeather), choices.saverWeather, Modifier.weight(1f)) {
                update { it.copy(saverWeather = !it.saverWeather) }
            }
            Toggle("Now playing", onOff(choices.saverNowPlaying), choices.saverNowPlaying, Modifier.weight(1f)) {
                update { it.copy(saverNowPlaying = !it.saverNowPlaying) }
            }
        }
        val note = problem ?: if (ours) "Any button on the remote ends it" else "Google's Ambient mode is used while this is off"
        Row(Modifier.padding(start = RING_GAP, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            PillButton("Preview", onClick = actions::previewScreensaver)
            Label(note, 13.sp, palette.onSurfaceVariant.color, Modifier.padding(start = 14.dp))
        }
    }
}
