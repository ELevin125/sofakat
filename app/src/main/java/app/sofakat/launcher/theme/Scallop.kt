package app.sofakat.launcher.theme

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * DESIGN.md "Scallop": nine lobes. In a 100-unit box centred on zero,
 * radius = 45 + 3.6 x cos(9 x angle). Used for the play button, weather and large album art.
 */
object Scallop : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val unit = min(size.width, size.height) / 100f
        val cx = size.width / 2
        val cy = size.height / 2
        val path = Path()
        for (i in 0..STEPS) {
            val a = i * 2 * PI / STEPS
            val r = (45 + 3.6 * cos(9 * a)) * unit
            val x = cx + (r * cos(a)).toFloat()
            val y = cy + (r * sin(a)).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        return Outline.Generic(path)
    }

    private const val STEPS = 120
}
