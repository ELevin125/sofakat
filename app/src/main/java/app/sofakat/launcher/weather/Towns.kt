package app.sofakat.launcher.weather

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/** A town chosen in settings, used instead of the box's own location. */
data class Place(val name: String, val latitude: Double, val longitude: Double, val detail: String = "")

/** Town search with Open-Meteo's geocoding API, which needs no key, like the forecast. */
object Towns {
    /** Blocking: call it off the main thread. Throws when offline. */
    fun search(query: String): List<Place> {
        val name = URLEncoder.encode(query.trim(), "UTF-8")
        val url = URL("https://geocoding-api.open-meteo.com/v1/search?name=$name&count=5&language=en&format=json")
        val connection = url.openConnection() as HttpURLConnection
        connection.connectTimeout = 15_000
        connection.readTimeout = 15_000
        try {
            return parse(connection.inputStream.bufferedReader().use { it.readText() })
        } finally {
            connection.disconnect()
        }
    }

    /** The places in a search answer. No match leaves out "results" altogether. */
    fun parse(json: String): List<Place> {
        val results = JSONObject(json).optJSONArray("results") ?: return emptyList()
        return (0 until results.length()).map { i ->
            val r = results.getJSONObject(i)
            Place(
                name = r.getString("name"),
                latitude = r.getDouble("latitude"),
                longitude = r.getDouble("longitude"),
                detail = listOf(r.optString("admin1"), r.optString("country")).filter { it.isNotBlank() }.joinToString(", "),
            )
        }
    }
}
