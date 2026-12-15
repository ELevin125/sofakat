package app.sofakat.launcher.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.sofakat.launcher.calendar.DayCell
import app.sofakat.launcher.calendar.monthRows
import app.sofakat.launcher.calendar.weekCells
import app.sofakat.launcher.theme.Label
import app.sofakat.launcher.theme.LocalPalette
import app.sofakat.launcher.theme.color
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

/*
 * DESIGN.md "Date": the week strip and month grid options. 44 px cells and 24 px text,
 * today a filled `primary` square, past days dimmed, holidays marked with a `tertiary` dot.
 * Sizes are the design's px divided by 2.
 */

private val CELL = 22.dp

/** The week strip: day letters, then this week's dates, Monday first. */
@Composable
fun WeekStrip(today: LocalDate) {
    val palette = LocalPalette.current
    Column(
        Modifier
            .width(178.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(palette.surfaceContainer.color)
            .padding(start = 12.dp, end = 12.dp, top = 7.dp, bottom = 9.dp),
    ) {
        DayLetters()
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            weekCells(today).forEach { DateCell(it) }
        }
    }
}

/** The month grid: month and year, day letters, then five or six weeks. */
@Composable
fun MonthGrid(today: LocalDate) {
    val palette = LocalPalette.current
    Column(
        Modifier
            .width(178.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(palette.surfaceContainer.color)
            .padding(start = 12.dp, end = 12.dp, top = 11.dp, bottom = 10.dp),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(start = 2.dp, end = 2.dp, bottom = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val month = today.month.getDisplayName(TextStyle.FULL_STANDALONE, Locale.getDefault())
            Label(month.replaceFirstChar { it.titlecase(Locale.getDefault()) }, 14.sp, palette.primary.color, weight = 700)
            Label(today.year.toString(), 14.sp, palette.onSurfaceVariant.color)
        }
        DayLetters()
        monthRows(today).forEach { week ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                week.forEach { cell -> if (cell != null) DateCell(cell) else Box(Modifier.size(CELL)) }
            }
        }
    }
}

@Composable
private fun DayLetters() {
    val color = LocalPalette.current.onSurfaceVariant.color
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        DayOfWeek.entries.forEach { day ->
            Box(Modifier.size(CELL), contentAlignment = Alignment.Center) {
                Label(day.getDisplayName(TextStyle.NARROW_STANDALONE, Locale.getDefault()), 12.sp, color)
            }
        }
    }
}

@Composable
private fun DateCell(cell: DayCell) {
    val palette = LocalPalette.current
    val text = when {
        cell.isToday -> palette.onPrimary.color
        cell.isPast -> palette.onSurfaceVariant.color
        else -> palette.onSurface.color
    }
    Box(
        Modifier
            .size(CELL)
            .then(if (cell.isToday) Modifier.clip(RoundedCornerShape(8.dp)).background(palette.primary.color) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        Label(cell.date.dayOfMonth.toString(), 12.sp, text, weight = if (cell.isToday) 700 else 500)
        if (cell.isHoliday && !cell.isToday) {
            Box(
                Modifier.align(Alignment.BottomCenter).padding(bottom = 1.dp).size(4.dp).clip(CircleShape)
                    .background(palette.tertiary.color),
            )
        }
    }
}
