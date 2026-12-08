package com.unityhub.app.ui

import com.unityhub.app.data.MyServiceAssignment
import com.unityhub.app.data.ServicePlanDto
import com.unityhub.app.data.ChurchServiceScheduleDto
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.temporal.TemporalAdjusters

internal enum class HomeGettingStartedAction {
    AddSong,
    BrowseSongs,
    CreateSetlist,
    OpenServices,
    OpenTeam
}

internal data class HomeGettingStartedTask(
    val id: String,
    val title: String,
    val description: String,
    val actionLabel: String,
    val action: HomeGettingStartedAction,
    val completed: Boolean
)

object HomeDashboardRules {
    internal fun gettingStartedTasks(
        role: String?,
        songCount: Int,
        setlistCount: Int,
        servicePlanCount: Int,
        rehearsalCount: Int,
        memberCount: Int
    ): List<HomeGettingStartedTask> {
        val normalizedRole = role?.trim()?.lowercase().orEmpty()
        val canEditSongs = normalizedRole in setOf("admin", "worship_leader", "song_editor")
        val canManageServices = normalizedRole in setOf("admin", "worship_leader")
        val hasTwoSongs = songCount >= 2

        return listOf(
            HomeGettingStartedTask(
                id = "songs",
                title = if (canEditSongs) "Add your first song" else "Explore the song library",
                description = if (canEditSongs) {
                    "Add a song with its lyrics and chords."
                } else {
                    "Browse the songs and charts shared by your team."
                },
                actionLabel = if (canEditSongs) "Add song" else "Browse songs",
                action = if (canEditSongs) HomeGettingStartedAction.AddSong
                    else HomeGettingStartedAction.BrowseSongs,
                completed = songCount > 0
            ),
            HomeGettingStartedTask(
                id = "setlists",
                title = if (canEditSongs) "Create your first setlist" else "Explore team setlists",
                description = when {
                    !canEditSongs -> "See the song sequences prepared for your team."
                    !hasTwoSongs -> "A setlist needs at least two songs. Add more songs to continue."
                    else -> "Group songs for an upcoming worship service."
                },
                actionLabel = when {
                    !canEditSongs -> "Browse songs"
                    !hasTwoSongs -> "Add songs"
                    else -> "Create setlist"
                },
                action = when {
                    !canEditSongs -> HomeGettingStartedAction.BrowseSongs
                    !hasTwoSongs -> HomeGettingStartedAction.AddSong
                    else -> HomeGettingStartedAction.CreateSetlist
                },
                completed = setlistCount > 0
            ),
            HomeGettingStartedTask(
                id = "services",
                title = if (canManageServices) "Plan your first service" else "Explore service plans",
                description = if (canManageServices) {
                    "Prepare the order and details for your next gathering."
                } else {
                    "Review the upcoming service plans for your team."
                },
                actionLabel = "Open services",
                action = HomeGettingStartedAction.OpenServices,
                completed = servicePlanCount > 0
            ),
            HomeGettingStartedTask(
                id = "rehearsals",
                title = if (canManageServices) "Schedule your first rehearsal" else "Check the rehearsal schedule",
                description = if (canManageServices) {
                    "Set a rehearsal time so the team can prepare together."
                } else {
                    "Check when your team is meeting to rehearse."
                },
                actionLabel = "Open services",
                action = HomeGettingStartedAction.OpenServices,
                completed = rehearsalCount > 0
            ),
            HomeGettingStartedTask(
                id = "team",
                title = "Connect with your team",
                description = "View your team members and their ministry roles.",
                actionLabel = "View team",
                action = HomeGettingStartedAction.OpenTeam,
                completed = memberCount > 1
            )
        )
    }

    /**
     * Returns the next active weekly service by actual instant, not by the
     * weekday ordering used by the schedule list. Each schedule is evaluated
     * in its own IANA time zone so services in different zones compare fairly.
     * Invalid legacy schedule values are ignored rather than breaking Home.
     */
    internal fun nextChurchService(
        schedules: List<ChurchServiceScheduleDto>,
        now: Instant
    ): ChurchServiceScheduleDto? {
        val candidates = schedules.mapNotNull { schedule ->
            if (!schedule.isActive) {
                null
            } else {
                runCatching {
                    val zone = ZoneId.of(schedule.timeZone)
                    val startTime = LocalTime.parse(schedule.startTime)
                    val weekday = DayOfWeek.of(schedule.dayOfWeek)
                    val localToday = now.atZone(zone).toLocalDate()
                    var serviceDate = localToday.with(TemporalAdjusters.nextOrSame(weekday))
                    var serviceStart = ZonedDateTime.of(serviceDate, startTime, zone)

                    // A service that has already started is no longer the next
                    // occurrence; move to the next weekly occurrence.
                    if (!serviceStart.toInstant().isAfter(now)) {
                        serviceDate = serviceDate.plusWeeks(1)
                        serviceStart = ZonedDateTime.of(serviceDate, startTime, zone)
                    }
                    serviceStart.toInstant() to schedule
                }.getOrNull()
            }
        }
        return candidates.minWithOrNull(
            compareBy<Pair<Instant, ChurchServiceScheduleDto>>(
                { it.first },
                { it.second.title.lowercase() }
            )
        )?.second
    }

    fun upcomingPlans(
        plans: List<ServicePlanDto>,
        today: LocalDate
    ): List<ServicePlanDto> =
        plans.filter { plan ->
            if (plan.status == "completed" || plan.status == "cancelled") {
                false
            } else {
                val date = plan.serviceDate?.let {
                    runCatching { LocalDate.parse(it) }.getOrNull()
                }
                date != null && !date.isBefore(today)
            }
        }.sortedWith(
            compareBy<ServicePlanDto> { it.serviceDate.orEmpty() }
                .thenBy { it.startTime ?: "99:99" }
                .thenBy { it.title.lowercase() }
        )

    fun upcomingAssignments(
        assignments: List<MyServiceAssignment>,
        today: LocalDate
    ): List<MyServiceAssignment> =
        assignments.filter { assignment ->
            val plan = assignment.servicePlan
            if (plan.status == "completed" || plan.status == "cancelled") {
                false
            } else {
                val date = plan.serviceDate?.let {
                    runCatching { LocalDate.parse(it) }.getOrNull()
                }
                date == null || !date.isBefore(today)
            }
        }.sortedWith(
            compareBy<MyServiceAssignment> { it.servicePlan.serviceDate ?: "9999-12-31" }
                .thenBy { it.servicePlan.startTime.orEmpty() }
                .thenBy { it.assignment.roleLabel.lowercase() }
        )
}
