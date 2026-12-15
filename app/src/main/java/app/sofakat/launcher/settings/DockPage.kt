package app.sofakat.launcher.settings

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.sofakat.launcher.apps.DockApp
import app.sofakat.launcher.apps.InstalledApp
import app.sofakat.launcher.home.AppGlyph
import app.sofakat.launcher.home.tryFocus
import app.sofakat.launcher.theme.Label
import app.sofakat.launcher.theme.LocalPalette
import app.sofakat.launcher.theme.color

private val TILE_W = 96.dp
private val TILE_H = 102.dp

/**
 * The dock's apps in a row, in dock order. OK picks one up, Left and Right move it, OK puts it
 * down. Holding OK offers to take it off the dock. The last tile adds an app.
 */
@Composable
fun DockPage(dock: List<String>, dockApps: List<DockApp>, nav: SettingsNav) {
    val context = LocalContext.current
    val palette = LocalPalette.current
    val update = { change: (List<String>) -> List<String> -> LauncherSettings.update(context) { it.copy(dock = change(it.dock)) } }
    // The installed apps in the saved order. An app that was uninstalled simply isn't shown.
    val byPackage = dockApps.associateBy { it.packageName }
    val shown = dock.mapNotNull { byPackage[it] }

    var lifted by remember { mutableStateOf<String?>(null) }
    var removing by remember { mutableStateOf<DockApp?>(null) }
    val first = remember { FocusRequester() }
    LaunchedEffect(Unit) { first.tryFocus() }

    LazyRow(
        Modifier.toPanelEdges(),
        contentPadding = PaddingValues(horizontal = SIDE),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(shown, key = { it.packageName }) { app ->
            DockTile(
                app = app,
                lifted = lifted == app.packageName,
                modifier = Modifier.then(if (app == shown.first()) Modifier.focusRequester(first) else Modifier),
                onMove = { by -> update { DockOrder.move(it, app.packageName, by) } },
                onDrop = { lifted = null },
                onLongClick = { lifted = null; removing = app },
            ) { lifted = if (lifted == app.packageName) null else app.packageName }
        }
        if (!DockOrder.isFull(dock)) {
            item(key = "add") {
                AddTile("Add an app", TILE_W, TILE_H, Modifier.then(if (shown.isEmpty()) Modifier.focusRequester(first) else Modifier)) {
                    nav.open(SettingsPage.ADD_TO_DOCK)
                }
            }
        }
    }

    val toRemove = removing
    if (toRemove != null) {
        ConfirmRemove(
            "Take ${toRemove.label} off the dock?",
            "It stays in All apps",
            onRemove = {
                update { DockOrder.unpin(it, toRemove.packageName) }
                removing = null
            },
            onKeep = { removing = null },
        )
    } else {
        val hint = when {
            lifted != null -> "Left and Right to move, OK to put down"
            DockOrder.isFull(dock) -> "The dock is full. Hold OK on an app to take it off"
            else -> "OK to move an app, hold OK to take it off"
        }
        Label(hint, 13.sp, palette.onSurfaceVariant.color, Modifier.padding(start = RING_GAP).height(22.dp))
    }
}

@Composable
private fun DockTile(
    app: DockApp,
    lifted: Boolean,
    modifier: Modifier,
    onMove: (Int) -> Unit,
    onDrop: () -> Unit,
    onLongClick: () -> Unit,
    onClick: () -> Unit,
) {
    val palette = LocalPalette.current
    val background by animateColorAsState(
        if (lifted) palette.primary.color else palette.surfaceContainerHighest.color, tween(180), label = "dock tile",
    )
    val content = if (lifted) palette.onPrimary.color else palette.onSurface.color
    Selectable(
        radius = 18.dp,
        modifier = modifier
            .onFocusChanged { if (!it.hasFocus && lifted) onDrop() }
            .onPreviewKeyEvent { event ->
                if (!lifted || event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when (event.key) {
                    Key.DirectionLeft -> { onMove(-1); true }
                    Key.DirectionRight -> { onMove(1); true }
                    Key.DirectionUp, Key.DirectionDown -> { onDrop(); false }
                    else -> false
                }
            },
        onLongClick = onLongClick,
        onClick = onClick,
    ) {
        Column(
            Modifier.size(TILE_W, TILE_H).background(background).padding(horizontal = 8.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            AppGlyph(app.icon, 34.dp, content)
            Label(app.label, 12.5.sp, content, weight = 600)
        }
    }
}

/** Installed apps that aren't on the dock yet, four across. Choosing one adds it to the end. */
@Composable
fun AddToDockPage(dock: List<String>, allApps: List<InstalledApp>, nav: SettingsNav) {
    val context = LocalContext.current
    val palette = LocalPalette.current
    val choices = allApps.filter { it.packageName !in dock }
    if (choices.isEmpty()) {
        Label("Every app is already on the dock.", 14.sp, palette.onSurfaceVariant.color, Modifier.padding(start = RING_GAP))
        return
    }
    val first = remember { FocusRequester() }
    LaunchedEffect(Unit) { first.tryFocus() }
    LazyVerticalGrid(
        columns = GridCells.Fixed(4),
        modifier = Modifier.height(232.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        itemsIndexed(choices, key = { _, app -> app.packageName }) { index, app ->
            Selectable(
                radius = 16.dp,
                modifier = if (index == 0) Modifier.focusRequester(first) else Modifier,
                onClick = {
                    LauncherSettings.update(context) { it.copy(dock = DockOrder.pin(it.dock, app.packageName)) }
                    nav.back()
                },
            ) {
                Column(
                    Modifier.fillMaxWidth().height(104.dp).background(palette.surfaceContainerHighest.color).padding(horizontal = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(Modifier.size(48.dp).clip(CircleShape).background(palette.secondaryContainer.color), contentAlignment = Alignment.Center) {
                        AppGlyph(app.icon, 26.dp, palette.onSecondaryContainer.color)
                    }
                    Label(app.label, 12.sp, palette.onSurface.color)
                }
            }
        }
    }
}
