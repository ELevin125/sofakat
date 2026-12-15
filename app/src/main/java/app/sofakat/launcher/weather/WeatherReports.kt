package app.sofakat.launcher.weather

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import kotlin.coroutines.resume

/**
 * The weather for the box's own location, from Open-Meteo (no key needed). Fetched every
 * 30 minutes and saved, so the card shows the last reading straight after a restart or while
 * offline. Shared by the home activity and the overlay, like MediaSessions.
 */
object WeatherReports {
    private val _weather = MutableStateFlow<Weather?>(null)
    /** The latest reading, which may be old: check [isShowable] before showing it. */
    val weather: StateFlow<Weather?> = _weather

    // A coroutine is a lightweight background task. This one wakes every few minutes and
    // fetches when the reading is due, so a sleeping box catches up as soon as it wakes.
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var loop: Job? = null
    private var triedPlace = false

    private const val PREFS = "weather"
    private const val CHECK_EVERY_MS = 5 * 60_000L

    /** Safe to call often. Does nothing until location is allowed. */
    fun start(context: Context) {
        val app = context.applicationContext
        if (_weather.value == null) _weather.value = load(prefs(app))
        if (!hasLocationPermission(app) || loop?.isActive == true) return
        loop = scope.launch {
            while (true) {
                val due = _weather.value.needsRefresh(System.currentTimeMillis())
                // A reading saved before the town was known gets one early refresh to name it.
                val unnamed = !triedPlace && _weather.value?.place.isNullOrEmpty()
                if (due || unnamed) refresh(app)
                delay(CHECK_EVERY_MS)
            }
        }
    }

    fun hasLocationPermission(context: Context) =
        context.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

    private suspend fun refresh(context: Context) {
        val place = location(context) ?: run {
            Log.i("Sofakat", "No location yet, so no weather")
            return
        }
        triedPlace = true
        val latitude = coarse(place.latitude)
        val longitude = coarse(place.longitude)
        try {
            val weather = fetch(latitude, longitude).copy(place = placeName(context, latitude, longitude))
            _weather.value = weather
            save(prefs(context), weather)
        } catch (e: Exception) {
            // Offline or Open-Meteo down: keep the last reading and try again next check.
            Log.i("Sofakat", "Weather fetch failed: ${e.message}")
        }
    }

    /** The last known network location, or a fresh one. Phase 1 found it accurate to about 2 km. */
    @SuppressLint("MissingPermission") // checked in start()
    private suspend fun location(context: Context): Location? {
        val manager = context.getSystemService(LocationManager::class.java)
        val providers = listOf(LocationManager.NETWORK_PROVIDER, LocationManager.FUSED_PROVIDER)
            .filter { manager.isProviderEnabled(it) }
        providers.firstNotNullOfOrNull { manager.getLastKnownLocation(it) }?.let { return it }
        val provider = providers.firstOrNull() ?: return null
        return withTimeoutOrNull(30_000) {
            suspendCancellableCoroutine { done ->
                manager.getCurrentLocation(provider, null, context.mainExecutor) { done.resume(it) }
            }
        }
    }

    /**
     * The town's name, from Android's own geocoder (Google Play services on this box), asked
     * only when the rounded position changes. Empty if there's none, which hides the line.
     */
    private suspend fun placeName(context: Context, latitude: Double, longitude: Double): String {
        val prefs = prefs(context)
        val at = "$latitude,$longitude"
        if (prefs.getString("placeAt", null) == at) return prefs.getString("place", "").orEmpty()
        if (!Geocoder.isPresent()) return ""
        val name = withTimeoutOrNull(10_000) {
            suspendCancellableCoroutine<String?> { done ->
                Geocoder(context).getFromLocation(
                    latitude, longitude, 1,
                    object : Geocoder.GeocodeListener {
                        override fun onGeocode(addresses: MutableList<Address>) {
                            val a = addresses.firstOrNull()
                            done.resume(a?.locality ?: a?.subAdminArea ?: a?.adminArea)
                        }

                        override fun onError(message: String?) = done.resume(null)
                    },
                )
            }
        } ?: return "" // try again next time
        prefs.edit().putString("placeAt", at).putString("place", name).apply()
        return name
    }

    private fun fetch(latitude: Double, longitude: Double): Weather {
        val url = URL(
            "https://api.open-meteo.com/v1/forecast?latitude=$latitude&longitude=$longitude" +
                "&current=temperature_2m,weather_code,is_day" +
                "&daily=temperature_2m_max,temperature_2m_min&forecast_days=1&timezone=auto",
        )
        val connection = url.openConnection() as HttpURLConnection
        connection.connectTimeout = 15_000
        connection.readTimeout = 15_000
        try {
            val json = JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
            val current = json.getJSONObject("current")
            val daily = json.getJSONObject("daily")
            return Weather(
                temperature = current.getDouble("temperature_2m").toDegrees(),
                code = current.getInt("weather_code"),
                isDay = current.getInt("is_day") == 1,
                low = daily.getJSONArray("temperature_2m_min").getDouble(0).toDegrees(),
                high = daily.getJSONArray("temperature_2m_max").getDouble(0).toDegrees(),
                fetchedAtMs = System.currentTimeMillis(),
            )
        } finally {
            connection.disconnect()
        }
    }

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun save(prefs: SharedPreferences, w: Weather) = prefs.edit()
        .putInt("temperature", w.temperature).putInt("code", w.code).putBoolean("isDay", w.isDay)
        .putInt("low", w.low).putInt("high", w.high).putLong("fetchedAt", w.fetchedAtMs).putString("place", w.place)
        .apply()

    private fun load(prefs: SharedPreferences): Weather? {
        if (!prefs.contains("fetchedAt")) return null
        return Weather(
            temperature = prefs.getInt("temperature", 0),
            code = prefs.getInt("code", 0),
            isDay = prefs.getBoolean("isDay", true),
            low = prefs.getInt("low", 0),
            high = prefs.getInt("high", 0),
            fetchedAtMs = prefs.getLong("fetchedAt", 0),
            place = prefs.getString("place", "").orEmpty(),
        )
    }
}
