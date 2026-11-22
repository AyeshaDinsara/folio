package com.example.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CurrencyOption
import com.example.data.DateUtils
import com.example.data.MoneyFormatter
import com.example.data.SalaryCashflowSummary
import com.example.ui.theme.LocalFolioColors
import com.example.ui.theme.MoneyCompactStyle
import com.example.ui.theme.MoneyHeroStyle
import com.example.ui.theme.MoneyRowStyle

@Composable
fun SalaryCashflowCard(
    summary: SalaryCashflowSummary?,
    monthLabel: String,
    currency: CurrencyOption,
    onEditPlan: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val folioColors = LocalFolioColors.current

    if (summary == null) {
        Card(
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.75.dp),
            modifier = modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.large)
                .clickable(onClick = onEditPlan)
                .testTag("salary_setup_card")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Savings,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "Add Salary & Save Money",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Track how much you have left to spend in $monthLabel — permanent or monthly.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                FilledTonalButton(
                    onClick = onEditPlan,
                    modifier = Modifier.testTag("setup_salary_plan_button")
                ) {
                    Text("Set")
                }
            }
        }
        return
    }

    val statusColor = when {
        summary.remainingToSpendCents < 0L -> folioColors.exceeded
        summary.percentOfAllowanceSpent >= 80 -> folioColors.approaching
        else -> folioColors.healthy
    }
    val statusContainer = when {
        summary.remainingToSpendCents < 0L -> folioColors.exceededContainer
        summary.percentOfAllowanceSpent >= 80 -> folioColors.approachingContainer
        else -> folioColors.healthyContainer
    }
    val statusOnContainer = when {
        summary.remainingToSpendCents < 0L -> folioColors.onExceededContainer
        summary.percentOfAllowanceSpent >= 80 -> folioColors.onApproachingContainer
        else -> folioColors.onHealthyContainer
    }

    val fraction = if (summary.spendableAllowanceCents > 0L) {
        (summary.spentCents.toFloat() / summary.spendableAllowanceCents.toFloat()).coerceIn(0f, 1f)
    } else if (summary.spentCents > 0L) {
        1f
    } else {
        0f
    }
    val animatedFraction by animateFloatAsState(
        targetValue = fraction,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "salary_spendable_progress"
    )

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("salary_cashflow_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top Row: Salary + Permanent/Monthly Badge + Edit button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AccountBalance,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Salary: ${MoneyFormatter.formatCents(summary.salaryCents, currency)}",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("salary_card_amount")
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (summary.activePlan.permanent) Icons.Rounded.AllInclusive else Icons.Rounded.CalendarMonth,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = if (summary.activePlan.permanent) "Permanent every month" else "$monthLabel only",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onEditPlan,
                    modifier = Modifier.testTag("edit_salary_plan_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Edit salary and savings plan",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            // Left to Spend Hero Metric
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = if (summary.remainingToSpendCents >= 0L) "LEFT TO SPEND" else "OVER ALLOWANCE",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = if (summary.remainingToSpendCents >= 0L) {
                            MoneyFormatter.formatCents(summary.remainingToSpendCents, currency)
                        } else {
                            MoneyFormatter.formatCents(-summary.remainingToSpendCents, currency)
                        },
                        style = MoneyHeroStyle.copy(fontSize = MaterialTheme.typography.headlineMedium.fontSize),
                        color = statusColor,
                        modifier = Modifier.testTag("salary_left_to_spend_amount")
                    )
                }

                Surface(
                    color = statusContainer,
                    shape = CircleShape
                ) {
                    Text(
                        text = if (summary.isDippingIntoSavings) {
                            "Dipping into savings"
                        } else if (summary.remainingToSpendCents < 0L) {
                            "Over salary"
                        } else {
                            "Savings on track"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = statusOnContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            // Center Tracking Bar + Inline Percentage
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LinearProgressIndicator(
                    progress = { animatedFraction },
                    modifier = Modifier
                        .weight(1f)
                        .height(11.dp)
                        .clip(CircleShape),
                    color = statusColor,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    strokeCap = StrokeCap.Round,
                )
                Text(
                    text = "${summary.percentOfAllowanceSpent}%",
                    style = MoneyCompactStyle.copy(
                        fontSize = 12.sp,
                        lineHeight = 13.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = statusColor,
                    textAlign = TextAlign.End,
                    modifier = Modifier.testTag("salary_allowance_percent")
                )
            }

            // Bottom Tiles: Save Money + Spendable Allowance
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = if (summary.savingsGoalCents > 0L) {
                                "Save Goal: ${MoneyFormatter.formatCents(summary.savingsGoalCents, currency)}"
                            } else {
                                "Save Money"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${MoneyFormatter.formatCents(summary.projectedSavingsCents, currency)} saved",
                            style = MoneyRowStyle.copy(fontSize = 14.sp),
                            color = if (summary.isDippingIntoSavings) folioColors.exceeded else folioColors.healthy,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("salary_projected_savings")
                        )
                    }
                }

                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Spendable: ${MoneyFormatter.formatCents(summary.spendableAllowanceCents, currency)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${MoneyFormatter.formatCents(summary.spentCents, currency)} spent",
                            style = MoneyRowStyle.copy(fontSize = 14.sp),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("salary_spent_amount")
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SalaryPlanSheet(
    selectedMonthKey: String,
    currency: CurrencyOption,
    existingSummary: SalaryCashflowSummary?,
    monthSpentCents: Long,
    onSave: (salaryCents: Long, savingsGoalCents: Long, permanent: Boolean) -> Unit,
    onDelete: (planScope: String) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val monthLabel = remember(selectedMonthKey) { DateUtils.formatMonthLabel(selectedMonthKey) }

    var salaryInput by remember(existingSummary) {
        mutableStateOf(
            existingSummary?.let { MoneyFormatter.centsToInputString(it.salaryCents, currency) }.orEmpty()
        )
    }
    var savingsInput by remember(existingSummary) {
        mutableStateOf(
            existingSummary?.takeIf { it.savingsGoalCents > 0L }
                ?.let { MoneyFormatter.centsToInputString(it.savingsGoalCents, currency) }
                .orEmpty()
        )
    }
    var isPermanent by remember(existingSummary) {
        mutableStateOf(existingSummary?.activePlan?.permanent ?: true)
    }
    var validationError by remember { mutableStateOf<String?>(null) }

    val parsedSalaryCents = remember(salaryInput, currency) {
        MoneyFormatter.parseAmountToCents(salaryInput, currency)
    }
    val parsedSavingsCents = remember(savingsInput, currency) {
        MoneyFormatter.parseOptionalNonNegativeAmountToCents(savingsInput, currency)
    }

    val previewAllowanceCents = if (parsedSalaryCents != null && parsedSavingsCents != null) {
        (parsedSalaryCents - parsedSavingsCents).coerceAtLeast(0L)
    } else null
    val previewLeftToSpendCents = previewAllowanceCents?.let { it - monthSpentCents }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Salary & Savings Plan",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "For $monthLabel • ${currency.code} (${currency.symbol})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close salary settings"
                    )
                }
            }

            // Monthly Salary Input
            OutlinedTextField(
                value = salaryInput,
                onValueChange = {
                    salaryInput = it
                    validationError = null
                },
                label = { Text("Monthly Salary (${currency.code})") },
                placeholder = { Text(currency.samplePlaceholder) },
                prefix = { Text("${currency.symbol} ") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = if (currency.fractionDigits == 0) KeyboardType.Number else KeyboardType.Decimal,
                    imeAction = ImeAction.Next
                ),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("salary_amount_input")
            )

            // Save Money Goal Input + Quick Percentage Chips
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = savingsInput,
                    onValueChange = {
                        savingsInput = it
                        validationError = null
                    },
                    label = { Text("Save Money Goal (Optional)") },
                    placeholder = { Text("0") },
                    prefix = { Text("${currency.symbol} ") },
                    supportingText = {
                        Text("Money you set aside first before calculating what's left to spend.")
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = if (currency.fractionDigits == 0) KeyboardType.Number else KeyboardType.Decimal,
                        imeAction = ImeAction.Done
                    ),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("savings_goal_input")
                )

                val quickSavePercents = remember { listOf(0, 10, 20, 30) }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    quickSavePercents.forEach { pct ->
                        val chipSalary = parsedSalaryCents ?: 0L
                        val targetCents = if (pct == 0) 0L else (chipSalary * pct) / 100L
                        val isSelected = if (pct == 0) {
                            (parsedSavingsCents ?: 0L) == 0L
                        } else {
                            chipSalary > 0L && parsedSavingsCents == targetCents
                        }
                        FilterChip(
                            selected = isSelected,
                            enabled = pct == 0 || chipSalary > 0L,
                            onClick = {
                                validationError = null
                                savingsInput = if (pct == 0) {
                                    ""
                                } else {
                                    MoneyFormatter.centsToInputString(targetCents, currency)
                                }
                            },
                            label = { Text(if (pct == 0) "No goal" else "Save $pct%") },
                            modifier = Modifier.testTag("save_preset_${pct}pct")
                        )
                    }
                }
            }

            // Permanent vs Single Month Toggle
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { isPermanent = !isPermanent }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Make permanent monthly plan",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (isPermanent) {
                                "Automatically applies every month until you update or override it."
                            } else {
                                "Applies only to $monthLabel without changing other months."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = isPermanent,
                        onCheckedChange = { isPermanent = it },
                        modifier = Modifier.testTag("salary_permanent_switch")
                    )
                }
            }

            // Live Breakdown Card
            if (parsedSalaryCents != null && parsedSavingsCents != null && parsedSavingsCents <= parsedSalaryCents && previewAllowanceCents != null && previewLeftToSpendCents != null) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        BreakdownRow(
                            label = "Monthly Salary",
                            amount = MoneyFormatter.formatCents(parsedSalaryCents, currency),
                        )
                        BreakdownRow(
                            label = "Save Money Goal",
                            amount = if (parsedSavingsCents > 0L) {
                                "-${MoneyFormatter.formatCents(parsedSavingsCents, currency)}"
                            } else {
                                MoneyFormatter.formatCents(0L, currency)
                            },
                        )
                        BreakdownRow(
                            label = "Available to Spend",
                            amount = MoneyFormatter.formatCents(previewAllowanceCents, currency),
                            emphasize = true,
                        )
                        BreakdownRow(
                            label = "Spent in $monthLabel",
                            amount = "-${MoneyFormatter.formatCents(monthSpentCents, currency)}",
                        )
                        HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))
                        BreakdownRow(
                            label = if (previewLeftToSpendCents >= 0L) "Left to Spend Now" else "Over Allowance",
                            amount = MoneyFormatter.formatCents(
                                kotlin.math.abs(previewLeftToSpendCents),
                                currency
                            ),
                            emphasize = true,
                        )
                    }
                }
            }

            if (validationError != null) {
                Text(
                    text = validationError.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.testTag("salary_validation_error")
                )
            }

            Button(
                onClick = {
                    val salaryCents = MoneyFormatter.parseAmountToCents(salaryInput, currency)
                    val savingsCents = MoneyFormatter.parseOptionalNonNegativeAmountToCents(savingsInput, currency)
                    when {
                        salaryCents == null ->
                            validationError = "Enter a valid monthly salary greater than 0."
                        savingsCents == null ->
                            validationError = "Enter a valid savings goal amount (or leave blank for 0)."
                        savingsCents > salaryCents ->
                            validationError = "Save money goal cannot exceed your monthly salary."
                        else -> {
                            onSave(salaryCents, savingsCents, isPermanent)
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_salary_plan_button"),
                shape = MaterialTheme.shapes.medium
            ) {
                Text("Save Salary & Savings Plan")
            }

            if (existingSummary != null) {
                TextButton(
                    onClick = { onDelete(existingSummary.activePlan.planScope) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("delete_salary_plan_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (existingSummary.activePlan.permanent) {
                            "Remove Permanent Salary Plan"
                        } else {
                            "Remove $monthLabel Salary Override"
                        },
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

@Composable
private fun BreakdownRow(
    label: String,
    amount: String,
    emphasize: Boolean = false,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = if (emphasize) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = amount,
            style = if (emphasize) MoneyRowStyle else MoneyCompactStyle,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
