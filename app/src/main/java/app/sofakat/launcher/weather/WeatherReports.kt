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

    private val _place = MutableStateFlow<Place?>(null)
    private var placeLoaded = false
    /** A town chosen in settings, or null to use the box's location. */
    val place: StateFlow<Place?> = _place

    // A coroutine is a lightweight background task. This one wakes every few minutes and
    // fetches when the reading is due, so a sleeping box catches up as soon as it wakes.
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var loop: Job? = null
    private var triedPlace = false

    private const val PREFS = "weather"
    private const val CHECK_EVERY_MS = 5 * 60_000L

    /** Safe to call often. Does nothing until location is allowed or a town is chosen. */
    fun start(context: Context) {
        val app = context.applicationContext
        if (_weather.value == null) _weather.value = load(prefs(app))
        place(app)
        if ((!hasLocationPermission(app) && _place.value == null) || loop?.isActive == true) return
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

    /** Loads the chosen town the first time. */
    fun place(context: Context): StateFlow<Place?> {
        if (!placeLoaded) {
            placeLoaded = true
            val p = prefs(context)
            if (p.contains("chosenName")) {
                _place.value = Place(
                    p.getString("chosenName", "").orEmpty(),
                    p.getFloat("chosenLatitude", 0f).toDouble(),
                    p.getFloat("chosenLongitude", 0f).toDouble(),
                )
            }
        }
        return _place
    }

    /** Uses [place] for the weather from now on, or the box's location if null, and fetches straight away. */
    fun choosePlace(context: Context, place: Place?) {
        val app = context.applicationContext
        _place.value = place
        placeLoaded = true
        val edit = prefs(app).edit()
        if (place == null) {
            edit.remove("chosenName").remove("chosenLatitude").remove("chosenLongitude")
        } else {
            edit.putString("chosenName", place.name)
                .putFloat("chosenLatitude", place.latitude.toFloat())
                .putFloat("chosenLongitude", place.longitude.toFloat())
        }
        edit.apply()
        scope.launch { refresh(app) }
        start(app)
    }

    private suspend fun refresh(context: Context) {
        val chosen = _place.value
        val (rawLatitude, rawLongitude) = chosen?.let { it.latitude to it.longitude }
            ?: location(context)?.let { it.latitude to it.longitude }
            ?: run {
                Log.i("Sofakat", "No location yet, so no weather")
                return
            }
        triedPlace = true
        val latitude = coarse(rawLatitude)
        val longitude = coarse(rawLongitude)
        try {
            val name = chosen?.name ?: placeName(context, latitude, longitude)
            val weather = fetch(latitude, longitude).copy(place = name)
            _weather.value = weather
            save(prefs(context), weather)
        } catch (e: Exception) {
            // Offline or Open-Meteo down: keep the last reading and try again next check.
            Log.i("Sofakat", "Weather fetch failed: ${e.message}")
        }
    }

    /** The last known network location, or a fresh one. Phase 1 found it accurate to about 2 km. */
    @SuppressLint("MissingPermission") // checked first
    private suspend fun location(context: Context): Location? {
        if (!hasLocationPermission(context)) return null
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
