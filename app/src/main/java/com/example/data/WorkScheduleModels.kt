package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class WorkDayStatus(
    val displayName: String,
    val shortLabel: String,
) {
    WORK("Working Day", "Work"),
    NO_WORK("No-Work Day", "Off"),
    HOLIDAY("Public Holiday", "Holiday"),
    POYA_DAY("Poya Day", "Poya"),
    LEAVE("Personal Leave", "Leave"),
}

@Keep
@IgnoreExtraProperties
data class WorkSchedulePlan(
    @DocumentId val id: String = "",
    val userId: String = "",
    val monthKey: String = "",
    val workDaysOfWeek: List<Long> = DEFAULT_WORK_WEEK_DAYS,
    val extraWorkDates: List<Long> = emptyList(),
    val offWorkDates: List<Long> = emptyList(),
    val holidayDates: List<Long> = emptyList(),
    val poyaDates: List<Long> = emptyList(),
    val leaveDates: List<Long> = emptyList(),
    val salaryDayOfMonth: Int = DEFAULT_SALARY_DAY,
    val dailyTransportCostCents: Long = 0L,
    val dailyFixedCostCents: Long = 0L,
    val fixedCostOnWorkDaysOnly: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val effectiveDailyFixedWorkCostCents: Long
        get() = (dailyFixedCostCents + dailyTransportCostCents).coerceAtLeast(0L)
    val workDaysOfWeekSet: Set<Int>
        get() = workDaysOfWeek.map { it.toInt() }.filter { it in 1..7 }.toSet()

    val extraWorkDateSet: Set<Int>
        get() = extraWorkDates.map { it.toInt() }.filter { it in 1..31 }.toSet()

    val offWorkDateSet: Set<Int>
        get() = offWorkDates.map { it.toInt() }.filter { it in 1..31 }.toSet()

    val holidayDateSet: Set<Int>
        get() = holidayDates.map { it.toInt() }.filter { it in 1..31 }.toSet()

    val poyaDateSet: Set<Int>
        get() = poyaDates.map { it.toInt() }.filter { it in 1..31 }.toSet()

    val leaveDateSet: Set<Int>
        get() = leaveDates.map { it.toInt() }.filter { it in 1..31 }.toSet()

    fun withDayOverride(dayOfMonth: Int, targetStatus: WorkDayStatus?): WorkSchedulePlan {
        val d = dayOfMonth.toLong()
        val cleanedExtraWork = extraWorkDates.filterNot { it == d }
        val cleanedOffWork = offWorkDates.filterNot { it == d }
        val cleanedHolidays = holidayDates.filterNot { it == d }
        val cleanedPoya = poyaDates.filterNot { it == d }
        val cleanedLeaves = leaveDates.filterNot { it == d }

        return when (targetStatus) {
            null -> copy(
                extraWorkDates = cleanedExtraWork,
                offWorkDates = cleanedOffWork,
                holidayDates = cleanedHolidays,
                poyaDates = cleanedPoya,
                leaveDates = cleanedLeaves,
            )

            WorkDayStatus.WORK -> copy(
                extraWorkDates = (cleanedExtraWork + d).distinct().sorted(),
                offWorkDates = cleanedOffWork,
                holidayDates = cleanedHolidays,
                poyaDates = cleanedPoya,
                leaveDates = cleanedLeaves,
            )

            WorkDayStatus.NO_WORK -> copy(
                extraWorkDates = cleanedExtraWork,
                offWorkDates = (cleanedOffWork + d).distinct().sorted(),
                holidayDates = cleanedHolidays,
                poyaDates = cleanedPoya,
                leaveDates = cleanedLeaves,
            )

            WorkDayStatus.HOLIDAY -> copy(
                extraWorkDates = cleanedExtraWork,
                offWorkDates = cleanedOffWork,
                holidayDates = (cleanedHolidays + d).distinct().sorted(),
                poyaDates = cleanedPoya,
                leaveDates = cleanedLeaves,
            )

            WorkDayStatus.POYA_DAY -> copy(
                extraWorkDates = cleanedExtraWork,
                offWorkDates = cleanedOffWork,
                holidayDates = cleanedHolidays,
                poyaDates = (cleanedPoya + d).distinct().sorted(),
                leaveDates = cleanedLeaves,
            )

            WorkDayStatus.LEAVE -> copy(
                extraWorkDates = cleanedExtraWork,
                offWorkDates = cleanedOffWork,
                holidayDates = cleanedHolidays,
                poyaDates = cleanedPoya,
                leaveDates = (cleanedLeaves + d).distinct().sorted(),
            )
        }
    }

    companion object {
        const val DEFAULT_SALARY_DAY = 25
        val DEFAULT_WORK_WEEK_DAYS: List<Long> = listOf(1L, 2L, 3L, 4L, 5L)

        fun defaultForMonth(monthKey: String, userId: String = ""): WorkSchedulePlan {
            return WorkSchedulePlan(
                id = monthKey,
                userId = userId,
                monthKey = monthKey,
            )
        }
    }
}

