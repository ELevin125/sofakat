package app.sofakat.launcher.calendar

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class HolidaysTest {
    private fun date(y: Int, m: Int, d: Int) = LocalDate.of(y, m, d)

    @Test
    fun easterMatchesKnownDates() {
        val known = listOf(
            date(2008, 3, 23), date(2011, 4, 24), date(2019, 4, 21), date(2024, 3, 31),
            date(2025, 4, 20), date(2026, 4, 5), date(2027, 3, 28), date(2038, 4, 25),
            date(2285, 3, 22), // the earliest possible date
        )
        known.forEach { assertEquals(it, easterSunday(it.year)) }
    }

    @Test
    fun goodFridayAndFamilyDayMoveWithEaster() {
        val holidays = SouthAfricanHolidays.forYear(2026)
        assertEquals("Good Friday", holidays[date(2026, 4, 3)])
        assertEquals("Family Day", holidays[date(2026, 4, 6)])
        assertFalse(date(2026, 4, 5) in holidays) // Easter Sunday itself isn't one
    }

    @Test
    fun sundayHolidayMakesMondayAHoliday() {
        // Women's Day 2026 is a Sunday.
        assertTrue(SouthAfricanHolidays.isHoliday(date(2026, 8, 10)))
        // Human Rights Day and the Day of Goodwill 2027 are Sundays.
        assertTrue(SouthAfricanHolidays.isHoliday(date(2027, 3, 22)))
        assertTrue(SouthAfricanHolidays.isHoliday(date(2027, 12, 27)))
    }

    @Test
    fun christmasOnSundayDoesNotAddATuesday() {
        // 2022: Christmas Sunday, Goodwill Monday. The Monday is already a holiday.
        assertTrue(SouthAfricanHolidays.isHoliday(date(2022, 12, 26)))
        assertFalse(SouthAfricanHolidays.isHoliday(date(2022, 12, 27)))
    }

    @Test
    fun yearCounts() {
        assertEquals(13, SouthAfricanHolidays.forYear(2026).size) // 12 + Women's Day Monday
        assertEquals(14, SouthAfricanHolidays.forYear(2027).size) // 12 + two Mondays
        assertEquals(13, SouthAfricanHolidays.forYear(2022).size) // 12 + Workers' Day Monday
    }

    @Test
    fun ordinaryDayIsNotAHoliday() {
        assertFalse(SouthAfricanHolidays.isHoliday(date(2026, 12, 15)))
    }
}
