package com.unityhub.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Presentation state for one date in a Monday-first, six-week month grid.
 * The type deliberately contains no event, availability, service, or rehearsal model.
 */
data class UnityHubMonthCalendarDay(
    val date: LocalDate,
    val isInDisplayedMonth: Boolean,
    val isSelected: Boolean,
    val isToday: Boolean
)

/**
 * Returns exactly six Monday-first weeks (42 dates), including leading and trailing
 * dates from adjacent months. Keeping this projection independent of feature data
 * prevents each screen from implementing its own month-grid arithmetic.
 */
fun unityHubMonthGridDates(month: YearMonth): List<LocalDate> {
    val firstDate = month.atDay(1)
    val leadingDays = (firstDate.dayOfWeek.value - DayOfWeek.MONDAY.value + 7) % 7
    val gridStart = firstDate.minusDays(leadingDays.toLong())
    return List(42) { index -> gridStart.plusDays(index.toLong()) }
}

/**
 * Shared month-grid presentation used by Availability, Events, Services, and
 * Rehearsals. Feature screens own their status/count markers and date selection;
 * this component owns the consistent weekday header, six-week layout, selection
 * surface, adjacent-month styling, and accessible date announcement.
 */
@Composable
fun UnityHubMonthCalendarGrid(
    displayedMonth: YearMonth,
    selectedDate: LocalDate,
    onDateSelected: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
    weekdayLabels: List<String> = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"),
    dayDescription: (UnityHubMonthCalendarDay) -> String? = { null },
    dayContent: @Composable ColumnScope.(UnityHubMonthCalendarDay) -> Unit = {}
) {
    val dates = remember(displayedMonth) { unityHubMonthGridDates(displayedMonth) }
    val today = LocalDate.now()
    val dateFormatter = remember { DateTimeFormatter.ofPattern("EEEE, MMMM d, yyyy", Locale.US) }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            weekdayLabels.take(7).forEach { weekday ->
                androidx.compose.foundation.layout.Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        weekday,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        dates.chunked(7).forEach { week ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                week.forEach { date ->
                    val day = UnityHubMonthCalendarDay(
                        date = date,
                        isInDisplayedMonth = YearMonth.from(date) == displayedMonth,
                        isSelected = date == selectedDate,
                        isToday = date == today
                    )
                    val description = listOf(
                        date.format(dateFormatter),
                        dayDescription(day)?.takeIf(String::isNotBlank)
                    ).filterNotNull().joinToString(", ")
                    val background = when {
                        day.isSelected -> MaterialTheme.colorScheme.primaryContainer
                        day.isToday -> MaterialTheme.colorScheme.secondaryContainer
                        day.isInDisplayedMonth -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f)
                        else -> MaterialTheme.colorScheme.surface
                    }
                    val foreground = when {
                        day.isSelected -> MaterialTheme.colorScheme.onPrimaryContainer
                        day.isInDisplayedMonth -> MaterialTheme.colorScheme.onSurface
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }

                    Surface(
                        onClick = { onDateSelected(date) },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 58.dp)
                            .semantics {
                                contentDescription = description
                                selected = day.isSelected
                            },
                        shape = RoundedCornerShape(10.dp),
                        color = background
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 2.dp, vertical = 7.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                date.dayOfMonth.toString(),
                                style = MaterialTheme.typography.labelMedium,
                                color = foreground
                            )
                            dayContent(day)
                        }
                    }
                }
            }
        }
    }
}
