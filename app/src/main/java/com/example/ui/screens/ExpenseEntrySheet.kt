package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.CurrencyOption
import com.example.data.DateUtils
import com.example.data.Expense
import com.example.data.ExpenseCategory
import com.example.data.MoneyFormatter
import com.example.ui.theme.LocalFolioColors
import com.example.ui.theme.MoneyHeroStyle
import com.example.viewmodel.CategorizationUiState
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ExpenseEntrySheet(
    editingExpense: Expense?,
    currency: CurrencyOption,
    categorizationState: CategorizationUiState,
    onAutoCategorize: (merchant: String, description: String, amountInput: String) -> Unit,
    onSave: (
        amountCents: Long,
        merchant: String,
        description: String,
        category: ExpenseCategory,
        autoCategorized: Boolean,
        autoCategoryReason: String?,
        expenseDateMillis: Long,
    ) -> Unit,
    onDelete: ((String) -> Unit)?,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val folioColors = LocalFolioColors.current

    var amountText by remember(editingExpense, currency.code) {
        mutableStateOf(editingExpense?.let { MoneyFormatter.centsToInputString(it.amountCents, currency) } ?: "")
    }
    var merchantText by remember(editingExpense) {
        mutableStateOf(editingExpense?.merchant ?: "")
    }
    var descriptionText by remember(editingExpense) {
        mutableStateOf(editingExpense?.description ?: "")
    }
    var selectedCategory by remember(editingExpense) {
        mutableStateOf(editingExpense?.categoryEnum ?: ExpenseCategory.OTHER)
    }
    var userManuallyOverrodeCategory by remember(editingExpense) {
        mutableStateOf(editingExpense != null)
    }
    var isAutoCategorized by remember(editingExpense) {
        mutableStateOf(editingExpense?.autoCategorized ?: false)
    }
    var autoCategoryReason by remember(editingExpense) {
        mutableStateOf(editingExpense?.autoCategoryReason)
    }
    var selectedDateMillis by remember(editingExpense) {
        mutableLongStateOf(editingExpense?.expenseDateMillis ?: System.currentTimeMillis())
    }
    var showDatePicker by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    // Apply Gemini categorization suggestion whenever it arrives
    LaunchedEffect(categorizationState) {
        if (categorizationState is CategorizationUiState.Suggested) {
            val suggestion = categorizationState.suggestion
            if (!userManuallyOverrodeCategory) {
                selectedCategory = suggestion.category
                isAutoCategorized = true
                autoCategoryReason = suggestion.reason
                if (merchantText.isBlank() && suggestion.normalizedMerchant.isNotBlank()) {
                    merchantText = suggestion.normalizedMerchant
                }
            }
        }
    }

    // Debounced auto-categorization for new expenses while typing merchant or description
    LaunchedEffect(merchantText, descriptionText, editingExpense) {
        if (editingExpense == null && !userManuallyOverrodeCategory) {
            val combinedLen = merchantText.trim().length + descriptionText.trim().length
            if (combinedLen >= 4) {
                delay(900L)
                onAutoCategorize(merchantText, descriptionText, amountText)
            }
        }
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
                    text = if (editingExpense == null) "Log Daily Expense" else "Edit Expense",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (editingExpense != null && onDelete != null) {
                    IconButton(
                        onClick = { onDelete(editingExpense.id) },
                        modifier = Modifier.testTag("delete_expense_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete expense",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            // Amount Input
            OutlinedTextField(
                value = amountText,
                onValueChange = { raw ->
                    val allowDecimals = currency.fractionDigits > 0
                    val filtered = raw.filter { it.isDigit() || (allowDecimals && it == '.') }
                    val parts = filtered.split('.')
                    val isValidDecimal = parts.size <= 1 || (parts.size == 2 && parts[1].length <= currency.fractionDigits)
                    if (isValidDecimal) {
                        amountText = filtered
                        validationError = null
                    }
                },
                label = { Text("Amount (${currency.code})") },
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
                placeholder = { Text(currency.samplePlaceholder) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = if (currency.fractionDigits == 0) KeyboardType.Number else KeyboardType.Decimal,
                    imeAction = ImeAction.Next
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("expense_amount_input"),
                shape = MaterialTheme.shapes.medium
            )

            // Merchant & Description
            OutlinedTextField(
                value = merchantText,
                onValueChange = {
                    merchantText = it.take(80)
                    validationError = null
                },
                label = { Text("Merchant or item") },
                placeholder = { Text("e.g., Trader Joe's, Uber, Netflix") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Next
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("expense_merchant_input"),
                shape = MaterialTheme.shapes.medium
            )

            OutlinedTextField(
                value = descriptionText,
                onValueChange = {
                    descriptionText = it.take(200)
                    validationError = null
                },
                label = { Text("Description (optional — helps auto-categorize)") },
                placeholder = { Text("e.g., Weekly groceries and oat milk") },
                maxLines = 2,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Done
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("expense_description_input"),
                shape = MaterialTheme.shapes.medium
            )

            // Gemini Auto-Categorization Bar
            Surface(
                color = folioColors.aiSparkleContainer.copy(alpha = 0.55f),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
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
                            if (categorizationState is CategorizationUiState.Loading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = folioColors.aiSparkle
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = folioColors.aiSparkle,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = when (categorizationState) {
                                    is CategorizationUiState.Loading -> "Identifying category..."
                                    is CategorizationUiState.Suggested ->
                                        if (isAutoCategorized) "Auto-assigned ${selectedCategory.displayName}"
                                        else "Category manually selected"
                                    is CategorizationUiState.Error -> categorizationState.message
                                    CategorizationUiState.Idle ->
                                        if (isAutoCategorized) "Auto-tagged as ${selectedCategory.displayName}"
                                        else "Smart category matching"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        TextButton(
                            onClick = {
                                userManuallyOverrodeCategory = false
                                onAutoCategorize(merchantText, descriptionText, amountText)
                            },
                            enabled = categorizationState !is CategorizationUiState.Loading,
                            modifier = Modifier.testTag("auto_categorize_button")
                        ) {
                            Text("Auto-Detect")
                        }
                    }

                    AnimatedVisibility(visible = !autoCategoryReason.isNullOrBlank() && isAutoCategorized) {
                        Text(
                            text = autoCategoryReason.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Category Selection Chips
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Category",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ExpenseCategory.entries.forEach { category ->
                        val selected = selectedCategory == category
                        FilterChip(
                            selected = selected,
                            onClick = {
                                selectedCategory = category
                                userManuallyOverrodeCategory = true
                                isAutoCategorized = false
                            },
                            label = {
                                Text(
                                    text = category.displayName,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = if (selected) Icons.Rounded.Check else category.icon,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = category.accentColor.copy(alpha = 0.16f),
                                selectedLabelColor = MaterialTheme.colorScheme.onSurface,
                                selectedLeadingIconColor = category.accentColor,
                            ),
                            modifier = Modifier.testTag("category_chip_${category.name.lowercase()}")
                        )
                    }
                }
            }

            // Date Picker Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.medium)
                    .border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant,
                        shape = MaterialTheme.shapes.medium
                    )
                    .clickable { showDatePicker = true }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.CalendarToday,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Date",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = DateUtils.formatDayGroupLabel(selectedDateMillis),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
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
                        val cents = MoneyFormatter.parseAmountToCents(amountText, currency)
                        val cleanMerchant = merchantText.trim().ifBlank {
                            descriptionText.trim().take(40)
                        }
                        when {
                            cents == null -> validationError = "Enter a valid amount greater than 0."
                            cleanMerchant.isBlank() -> validationError = "Enter a merchant or expense description."
                            else -> onSave(
                                cents,
                                cleanMerchant.take(80),
                                descriptionText.trim().take(200),
                                selectedCategory,
                                isAutoCategorized,
                                if (isAutoCategorized) autoCategoryReason else null,
                                selectedDateMillis,
                            )
                        }
                    },
                    modifier = Modifier
                        .weight(1.5f)
                        .height(50.dp)
                        .testTag("save_expense_button"),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Text(if (editingExpense == null) "Save Expense" else "Update Expense")
                }
            }
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = selectedDateMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { picked ->
                            selectedDateMillis = picked
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("Confirm")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}
