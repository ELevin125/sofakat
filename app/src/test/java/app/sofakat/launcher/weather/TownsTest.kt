package app.sofakat.launcher.weather

import org.junit.Assert.assertEquals
import org.junit.Test

class TownsTest {
    @Test fun readsResults() {
        val json = """{"results":[{"name":"Brakpan","latitude":-26.23,"longitude":28.37,"country":"South Africa","admin1":"Gauteng"},
            {"name":"Springs","latitude":-26.25,"longitude":28.4,"country":"South Africa"}]}"""
        val places = Towns.parse(json)
        assertEquals(2, places.size)
        assertEquals(Place("Brakpan", -26.23, 28.37, "Gauteng, South Africa"), places[0])
        assertEquals("South Africa", places[1].detail)
    }

    @Test fun noMatchIsEmpty() = assertEquals(emptyList<Place>(), Towns.parse("""{"generationtime_ms":0.5}"""))
}