data class WorkDayCell(
    val dayOfMonth: Int,
    val dayOfWeekIso: Int,
    val status: WorkDayStatus,
    val isExplicitOverride: Boolean,
    val salaryDate: Boolean,
    val today: Boolean,
    val transportCostCents: Long,
    val fixedCostCents: Long,
) {
    val totalCostCents: Long
        get() = transportCostCents + fixedCostCents
}

data class WorkScheduleSummary(
    val plan: WorkSchedulePlan,
    val hasSavedPlan: Boolean,
    val monthKey: String,
    val daysInMonth: Int,
    val firstDayOffsetMon: Int,
    val effectiveSalaryDayInMonth: Int,
    val daysUntilNextSalary: Int,
    val workDaysUntilNextSalary: Int,
    val nextSalaryDateLabel: String,
    val totalWorkDaysInMonth: Int,
    val completedWorkDaysInMonth: Int,
    val remainingWorkDaysInMonth: Int,
    val noWorkDaysCount: Int,
    val holidayDaysCount: Int,
    val poyaDaysCount: Int,
    val leaveDaysCount: Int,
    val dailyWorkDayCombinedCostCents: Long,
    val monthlyTransportCostCents: Long,
    val monthlyFixedCostCents: Long,
    val monthlyCombinedCostCents: Long,
    val remainingTransportCostCents: Long,
    val remainingFixedCostCents: Long,
    val remainingCombinedCostCents: Long,
    val dayCells: List<WorkDayCell>,
) {
    val workDaysUntilNextSalaryCostCents: Long
        get() = (workDaysUntilNextSalary * dailyWorkDayCombinedCostCents).coerceAtLeast(0L)
}

object WorkScheduleCalculator {
    private val monthDateFmt = SimpleDateFormat("MMM d", Locale.US)

    fun isoDayOfWeek(calendarDayOfWeek: Int): Int {
        return ((calendarDayOfWeek + 5) % 7) + 1
    }

    fun weekdayShortName(isoDay: Int): String = when (isoDay) {
        1 -> "Mon"
        2 -> "Tue"
        3 -> "Wed"
        4 -> "Thu"
        5 -> "Fri"
        6 -> "Sat"
        7 -> "Sun"
        else -> ""
    }

    fun resolveDayStatus(
        dayOfMonth: Int,
        dayOfWeekIso: Int,
        plan: WorkSchedulePlan,
    ): Pair<WorkDayStatus, Boolean> {
        return when {
            dayOfMonth in plan.holidayDateSet -> WorkDayStatus.HOLIDAY to true
            dayOfMonth in plan.poyaDateSet -> WorkDayStatus.POYA_DAY to true
            dayOfMonth in plan.leaveDateSet -> WorkDayStatus.LEAVE to true
            dayOfMonth in plan.offWorkDateSet -> WorkDayStatus.NO_WORK to true
            dayOfMonth in plan.extraWorkDateSet -> WorkDayStatus.WORK to true
            dayOfWeekIso in plan.workDaysOfWeekSet -> WorkDayStatus.WORK to false
            else -> WorkDayStatus.NO_WORK to false
        }
    }

