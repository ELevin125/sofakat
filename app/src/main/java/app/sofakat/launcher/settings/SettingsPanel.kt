package app.sofakat.launcher.settings

import app.sofakat.launcher.weather.WeatherReports
import androidx.compose.runtime.collectAsState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.heightIn
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.layout.layout
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.sofakat.launcher.R
import app.sofakat.launcher.apps.DockApp
import app.sofakat.launcher.apps.InstalledApp
import app.sofakat.launcher.home.HomeActions
import app.sofakat.launcher.screensaver.AndroidScreensaver
import app.sofakat.launcher.screensaver.SaverOptions
import app.sofakat.launcher.home.TintedIcon
import app.sofakat.launcher.home.Wallpapers
import app.sofakat.launcher.home.ignoreHeldOk
import app.sofakat.launcher.home.tryFocus
import app.sofakat.launcher.theme.Label
import app.sofakat.launcher.theme.LocalPalette
import app.sofakat.launcher.theme.Palette
import app.sofakat.launcher.theme.color
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/*
 * DESIGN.md "Wallpaper & style": an 860 px panel, radius 72, over the live home screen.
 * Sizes are the design's px divided by 2.
 */

/** Gap between an item and its focus or selection ring. Every selectable item keeps it, so nothing shifts. */
internal val RING_GAP = 4.dp

/** The panel's padding at the sides. */
internal val SIDE = 18.dp

/**
 * Widens a sideways-scrolling row by [SIDE] on both sides, so items scroll right to the panel's
 * rounded edge instead of being cut off in a straight line where the padding starts.
 */
internal fun Modifier.toPanelEdges() = layout { measurable, constraints ->
    val extra = (SIDE * 2).roundToPx()
    val placeable = measurable.measure(constraints.copy(maxWidth = constraints.maxWidth + extra, minWidth = constraints.minWidth + extra))
    layout(placeable.width - extra, placeable.height) { placeable.place(-extra / 2, 0) }
}

/**
 * The settings panel. [colourOptions] are the current wallpaper's colour schemes;
 * [wallpapers] every wallpaper, built-in first.
 */
