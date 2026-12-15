package app.sofakat.launcher.home

import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.sofakat.launcher.R
import app.sofakat.launcher.apps.DockApp
import app.sofakat.launcher.theme.Label
import app.sofakat.launcher.theme.LocalPalette
import app.sofakat.launcher.theme.color

/** DESIGN.md "Dock": app pills, a divider, then All apps and Settings. */
@Composable
fun Dock(apps: List<DockApp>, focus: FocusTarget, actions: HomeActions, modifier: Modifier) {
    val palette = LocalPalette.current
    // FocusRequesters let code move D-pad focus, e.g. to the last app used.
    val requesters = remember(apps) { apps.associate { it.packageName to FocusRequester() } }
    val allAppsRequester = remember { FocusRequester() }

    LaunchedEffect(focus, apps) {
        val requester = when (focus.target) {
            ALL_APPS -> allAppsRequester
            else -> requesters[focus.target] ?: requesters.values.firstOrNull() ?: allAppsRequester
        }
        requester.tryFocus()
    }

    Row(
        modifier
            .height(68.dp)
            .clip(RoundedCornerShape(34.dp))
            .background(palette.surfaceContainer.color)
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
        ToolButton(R.drawable.ic_settings, null, actions::openSettings)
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

    Row(
        Modifier
            .animateContentSize(tween(260)) // the width change
            .height(48.dp)
            .then(if (focused) Modifier else Modifier.width(66.dp))
            .clip(RoundedCornerShape(radius))
            .background(background)
            .focusRequester(requester)
            .onFocusChanged { focused = it.isFocused }
            .clickable(remember { MutableInteractionSource() }, indication = null, onClick = onClick)
            .padding(horizontal = if (focused) 20.dp else 0.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp, Alignment.CenterHorizontally),
    ) {
        TintedIcon(app.icon, 25.dp, content)
        if (focused) Label(app.label, 16.sp, content, weight = 700)
    }
}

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
