package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.BeachAccess
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EventBusy
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.WorkOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CalendarHolidayEvent
import com.example.data.CurrencyOption
import com.example.data.DateUtils
import com.example.data.MoneyFormatter
import com.example.data.ResidenceCountryOption
import com.example.data.WorkDayCell
import com.example.data.WorkDayStatus
import com.example.data.WorkScheduleCalculator
import com.example.data.WorkScheduleSummary
import com.example.ui.theme.LocalFolioColors
import com.example.ui.theme.MoneyHeroStyle
import com.example.ui.theme.MoneyRowStyle
import com.example.viewmodel.FolioDashboardData

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WorkScheduleScreen(
    data: FolioDashboardData,
    onShiftMonth: (Int) -> Unit,
    onOpenScheduleEditor: () -> Unit,
    onUpdateDayStatus: (dayOfMonth: Int, status: WorkDayStatus?) -> Unit,
    onUpdateSalaryDate: (dayOfMonth: Int) -> Unit,
    isSyncingCalendar: Boolean = false,
    onSyncGoogleCalendar: (includeObservances: Boolean) -> Unit = {},
    onOpenCountryPicker: () -> Unit = {},
    isWorkProUnlocked: Boolean = true,
    onUnlockWorkPro: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val summary = data.workSchedule
    val currency = data.currency
    var selectedDayCell by remember { mutableStateOf<WorkDayCell?>(null) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("work_schedule_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Month Switcher Row
        item(key = "work_month_selector") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { onShiftMonth(-1) },
                    modifier = Modifier.testTag("work_prev_month")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = "Previous month"
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = DateUtils.formatMonthLabel(data.selectedMonthKey),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
                IconButton(
                    onClick = { onShiftMonth(1) },
                    modifier = Modifier.testTag("work_next_month")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = "Next month"
                    )
                }
            }
        }

        // Next Salary & Days-to-Work Hero Card
        item(key = "work_hero_card") {
            WorkCountdownHeroCard(
                summary = summary,
                onOpenEditor = onOpenScheduleEditor,
            )
        }

        // Daily Workday Fixed Cost Card
        item(key = "work_daily_costs_card") {
            DailyWorkCostsCard(
                summary = summary,
                currency = currency,
                salaryAllowanceCents = data.salaryCashflow?.spendableAllowanceCents,
                isWorkProUnlocked = isWorkProUnlocked,
                onUnlockWorkPro = onUnlockWorkPro,
                onOpenEditor = onOpenScheduleEditor,
            )
        }

        // Google Calendar Holidays & Poya Days Sync Card
        item(key = "work_google_calendar_sync_card") {
            GoogleCalendarSyncCard(
                country = data.residenceCountry,
                monthLabel = DateUtils.formatMonthLabel(data.selectedMonthKey),
                syncedEvents = data.syncedCalendarEvents.values.sortedBy { it.dayOfMonth },
                isSyncing = isSyncingCalendar,
                isWorkProUnlocked = isWorkProUnlocked,
                onUnlockWorkPro = onUnlockWorkPro,
                onOpenCountryPicker = onOpenCountryPicker,
                onSyncCalendar = onSyncGoogleCalendar,
            )
        }

        // Interactive Monthly Calendar Grid
        item(key = "work_calendar_card") {
            WorkCalendarCard(
                summary = summary,
                currency = currency,
                onDayClick = { cell -> selectedDayCell = cell },
            )
        }
    }

    val activeCell = selectedDayCell
    if (activeCell != null) {
        val currentCell = summary.dayCells.firstOrNull { it.dayOfMonth == activeCell.dayOfMonth } ?: activeCell
        DayStatusPickerDialog(
            monthLabel = DateUtils.formatMonthLabel(data.selectedMonthKey),
            cell = currentCell,
            currency = currency,
            syncedEvent = data.syncedCalendarEvents[currentCell.dayOfMonth],
            onSelectStatus = { status ->
                onUpdateDayStatus(currentCell.dayOfMonth, status)
                selectedDayCell = null
            },
            onSetSalaryDay = {
                onUpdateSalaryDate(currentCell.dayOfMonth)
                selectedDayCell = null
            },
            onDismiss = { selectedDayCell = null },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WorkCountdownHeroCard(
    summary: WorkScheduleSummary,
    onOpenEditor: () -> Unit,
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(primaryColor.copy(alpha = 0.12f), primaryColor.copy(alpha = 0f)),
                            center = Offset(size.width * 0.9f, size.height * 0.15f),
                            radius = size.width * 0.55f
                        )
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(secondaryColor.copy(alpha = 0.08f), secondaryColor.copy(alpha = 0f)),
                            center = Offset(size.width * 0.1f, size.height * 0.92f),
                            radius = size.width * 0.42f
                        )
                    )
                }
                .padding(18.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CalendarToday,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Work & Salary Countdown",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(
                        onClick = onOpenEditor,
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("edit_work_schedule_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Configure work schedule",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Two prominent counters: Days left to next salary & Days left to work
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("days_left_salary_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.Payments,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "NEXT SALARY",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                            Text(
                                text = if (summary.daysUntilNextSalary == 0) {
                                    "Payday!"
                                } else {
                                    "${summary.daysUntilNextSalary} ${if (summary.daysUntilNextSalary == 1) "day" else "days"}"
                                },
                                style = MoneyHeroStyle.copy(fontSize = 26.sp, lineHeight = 30.sp),
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.testTag("days_until_salary_text")
                            )
                            Text(
                                text = summary.nextSalaryDateLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("days_to_work_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.WorkOutline,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "DAYS TO WORK",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = if (summary.daysUntilNextSalary == 0) {
                                    "0 days"
                                } else {
                                    "${summary.workDaysUntilNextSalary} ${if (summary.workDaysUntilNextSalary == 1) "day" else "days"}"
                                },
                                style = MoneyHeroStyle.copy(fontSize = 26.sp, lineHeight = 30.sp),
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.testTag("days_to_work_text")
                            )
                            Text(
                                text = if (summary.daysUntilNextSalary == 0) "Payday today" else "Until salary (${summary.nextSalaryDateLabel})",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Month Day Breakdown Pills
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ScheduleCountPill("Work: ${summary.totalWorkDaysInMonth}", MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
                    ScheduleCountPill("Off: ${summary.noWorkDaysCount}", MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant)
                    ScheduleCountPill("Holidays: ${summary.holidayDaysCount}", Color(0xFFFFF3CD), Color(0xFF7A4E00))
                    ScheduleCountPill("Poya: ${summary.poyaDaysCount}", Color(0xFFEDE9FE), Color(0xFF4C1D95))
                    ScheduleCountPill("Leaves: ${summary.leaveDaysCount}", Color(0xFFE0F2FE), Color(0xFF075985))
                }
            }
        }
    }
}

