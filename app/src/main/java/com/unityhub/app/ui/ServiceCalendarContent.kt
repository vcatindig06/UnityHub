package com.unityhub.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import com.unityhub.app.ui.components.UnityHubSurfaceCard
import com.unityhub.app.ui.components.UnityHubStatusChip
import com.unityhub.app.ui.components.UnityHubFeedbackTone
import com.unityhub.app.ui.components.UnityHubCalendarStatusMarker
import com.unityhub.app.ui.components.UnityHubCalendarStatusMarkers
import com.unityhub.app.ui.components.UnityHubCalendarStatusLegend
import com.unityhub.app.ui.components.UnityHubMonthCalendarGrid
import com.unityhub.app.ui.components.unityHubMonthGridDates
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.unityhub.app.data.ServiceCalendarDay
import com.unityhub.app.data.ServiceCalendarRules
import com.unityhub.app.data.ServicePlanDto
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun ServiceCalendarContent(
    plans: List<ServicePlanDto>,
    mode: String,
    selectedDateText: String,
    displayedMonthText: String,
    onSelectedDateChange: (String) -> Unit,
    onDisplayedMonthChange: (String) -> Unit,
    onOpenServicePlan: (ServicePlanDto) -> Unit
) {
    val selectedDate = runCatching { LocalDate.parse(selectedDateText) }.getOrElse { LocalDate.now() }
    val displayedMonth = runCatching { YearMonth.parse(displayedMonthText) }
        .getOrElse { YearMonth.from(selectedDate) }
    val visibleDays = if (mode == "week") {
        ServiceCalendarRules.weekDates(selectedDate).map { date ->
            ServiceCalendarDay(
                date = date,
                isInDisplayedMonth = YearMonth.from(date) == YearMonth.from(selectedDate),
                services = ServiceCalendarRules.servicesOn(date, plans)
            )
        }
    } else {
        unityHubMonthGridDates(displayedMonth).map { date ->
            ServiceCalendarDay(
                date = date,
                isInDisplayedMonth = YearMonth.from(date) == displayedMonth,
                services = ServiceCalendarRules.servicesOn(date, plans)
            )
        }
    }
    val selectedServices = ServiceCalendarRules.servicesOn(selectedDate, plans)
    val selectedDateLabel = selectedDate.format(
        DateTimeFormatter.ofPattern("MM-dd-yyyy", Locale.US)
    )
    val periodLabel = if (mode == "week") {
        val week = ServiceCalendarRules.weekDates(selectedDate)
        week.first().format(DateTimeFormatter.ofPattern("MM-dd-yyyy", Locale.US)) + " – " +
            week.last().format(DateTimeFormatter.ofPattern("MM-dd-yyyy", Locale.US))
    } else {
        displayedMonth.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault()))
    }

    fun movePeriod(direction: Long) {
        if (mode == "week") {
            val nextDate = selectedDate.plusWeeks(direction)
            onSelectedDateChange(nextDate.toString())
            onDisplayedMonthChange(YearMonth.from(nextDate).toString())
        } else {
            val nextMonth = displayedMonth.plusMonths(direction)
            val nextDate = nextMonth.atDay(minOf(selectedDate.dayOfMonth, nextMonth.lengthOfMonth()))
            onDisplayedMonthChange(nextMonth.toString())
            onSelectedDateChange(nextDate.toString())
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = { movePeriod(-1) }) {
                Icon(
                    Icons.Default.ChevronLeft,
                    contentDescription = if (mode == "week") "Previous week" else "Previous month"
                )
            }
            Text(periodLabel, modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            IconButton(onClick = { movePeriod(1) }) {
                Icon(
                    Icons.Default.ChevronRight,
                    contentDescription = if (mode == "week") "Next week" else "Next month"
                )
            }
            TextButton(
                onClick = {
                    val today = LocalDate.now()
                    onSelectedDateChange(today.toString())
                    onDisplayedMonthChange(YearMonth.from(today).toString())
                }
            ) {
                Text("Today")
            }
        }

        if (mode == "week") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun").forEach { weekday ->
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        Text(
                            weekday,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }


        UnityHubCalendarStatusLegend(
            items = listOf(
                UnityHubCalendarStatusMarker("Draft", UnityHubFeedbackTone.Neutral),
                UnityHubCalendarStatusMarker("Published", UnityHubFeedbackTone.Success),
                UnityHubCalendarStatusMarker("Completed", UnityHubFeedbackTone.Warning),
                UnityHubCalendarStatusMarker("Cancelled", UnityHubFeedbackTone.Error)
            )
        )

        if (mode == "week") {
            visibleDays.chunked(7).forEach { week ->
                Row(modifier = Modifier.fillMaxWidth()) {
                    week.forEach { day ->
                        CalendarDayCell(
                            day = day,
                            selected = day.date == selectedDate,
                            today = day.date == LocalDate.now(),
                            modifier = Modifier.weight(1f).padding(2.dp).heightIn(min = 58.dp),
                            onClick = {
                                onSelectedDateChange(day.date.toString())
                                onDisplayedMonthChange(YearMonth.from(day.date).toString())
                            }
                        )
                    }
                }
            }
        } else {
            val daysByDate = visibleDays.associateBy { it.date }
            UnityHubMonthCalendarGrid(
                displayedMonth = displayedMonth,
                selectedDate = selectedDate,
                onDateSelected = { date ->
                    onSelectedDateChange(date.toString())
                    onDisplayedMonthChange(YearMonth.from(date).toString())
                },
                dayDescription = { calendarDay ->
                    val services = daysByDate[calendarDay.date]?.services.orEmpty()
                    val serviceCount = when (services.size) {
                        0 -> "No planned services"
                        1 -> "1 planned service"
                        else -> "${services.size} planned services"
                    }
                    val statuses = services
                        .map { serviceCalendarStatusMarker(it.status) }
                        .distinctBy { it.label }
                        .joinToString(", ") { it.label }
                    listOf(
                        serviceCount,
                        statuses.takeIf(String::isNotBlank)?.let { "Statuses: $it" }
                    ).filterNotNull().joinToString(", ")
                },
                dayContent = { calendarDay ->
                    val services = daysByDate[calendarDay.date]?.services.orEmpty()
                    if (services.isNotEmpty()) {
                        val statusMarkers = services
                            .map { serviceCalendarStatusMarker(it.status) }
                            .distinctBy { it.label }
                        Text(
                            if (services.size > 9) "9+" else services.size.toString(),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (calendarDay.isSelected) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.primary
                            }
                        )
                        UnityHubCalendarStatusMarkers(statusMarkers)
                    } else {
                        Box(Modifier.size(12.dp))
                    }
                }
            )
        } else {
            val daysByDate = visibleDays.associateBy { it.date }
            UnityHubMonthCalendarGrid(
                displayedMonth = displayedMonth,
                selectedDate = selectedDate,
                onDateSelected = { date ->
                    onSelectedDateChange(date.toString())
                    onDisplayedMonthChange(YearMonth.from(date).toString())
                },
                dayDescription = { calendarDay ->
                    val services = daysByDate[calendarDay.date]?.services.orEmpty()
                    val serviceCount = when (services.size) {
                        0 -> "No planned services"
                        1 -> "1 planned service"
                        else -> "${services.size} planned services"
                    }
                    val statuses = services
                        .map { serviceCalendarStatusMarker(it.status) }
                        .distinctBy { it.label }
                        .joinToString(", ") { it.label }
                    listOf(
                        serviceCount,
                        statuses.takeIf(String::isNotBlank)?.let { "Statuses: $it" }
                    ).filterNotNull().joinToString(", ")
                },
                dayContent = { calendarDay ->
                    val services = daysByDate[calendarDay.date]?.services.orEmpty()
                    if (services.isNotEmpty()) {
                        val statusMarkers = services
                            .map { serviceCalendarStatusMarker(it.status) }
                            .distinctBy { it.label }
                        Text(
                            if (services.size > 9) "9+" else services.size.toString(),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (calendarDay.isSelected) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.primary
                            }
                        )
                        UnityHubCalendarStatusMarkers(statusMarkers)
                    } else {
                        Box(Modifier.size(12.dp))
                    }
                }
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(selectedDateLabel, style = MaterialTheme.typography.titleMedium)
            Text(
                if (selectedServices.size == 1) "1 planned service" else "${selectedServices.size} planned services",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (selectedServices.isEmpty()) {
            UnityHubSurfaceCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
            ) {
                Text(
                    "No services planned for this day.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            selectedServices.forEach { plan ->
                CalendarServiceCard(plan = plan, onClick = { onOpenServicePlan(plan) })
            }
        }
    }
}

