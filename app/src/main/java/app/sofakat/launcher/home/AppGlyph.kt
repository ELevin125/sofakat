package app.sofakat.launcher.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import app.sofakat.launcher.apps.AppIcon
import app.sofakat.launcher.theme.Label

/**
 * An app's icon, drawn so its symbol is about [size] across whichever kind it is.
 * Used in the dock pills and the All apps circles. Takes up exactly [size] in the layout.
 */
@Composable
fun AppGlyph(icon: AppIcon, size: Dp, color: Color) {
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        when (icon) {
            is AppIcon.Ours -> TintedIcon(icon.res, size, color)
            // Themed icons fill a 108-unit canvas with the symbol in the middle two thirds.
            is AppIcon.Monochrome ->
                Image(icon.image, null, Modifier.requiredSize(size * 5 / 3), colorFilter = ColorFilter.tint(color))
            is AppIcon.Full -> Image(icon.image, null, Modifier.requiredSize(size * 13 / 9).clip(CircleShape))
            is AppIcon.Letter -> Label(icon.letter, (size.value * 5 / 6).sp, color, weight = 700)
        }
    }
}