@Composable
private fun ScheduleCountPill(
    label: String,
    containerColor: Color,
    contentColor: Color,
) {
    Surface(color = containerColor, shape = CircleShape) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = contentColor,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}

@Composable
private fun DailyWorkCostsCard(
    summary: WorkScheduleSummary,
    currency: CurrencyOption,
    salaryAllowanceCents: Long?,
    isWorkProUnlocked: Boolean,
    onUnlockWorkPro: () -> Unit,
    onOpenEditor: () -> Unit,
) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.75.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .clickable(onClick = onOpenEditor)
            .testTag("daily_costs_card")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ReceiptLong,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Workday Fixed Cost",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    text = "Edit",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Daily Cost / Workday",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = MoneyFormatter.formatCents(summary.dailyWorkDayCombinedCostCents, currency),
                            style = MoneyRowStyle,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            if (isWorkProUnlocked) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Until Salary (${summary.workDaysUntilNextSalary} workdays)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = MoneyFormatter.formatCents(summary.workDaysUntilNextSalaryCostCents, currency),
                            style = MoneyRowStyle,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("remaining_schedule_cost_text")
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.End
                    ) {
                        Text(
                            text = "Full Month (${summary.totalWorkDaysInMonth} workdays)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = MoneyFormatter.formatCents(summary.monthlyCombinedCostCents, currency),
                            style = MoneyRowStyle,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("monthly_schedule_cost_text")
                        )
                    }
                }

                if (salaryAllowanceCents != null) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    val netAfterDailyCosts = salaryAllowanceCents - summary.monthlyCombinedCostCents
                    val folioColors = LocalFolioColors.current
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Net spendable allowance",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = MoneyFormatter.formatCents(netAfterDailyCosts, currency),
                            style = MaterialTheme.typography.titleSmall,
                            color = if (netAfterDailyCosts >= 0L) folioColors.healthy else folioColors.exceeded,
                        )
                    }
                }
            } else {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.small)
                        .clickable(onClick = onUnlockWorkPro)
                        .testTag("unlock_work_projection_banner")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Monthly & until-salary travel projection",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        Text(
                            text = "15 Coins",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WorkCalendarCard(
    summary: WorkScheduleSummary,
    currency: CurrencyOption,
    onDayClick: (WorkDayCell) -> Unit,
) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.75.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Monthly Calendar",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Tap any day to change status or set salary date",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Weekday Header Row (Mon..Sun)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                (1..7).forEach { isoDow ->
                    Text(
                        text = WorkScheduleCalculator.weekdayShortName(isoDow),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // 7-column Grid rows built explicitly inside Column for clean LazyColumn nesting
            val totalSlots = summary.firstDayOffsetMon + summary.daysInMonth
            val rows = (totalSlots + 6) / 7
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                for (rowIdx in 0 until rows) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        for (colIdx in 0 until 7) {
                            val slotIndex = rowIdx * 7 + colIdx
                            val dayNum = slotIndex - summary.firstDayOffsetMon + 1
                            if (dayNum in 1..summary.daysInMonth) {
                                val cell = summary.dayCells[dayNum - 1]
                                CalendarDayTile(
                                    cell = cell,
                                    currency = currency,
                                    onClick = { onDayClick(cell) },
                                    modifier = Modifier.weight(1f)
                                )
                            } else {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                LegendDot("Work", MaterialTheme.colorScheme.primaryContainer)
                LegendDot("Off", MaterialTheme.colorScheme.surfaceVariant)
                LegendDot("Holiday", Color(0xFFFFF3CD))
                LegendDot("Poya", Color(0xFFEDE9FE))
                LegendDot("Leave", Color(0xFFE0F2FE))
                LegendDot("Salary", MaterialTheme.colorScheme.primary)
            }
        }
    }
}

