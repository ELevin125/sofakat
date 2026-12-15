package app.sofakat.launcher.home

import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentWidth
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
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.sofakat.launcher.R
import app.sofakat.launcher.apps.DockApp
import app.sofakat.launcher.theme.Label
import app.sofakat.launcher.theme.LocalPalette
import app.sofakat.launcher.theme.color
import app.sofakat.launcher.theme.textStyle

/** DESIGN.md "Dock": app pills, a divider, then All apps and Settings. */
@Composable
fun Dock(apps: List<DockApp>, focus: FocusTarget, actions: HomeActions, modifier: Modifier, refocus: Int = 0) {
    val palette = LocalPalette.current
    // FocusRequesters let code move D-pad focus, e.g. to the last app used.
    val packages = apps.map { it.packageName }
    val requesters = remember(packages) { packages.associateWith { FocusRequester() } }
    val allAppsRequester = remember { FocusRequester() }
    val settingsRequester = remember { FocusRequester() }

    // A new [refocus] puts focus back on [focus]'s target, e.g. when the music card goes.
    LaunchedEffect(focus, packages, refocus) {
        val requester = when (focus.target) {
            ALL_APPS -> allAppsRequester
            SETTINGS -> settingsRequester
            else -> requesters[focus.target] ?: requesters.values.firstOrNull() ?: allAppsRequester
        }
        requester.tryFocus()
    }

    Row(
        modifier
            .height(68.dp)
            .clip(RoundedCornerShape(34.dp))
            .background(palette.surfaceContainer.color)
            // Left and Right stop at the ends of the dock instead of jumping to the
            // status pill in the corner. Up still reaches it.
            .focusProperties {
                onExit = {
                    if (requestedFocusDirection == FocusDirection.Left ||
                        requestedFocusDirection == FocusDirection.Right
                    ) cancelFocusChange()
                }
            }
            .focusGroup()
            .padding(horizontal = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        apps.forEach { app ->
            AppPill(app, requesters.getValue(app.packageName)) { actions.launch(app.packageName) }
        }
        Box(
            Modifier
                .padding(horizontal = 3.dp)
                .size(width = 1.5.dp, height = 28.dp)
                .clip(RoundedCornerShape(1.dp))
                .background(palette.surfaceContainerHighest.color),
        )
        ToolButton(R.drawable.ic_all_apps, allAppsRequester, actions::openAllApps)
        ToolButton(R.drawable.ic_settings, settingsRequester) { actions.openSettings() }
    }
}

/** An app in the dock. Focused, it grows to show its name, its corners tighten and it turns primary. */
@Composable
private fun AppPill(app: DockApp, requester: FocusRequester, onClick: () -> Unit) {
    val palette = LocalPalette.current
    var focused by remember { mutableStateOf(false) }
    val radius by animateDpAsState(if (focused) 17.dp else 24.dp, tween(260), label = "pill radius")
    val background by animateColorAsState(
        if (focused) palette.primary.color else palette.secondaryContainer.color, tween(220), label = "pill bg",
    )
    val content by animateColorAsState(
        if (focused) palette.onPrimary.color else palette.onSecondaryContainer.color, tween(220), label = "pill fg",
    )

    // Animate the pill's own width, so the rounded shape is right on every frame. The icon
    // stays put and the name is revealed as the pill grows to the right.
    val labelStyle = textStyle(16.sp, 700)
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val labelWidth = remember(app.label, labelStyle) {
        with(density) { measurer.measure(app.label, labelStyle).size.width.toDp() }
    }
    val openWidth = PILL_ICON_START + 25.dp + 9.dp + labelWidth + 20.dp
    val width by animateDpAsState(if (focused) openWidth else 66.dp, tween(260), label = "pill width")
    val labelAlpha by animateFloatAsState(if (focused) 1f else 0f, tween(220), label = "pill label")

    Box(
        Modifier
            .size(width, 48.dp)
            .clip(RoundedCornerShape(radius))
            .background(background)
            .focusRequester(requester)
            .onFocusChanged { focused = it.isFocused }
            .clickable(remember { MutableInteractionSource() }, indication = null, onClick = onClick),
        contentAlignment = Alignment.CenterStart,
    ) {
        Row(
            Modifier
                .wrapContentWidth(Alignment.Start, unbounded = true)
                .padding(start = PILL_ICON_START),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            AppGlyph(app.icon, 25.dp, content)
            Label(app.label, 16.sp, content, weight = 700, modifier = Modifier.graphicsLayer { alpha = labelAlpha })
        }
    }
}

/** Centres the 25 dp icon in the closed 66 dp pill, and keeps it there when open. */
private val PILL_ICON_START = 20.5.dp

/** All apps and Settings: just an icon until focused, then a primary rounded square. */
@Composable
private fun ToolButton(@DrawableRes icon: Int, requester: FocusRequester?, onClick: () -> Unit) {
    val palette = LocalPalette.current
    var focused by remember { mutableStateOf(false) }
    val radius by animateDpAsState(if (focused) 17.dp else 24.dp, tween(260), label = "tool radius")
    val background by animateColorAsState(
        if (focused) palette.primary.color else Color.Transparent, tween(220), label = "tool bg",
    )
    val content by animateColorAsState(
        if (focused) palette.onPrimary.color else palette.onSecondaryContainer.color, tween(220), label = "tool fg",
    )
    Box(
        Modifier
            .size(48.dp)
            .clip(RoundedCornerShape(radius))
            .background(background)
            .then(if (requester != null) Modifier.focusRequester(requester) else Modifier)
            .onFocusChanged { focused = it.isFocused }
            .clickable(remember { MutableInteractionSource() }, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        TintedIcon(icon, 23.dp, content)
    }
}

/** Moves focus there, ignoring the case where the target isn't on screen yet. */
fun FocusRequester.tryFocus() {
    try {
        requestFocus()
    } catch (e: IllegalStateException) {
        // Not attached yet; the next focus request will land.
    }
}
