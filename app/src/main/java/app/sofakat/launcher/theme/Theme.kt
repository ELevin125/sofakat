package app.sofakat.launcher.theme

import android.content.res.AssetManager
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit

/**
 * "CompositionLocals" are Compose's way of passing values down the whole UI tree without
 * threading them through every function, a bit like a scoped singleton.
 */
val LocalPalette = staticCompositionLocalOf<Palette> { error("Wrap the UI in SofakatTheme") }
private val LocalFonts = staticCompositionLocalOf<FontFamily> { FontFamily.Default }

/** Google Sans Flex is a variable font: one file, any weight. These are the weights we use. */
fun googleSansFlex(assets: AssetManager): FontFamily = FontFamily(
    listOf(400, 500, 600, 700, 800).map { weight ->
        Font("google_sans_flex.ttf", assets, FontWeight(weight))
    },
)

@Composable
fun SofakatTheme(palette: Palette, fonts: FontFamily, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalPalette provides palette, LocalFonts provides fonts, content = content)
}

/** ARGB value from palettes.json as a Compose colour. */
val Long.color: Color get() = Color(this)

/** Our font at a size and weight, for measuring text before it's drawn. */
@Composable
fun textStyle(size: TextUnit, weight: Int): TextStyle =
    TextStyle(fontSize = size, fontWeight = FontWeight(weight), fontFamily = LocalFonts.current)

/** Single-line text in our font. Every size here is at least 12sp (CLAUDE.md). */
@Composable
fun Label(
    text: String,
    size: TextUnit,
    color: Color,
    modifier: Modifier = Modifier,
    weight: Int = 400,
    style: TextStyle = TextStyle.Default,
) {
    val multiline = text.contains('\n')
    BasicText(
        text = text,
        modifier = modifier,
        style = style.merge(
            TextStyle(color = color, fontSize = size, fontWeight = FontWeight(weight), fontFamily = LocalFonts.current),
        ),
        maxLines = if (multiline) Int.MAX_VALUE else 1,
        softWrap = false,
        // Ellipsis would turn the tightly spaced two-line clock into "…".
        overflow = if (multiline) TextOverflow.Visible else TextOverflow.Ellipsis,
    )
}
