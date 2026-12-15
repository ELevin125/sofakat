package app.sofakat.launcher.calendar

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class CalendarGridTest {
    private fun date(y: Int, m: Int, d: Int) = LocalDate.of(y, m, d)

    @Test
    fun weekRunsMondayToSunday() {
        val week = weekCells(date(2026, 12, 16)) // a Wednesday
        assertEquals((14..20).map { date(2026, 12, it) }, week.map { it.date })
    }

    @Test
    fun weekMarksTodayPastAndHolidays() {
        val week = weekCells(date(2026, 12, 16)) // Day of Reconciliation
        assertEquals(listOf(true, true, false, false, false, false, false), week.map { it.isPast })
        assertEquals(2, week.indexOfFirst { it.isToday })
        assertEquals(listOf(2), week.indices.filter { week[it].isHoliday })
    }

    @Test
    fun weekStartsOnTodayWhenTodayIsMonday() {
        assertEquals(date(2026, 12, 14), weekCells(date(2026, 12, 14)).first().date)
        assertEquals(date(2026, 12, 14), weekCells(date(2026, 12, 20)).first().date) // Sunday
    }

    @Test
    fun monthHasBlanksBeforeTheFirst() {
        val rows = monthRows(date(2026, 12, 16)) // 1 December 2026 is a Tuesday
        assertEquals(5, rows.size)
        assertNull(rows[0][0])
        assertEquals(date(2026, 12, 1), rows[0][1]?.date)
        assertEquals(date(2026, 12, 31), rows[4][3]?.date)
        assertNull(rows[4][4])
        assertTrue(rows.all { it.size == 7 })
    }

    @Test
    fun monthCanNeedSixRows() {
        val rows = monthRows(date(2027, 8, 1)) // starts on a Sunday, 31 days
        assertEquals(6, rows.size)
        assertEquals(date(2027, 8, 1), rows[0][6]?.date)
        assertTrue(rows[2][0]!!.isHoliday) // Women's Day, Monday 9 August
    }

    @Test
    fun februaryCanFitInFourRows() {
        assertEquals(4, monthRows(date(2021, 2, 10)).size) // starts Monday, 28 days
    }
}
