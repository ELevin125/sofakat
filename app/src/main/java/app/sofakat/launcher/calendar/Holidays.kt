package app.sofakat.launcher.calendar

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.MonthDay

/**
 * South African public holidays, shown as dots on the week and month calendars.
 *
 * Follows the Public Holidays Act: twelve fixed dates plus Good Friday and Family Day
 * (Easter Monday), and when a holiday falls on a Sunday the Monday after it is one too.
 * One-off holidays the President declares, such as election days, aren't included.
 */
object SouthAfricanHolidays {
    private val fixed = listOf(
        MonthDay.of(1, 1) to "New Year's Day",
        MonthDay.of(3, 21) to "Human Rights Day",
        MonthDay.of(4, 27) to "Freedom Day",
        MonthDay.of(5, 1) to "Workers' Day",
        MonthDay.of(6, 16) to "Youth Day",
        MonthDay.of(8, 9) to "National Women's Day",
        MonthDay.of(9, 24) to "Heritage Day",
        MonthDay.of(12, 16) to "Day of Reconciliation",
        MonthDay.of(12, 25) to "Christmas Day",
        MonthDay.of(12, 26) to "Day of Goodwill",
    )

    private val cache = HashMap<Int, Map<LocalDate, String>>()

    /** Every public holiday in [year], by date, with its name. */
    fun forYear(year: Int): Map<LocalDate, String> = synchronized(cache) {
        cache.getOrPut(year) { build(year) }
    }

    fun isHoliday(date: LocalDate): Boolean = date in forYear(date.year)

    private fun build(year: Int): Map<LocalDate, String> {
        val days = sortedMapOf<LocalDate, String>()
        fixed.forEach { (monthDay, name) -> days[monthDay.atYear(year)] = name }

        val easter = easterSunday(year)
        days[easter.minusDays(2)] = "Good Friday"
        days[easter.plusDays(1)] = "Family Day"

        // A Sunday holiday makes the Monday a holiday too. If that Monday is already
        // one (Christmas on a Sunday, Goodwill on the Monday), nothing more is added.
        days.filterKeys { it.dayOfWeek == DayOfWeek.SUNDAY }.forEach { (date, name) ->
            days.putIfAbsent(date.plusDays(1), "$name (observed)")
        }
        return days
    }
}

/** Easter Sunday in the Gregorian calendar (the Meeus/Jones/Butcher method). */
fun easterSunday(year: Int): LocalDate {
    val a = year % 19
    val b = year / 100
    val c = year % 100
    val d = b / 4
    val e = b % 4
    val f = (b + 8) / 25
    val g = (b - f + 1) / 3
    val h = (19 * a + b - d - g + 15) % 30
    val i = c / 4
    val k = c % 4
    val l = (32 + 2 * e + 2 * i - h - k) % 7
    val m = (a + 11 * h + 22 * l) / 451
    val month = (h + l - 7 * m + 114) / 31
    val day = (h + l - 7 * m + 114) % 31 + 1
    return LocalDate.of(year, month, day)
}
