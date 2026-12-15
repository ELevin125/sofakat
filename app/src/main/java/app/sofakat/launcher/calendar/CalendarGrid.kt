package app.sofakat.launcher.calendar

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

/** One day on the week strip or month grid. See "Date" in docs/DESIGN.md. */
data class DayCell(
    val date: LocalDate,
    val isToday: Boolean,
    val isPast: Boolean,
    val isHoliday: Boolean,
)

/** The Monday-to-Sunday week that contains [today]. */
fun weekCells(
    today: LocalDate,
    isHoliday: (LocalDate) -> Boolean = SouthAfricanHolidays::isHoliday,
): List<DayCell> {
    val monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    return (0L until 7L).map { cell(monday.plusDays(it), today, isHoliday) }
}

/**
 * [today]'s month as rows of seven, Monday first. Days from other months are null,
 * so they show as empty cells. Usually five or six rows; four for a February that
 * starts on a Monday in a non-leap year.
 */
fun monthRows(
    today: LocalDate,
    isHoliday: (LocalDate) -> Boolean = SouthAfricanHolidays::isHoliday,
): List<List<DayCell?>> {
    val first = today.withDayOfMonth(1)
    val leadingBlanks = first.dayOfWeek.value - 1 // Monday is 1
    val cells = MutableList<DayCell?>(leadingBlanks) { null }
    for (day in 0 until first.lengthOfMonth()) {
        cells += cell(first.plusDays(day.toLong()), today, isHoliday)
    }
    while (cells.size % 7 != 0) cells += null
    return cells.chunked(7)
}

private fun cell(date: LocalDate, today: LocalDate, isHoliday: (LocalDate) -> Boolean) = DayCell(
    date = date,
    isToday = date == today,
    isPast = date.isBefore(today),
    isHoliday = isHoliday(date),
)