@Composable
private fun CalendarDayCell(
    day: ServiceCalendarDay,
    selected: Boolean,
    today: Boolean,
    modifier: Modifier,
    onClick: () -> Unit
) {
    val background = when {
        selected -> MaterialTheme.colorScheme.primaryContainer
        today -> MaterialTheme.colorScheme.secondaryContainer
        day.isInDisplayedMonth -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f)
        else -> MaterialTheme.colorScheme.surface
    }
    val foreground = when {
        selected -> MaterialTheme.colorScheme.onPrimaryContainer
        day.isInDisplayedMonth -> MaterialTheme.colorScheme.onSurface
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    val dateDescription = day.date.format(
        DateTimeFormatter.ofPattern("EEEE, MMMM d, yyyy", Locale.US)
    )
    val serviceCountDescription = when (day.services.size) {
        0 -> "No planned services"
        1 -> "1 planned service"
        else -> "${day.services.size} planned services"
    }
    val statusMarkers = day.services
        .map { serviceCalendarStatusMarker(it.status) }
        .distinctBy { it.label }
    val statusDescription = statusMarkers.joinToString(", ") { it.label }

    Surface(
        onClick = onClick,
        modifier = modifier.semantics {
            this.contentDescription = listOf(
                dateDescription,
                serviceCountDescription,
                statusDescription.takeIf(String::isNotBlank)?.let { "Statuses: $it" }
            ).filterNotNull().joinToString(", ")
            this.selected = selected
        },
        shape = RoundedCornerShape(10.dp),
        color = background
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 7.dp, horizontal = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(day.date.dayOfMonth.toString(), style = MaterialTheme.typography.labelMedium, color = foreground)
            if (day.services.isNotEmpty()) {
                Text(
                    if (day.services.size > 9) "9+" else day.services.size.toString(),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.primary
                )
                UnityHubCalendarStatusMarkers(statusMarkers)
            } else {
                Box(Modifier.size(12.dp))
            }
        }
    }
}

