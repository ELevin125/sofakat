package app.sofakat.launcher.home

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.sofakat.launcher.apps.AppIcon
import app.sofakat.launcher.apps.InstalledApp
import app.sofakat.launcher.theme.Label
import app.sofakat.launcher.theme.LocalPalette
import app.sofakat.launcher.theme.color

/** DESIGN.md "All apps": a sheet over the dimmed wallpaper, seven circles per row. */
@Composable
fun AllAppsSheet(apps: List<InstalledApp>, onLaunch: (String) -> Unit, onClose: () -> Unit, modifier: Modifier) {
    val palette = LocalPalette.current
    val firstApp = remember { FocusRequester() }
    LaunchedEffect(apps.isNotEmpty()) {
        if (apps.isNotEmpty()) firstApp.tryFocus()
    }

    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(36.dp))
            .background(palette.surfaceContainer.color)
            .padding(start = 32.dp, end = 32.dp, top = 26.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp),
    ) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Label("All apps", 30.sp, palette.onPrimaryContainer.color, weight = 700)
            CloseButton(onClose)
        }
        // Exactly two rows show, as in the mockup; more scroll a whole row at a time,
        // so no row is ever half cut off.
        // On TV, Compose normally scrolls the focused item to 30% down the list, which
        // leaves rows half cut off. This scrolls only as far as needed, one whole row.
        CompositionLocalProvider(LocalBringIntoViewSpec provides MinimalScroll) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(7),
                modifier = Modifier.heightIn(max = TILE_HEIGHT * 2 + ROW_GAP),
                verticalArrangement = Arrangement.spacedBy(ROW_GAP),
            ) {
                itemsIndexed(apps, key = { _, app -> app.packageName }) { index, app ->
                    AppTile(app, if (index == 0) firstApp else null) { onLaunch(app.packageName) }
                }
            }
        }
    }
}

@Composable
private fun CloseButton(onClick: () -> Unit) {
    val palette = LocalPalette.current
    var focused by remember { mutableStateOf(false) }
    val background by animateColorAsState(
        if (focused) palette.primary.color else palette.secondaryContainer.color, tween(220), label = "close bg",
    )
    val content = if (focused) palette.onPrimary.color else palette.onSecondaryContainer.color
    Box(
        Modifier
            .height(36.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(background)
            .onFocusChanged { focused = it.isFocused }
            .clickable(remember { MutableInteractionSource() }, indication = null, onClick = onClick)
            .padding(horizontal = 18.dp),
        contentAlignment = Alignment.Center,
    ) {
        Label("Close", 14.sp, content, weight = 600)
    }
}

/** A circle that becomes a larger primary rounded square when focused. */
@Composable
private fun AppTile(app: InstalledApp, requester: FocusRequester?, onClick: () -> Unit) {
    val palette = LocalPalette.current
    var focused by remember { mutableStateOf(false) }
    val radius by animateDpAsState(if (focused) 23.dp else 37.dp, tween(220), label = "tile radius")
    val scale by animateFloatAsState(if (focused) 1.14f else 1f, tween(220), label = "tile scale")
    val background by animateColorAsState(
        if (focused) palette.primary.color else palette.secondaryContainer.color, tween(220), label = "tile bg",
    )
    val content by animateColorAsState(
        if (focused) palette.onPrimary.color else palette.onSecondaryContainer.color, tween(220), label = "tile fg",
    )

    // The whole tile takes focus, so scrolling brings the name into view too.
    Column(
        Modifier
            .then(if (requester != null) Modifier.focusRequester(requester) else Modifier)
            .onFocusChanged { focused = it.isFocused }
            .clickable(remember { MutableInteractionSource() }, indication = null, onClick = onClick)
            // Room for the focus scale-up, which would otherwise be clipped at the edge
            // of the scrolling area.
            .padding(vertical = TILE_SCALE_ROOM),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(13.dp),
    ) {
        Box(
            Modifier
                .size(74.dp)
                .graphicsLayer { scaleX = scale; scaleY = scale }
                .clip(RoundedCornerShape(radius))
                .background(background),
            contentAlignment = Alignment.Center,
        ) {
            TileIcon(app.icon, content)
        }
        Box(Modifier.height(LABEL_HEIGHT), contentAlignment = Alignment.Center) {
            Label(
                text = app.label,
                size = 14.sp,
                color = if (focused) palette.onPrimaryContainer.color else palette.onSurface.color,
                weight = if (focused) 700 else 400,
            )
        }
    }
}

@Composable
private fun TileIcon(icon: AppIcon, color: Color) {
    when (icon) {
        is AppIcon.Ours -> TintedIcon(icon.res, 36.dp, color)
        // Themed icons fill a 108-unit canvas with the symbol in the middle two thirds.
        is AppIcon.Monochrome -> Image(icon.image, null, Modifier.size(60.dp), colorFilter = ColorFilter.tint(color))
        is AppIcon.Full -> Image(icon.image, null, Modifier.size(52.dp).clip(CircleShape))
        is AppIcon.Letter -> Label(icon.letter, 30.sp, color, weight = 700)
    }
}

// DESIGN.md asks for 56 px (28 dp) between rows; 12 dp of that now sits inside the tiles.
private val TILE_SCALE_ROOM = 6.dp
private val ROW_GAP = 16.dp
private val LABEL_HEIGHT = 18.dp
/** Circle, gap and one line of 14 sp text, plus the scale-up room above and below. */
private val TILE_HEIGHT = 74.dp + 13.dp + LABEL_HEIGHT + TILE_SCALE_ROOM * 2

/** Compose's plain scrolling rule: move just enough to show the focused item. */
private val MinimalScroll = object : BringIntoViewSpec {}