    fun calculate(
        plans: List<WorkSchedulePlan>,
        monthKey: String,
        nowMillis: Long = System.currentTimeMillis(),
        syncedCalendarEvents: Map<Int, CalendarHolidayEvent> = emptyMap(),
    ): WorkScheduleSummary {
        val exactPlan = plans.firstOrNull { it.monthKey == monthKey || it.id == monthKey }
        val templatePlan = exactPlan ?: plans.maxByOrNull { it.monthKey }?.copy(
            id = monthKey,
            monthKey = monthKey,
            extraWorkDates = emptyList(),
            offWorkDates = emptyList(),
            holidayDates = emptyList(),
            poyaDates = emptyList(),
            leaveDates = emptyList(),
        )
        var activePlan = templatePlan ?: WorkSchedulePlan.defaultForMonth(monthKey)

        if (syncedCalendarEvents.isNotEmpty()) {
            val syncedPoya = syncedCalendarEvents.values.filter { it.isPoyaDay }.map { it.dayOfMonth.toLong() }.toSet()
            val syncedHolidays = syncedCalendarEvents.values.filterNot { it.isPoyaDay }.map { it.dayOfMonth.toLong() }.toSet()
            val leaveSet = activePlan.leaveDateSet.map { it.toLong() }.toSet()
            val offSet = activePlan.offWorkDateSet.map { it.toLong() }.toSet()
            val extraWorkSet = activePlan.extraWorkDateSet.map { it.toLong() }.toSet()

            val mergedPoya = (activePlan.poyaDates + syncedPoya)
                .filterNot { it in leaveSet || it in offSet || it in extraWorkSet }
                .distinct()
                .sorted()
            val mergedHolidays = (activePlan.holidayDates + syncedHolidays)
                .filterNot { it in leaveSet || it in offSet || it in extraWorkSet || it in mergedPoya }
                .distinct()
                .sorted()
            val cleanedExtraWork = activePlan.extraWorkDates.filterNot { it in mergedPoya || it in mergedHolidays }

            activePlan = activePlan.copy(
                extraWorkDates = cleanedExtraWork,
                holidayDates = mergedHolidays,
                poyaDates = mergedPoya,
            )
        }

        val parts = monthKey.split("-")
        val year = parts.getOrNull(0)?.toIntOrNull() ?: Calendar.getInstance().get(Calendar.YEAR)
        val monthOneBased = (parts.getOrNull(1)?.toIntOrNull() ?: (Calendar.getInstance().get(Calendar.MONTH) + 1))
            .coerceIn(1, 12)

        val monthCal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthOneBased - 1)
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val daysInMonth = monthCal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val firstDayOffsetMon = isoDayOfWeek(monthCal.get(Calendar.DAY_OF_WEEK)) - 1
        val effectiveSalaryDayInMonth = activePlan.salaryDayOfMonth.coerceIn(1, daysInMonth)

        val todayCal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val todayYear = todayCal.get(Calendar.YEAR)
        val todayMonthOneBased = todayCal.get(Calendar.MONTH) + 1
        val todayDay = todayCal.get(Calendar.DAY_OF_MONTH)
        val monthRelation = (year * 12 + monthOneBased) - (todayYear * 12 + todayMonthOneBased)

        val dayCells = ArrayList<WorkDayCell>(daysInMonth)
        var totalWorkDays = 0
        var completedWorkDays = 0
        var remainingWorkDays = 0
        var remainingCalendarDays = 0
        var noWorkCount = 0
        var holidayCount = 0
        var poyaCount = 0
        var leaveCount = 0
        var monthlyTransportTotal = 0L
        var monthlyFixedTotal = 0L
        var remainingTransportTotal = 0L
        var remainingFixedTotal = 0L

        for (day in 1..daysInMonth) {
            val dayCal = (monthCal.clone() as Calendar).apply {
                set(Calendar.DAY_OF_MONTH, day)
            }
            val dowIso = isoDayOfWeek(dayCal.get(Calendar.DAY_OF_WEEK))
            val (status, isOverride) = resolveDayStatus(day, dowIso, activePlan)
            val isToday = monthRelation == 0 && day == todayDay
            val isRemainingCalendarDay = when {
                monthRelation > 0 -> true
                monthRelation < 0 -> false
                else -> day >= todayDay
            }

            when (status) {
                WorkDayStatus.WORK -> {
                    totalWorkDays++
                    if (!isRemainingCalendarDay) {
                        completedWorkDays++
                    } else {
                        remainingWorkDays++
                    }
                }
                WorkDayStatus.NO_WORK -> noWorkCount++
                WorkDayStatus.HOLIDAY -> holidayCount++
                WorkDayStatus.POYA_DAY -> poyaCount++
                WorkDayStatus.LEAVE -> leaveCount++
            }
            if (isRemainingCalendarDay) remainingCalendarDays++

            val perWorkDayCost = activePlan.effectiveDailyFixedWorkCostCents
            val transportForDay = 0L
            val fixedForDay = if (status == WorkDayStatus.WORK) perWorkDayCost else 0L

            monthlyTransportTotal += transportForDay
            monthlyFixedTotal += fixedForDay
            if (isRemainingCalendarDay) {
                remainingTransportTotal += transportForDay
                remainingFixedTotal += fixedForDay
            }

            dayCells.add(
                WorkDayCell(
                    dayOfMonth = day,
                    dayOfWeekIso = dowIso,
                    status = status,
                    isExplicitOverride = isOverride,
                    salaryDate = day == effectiveSalaryDayInMonth,
                    today = isToday,
                    transportCostCents = transportForDay,
                    fixedCostCents = fixedForDay,
                )
            )
        }

