package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AlertSeverity
import com.example.data.BudgetAlert
import com.example.data.CurrencyOption
import com.example.data.DateUtils
import com.example.data.Expense
import com.example.data.ExpenseCategory
import com.example.data.MoneyFormatter
import com.example.data.SavingsGoal
import com.example.ui.theme.LocalFolioColors
import com.example.ui.theme.MoneyCompactStyle
import com.example.ui.theme.MoneyHeroStyle
import com.example.ui.theme.MoneyRowStyle
import com.example.viewmodel.FolioDashboardData

@Composable
fun TodayLedgerScreen(
    data: FolioDashboardData,
    selectedCategoryFilter: ExpenseCategory?,
    onSelectCategoryFilter: (ExpenseCategory?) -> Unit,
    onShiftMonth: (Int) -> Unit,
    onEditExpense: (Expense) -> Unit,
    onOpenBudgets: () -> Unit,
    onEditSalaryPlan: () -> Unit = {},
    isUnlimitedGoalsUnlocked: Boolean = true,
    onAddSavingsGoal: (() -> Unit)? = null,
    onEditSavingsGoal: ((SavingsGoal) -> Unit)? = null,
    onUpdateGoalProgress: ((String, Long) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val folioColors = LocalFolioColors.current
    val filteredExpenses = remember(data.monthExpenses, selectedCategoryFilter) {
        if (selectedCategoryFilter == null) data.monthExpenses
        else data.monthExpenses.filter { it.categoryEnum == selectedCategoryFilter }
    }
    val groupedByDay = remember(filteredExpenses) {
        filteredExpenses
            .groupBy { DateUtils.dayStartMillis(it.expenseDateMillis) }
            .toList()
            .sortedByDescending { it.first }
    }
    val activeCategories = remember(data.monthExpenses) {
        data.monthExpenses.map { it.categoryEnum }.distinct()
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Month Selector + Editorial Hero Card
        item(key = "hero_summary") {
            val primaryColor = MaterialTheme.colorScheme.primary
            val tertiaryColor = MaterialTheme.colorScheme.tertiary
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .drawBehind {
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        primaryColor.copy(alpha = 0.10f),
                                        primaryColor.copy(alpha = 0f),
                                    ),
                                    center = Offset(size.width * 0.9f, size.height * 0.15f),
                                    radius = size.width * 0.55f
                                )
                            )
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        tertiaryColor.copy(alpha = 0.08f),
                                        tertiaryColor.copy(alpha = 0f),
                                    ),
                                    center = Offset(size.width * 0.1f, size.height * 0.9f),
                                    radius = size.width * 0.45f
                                )
                            )
                        }
                        .padding(18.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = { onShiftMonth(-1) },
                                modifier = Modifier.testTag("prev_month_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                    contentDescription = "Previous month"
                                )
                            }
                            Text(
                                text = DateUtils.formatMonthLabel(data.selectedMonthKey),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            IconButton(
                                onClick = { onShiftMonth(1) },
                                modifier = Modifier.testTag("next_month_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = "Next month"
                                )
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = stringResource(R.string.month_spend_label).uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = MoneyFormatter.formatCents(data.monthTotalCents, data.currency),
                                style = MoneyHeroStyle,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                                    Text(
                                        text = stringResource(R.string.today_spend_label),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = MoneyFormatter.formatCents(data.todayTotalCents, data.currency),
                                        style = MoneyRowStyle,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(MaterialTheme.shapes.small)
                                    .clickable(onClick = onOpenBudgets)
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                                    Text(
                                        text = "Monthly Budgets",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = if (data.totalMonthlyBudgetCents > 0L) {
                                            MoneyFormatter.formatCents(data.totalMonthlyBudgetCents, data.currency)
                                        } else {
                                            "Set caps"
                                        },
                                        style = MoneyRowStyle,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Salary, Savings Goal & Available-to-Spend Tracker
        item(key = "salary_cashflow_summary") {
            SalaryCashflowCard(
                summary = data.salaryCashflow,
                monthLabel = DateUtils.formatMonthLabel(data.selectedMonthKey),
                currency = data.currency,
                onEditPlan = onEditSalaryPlan,
            )
        }

        // Custom Savings Goals Section (Car, Dress, Medicine, etc.)
        item(key = "savings_goals_section") {
            SavingsGoalsSection(
                goals = data.savingsGoals,
                currency = data.currency,
                isUnlimitedGoalsUnlocked = isUnlimitedGoalsUnlocked,
                onAddGoal = { onAddSavingsGoal?.invoke() },
                onEditGoal = { goal -> onEditSavingsGoal?.invoke(goal) },
                onUpdateProgress = { goalId, newSaved -> onUpdateGoalProgress?.invoke(goalId, newSaved) },
            )
        }

        // Active Budget Warning / Exceeded Alerts Strip
        if (data.activeAlerts.isNotEmpty()) {
            item(key = "active_budget_alerts") {
                AnimatedVisibility(visible = data.activeAlerts.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Budget Alerts (${data.activeAlerts.size})",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            TextButton(onClick = onOpenBudgets) {
                                Text("Manage Budgets")
                            }
                        }
                        data.activeAlerts.forEach { alert ->
                            BudgetAlertBanner(
                                alert = alert,
                                currency = data.currency,
                                onClick = onOpenBudgets
                            )
                        }
                    }
                }
            }
        }

        // Category Filter Strip
        if (activeCategories.isNotEmpty()) {
            item(key = "category_filters") {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    item {
                        FilterChip(
                            selected = selectedCategoryFilter == null,
                            onClick = { onSelectCategoryFilter(null) },
                            label = { Text("All (${data.monthExpenses.size})") }
                        )
                    }
                    items(activeCategories, key = { it.name }) { category ->
                        FilterChip(
                            selected = selectedCategoryFilter == category,
                            onClick = { onSelectCategoryFilter(category) },
                            label = { Text(category.displayName) },
                            leadingIcon = {
                                Icon(
                                    imageVector = category.icon,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        )
                    }
                }
            }
        }

        // Empty State or Grouped Expense Rows
        if (groupedByDay.isEmpty()) {
            item(key = "empty_ledger") {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_ledger_hero_1795318477257),
                            contentDescription = stringResource(R.string.auth_hero_description),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(150.dp)
                                .clip(MaterialTheme.shapes.medium)
                        )
                        Text(
                            text = if (selectedCategoryFilter == null) {
                                stringResource(R.string.empty_ledger_title)
                            } else {
                                "No ${selectedCategoryFilter.displayName} entries this month"
                            },
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.empty_ledger_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            groupedByDay.forEach { (dayMillis, dayExpenses) ->
                val daySum = dayExpenses.sumOf { it.amountCents }
                item(key = "day_header_$dayMillis") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = DateUtils.formatDayGroupLabel(dayMillis),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = MoneyFormatter.formatCents(daySum, data.currency),
                            style = MoneyCompactStyle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                items(dayExpenses, key = { it.id }) { expense ->
                    ExpenseRowCard(
                        expense = expense,
                        currency = data.currency,
                        aiTint = folioColors.aiSparkle,
                        aiContainer = folioColors.aiSparkleContainer,
                        onClick = { onEditExpense(expense) }
                    )
                }
            }
        }
    }
}

