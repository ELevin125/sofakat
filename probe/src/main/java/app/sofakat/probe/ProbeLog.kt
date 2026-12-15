package app.sofakat.probe

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Log
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Writes each line to logcat, to files/probe.log (pull it with `adb shell run-as`),
 * and to any screen that is listening.
 */
object ProbeLog {
    private const val TAG = "SofakatProbe"
    private const val MAX_LINES = 200

    private val time = SimpleDateFormat("HH:mm:ss.SSS", Locale.US)
    private val main = Handler(Looper.getMainLooper())
    private val lines = ArrayDeque<String>()   // only touched on the main thread
    private val listeners = mutableSetOf<() -> Unit>()
    private var file: File? = null

    fun init(context: Context) {
        if (file == null) file = File(context.applicationContext.filesDir, "probe.log")
    }

    @Synchronized
    fun i(message: String) {
        Log.i(TAG, message)
        val line = "${time.format(Date())}  $message"
        file?.appendText(line + "\n")
        main.post {
            lines.addLast(line)
            while (lines.size > MAX_LINES) lines.removeFirst()
            listeners.forEach { it() }
        }
    }

    fun recent(count: Int): List<String> = lines.takeLast(count)

    fun addListener(listener: () -> Unit) { listeners += listener }

    fun removeListener(listener: () -> Unit) { listeners -= listener }
}