        // Compute days until next salary date relative to real today
        val daysInTodayMonth = todayCal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val salaryThisRealMonth = activePlan.salaryDayOfMonth.coerceIn(1, daysInTodayMonth)
        val nextSalaryCal = (todayCal.clone() as Calendar).apply {
            if (todayDay <= salaryThisRealMonth) {
                set(Calendar.DAY_OF_MONTH, salaryThisRealMonth)
            } else {
                add(Calendar.MONTH, 1)
                val maxNext = getActualMaximum(Calendar.DAY_OF_MONTH)
                set(Calendar.DAY_OF_MONTH, activePlan.salaryDayOfMonth.coerceIn(1, maxNext))
            }
        }
        val daysUntilNextSalary = java.lang.Math.round(
            (nextSalaryCal.timeInMillis - todayCal.timeInMillis).toDouble() / 86_400_000.0
        ).toInt().coerceAtLeast(0)
        val nextSalaryLabel = if (daysUntilNextSalary == 0) {
            "Today (${synchronized(monthDateFmt) { monthDateFmt.format(Date(nextSalaryCal.timeInMillis)) }})"
        } else {
            synchronized(monthDateFmt) { monthDateFmt.format(Date(nextSalaryCal.timeInMillis)) }
        }

        // Count workdays between today and nextSalaryCal (0 until daysUntilNextSalary)
        var workDaysUntilNextSalary = 0
        for (offset in 0 until daysUntilNextSalary) {
            val checkCal = (todayCal.clone() as Calendar).apply {
                add(Calendar.DAY_OF_MONTH, offset)
            }
            val checkKey = DateUtils.monthKeyFromMillis(checkCal.timeInMillis)
            val checkPlan = if (checkKey == activePlan.monthKey) {
                activePlan
            } else {
                plans.firstOrNull { it.monthKey == checkKey || it.id == checkKey }
                    ?: activePlan.copy(
                        id = checkKey,
                        monthKey = checkKey,
                        extraWorkDates = emptyList(),
                        offWorkDates = emptyList(),
                        holidayDates = emptyList(),
                        poyaDates = emptyList(),
                        leaveDates = emptyList(),
                    )
            }
            val (checkStatus, _) = resolveDayStatus(
                dayOfMonth = checkCal.get(Calendar.DAY_OF_MONTH),
                dayOfWeekIso = isoDayOfWeek(checkCal.get(Calendar.DAY_OF_WEEK)),
                plan = checkPlan,
            )
            if (checkStatus == WorkDayStatus.WORK) {
                workDaysUntilNextSalary++
            }
        }

        return WorkScheduleSummary(
            plan = activePlan,
            hasSavedPlan = exactPlan != null,
            monthKey = monthKey,
            daysInMonth = daysInMonth,
            firstDayOffsetMon = firstDayOffsetMon,
            effectiveSalaryDayInMonth = effectiveSalaryDayInMonth,
            daysUntilNextSalary = daysUntilNextSalary,
            workDaysUntilNextSalary = workDaysUntilNextSalary,
            nextSalaryDateLabel = nextSalaryLabel,
            totalWorkDaysInMonth = totalWorkDays,
            completedWorkDaysInMonth = completedWorkDays,
            remainingWorkDaysInMonth = remainingWorkDays,
            noWorkDaysCount = noWorkCount,
            holidayDaysCount = holidayCount,
            poyaDaysCount = poyaCount,
            leaveDaysCount = leaveCount,
            dailyWorkDayCombinedCostCents = activePlan.effectiveDailyFixedWorkCostCents,
            monthlyTransportCostCents = monthlyTransportTotal,
            monthlyFixedCostCents = monthlyFixedTotal,
            monthlyCombinedCostCents = monthlyTransportTotal + monthlyFixedTotal,
            remainingTransportCostCents = remainingTransportTotal,
            remainingFixedCostCents = remainingFixedTotal,
            remainingCombinedCostCents = remainingTransportTotal + remainingFixedTotal,
            dayCells = dayCells,
        )
    }
}
