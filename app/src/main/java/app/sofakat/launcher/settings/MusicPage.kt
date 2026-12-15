package app.sofakat.launcher.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import app.sofakat.launcher.home.tryFocus
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.sofakat.launcher.apps.InstalledApp
import app.sofakat.launcher.theme.Label
import app.sofakat.launcher.theme.LocalPalette
import app.sofakat.launcher.theme.color

/** The album cover behind the now-playing card, and which apps Home leaves playing behind it. */
@Composable
fun MusicPage(choices: Choices, allApps: List<InstalledApp>) {
    val context = LocalContext.current
    val palette = LocalPalette.current
    val first = remember { FocusRequester() }
    LaunchedEffect(Unit) { first.tryFocus() }
    Column {
        Row {
            Toggle("Album cover", if (choices.cover) "Behind the card" else "Off", choices.cover, Modifier.weight(1f).focusRequester(first)) {
                LauncherSettings.update(context) { it.copy(cover = !it.cover) }
            }
        }
        Label(
            "Keep playing behind Home (picked apps)",
            13.sp,
            palette.onSurfaceVariant.color,
            Modifier.padding(start = RING_GAP, top = 8.dp, bottom = 6.dp),
        )
        AppPickGrid(allApps, choices.keepPlaying, height = 224.dp, focusFirst = false) { app ->
            LauncherSettings.update(context) { it.copy(keepPlaying = AppLists.toggle(it.keepPlaying, app)) }
        }
    }
}

/** Apps left out of All apps. They still open from the dock, and still update. */
@Composable
fun HiddenAppsPage(choices: Choices, allApps: List<InstalledApp>) {
    val context = LocalContext.current
    val palette = LocalPalette.current
    Column {
        Label(
            "Picked apps are hidden from All apps",
            13.sp,
            palette.onSurfaceVariant.color,
            Modifier.padding(start = RING_GAP, bottom = 6.dp),
        )
        AppPickGrid(allApps, choices.hidden, height = 286.dp) { app ->
            LauncherSettings.update(context) { it.copy(hidden = AppLists.toggle(it.hidden, app)) }
        }
    }
}
