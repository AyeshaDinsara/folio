package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.CurrencyOption
import com.example.data.DateUtils
import com.example.data.MoneyFormatter
import com.example.data.WorkScheduleCalculator
import com.example.data.WorkSchedulePlan
import com.example.ui.theme.MoneyRowStyle

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun WorkScheduleEditSheet(
    monthKey: String,
    existingPlan: WorkSchedulePlan,
    currency: CurrencyOption,
    onSave: (WorkSchedulePlan) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var selectedWeekDays by remember(existingPlan) {
        mutableStateOf(existingPlan.workDaysOfWeekSet.ifEmpty { setOf(1, 2, 3, 4, 5) })
    }
    var salaryDay by remember(existingPlan) {
        mutableIntStateOf(existingPlan.salaryDayOfMonth.coerceIn(1, 31))
    }
    var fixedText by remember(existingPlan, currency) {
        mutableStateOf(
            MoneyFormatter.centsToInputString(existingPlan.effectiveDailyFixedWorkCostCents, currency)
        )
    }
    var holidayDatesInput by remember(existingPlan) {
        mutableStateOf(existingPlan.holidayDateSet.sorted().joinToString(", "))
    }
    var poyaDatesInput by remember(existingPlan) {
        mutableStateOf(existingPlan.poyaDateSet.sorted().joinToString(", "))
    }
    var leaveDatesInput by remember(existingPlan) {
        mutableStateOf(existingPlan.leaveDateSet.sorted().joinToString(", "))
    }
    var offWorkDatesInput by remember(existingPlan) {
        mutableStateOf(existingPlan.offWorkDateSet.sorted().joinToString(", "))
    }
    var validationError by remember { mutableStateOf<String?>(null) }

    val parsedFixed = MoneyFormatter.parseOptionalNonNegativeAmountToCents(fixedText, currency)

    val previewPlan = remember(
        monthKey,
        selectedWeekDays,
        salaryDay,
        parsedFixed,
        holidayDatesInput,
        poyaDatesInput,
        leaveDatesInput,
        offWorkDatesInput,
        existingPlan,
    ) {
        val pOff = parseDayNumberList(offWorkDatesInput)
        val pHoliday = parseDayNumberList(holidayDatesInput)
        val pPoya = parseDayNumberList(poyaDatesInput)
        val pLeave = parseDayNumberList(leaveDatesInput)
        val cleanedExtraWork = existingPlan.extraWorkDates.filterNot {
            it in pOff || it in pHoliday || it in pPoya || it in pLeave
        }
        existingPlan.copy(
            monthKey = monthKey,
            workDaysOfWeek = selectedWeekDays.sorted().map { it.toLong() },
            extraWorkDates = cleanedExtraWork,
            offWorkDates = pOff,
            holidayDates = pHoliday,
            poyaDates = pPoya,
            leaveDates = pLeave,
            salaryDayOfMonth = salaryDay,
            dailyTransportCostCents = 0L,
            dailyFixedCostCents = parsedFixed ?: 0L,
            fixedCostOnWorkDaysOnly = true,
        )
    }
    val previewSummary = remember(previewPlan, monthKey) {
        WorkScheduleCalculator.calculate(listOf(previewPlan), monthKey)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Work & Pay Schedule",
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Text(
                        text = DateUtils.formatMonthLabel(monthKey),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TextButton(onClick = onDismiss) {
                    Text("Cancel")
                }
            }

            // Live Calculation Preview Banner
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "${previewSummary.workDaysUntilNextSalary} work days until salary",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = "${previewSummary.totalWorkDaysInMonth} work days in month (${previewSummary.daysUntilNextSalary}d to salary)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                        )
                    }
                    Text(
                        text = MoneyFormatter.formatCents(previewSummary.monthlyCombinedCostCents, currency),
                        style = MoneyRowStyle,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            // Weekly Working Days
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Working Days Each Week",
                    style = MaterialTheme.typography.labelLarge
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    (1..7).forEach { isoDay ->
                        val selected = isoDay in selectedWeekDays
                        FilterChip(
                            selected = selected,
                            onClick = {
                                selectedWeekDays = if (selected) selectedWeekDays - isoDay else selectedWeekDays + isoDay
                            },
                            label = { Text(WorkScheduleCalculator.weekdayShortName(isoDay)) },
                            leadingIcon = if (selected) {
                                {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            } else null,
                            modifier = Modifier.testTag("work_weekday_chip_$isoDay")
                        )
                    }
                }
            }

            // Salary Payday Date
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Salary Date",
                        style = MaterialTheme.typography.labelLarge
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { if (salaryDay > 1) salaryDay-- },
                            modifier = Modifier.testTag("salary_day_minus")
                        ) {
                            Icon(Icons.Rounded.Remove, contentDescription = "Decrease salary date")
                        }
                        Text(
                            text = "Day $salaryDay",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 6.dp)
                        )
                        IconButton(
                            onClick = { if (salaryDay < 31) salaryDay++ },
                            modifier = Modifier.testTag("salary_day_plus")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Increase salary date")
                        }
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(1, 5, 10, 15, 25, 28, 30).forEach { presetDay ->
                        FilterChip(
                            selected = salaryDay == presetDay,
                            onClick = { salaryDay = presetDay },
                            label = { Text("${presetDay}") }
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            // Single Fixed Cost Applied to Working Days
            OutlinedTextField(
                value = fixedText,
                onValueChange = {
                    fixedText = it
                    validationError = null
                },
                label = { Text("Fixed Cost / Workday") },
                prefix = { Text("${currency.symbol} ") },
                placeholder = { Text(currency.samplePlaceholder) },
                keyboardOptions = KeyboardOptions(
                    keyboardType = if (currency.fractionDigits == 0) KeyboardType.Number else KeyboardType.Decimal
                ),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("daily_fixed_input"),
                shape = MaterialTheme.shapes.small
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            // Quick date lists
            Text(
                text = "Holidays, Poya & Leaves",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = holidayDatesInput,
                    onValueChange = { holidayDatesInput = it },
                    label = { Text("Holidays") },
                    placeholder = { Text("e.g. 1, 15") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("holiday_dates_input"),
                    shape = MaterialTheme.shapes.small
                )
                OutlinedTextField(
                    value = poyaDatesInput,
                    onValueChange = { poyaDatesInput = it },
                    label = { Text("Poya Days") },
                    placeholder = { Text("e.g. 24") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("poya_dates_input"),
                    shape = MaterialTheme.shapes.small
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = leaveDatesInput,
                    onValueChange = { leaveDatesInput = it },
                    label = { Text("Leaves") },
                    placeholder = { Text("e.g. 18, 19") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("leave_dates_input"),
                    shape = MaterialTheme.shapes.small
                )
                OutlinedTextField(
                    value = offWorkDatesInput,
                    onValueChange = { offWorkDatesInput = it },
                    label = { Text("Extra Off Days") },
                    placeholder = { Text("e.g. 20") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("off_work_dates_input"),
                    shape = MaterialTheme.shapes.small
                )
            }

            if (validationError != null) {
                Text(
                    text = validationError!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Button(
                onClick = {
                    val fCents = MoneyFormatter.parseOptionalNonNegativeAmountToCents(fixedText, currency)
                    if (fCents == null) {
                        validationError = "Enter a valid amount."
                        return@Button
                    }
                    val pOff = parseDayNumberList(offWorkDatesInput)
                    val pHoliday = parseDayNumberList(holidayDatesInput)
                    val pPoya = parseDayNumberList(poyaDatesInput)
                    val pLeave = parseDayNumberList(leaveDatesInput)
                    val cleanedExtraWork = existingPlan.extraWorkDates.filterNot {
                        it in pOff || it in pHoliday || it in pPoya || it in pLeave
                    }
                    onSave(
                        existingPlan.copy(
                            monthKey = monthKey,
                            workDaysOfWeek = selectedWeekDays.sorted().map { it.toLong() },
                            extraWorkDates = cleanedExtraWork,
                            offWorkDates = pOff,
                            holidayDates = pHoliday,
                            poyaDates = pPoya,
                            leaveDates = pLeave,
                            salaryDayOfMonth = salaryDay.coerceIn(1, 31),
                            dailyTransportCostCents = 0L,
                            dailyFixedCostCents = fCents,
                            fixedCostOnWorkDaysOnly = true,
                        )
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_work_schedule_button"),
                shape = MaterialTheme.shapes.medium
            ) {
                Text("Save Work & Cost Schedule")
            }
        }
    }
}

private fun parseDayNumberList(raw: String): List<Long> {
    return raw.split(",", " ", ";")
        .mapNotNull { it.trim().toIntOrNull() }
        .filter { it in 1..31 }
        .distinct()
        .sorted()
        .map { it.toLong() }
}
