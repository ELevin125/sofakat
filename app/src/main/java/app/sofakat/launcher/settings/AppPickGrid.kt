package app.sofakat.launcher.settings

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.sofakat.launcher.apps.InstalledApp
import app.sofakat.launcher.home.AppGlyph
import app.sofakat.launcher.home.tryFocus
import app.sofakat.launcher.theme.Label
import app.sofakat.launcher.theme.LocalPalette
import app.sofakat.launcher.theme.color

/**
 * Every app four across, as in Add to the dock. OK picks an app or unpicks it; picked apps
 * turn `primary`. [focusFirst] gives the first tile focus when the page opens.
 */
@Composable
internal fun AppPickGrid(
    apps: List<InstalledApp>,
    picked: List<String>,
    height: Dp,
    focusFirst: Boolean = true,
    onToggle: (String) -> Unit,
) {
    val palette = LocalPalette.current
    val first = remember { FocusRequester() }
    if (focusFirst) LaunchedEffect(Unit) { first.tryFocus() }
    LazyVerticalGrid(
        columns = GridCells.Fixed(4),
        modifier = Modifier.height(height),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        itemsIndexed(apps, key = { _, app -> app.packageName }) { index, app ->
            val on = app.packageName in picked
            val background by animateColorAsState(
                if (on) palette.primary.color else palette.surfaceContainerHighest.color, tween(220), label = "pick bg",
            )
            val content by animateColorAsState(
                if (on) palette.onPrimary.color else palette.onSurface.color, tween(220), label = "pick fg",
            )
            Selectable(
                radius = 16.dp,
                modifier = if (index == 0) Modifier.focusRequester(first) else Modifier,
                onClick = { onToggle(app.packageName) },
            ) {
                Column(
                    Modifier.fillMaxWidth().height(104.dp).background(background).padding(horizontal = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        Modifier.size(48.dp).clip(CircleShape).background(palette.secondaryContainer.color),
                        contentAlignment = Alignment.Center,
                    ) {
                        AppGlyph(app.icon, 26.dp, palette.onSecondaryContainer.color)
                    }
                    Label(app.label, 12.sp, content)
                }
            }
        }
    }
}