@Composable
fun SettingsPanel(
    nav: SettingsNav,
    choices: Choices,
    colourOptions: List<Palette>,
    wallpapers: List<String>,
    dockApps: List<DockApp>,
    allApps: List<InstalledApp>,
    actions: HomeActions,
    modifier: Modifier = Modifier,
) {
    val palette = LocalPalette.current
    val page = nav.page ?: return
    Column(
        modifier
            .width(430.dp)
            .clip(RoundedCornerShape(36.dp))
            .background(palette.surfaceContainer.color)
            // D-pad focus stays inside the panel; only Back and Done leave it.
            .focusProperties { onExit = { cancelFocusChange() } }
            .focusGroup()
            .padding(start = SIDE, end = SIDE, top = 20.dp, bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        val title = when (page) {
            SettingsPage.MAIN -> "Settings"
            SettingsPage.STYLE -> "Wallpaper & style"
            SettingsPage.PICK_WALLPAPER -> "From this box"
            SettingsPage.DOCK -> "Dock"
            SettingsPage.ADD_TO_DOCK -> "Add to the dock"
            SettingsPage.SCREENSAVER -> "Screensaver"
            SettingsPage.WEATHER -> "Weather"
            SettingsPage.MUSIC -> "Music"
            SettingsPage.HIDDEN_APPS -> "Hidden apps"
        }
        Row(
            Modifier.fillMaxWidth().padding(start = RING_GAP),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Label(title, 23.sp, palette.onPrimaryContainer.color, weight = 700)
            DoneButton(nav::close)
        }
        when (page) {
            SettingsPage.MAIN -> MainPage(choices, nav, actions)
            SettingsPage.STYLE -> StylePage(choices, colourOptions, wallpapers, nav)
            SettingsPage.PICK_WALLPAPER -> PickPage(nav, actions)
            SettingsPage.DOCK -> DockPage(choices.dock, dockApps, nav)
            SettingsPage.ADD_TO_DOCK -> AddToDockPage(choices.dock, allApps, nav)
            SettingsPage.SCREENSAVER -> ScreensaverPage(choices, actions)
            SettingsPage.WEATHER -> WeatherPage(choices)
            SettingsPage.MUSIC -> MusicPage(choices, allApps)
            SettingsPage.HIDDEN_APPS -> HiddenAppsPage(choices, allApps)
        }
    }
}

@Composable
private fun MainPage(choices: Choices, nav: SettingsNav, actions: HomeActions) {
    val first = remember { FocusRequester() }
    LaunchedEffect(Unit) { first.tryFocus() }
    // More rows than fit above the dock's place, so the list scrolls with focus.
    Column(Modifier.heightIn(max = 372.dp).verticalScroll(rememberScrollState())) {
        MenuRow(
            "Wallpaper & style",
            Wallpapers.displayName(choices.wallpaper),
            Modifier.focusRequester(first),
        ) { nav.open(SettingsPage.STYLE) }
        val count = choices.dock.size
        MenuRow("Dock", if (count == 1) "1 app" else "$count apps") { nav.open(SettingsPage.DOCK) }
        val context = LocalContext.current
        val saver = remember {
            if (AndroidScreensaver.isOurs(context)) "On, after ${SaverOptions.label(AndroidScreensaver.startAfterMinutes(context))}" else "Off"
        }
        MenuRow("Screensaver", saver) { nav.open(SettingsPage.SCREENSAVER) }
        val town by WeatherReports.place(context).collectAsState()
        MenuRow("Weather", town?.name ?: "The box's location") { nav.open(SettingsPage.WEATHER) }
        val keep = choices.keepPlaying.size
        MenuRow("Music", if (keep == 1) "1 app keeps playing behind Home" else "$keep apps keep playing behind Home") {
            nav.open(SettingsPage.MUSIC)
        }
        MenuRow("Hidden apps", if (choices.hidden.isEmpty()) "None" else "${choices.hidden.size} hidden") {
            nav.open(SettingsPage.HIDDEN_APPS)
        }
        MenuRow("Android settings", "Network, display, apps and more") { actions.openAndroidSettings() }
        // Open-Meteo's free use asks for this credit (PLAN.md).
        val version = remember { runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull() }
        MenuRow("About", "Sofakat ${version.orEmpty()} · Weather data by Open-Meteo.com") {}
    }
}

/** A full-width row that opens a page or another screen. */
@Composable
internal fun MenuRow(title: String, value: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val palette = LocalPalette.current
    Selectable(radius = 22.dp, modifier = modifier.fillMaxWidth(), onClick = onClick) { focused ->
        Column(
            Modifier
                .fillMaxWidth()
                .height(54.dp)
                .background(palette.surfaceContainerHighest.color)
                .padding(horizontal = 18.dp),
            verticalArrangement = Arrangement.Center,
        ) {
            Label(title, 15.sp, palette.onSurface.color, weight = 700)
            Label(value, 12.5.sp, palette.onSurfaceVariant.color)
        }
    }
}

@Composable
private fun StylePage(choices: Choices, colourOptions: List<Palette>, wallpapers: List<String>, nav: SettingsNav) {
    val context = LocalContext.current
    val palette = LocalPalette.current
    val update = { change: (Choices) -> Choices -> LauncherSettings.update(context, change) }
    val current = remember { FocusRequester() }
    LaunchedEffect(Unit) { current.tryFocus() }

    // A picture the user asked to remove, waiting for them to confirm.
    var removing by remember { mutableStateOf<String?>(null) }

    // Two thumbnails fit; more scroll sideways, ending with the tile that adds one.
    LazyRow(
        Modifier.toPanelEdges(),
        contentPadding = PaddingValues(horizontal = SIDE),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(wallpapers, key = { it }) { wallpaper ->
            val selected = wallpaper == choices.wallpaper
            WallpaperThumb(
                wallpaper,
                selected,
                if (selected) Modifier.focusRequester(current) else Modifier,
                onLongClick = if (Choices.isCustom(wallpaper)) ({ removing = wallpaper }) else null,
            ) { update { it.withWallpaper(wallpaper) } }
        }
        item(key = "add") { AddTile("From this box") { nav.open(SettingsPage.PICK_WALLPAPER) } }
    }

    val toRemove = removing
    if (toRemove != null) {
        ConfirmRemove(
            "Remove this picture?",
            "The original stays on the box",
            onRemove = {
                CustomWallpapers.remove(context, toRemove)
                if (choices.wallpaper == toRemove) update { it.withWallpaper(Choices.BUILT_IN_WALLPAPERS.first()) }
                removing = null
            },
            onKeep = { removing = null },
        )
    } else Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(start = RING_GAP)) {
            Label("Colour", 15.sp, palette.onSurface.color, weight = 700)
            Label("From this wallpaper", 12.5.sp, palette.onSurfaceVariant.color)
        }
        val chosen = choices.colour ?: colourOptions.indices.firstOrNull { colourOptions[it] == palette } ?: 0
        colourOptions.forEachIndexed { index, option ->
            Swatch(option, selected = index == chosen) { update { it.copy(colour = index) } }
        }
    }

    // Widgets: two per row. Off leaves the widget's space empty on the home screen.
    Column {
        Row {
            Toggle("Clock", onOff(choices.clock), choices.clock, Modifier.weight(1f)) { update { it.copy(clock = !it.clock) } }
            Toggle("Weather", onOff(choices.weather), choices.weather, Modifier.weight(1f)) { update { it.copy(weather = !it.weather) } }
        }
        Row {
            Toggle("Now playing", onOff(choices.nowPlaying), choices.nowPlaying, Modifier.weight(1f)) {
                update { it.copy(nowPlaying = !it.nowPlaying) }
            }
            Toggle("Date", choices.date.label, choices.date != DateStyle.OFF, Modifier.weight(1f)) {
                update { it.copy(date = it.date.next()) }
            }
        }
    }
}

