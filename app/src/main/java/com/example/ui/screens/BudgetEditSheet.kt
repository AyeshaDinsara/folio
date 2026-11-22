package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.CategoryBudget
import com.example.data.CurrencyOption
import com.example.data.ExpenseCategory
import com.example.data.MoneyFormatter
import com.example.ui.theme.MoneyHeroStyle

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BudgetEditSheet(
    initialCategory: ExpenseCategory,
    existingBudget: CategoryBudget?,
    configuredCategories: Set<ExpenseCategory>,
    currency: CurrencyOption,
    onSave: (category: ExpenseCategory, limitCents: Long, warningThresholdPercent: Int) -> Unit,
    onDelete: ((ExpenseCategory) -> Unit)?,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedCategory by remember(initialCategory, existingBudget) {
        mutableStateOf(existingBudget?.categoryEnum ?: initialCategory)
    }
    var limitInput by remember(existingBudget, currency.code) {
        mutableStateOf(existingBudget?.let { MoneyFormatter.centsToInputString(it.monthlyLimitCents, currency) } ?: "")
    }
    var warningPercent by remember(existingBudget) {
        mutableIntStateOf(existingBudget?.warningThresholdPercent ?: 80)
    }
    var validationError by remember { mutableStateOf<String?>(null) }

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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (existingBudget == null) "Set Monthly Budget" else "Update ${selectedCategory.displayName} Budget",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (existingBudget != null && onDelete != null) {
                    IconButton(
                        onClick = { onDelete(selectedCategory) },
                        modifier = Modifier.testTag("delete_budget_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Remove budget",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            if (existingBudget == null) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Choose Category",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ExpenseCategory.entries.forEach { cat ->
                            val isSelected = selectedCategory == cat
                            val hasExisting = cat in configuredCategories
                            FilterChip(
                                selected = isSelected,
                                onClick = { selectedCategory = cat },
                                label = {
                                    Text(
                                        text = if (hasExisting) "${cat.displayName} •" else cat.displayName,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = cat.icon,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                modifier = Modifier.testTag("budget_category_chip_${cat.name.lowercase()}")
                            )
                        }
                    }
                }
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = MaterialTheme.shapes.medium
                        )
                        .padding(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(selectedCategory.accentColor.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = selectedCategory.icon,
                            contentDescription = null,
                            tint = selectedCategory.accentColor
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = selectedCategory.displayName,
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = selectedCategory.sampleHint,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            OutlinedTextField(
                value = limitInput,
                onValueChange = { raw ->
                    val allowDecimals = currency.fractionDigits > 0
                    val filtered = raw.filter { it.isDigit() || (allowDecimals && it == '.') }
                    val parts = filtered.split('.')
                    val isValidDecimal = parts.size <= 1 || (parts.size == 2 && parts[1].length <= currency.fractionDigits)
                    if (isValidDecimal) {
                        limitInput = filtered
                        validationError = null
                    }
                },
                label = { Text("Monthly spending limit (${currency.code})") },
                supportingText = {
                    Text(
                        text = if (currency.fractionDigits == 0) {
                            "Primary currency: ${currency.currencyName} (whole units)"
                        } else {
                            "Primary currency: ${currency.currencyName}"
                        }
                    )
                },
                prefix = {
                    Text(
                        text = "${currency.symbol} ",
                        style = MoneyHeroStyle.copy(fontSize = MaterialTheme.typography.titleLarge.fontSize),
                        color = MaterialTheme.colorScheme.primary
                    )
                },
                textStyle = MoneyHeroStyle.copy(fontSize = MaterialTheme.typography.headlineSmall.fontSize),
                placeholder = {
                    val samplePreset = currency.quickBudgetPresets.getOrElse(1) { 250L }
                    Text(if (currency.fractionDigits == 0) "$samplePreset" else "$samplePreset.00")
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = if (currency.fractionDigits == 0) KeyboardType.Number else KeyboardType.Decimal
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("budget_limit_input"),
                shape = MaterialTheme.shapes.medium
            )

            // Quick limit presets scaled to the primary currency
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                currency.quickBudgetPresets.forEach { amount ->
                    AssistChip(
                        onClick = {
                            limitInput = if (currency.fractionDigits == 0) "$amount" else "$amount.00"
                            validationError = null
                        },
                        label = { Text(MoneyFormatter.formatMajor(amount, currency)) },
                        modifier = Modifier.testTag("budget_preset_$amount")
                    )
                }
            }

            // Early warning threshold selection
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Approaching Limit Alert",
                            style = MaterialTheme.typography.titleSmall
                        )
                    }
                    Text(
                        text = "Warn me when spending reaches $warningPercent% of this monthly limit (and alert again at 100%).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(70, 80, 90).forEach { pct ->
                            FilterChip(
                                selected = warningPercent == pct,
                                onClick = { warningPercent = pct },
                                label = { Text("$pct%") },
                                modifier = Modifier.testTag("threshold_chip_$pct")
                            )
                        }
                    }
                }
            }

            if (validationError != null) {
                Text(
                    text = validationError.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Text("Cancel")
                }
                Button(
                    onClick = {
                        val limitCents = MoneyFormatter.parseAmountToCents(limitInput, currency)
                        if (limitCents == null) {
                            validationError = "Enter a valid monthly budget greater than 0."
                        } else {
                            onSave(selectedCategory, limitCents, warningPercent)
                        }
                    },
                    modifier = Modifier
                        .weight(1.5f)
                        .height(50.dp)
                        .testTag("save_budget_button"),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Text("Save Budget")
                }
            }
        }
    }
}
