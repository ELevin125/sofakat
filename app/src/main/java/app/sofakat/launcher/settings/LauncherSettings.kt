package app.sofakat.launcher.settings

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * The user's choices, saved on the box and shared by the home activity and the music overlay,
 * so both always look the same. Changes show at once behind the settings panel.
 */
object LauncherSettings {
    private const val PREFS = "settings"

    private val _choices = MutableStateFlow<Choices?>(null)

    /** Loads the saved choices the first time. */
    fun choices(context: Context): StateFlow<Choices?> {
        if (_choices.value == null) _choices.value = load(context)
        return _choices
    }

    fun update(context: Context, change: (Choices) -> Choices) {
        val next = change(_choices.value ?: load(context))
        _choices.value = next
        save(context, next)
    }

    private fun load(context: Context): Choices {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val defaults = Choices()
        return Choices(
            wallpaper = p.getString("wallpaper", null) ?: defaults.wallpaper,
            colour = p.getInt("colour", -1).takeIf { it >= 0 },
            clock = p.getBoolean("clock", defaults.clock),
            weather = p.getBoolean("weather", defaults.weather),
            nowPlaying = p.getBoolean("nowPlaying", defaults.nowPlaying),
            date = dateStyleOf(p.getString("date", null)),
            dock = DockOrder.load(p.getString("dock", null)),
            saverClock = p.getBoolean("saverClock", defaults.saverClock),
            saverWeather = p.getBoolean("saverWeather", defaults.saverWeather),
            saverNowPlaying = p.getBoolean("saverNowPlaying", defaults.saverNowPlaying),
            saverCycleMinutes = p.getInt("saverCycleMinutes", defaults.saverCycleMinutes),
            weatherTown = p.getBoolean("weatherTown", defaults.weatherTown),
            cover = p.getBoolean("cover", defaults.cover),
            keepPlaying = AppLists.load(p.getString("keepPlaying", null), defaults.keepPlaying),
            hidden = AppLists.load(p.getString("hidden", null), defaults.hidden),
        )
    }

    private fun save(context: Context, c: Choices) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString("wallpaper", c.wallpaper)
            .putInt("colour", c.colour ?: -1)
            .putBoolean("clock", c.clock)
            .putBoolean("weather", c.weather)
            .putBoolean("nowPlaying", c.nowPlaying)
            .putString("date", c.date.name)
            .putString("dock", DockOrder.save(c.dock))
            .putBoolean("saverClock", c.saverClock)
            .putBoolean("saverWeather", c.saverWeather)
            .putBoolean("saverNowPlaying", c.saverNowPlaying)
            .putInt("saverCycleMinutes", c.saverCycleMinutes)
            .putBoolean("weatherTown", c.weatherTown)
            .putBoolean("cover", c.cover)
            .putString("keepPlaying", AppLists.save(c.keepPlaying))
            .putString("hidden", AppLists.save(c.hidden))
            .apply()
    }
}