private fun onOff(on: Boolean) = if (on) "On" else "Off"

@Composable
private fun WallpaperThumb(
    wallpaper: String,
    selected: Boolean,
    modifier: Modifier,
    onLongClick: (() -> Unit)?,
    onClick: () -> Unit,
) {
    val context = LocalContext.current
    val palette = LocalPalette.current
    val thumb by produceState<ImageBitmap?>(null, wallpaper) {
        value = withContext(Dispatchers.IO) { Wallpapers.thumbnail(context, wallpaper)?.asImageBitmap() }
    }
    Selectable(radius = 18.dp, selected = selected, modifier = modifier, onLongClick = onLongClick, onClick = onClick) { focused ->
        Box(Modifier.size(181.dp, 102.dp).background(palette.surfaceContainerHighest.color)) {
            thumb?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
            // Removing is a long press, so say so where it applies.
            if (focused && onLongClick != null) {
                Box(
                    Modifier.align(Alignment.BottomStart).padding(8.dp).clip(RoundedCornerShape(12.dp))
                        .background(palette.surfaceContainer.color).padding(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Label("Hold OK to remove", 12.sp, palette.onSurface.color)
                }
            }
            if (selected) {
                Box(
                    Modifier.align(Alignment.TopEnd).padding(8.dp).size(28.dp).clip(CircleShape)
                        .background(palette.primary.color),
                    contentAlignment = Alignment.Center,
                ) {
                    TintedIcon(R.drawable.ic_check, 17.dp, palette.onPrimary.color)
                }
            }
        }
    }
}

/** The last tile in the wallpaper row: opens the pictures on the box. */
@Composable
internal fun AddTile(
    label: String,
    width: Dp = 181.dp,
    height: Dp = 102.dp,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val palette = LocalPalette.current
    Selectable(radius = 18.dp, modifier = modifier, onClick = onClick) {
        Column(
            Modifier.size(width, height).background(palette.surfaceContainerHighest.color),
            verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            TintedIcon(R.drawable.ic_add, 26.dp, palette.onSurface.color)
            Label(label, 13.sp, palette.onSurface.color, weight = 600)
        }
    }
}

@Composable
internal fun ConfirmRemove(title: String, detail: String, onRemove: () -> Unit, onKeep: () -> Unit) {
    val palette = LocalPalette.current
    val keep = remember { FocusRequester() }
    LaunchedEffect(Unit) { keep.tryFocus() }
    Row(
        Modifier.fillMaxWidth().height(54.dp).ignoreHeldOk().padding(start = RING_GAP),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Label(title, 15.sp, palette.onSurface.color, weight = 700)
            Label(detail, 12.5.sp, palette.onSurfaceVariant.color)
        }
        PillButton("Remove", onClick = onRemove)
        PillButton("Keep", Modifier.focusRequester(keep), onClick = onKeep)
    }
}

