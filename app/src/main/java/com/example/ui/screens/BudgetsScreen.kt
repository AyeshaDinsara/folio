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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AlertSeverity
import com.example.data.BudgetProgress
import com.example.data.CurrencyOption
import com.example.data.DateUtils
import com.example.data.ExpenseCategory
import com.example.data.MoneyFormatter
import com.example.ui.theme.LocalFolioColors
import com.example.ui.theme.MoneyCompactStyle
import com.example.ui.theme.MoneyHeroStyle
import com.example.ui.theme.MoneyRowStyle
import com.example.viewmodel.FolioDashboardData

import com.example.data.MonetizationDefaults

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BudgetsScreen(
    data: FolioDashboardData,
    isUnlimitedBudgetsUnlocked: Boolean = true,
    onAddBudget: (ExpenseCategory) -> Unit,
    onEditBudget: (BudgetProgress) -> Unit,
    onEditSalaryPlan: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val folioColors = LocalFolioColors.current
    val configuredCategories = remember(data.budgets) {
        data.budgets.map { it.categoryEnum }.toSet()
    }
    val unbudgetedCategories = remember(configuredCategories) {
        ExpenseCategory.entries.filterNot { it in configuredCategories }
    }
    val totalBudgetedSpendCents = remember(data.budgetProgressList) {
        data.budgetProgressList.sumOf { it.spentCents }
    }
    val overallProgress = if (data.totalMonthlyBudgetCents > 0L) {
        (totalBudgetedSpendCents.toFloat() / data.totalMonthlyBudgetCents.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val animatedOverallProgress by animateFloatAsState(
        targetValue = overallProgress,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "overall_budget_progress"
    )

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "budget_overview_card") {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier.fillMaxWidth()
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
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 12.dp)
                        ) {
                            Text(
                                text = "${DateUtils.formatMonthLabel(data.selectedMonthKey)} Budgets",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (isUnlimitedBudgetsUnlocked) {
                                    "${data.budgetProgressList.size} active category caps"
                                } else {
                                    "${data.budgetProgressList.size}/${MonetizationDefaults.FREE_BUDGET_CATEGORY_LIMIT} free category caps • Unlock all (15 coins)"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        FilledIconButton(
                            onClick = {
                                val nextDefault = unbudgetedCategories.firstOrNull() ?: ExpenseCategory.ENTERTAINMENT
                                onAddBudget(nextDefault)
                            },
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                            ),
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("new_budget_button")
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_set_budget_cap),
                                contentDescription = stringResource(R.string.set_budget),
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }

                    if (data.totalMonthlyBudgetCents > 0L) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Column {
                                Text(
                                    text = "BUDGETED SPEND",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = MoneyFormatter.formatCents(totalBudgetedSpendCents, data.currency),
                                    style = MoneyHeroStyle.copy(fontSize = MaterialTheme.typography.headlineMedium.fontSize),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Text(
                                text = "of ${MoneyFormatter.formatCents(data.totalMonthlyBudgetCents, data.currency)}",
                                style = MoneyRowStyle,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        LinearProgressIndicator(
                            progress = { animatedOverallProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(CircleShape),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                            strokeCap = StrokeCap.Round,
                        )

                        val exceededCount = data.budgetProgressList.count { it.severity == AlertSeverity.EXCEEDED }
                        val approachingCount = data.budgetProgressList.count { it.severity == AlertSeverity.APPROACHING }
                        val healthyCount = data.budgetProgressList.count { it.severity == AlertSeverity.HEALTHY }

                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            StatusCountPill(
                                label = "$exceededCount Over",
                                containerColor = folioColors.exceededContainer,
                                contentColor = folioColors.onExceededContainer
                            )
                            StatusCountPill(
                                label = "$approachingCount Approaching",
                                containerColor = folioColors.approachingContainer,
                                contentColor = folioColors.onApproachingContainer
                            )
                            StatusCountPill(
                                label = "$healthyCount On Track",
                                containerColor = folioColors.healthyContainer,
                                contentColor = folioColors.onHealthyContainer
                            )
                        }
                    }
                }
            }
        }

        item(key = "salary_cashflow_summary") {
            SalaryCashflowCard(
                summary = data.salaryCashflow,
                monthLabel = DateUtils.formatMonthLabel(data.selectedMonthKey),
                currency = data.currency,
                onEditPlan = onEditSalaryPlan,
            )
        }

        if (data.budgetProgressList.isEmpty()) {
            item(key = "empty_budgets") {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.NotificationsActive,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Text(
                            text = stringResource(R.string.empty_budgets_title),
                            style = MaterialTheme.typography.headlineSmall
                        )
                        Text(
                            text = stringResource(R.string.empty_budgets_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(data.budgetProgressList, key = { it.category.name }) { progress ->
                BudgetProgressCard(
                    progress = progress,
                    currency = data.currency,
                    onClick = { onEditBudget(progress) }
                )
            }
        }

        if (unbudgetedCategories.isNotEmpty()) {
            item(key = "quick_add_budgets") {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Add a budget for another category",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            unbudgetedCategories.forEach { category ->
                                AssistChip(
                                    onClick = { onAddBudget(category) },
                                    label = { Text(category.displayName) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = category.icon,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    modifier = Modifier.testTag("quick_add_budget_${category.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusCountPill(
    label: String,
    containerColor: androidx.compose.ui.graphics.Color,
    contentColor: androidx.compose.ui.graphics.Color,
) {
    Surface(
        color = containerColor,
        shape = CircleShape
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = contentColor,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}

@Composable
private fun BudgetProgressCard(
    progress: BudgetProgress,
    currency: CurrencyOption,
    onClick: () -> Unit,
) {
    val folioColors = LocalFolioColors.current
    val statusColor = when (progress.severity) {
        AlertSeverity.EXCEEDED -> folioColors.exceeded
        AlertSeverity.APPROACHING -> folioColors.approaching
        AlertSeverity.HEALTHY -> folioColors.healthy
    }
    val statusContainer = when (progress.severity) {
        AlertSeverity.EXCEEDED -> folioColors.exceededContainer
        AlertSeverity.APPROACHING -> folioColors.approachingContainer
        AlertSeverity.HEALTHY -> folioColors.healthyContainer
    }
    val statusOnContainer = when (progress.severity) {
        AlertSeverity.EXCEEDED -> folioColors.onExceededContainer
        AlertSeverity.APPROACHING -> folioColors.onApproachingContainer
        AlertSeverity.HEALTHY -> folioColors.onHealthyContainer
    }
    val statusLabel = when (progress.severity) {
        AlertSeverity.EXCEEDED -> "Over Budget"
        AlertSeverity.APPROACHING -> "Approaching Limit"
        AlertSeverity.HEALTHY -> "On Track"
    }
    val statusIcon = when (progress.severity) {
        AlertSeverity.EXCEEDED -> Icons.Rounded.ErrorOutline
        AlertSeverity.APPROACHING -> Icons.Rounded.WarningAmber
        AlertSeverity.HEALTHY -> Icons.Rounded.CheckCircleOutline
    }

    val animatedFraction by animateFloatAsState(
        targetValue = (progress.percentUsed / 100f).coerceIn(0f, 1f),
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "budget_bar_${progress.category.name}"
    )

    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.75.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
            .testTag("budget_card_${progress.category.name.lowercase()}")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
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
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(progress.category.accentColor.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = progress.category.icon,
                            contentDescription = null,
                            tint = progress.category.accentColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = progress.category.displayName,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Budget: ${MoneyFormatter.formatCents(progress.budget.monthlyLimitCents, currency)}",
                            style = MoneyCompactStyle.copy(
                                fontSize = 12.sp,
                                lineHeight = 16.sp
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("budget_limit_${progress.category.name.lowercase()}")
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Surface(
                    color = statusContainer,
                    shape = CircleShape
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = statusIcon,
                            contentDescription = null,
                            tint = statusColor,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = statusLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = statusOnContainer
                        )
                    }
                }
            }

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
                    text = "${progress.percentUsed}%",
                    style = MoneyCompactStyle.copy(
                        fontSize = 12.sp,
                        lineHeight = 13.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = statusColor,
                    textAlign = TextAlign.End,
                    modifier = Modifier.testTag("budget_percent_${progress.category.name.lowercase()}")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${MoneyFormatter.formatCents(progress.spentCents, currency)} spent",
                    style = MoneyCompactStyle,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .testTag("budget_spent_${progress.category.name.lowercase()}")
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (progress.remainingCents >= 0L) {
                        "${MoneyFormatter.formatCents(progress.remainingCents, currency)} left"
                    } else {
                        "${MoneyFormatter.formatCents(-progress.remainingCents, currency)} over"
                    },
                    style = MoneyCompactStyle,
                    color = statusColor,
                    textAlign = TextAlign.End,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .testTag("budget_remaining_${progress.category.name.lowercase()}")
                )
            }
        }
    }
}