@Composable
private fun CalendarServiceCard(plan: ServicePlanDto, onClick: () -> Unit) {
    val statusLabel = when (plan.status) {
        "published" -> "Published"
        "completed" -> "Completed"
        "cancelled" -> "Cancelled"
        else -> "Draft"
    }
    val statusTone = when (plan.status) {
        "published" -> UnityHubFeedbackTone.Success
        "completed" -> UnityHubFeedbackTone.Success
        "cancelled" -> UnityHubFeedbackTone.Error
        else -> UnityHubFeedbackTone.Neutral
    }
    val timeLabel = plan.startTime?.let { value ->
        runCatching {
            LocalTime.parse(value).format(DateTimeFormatter.ofPattern("hh-mm a", Locale.US))
        }.getOrDefault(value.take(5))
    } ?: "Time not set"

    UnityHubSurfaceCard(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(plan.title, modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                UnityHubStatusChip(label = statusLabel, tone = statusTone)
            }
            Text(
                timeLabel,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (plan.notes.isNotBlank()) {
                Text(
                    plan.notes,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2
                )
            }
            Text("Open service plan", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        }
    }
}


private fun serviceCalendarStatusMarker(status: String): UnityHubCalendarStatusMarker = when (status) {
    "published" -> UnityHubCalendarStatusMarker("Published", UnityHubFeedbackTone.Success)
    "completed" -> UnityHubCalendarStatusMarker("Completed", UnityHubFeedbackTone.Success)
    "cancelled" -> UnityHubCalendarStatusMarker("Cancelled", UnityHubFeedbackTone.Error)
    else -> UnityHubCalendarStatusMarker("Draft", UnityHubFeedbackTone.Neutral)
}