/** One colour scheme: primary on top, `secondaryContainer` and `tertiary` below, as in the screenshot. */
@Composable
private fun Swatch(option: Palette, selected: Boolean, onClick: () -> Unit) {
    Selectable(radius = 23.dp, selected = selected, onClick = onClick) {
        Canvas(Modifier.size(46.dp)) {
            val w = size.width
            val h = size.height
            drawRect(option.primary.color, Offset.Zero, Size(w, h / 2))
            drawRect(option.secondaryContainer.color, Offset(0f, h / 2), Size(w / 2, h / 2))
            drawRect(option.tertiary.color, Offset(w / 2, h / 2), Size(w / 2, h / 2))
        }
    }
}

/** A widget's tile: `primary` when on, `surfaceContainerHighest` when off. */
@Composable
internal fun Toggle(name: String, value: String, on: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val palette = LocalPalette.current
    val background by animateColorAsState(
        if (on) palette.primary.color else palette.surfaceContainerHighest.color, tween(220), label = "tile bg",
    )
    val content by animateColorAsState(
        if (on) palette.onPrimary.color else palette.onSurface.color, tween(220), label = "tile fg",
    )
    Selectable(radius = 22.dp, modifier = modifier, onClick = onClick) {
        Column(
            Modifier.fillMaxWidth().height(54.dp).background(background).padding(horizontal = 14.dp),
            verticalArrangement = Arrangement.Center,
        ) {
            Label(name, 15.sp, content, weight = 700)
            Label(value, 12.5.sp, content.copy(alpha = 0.85f))
        }
    }
}

@Composable
private fun DoneButton(onClick: () -> Unit) = PillButton("Done", onClick = onClick)

/** A short text button: `secondaryContainer`, turning `primary` when focused. */
@Composable
internal fun PillButton(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val palette = LocalPalette.current
    var focused by remember { mutableStateOf(false) }
    val background by animateColorAsState(
        if (focused) palette.primary.color else palette.secondaryContainer.color, tween(220), label = "done bg",
    )
    val content by animateColorAsState(
        if (focused) palette.onPrimary.color else palette.onSecondaryContainer.color, tween(220), label = "done fg",
    )
    Box(
        modifier
            .height(34.dp)
            .clip(RoundedCornerShape(17.dp))
            .background(background)
            .onFocusChanged { focused = it.isFocused }
            .combinedClickable(remember { MutableInteractionSource() }, indication = null, onClick = onClick)
            .padding(horizontal = 17.dp),
        contentAlignment = Alignment.Center,
    ) {
        Label(text, 14.sp, content, weight = 600)
    }
}

