package app.sofakat.launcher.weather

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WeatherTest {
    private fun reading(at: Long) = Weather(22, 2, true, 14, 27, fetchedAtMs = at)

    @Test fun clearByDayIsTheSun() = assertEquals(WeatherIcon.CLEAR_DAY, conditionOf(0, isDay = true).icon)

    @Test fun clearByNightIsTheMoon() = assertEquals(WeatherIcon.CLEAR_NIGHT, conditionOf(0, isDay = false).icon)

    @Test fun partlyCloudyHasANightVersion() =
        assertEquals(Condition("Partly cloudy", WeatherIcon.PARTLY_CLOUDY_NIGHT), conditionOf(2, isDay = false))

    @Test fun cloudyIsTheSameAtNight() = assertEquals(WeatherIcon.CLOUDY, conditionOf(3, isDay = false).icon)

    @Test fun showersAreRain() = assertEquals(Condition("Showers", WeatherIcon.RAIN), conditionOf(81, isDay = true))

    @Test fun hailIsAThunderstorm() = assertEquals(WeatherIcon.STORM, conditionOf(99, isDay = true).icon)

    @Test fun unknownCodeHasNoWords() = assertEquals(Condition("", WeatherIcon.CLOUDY), conditionOf(42, isDay = true))

    @Test fun everyKnownCodeFitsTheCard() {
        val codes = listOf(0, 1, 2, 3, 45, 48, 51, 53, 55, 56, 57, 61, 63, 65, 66, 67, 71, 73, 75, 77, 80, 81, 82, 85, 86, 95, 96, 99)
        codes.forEach { assertTrue("code $it", conditionOf(it, true).words.length in 1..13) }
    }

    @Test fun rangeReadsNaturally() = assertEquals("14° to 27°", reading(0).range)

    @Test fun nothingYetNeedsRefresh() = assertTrue(null.needsRefresh(1_000))

    @Test fun recentReadingIsKept() = assertFalse(reading(at = 0).needsRefresh(29 * 60_000L))

    @Test fun halfHourOldIsRefreshed() = assertTrue(reading(at = 0).needsRefresh(30 * 60_000L))

    @Test fun twoHourOldStillShows() = assertTrue(reading(at = 0).isShowable(2 * 60 * 60_000L))

    @Test fun threeHourOldHides() = assertFalse(reading(at = 0).isShowable(3 * 60 * 60_000L))

    @Test fun clockSetBackwardsHides() = assertFalse(reading(at = 10_000).isShowable(5_000))

    @Test fun coordinatesAreRounded() = assertEquals(-33.92, coarse(-33.9249), 0.0)
}