@Composable
fun BudgetAlertBanner(
    alert: BudgetAlert,
    currency: CurrencyOption,
    onClick: () -> Unit,
) {
    val folioColors = LocalFolioColors.current
    val isExceeded = alert.severity == AlertSeverity.EXCEEDED
    val containerColor = if (isExceeded) folioColors.exceededContainer else folioColors.approachingContainer
    val contentColor = if (isExceeded) folioColors.onExceededContainer else folioColors.onApproachingContainer
    val iconColor = if (isExceeded) folioColors.exceeded else folioColors.approaching

    Surface(
        color = containerColor,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
            .testTag("budget_alert_${alert.category.name.lowercase()}")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (isExceeded) Icons.Rounded.ErrorOutline else Icons.Rounded.WarningAmber,
                contentDescription = null,
                tint = iconColor,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isExceeded) {
                        "${alert.category.displayName} budget exceeded (${alert.percentUsed}%)"
                    } else {
                        "${alert.category.displayName} approaching limit (${alert.percentUsed}%)"
                    },
                    style = MaterialTheme.typography.titleSmall,
                    color = contentColor
                )
                Text(
                    text = "${MoneyFormatter.formatCents(alert.spentCents, currency)} of ${MoneyFormatter.formatCents(alert.limitCents, currency)} monthly cap",
                    style = MaterialTheme.typography.bodySmall,
                    color = contentColor.copy(alpha = 0.85f)
                )
            }
        }
    }
}

@Composable
private fun ExpenseRowCard(
    expense: Expense,
    currency: CurrencyOption,
    aiTint: androidx.compose.ui.graphics.Color,
    aiContainer: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit,
) {
    val category = expense.categoryEnum
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.5.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
            .testTag("expense_item_${expense.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(category.accentColor.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = category.icon,
                    contentDescription = category.displayName,
                    tint = category.accentColor,
                    modifier = Modifier.size(22.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = expense.merchant,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = category.displayName,
                        style = MaterialTheme.typography.labelSmall,
                        color = category.accentColor
                    )
                    if (expense.autoCategorized) {
                        Surface(
                            color = aiContainer,
                            shape = CircleShape
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = "Auto-categorized",
                                    tint = aiTint,
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    text = "Auto",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = aiTint
                                )
                            }
                        }
                    }
                    if (expense.description.isNotBlank()) {
                        Text(
                            text = "• ${expense.description}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            Text(
                text = MoneyFormatter.formatCents(expense.amountCents, currency),
                style = MoneyRowStyle,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
