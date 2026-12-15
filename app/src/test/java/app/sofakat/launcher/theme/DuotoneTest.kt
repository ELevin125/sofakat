package app.sofakat.launcher.theme

import org.junit.Assert.assertEquals
import org.junit.Test

class DuotoneTest {
    private val dark = floatArrayOf(0.2f, 0.1f, 0.3f)
    private val light = floatArrayOf(0.6f, 0.5f, 0.4f)

    /** Applies the matrix to a colour in 0 to 255, as Android does. */
    private fun apply(m: FloatArray, r: Float, g: Float, b: Float) = FloatArray(3) { c ->
        m[c * 5] * r + m[c * 5 + 1] * g + m[c * 5 + 2] * b + m[c * 5 + 4]
    }

    @Test fun blackBecomesTheDarkColour() =
        apply(duotoneMatrix(dark, light), 0f, 0f, 0f).forEachIndexed { c, v -> assertEquals(dark[c] * 255, v, 0.5f) }

    @Test fun whiteBecomesTheLightColour() =
        apply(duotoneMatrix(dark, light), 255f, 255f, 255f).forEachIndexed { c, v -> assertEquals(light[c] * 255, v, 0.5f) }

    @Test fun anyColourLandsBetweenTheTwo() =
        apply(duotoneMatrix(dark, light), 200f, 30f, 90f).forEachIndexed { c, v ->
            assert(v in dark[c] * 255 - 0.5f..light[c] * 255 + 0.5f)
        }

    @Test fun alphaIsKept() = assertEquals(1f, duotoneMatrix(dark, light)[18])
}
