package app.sofakat.probe

import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.widget.LinearLayout
import android.widget.TextView
import kotlin.math.roundToInt

// Dusk-coast default palette from assets/colors/palettes.json.
const val SURFACE = 0xFF251E21.toInt()
const val PILL = 0xFF58404C.toInt()
const val ON_PILL = 0xFFFCD9E9.toInt()
const val PRIMARY = 0xFFFAB1D9.toInt()
const val ON_PRIMARY = 0xFF511D3E.toInt()
const val MUTED = 0xFFD3C2C9.toInt()

fun Context.dp(value: Int): Int = (value * resources.displayMetrics.density).roundToInt()

fun Context.label(text: String, sizeSp: Float = 16f, color: Int = MUTED) = TextView(this).apply {
    this.text = text
    textSize = sizeSp
    setTextColor(color)
}

/**
 * A D-pad button. Focus turns it primary and scales it up over 220 ms, which doubles as
 * the smoothness check (Phase 1, question 6).
 */
fun Context.probeButton(text: String, onClick: () -> Unit) = TextView(this).apply {
    this.text = text
    textSize = 16f
    setTextColor(ON_PILL)
    setPadding(dp(14), dp(7), dp(14), dp(7))
    isFocusable = true
    isFocusableInTouchMode = true
    isClickable = true
    background = GradientDrawable().apply {
        cornerRadius = dp(18).toFloat()
        setColor(PILL)
    }
    setOnClickListener { onClick() }
    setOnFocusChangeListener { view, focused ->
        (view.background as GradientDrawable).setColor(if (focused) PRIMARY else PILL)
        setTextColor(if (focused) ON_PRIMARY else ON_PILL)
        val scale = if (focused) 1.08f else 1f
        view.animate().scaleX(scale).scaleY(scale).setDuration(220).start()
    }
}

/** A horizontal row of buttons with room for the focus scale-up. */
fun Context.buttonRow(vararg buttons: TextView) = LinearLayout(this).apply {
    orientation = LinearLayout.HORIZONTAL
    clipChildren = false
    clipToPadding = false
    setPadding(0, dp(4), 0, dp(10))
    buttons.forEach { button ->
        addView(button, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT,
        ).apply { marginEnd = dp(10) })
    }
}

fun formatTime(ms: Long): String {
    val seconds = ms / 1000
    return "%d:%02d".format(seconds / 60, seconds % 60)
}
