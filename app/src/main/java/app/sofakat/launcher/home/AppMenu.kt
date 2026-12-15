package app.sofakat.launcher.home

import android.content.pm.ApplicationInfo
import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.sofakat.launcher.apps.InstalledApp
import androidx.compose.runtime.collectAsState
import app.sofakat.launcher.settings.DockOrder
import app.sofakat.launcher.settings.LauncherSettings
import app.sofakat.launcher.settings.MenuRow
import app.sofakat.launcher.settings.SettingsPage
import app.sofakat.launcher.settings.RING_GAP
import app.sofakat.launcher.theme.Label
import app.sofakat.launcher.theme.LocalPalette
import app.sofakat.launcher.theme.color

/**
 * Which app's menu is open, if any. Held by the host, like SettingsNav, because the music
 * overlay catches Back before Compose sees it.
 */
class AppMenu {
    var app by mutableStateOf<InstalledApp?>(null)
        private set

    /** The app's tile, which gets focus back when the menu closes. */
    private var returnTo: FocusRequester? = null

    /** True while handing focus back, so the menu lets it leave. */
    internal var closing = false
        private set

    fun open(app: InstalledApp, returnTo: FocusRequester) {
        this.app = app
        this.returnTo = returnTo
    }

    /** Closes the menu; false if it wasn't open, so Back can do its next job. */
    fun close(): Boolean {
        if (app == null) return false
        // Focus goes back to the tile before the menu goes, so it never lands anywhere else.
        closing = true
        returnTo?.tryFocus()
        closing = false
        app = null
        returnTo = null
        return true
    }
}

/**
 * Holding OK opens a menu while OK is still down. Its repeats and its release would then
 * press whatever the menu focused, so OK is ignored until it's pressed afresh.
 */
@Composable
internal fun Modifier.ignoreHeldOk(): Modifier {
    var fresh by remember { mutableStateOf(false) }
    return onPreviewKeyEvent { event ->
        val ok = event.key == Key.DirectionCenter || event.key == Key.Enter || event.key == Key.NumPadEnter
        when {
            !ok || fresh -> false
            event.type == KeyEventType.KeyDown && event.nativeKeyEvent.repeatCount == 0 -> {
                fresh = true
                false
            }
            else -> true // a repeat or the release of the hold that opened us
        }
    }
}

/** Pin to dock, Unpin from dock, or, with the dock full, a way to make room. */
@Composable
private fun PinRow(app: InstalledApp, menu: AppMenu, actions: HomeActions) {
    val context = LocalContext.current
    val dock = LauncherSettings.choices(context).collectAsState().value?.dock ?: DockOrder.DEFAULT
    when {
        app.packageName in dock -> MenuRow("Unpin from dock", "It stays here in All apps") {
            LauncherSettings.update(context) { it.copy(dock = DockOrder.unpin(it.dock, app.packageName)) }
            menu.close()
        }
        DockOrder.isFull(dock) -> MenuRow("Pin to dock", "The dock is full. Opens the dock settings") {
            menu.close()
            actions.openSettings(SettingsPage.DOCK)
        }
        else -> MenuRow("Pin to dock", "Adds it to the end of the dock") {
            LauncherSettings.update(context) { it.copy(dock = DockOrder.pin(it.dock, app.packageName)) }
            menu.close()
        }
    }
}

/** Holding OK on an app in All apps: what you can do with it. */
@Composable
fun AppMenuCard(app: InstalledApp, menu: AppMenu, actions: HomeActions) {
    val palette = LocalPalette.current
    val context = LocalContext.current
    // Apps that came with the box can't be uninstalled, so they don't offer it.
    val removable = remember(app.packageName) {
        val flags = runCatching { context.packageManager.getApplicationInfo(app.packageName, 0).flags }.getOrDefault(0)
        flags and ApplicationInfo.FLAG_SYSTEM == 0
    }
    val first = remember { FocusRequester() }
    LaunchedEffect(app.packageName) { first.tryFocus() }

    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.55f)), contentAlignment = Alignment.Center) {
        Column(
            Modifier
                .width(430.dp)
                .clip(RoundedCornerShape(36.dp))
                .background(palette.surfaceContainer.color)
                .ignoreHeldOk()
                .focusProperties { onExit = { if (!menu.closing) cancelFocusChange() } }
                .focusGroup()
                .padding(start = 18.dp, end = 18.dp, top = 20.dp, bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Label(app.label, 23.sp, palette.onPrimaryContainer.color, weight = 700, modifier = Modifier.padding(start = RING_GAP))
            Column {
                MenuRow("App info", "Force stop, clear cache, permissions", Modifier.focusRequester(first)) {
                    menu.close()
                    actions.openAppInfo(app.packageName)
                }
                PinRow(app, menu, actions)
                if (removable) {
                    MenuRow("Uninstall", "Android asks you to confirm") {
                        menu.close()
                        actions.uninstall(app.packageName)
                    }
                }
            }
        }
    }
}