/**
 * Anything you can select in settings. Focus shows as a ring in `onSurface`, set a little
 * away from the item; a selected item that isn't focused gets the ring in `primary`.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun Selectable(
    radius: Dp,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    onLongClick: (() -> Unit)? = null,
    onClick: () -> Unit,
    content: @Composable BoxScope.(focused: Boolean) -> Unit,
) {
    val palette = LocalPalette.current
    var focused by remember { mutableStateOf(false) }
    val ring by animateColorAsState(
        when {
            focused -> palette.onSurface.color
            selected -> palette.primary.color
            else -> Color.Transparent
        },
        tween(180),
        label = "ring",
    )
    Box(
        modifier
            .onFocusChanged { focused = it.isFocused }
            .combinedClickable(
                remember { MutableInteractionSource() },
                indication = null,
                onLongClick = onLongClick,
                onClick = onClick,
            )
            .border(3.dp, ring, RoundedCornerShape(radius + RING_GAP))
            .padding(RING_GAP),
    ) {
        Box(Modifier.clip(RoundedCornerShape(radius))) { content(focused) }
    }
}

/** The pictures on the box, three across. Choosing one makes it the wallpaper. */
@Composable
private fun PickPage(nav: SettingsNav, actions: HomeActions) {
    val context = LocalContext.current
    val palette = LocalPalette.current
    val allowed = remember(nav.accessKey) { CustomWallpapers.hasPhotoAccess(context) }
    if (!allowed) {
        val ask = remember { FocusRequester() }
        LaunchedEffect(Unit) { ask.tryFocus() }
        Column(Modifier.padding(start = RING_GAP), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Label("Sofakat needs to see the pictures on this box,\nincluding a USB stick's.", 14.sp, palette.onSurfaceVariant.color)
            PillButton("Allow access", Modifier.focusRequester(ask), onClick = actions::requestPhotoAccess)
        }
        return
    }

    val pictures by produceState<List<Uri>?>(null, nav.accessKey) {
        value = withContext(Dispatchers.IO) { CustomWallpapers.picturesOnBox(context) }
    }
    var adding by remember { mutableStateOf<Uri?>(null) }
    val list = pictures
    when {
        list == null -> Label("Looking for pictures…", 14.sp, palette.onSurfaceVariant.color, Modifier.padding(start = RING_GAP))
        list.isEmpty() -> Label(
            "No pictures on this box yet.\nSend one to the TV, or plug in a USB stick.",
            14.sp,
            palette.onSurfaceVariant.color,
            Modifier.padding(start = RING_GAP),
        )
        else -> {
            val first = remember { FocusRequester() }
            LaunchedEffect(Unit) { first.tryFocus() }
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                modifier = Modifier.height(240.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                itemsIndexed(list, key = { _, uri -> uri.toString() }) { index, uri ->
                    PictureTile(uri, busy = adding == uri, if (index == 0) Modifier.focusRequester(first) else Modifier) {
                        if (adding != null) return@PictureTile
                        adding = uri
                    }
                }
            }
        }
    }

    // Cropping and making colours takes a second or so, so it runs in the background.
    val chosen = adding
    if (chosen != null) {
        LaunchedEffect(chosen) {
            val wallpaper = withContext(Dispatchers.IO) { CustomWallpapers.add(context, chosen) }
            if (wallpaper != null) LauncherSettings.update(context) { it.withWallpaper(wallpaper) }
            adding = null
            if (wallpaper != null) nav.back()
        }
    }
}

@Composable
private fun PictureTile(uri: Uri, busy: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val context = LocalContext.current
    val palette = LocalPalette.current
    val thumb by produceState<ImageBitmap?>(null, uri) {
        value = withContext(Dispatchers.IO) {
            runCatching { context.contentResolver.loadThumbnail(uri, android.util.Size(240, 136), null).asImageBitmap() }.getOrNull()
        }
    }
    Selectable(radius = 12.dp, modifier = modifier, onClick = onClick) {
        Box(Modifier.fillMaxWidth().height(68.dp).background(palette.surfaceContainerHighest.color), contentAlignment = Alignment.Center) {
            thumb?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
            if (busy) {
                Box(Modifier.fillMaxSize().background(palette.surfaceContainer.color.copy(alpha = 0.7f)), contentAlignment = Alignment.Center) {
                    Label("Adding…", 12.sp, palette.onSurface.color, weight = 600)
                }
            }
        }
    }
}