@Composable
private fun CalendarDayTile(
    cell: WorkDayCell,
    currency: CurrencyOption,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bgColor = when (cell.status) {
        WorkDayStatus.WORK -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
        WorkDayStatus.NO_WORK -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
        WorkDayStatus.HOLIDAY -> Color(0xFFFFF3CD)
        WorkDayStatus.POYA_DAY -> Color(0xFFEDE9FE)
        WorkDayStatus.LEAVE -> Color(0xFFE0F2FE)
    }
    val fgColor = when (cell.status) {
        WorkDayStatus.WORK -> MaterialTheme.colorScheme.onPrimaryContainer
        WorkDayStatus.NO_WORK -> MaterialTheme.colorScheme.onSurfaceVariant
        WorkDayStatus.HOLIDAY -> Color(0xFF7A4E00)
        WorkDayStatus.POYA_DAY -> Color(0xFF4C1D95)
        WorkDayStatus.LEAVE -> Color(0xFF075985)
    }
    val borderStroke = when {
        cell.salaryDate -> BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
        cell.today -> BorderStroke(1.5.dp, MaterialTheme.colorScheme.secondary)
        else -> null
    }

    Surface(
        color = bgColor,
        shape = MaterialTheme.shapes.small,
        border = borderStroke,
        modifier = modifier
            .aspectRatio(0.92f)
            .clip(MaterialTheme.shapes.small)
            .clickable(onClick = onClick)
            .testTag("work_day_cell_${cell.dayOfMonth}")
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(3.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = cell.dayOfMonth.toString(),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (cell.today || cell.salaryDate) FontWeight.Bold else FontWeight.SemiBold
                        ),
                        color = fgColor,
                    )
                    if (cell.salaryDate) {
                        Icon(
                            imageVector = Icons.Rounded.Payments,
                            contentDescription = "Salary day",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(11.dp)
                        )
                    } else if (cell.status == WorkDayStatus.POYA_DAY) {
                        Icon(
                            imageVector = Icons.Rounded.Bedtime,
                            contentDescription = "Poya day",
                            tint = fgColor,
                            modifier = Modifier.size(10.dp)
                        )
                    }
                }
                Text(
                    text = cell.status.shortLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, lineHeight = 10.sp),
                    color = fgColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun LegendDot(label: String, color: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
                .border(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f), CircleShape)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GoogleCalendarSyncCard(
    country: ResidenceCountryOption,
    monthLabel: String,
    syncedEvents: List<CalendarHolidayEvent>,
    isSyncing: Boolean,
    isWorkProUnlocked: Boolean,
    onUnlockWorkPro: () -> Unit,
    onOpenCountryPicker: () -> Unit,
    onSyncCalendar: (includeObservances: Boolean) -> Unit,
) {
    var includeObservances by remember { mutableStateOf(false) }

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.75.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("google_calendar_sync_card")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Public,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Google Calendar Holidays & Poya",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                TextButton(
                    onClick = onOpenCountryPicker,
                    modifier = Modifier.testTag("change_country_button")
                ) {
                    Text("Change")
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.small)
                    .clickable(onClick = onOpenCountryPicker)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 10.dp)
                    ) {
                        Text(
                            text = "Country of Residence",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = country.displayLabel,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    FilledTonalButton(
                        onClick = {
                            if (isWorkProUnlocked) {
                                onSyncCalendar(includeObservances)
                            } else {
                                onUnlockWorkPro()
                            }
                        },
                        enabled = !isSyncing,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("sync_google_calendar_button")
                    ) {
                        if (isSyncing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(15.dp),
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Syncing…", maxLines = 1, softWrap = false)
                        } else if (!isWorkProUnlocked) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Sync (15)", maxLines = 1, softWrap = false)
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Sync,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Sync Calendar", maxLines = 1, softWrap = false)
                        }
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.small)
                    .clickable { includeObservances = !includeObservances }
                    .testTag("include_observances_checkbox")
            ) {
                Checkbox(
                    checked = includeObservances,
                    onCheckedChange = { includeObservances = it },
                )
                Text(
                    text = "Include regional observances",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(start = 4.dp)
                )
            }

            if (syncedEvents.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                Text(
                    text = "Synced Holidays & Poya (${syncedEvents.size})",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    syncedEvents.forEach { ev ->
                        val bgColor = if (ev.isPoyaDay) Color(0xFFEDE9FE) else Color(0xFFFFF3CD)
                        val fgColor = if (ev.isPoyaDay) Color(0xFF4C1D95) else Color(0xFF7A4E00)
                        Surface(
                            color = bgColor,
                            shape = MaterialTheme.shapes.small,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                if (ev.isPoyaDay) {
                                    Icon(
                                        imageVector = Icons.Rounded.Bedtime,
                                        contentDescription = null,
                                        tint = fgColor,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                                Text(
                                    text = "Day ${ev.dayOfMonth} • ${ev.title}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = fgColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            } else {
                Text(
                    text = "No holidays synced yet for $monthLabel.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun DayStatusPickerDialog(
    monthLabel: String,
    cell: WorkDayCell,
    currency: CurrencyOption,
    syncedEvent: CalendarHolidayEvent? = null,
    onSelectStatus: (WorkDayStatus?) -> Unit,
    onSetSalaryDay: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("$monthLabel • Day ${cell.dayOfMonth}") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Current: ${cell.status.displayName}${if (cell.salaryDate) " • Salary Date" else ""}",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (syncedEvent != null) {
                            Text(
                                text = "Google Calendar: ${syncedEvent.title}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Text(
                            text = if (cell.status == WorkDayStatus.WORK) {
                                "Workday Fixed Cost: ${MoneyFormatter.formatCents(cell.totalCostCents, currency)}"
                            } else {
                                "Workday Fixed Cost: ${MoneyFormatter.formatCents(0L, currency)} (Skipped on ${cell.status.shortLabel})"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                StatusActionRow("Working Day", Icons.Rounded.WorkOutline) { onSelectStatus(WorkDayStatus.WORK) }
                StatusActionRow("No-Work Day", Icons.Rounded.EventBusy) { onSelectStatus(WorkDayStatus.NO_WORK) }
                StatusActionRow("Public Holiday", Icons.Rounded.CalendarToday) { onSelectStatus(WorkDayStatus.HOLIDAY) }
                StatusActionRow("Poya Day", Icons.Rounded.Bedtime) { onSelectStatus(WorkDayStatus.POYA_DAY) }
                StatusActionRow("Personal Leave", Icons.Rounded.BeachAccess) { onSelectStatus(WorkDayStatus.LEAVE) }

                if (cell.isExplicitOverride) {
                    TextButton(
                        onClick = { onSelectStatus(null) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Reset to Weekly Pattern")
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))

                FilledTonalButton(
                    onClick = onSetSalaryDay,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("set_salary_day_${cell.dayOfMonth}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Payments,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Set Day ${cell.dayOfMonth} as Salary Date")
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}

@Composable
private fun StatusActionRow(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
) {
    OutlinedButton(
        onClick = onClick,
        shape = MaterialTheme.shapes.small,
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
    ) {
        Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(label, modifier = Modifier.weight(1f))
    }
}
