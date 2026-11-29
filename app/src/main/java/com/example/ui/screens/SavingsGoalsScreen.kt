package com.example.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CurrencyOption
import com.example.data.MonetizationDefaults
import com.example.data.MoneyFormatter
import com.example.data.SavingsGoal
import com.example.ui.theme.LocalFolioColors
import com.example.ui.theme.MoneyCompactStyle

private enum class GoalIconPreset(
    val key: String,
    val label: String,
    val icon: ImageVector,
) {
    CAR("car", "Car", Icons.Rounded.DirectionsCar),
    DRESS("dress", "Dress", Icons.Rounded.Checkroom),
    MEDICINE("medicine", "Medicine", Icons.Rounded.MedicalServices),
    HOME("home", "Home", Icons.Rounded.Home),
    TRIP("flight", "Trip", Icons.Rounded.Flight),
    SAVINGS("savings", "Other", Icons.Rounded.Savings);

    companion object {
        fun fromKeyOrTitle(iconKey: String?, title: String): GoalIconPreset {
            val cleanKey = iconKey?.trim()?.lowercase().orEmpty()
            entries.firstOrNull { it.key == cleanKey }?.let { return it }
            val low = "${cleanKey} ${title.lowercase()}"
            return when {
                low.contains("car") || low.contains("bike") || low.contains("vehicle") -> CAR
                low.contains("dress") || low.contains("cloth") || low.contains("fashion") || low.contains("shoe") -> DRESS
                low.contains("medic") || low.contains("health") || low.contains("doctor") || low.contains("pharm") -> MEDICINE
                low.contains("house") || low.contains("home") || low.contains("rent") || low.contains("flat") -> HOME
                low.contains("trip") || low.contains("travel") || low.contains("vacation") || low.contains("flight") -> TRIP
                else -> SAVINGS
            }
        }
    }
}

fun iconForGoalName(name: String, categoryIconName: String = ""): ImageVector {
    return GoalIconPreset.fromKeyOrTitle(categoryIconName, name).icon
}

private fun quickSaveMajorAmounts(currency: CurrencyOption): List<Long> {
    val firstPreset = currency.quickBudgetPresets.firstOrNull() ?: 100L
    return if (firstPreset <= 100L) {
        listOf(10L, 50L, 100L)
    } else {
        listOf(
            (firstPreset / 10L).coerceAtLeast(10L),
            (firstPreset / 2L).coerceAtLeast(50L),
            firstPreset
        ).distinct()
    }
}

private fun sanitizeMoneyInput(raw: String, currency: CurrencyOption): String? {
    val allowDecimals = currency.fractionDigits > 0
    val filtered = raw.filter { it.isDigit() || (allowDecimals && it == '.') }
    val parts = filtered.split('.')
    val isValidDecimal = parts.size <= 1 || (parts.size == 2 && parts[1].length <= currency.fractionDigits)
    return if (isValidDecimal) filtered else null
}

@Composable
fun SavingsGoalsSection(
    goals: List<SavingsGoal>,
    currency: CurrencyOption,
    isUnlimitedGoalsUnlocked: Boolean = true,
    freeGoalLimit: Int = MonetizationDefaults.FREE_SAVINGS_GOAL_LIMIT,
    onAddGoal: () -> Unit,
    onEditGoal: (SavingsGoal) -> Unit,
    onUpdateProgress: (goalId: String, newSavedCents: Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val atFreeLimit = !isUnlimitedGoalsUnlocked && goals.size >= freeGoalLimit
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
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
                    text = "Savings Goals (${goals.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (isUnlimitedGoalsUnlocked) {
                        "Save for a car, dress, medicine, trip & more"
                    } else {
                        "Free: ${goals.size}/$freeGoalLimit goals • Unlock unlimited (15 coins)"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            OutlinedButton(
                onClick = onAddGoal,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .defaultMinSize(minHeight = 44.dp)
                    .testTag("add_savings_goal_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = if (atFreeLimit) "Unlock More" else "New Goal",
                    maxLines = 1,
                    softWrap = false
                )
            }
        }

        if (goals.isEmpty()) {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.75.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.large)
                    .clickable(onClick = onAddGoal)
                    .testTag("empty_savings_goal_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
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
                    Text(
                        text = "No savings goals yet",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Tap New Goal to start saving for a car, dress, medicine, or trips and track your progress.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            goals.forEach { goal ->
                SavingsGoalCard(
                    goal = goal,
                    currency = currency,
                    onEdit = { onEditGoal(goal) },
                    onQuickAdd = { deltaCents ->
                        val nextSaved = (goal.savedAmountCents + deltaCents)
                            .coerceIn(0L, 10_000_000_000_000L)
                        onUpdateProgress(goal.id, nextSaved)
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SavingsGoalCard(
    goal: SavingsGoal,
    currency: CurrencyOption,
    onEdit: () -> Unit,
    onQuickAdd: (Long) -> Unit,
) {
    val folioColors = LocalFolioColors.current
    val progressFraction = (
        goal.savedAmountCents.toFloat() / goal.targetAmountCents.coerceAtLeast(1L).toFloat()
        ).coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = progressFraction,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "goal_progress_${goal.id}"
    )
    val icon = iconForGoalName(goal.title, goal.categoryIconName)
    val isDone = goal.isCompleted || goal.savedAmountCents >= goal.targetAmountCents
    val quickDeltasMajor = remember(currency) { quickSaveMajorAmounts(currency) }

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = if (isDone) folioColors.healthyContainer.copy(alpha = 0.45f) else MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.75.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .clickable(onClick = onEdit)
            .testTag("savings_goal_card_${goal.id}")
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
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(
                                if (isDone) folioColors.healthyContainer
                                else MaterialTheme.colorScheme.primaryContainer
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isDone) Icons.Rounded.CheckCircle else icon,
                            contentDescription = null,
                            tint = if (isDone) folioColors.healthy else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = goal.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (isDone) {
                                "Goal completed! Saved ${MoneyFormatter.formatCents(goal.savedAmountCents, currency)}"
                            } else {
                                "${MoneyFormatter.formatCents(goal.remainingCents, currency)} remaining"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isDone) folioColors.healthy else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                IconButton(
                    onClick = onEdit,
                    modifier = Modifier.testTag("edit_goal_${goal.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Edit goal",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Progress Bar + Percentage
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LinearProgressIndicator(
                    progress = { animatedProgress },
                    modifier = Modifier
                        .weight(1f)
                        .height(10.dp)
                        .clip(CircleShape),
                    color = if (isDone) folioColors.healthy else MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    strokeCap = StrokeCap.Round,
                )
                Text(
                    text = "${goal.progressPercent}%",
                    style = MoneyCompactStyle.copy(
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = if (isDone) folioColors.healthy else MaterialTheme.colorScheme.primary,
                )
            }

            // Saved vs Target summary + status pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${MoneyFormatter.formatCents(goal.savedAmountCents, currency)} saved of ${MoneyFormatter.formatCents(goal.targetAmountCents, currency)}",
                    style = MoneyCompactStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp)
                )
                if (isDone) {
                    Surface(
                        color = folioColors.healthyContainer,
                        shape = CircleShape
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = folioColors.healthy,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "Completed",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = folioColors.onHealthyContainer,
                            )
                        }
                    }
                }
            }

            // Quick-add progress chips on their own unclipped FlowRow when goal is in progress
            if (!isDone) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    quickDeltasMajor.forEach { majorAmount ->
                        QuickAddChip(
                            label = "+${MoneyFormatter.formatMajor(majorAmount, currency)}",
                            onClick = { onQuickAdd(majorAmount * 100L) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickAddChip(
    label: String,
    onClick: () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
        shape = CircleShape,
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        modifier = Modifier
            .defaultMinSize(minHeight = 36.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                maxLines = 1
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SavingsGoalEditSheet(
    goal: SavingsGoal?,
    currency: CurrencyOption,
    onSave: (goalId: String?, title: String, targetCents: Long, savedCents: Long, iconName: String) -> Unit,
    onDelete: (goalId: String) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val folioColors = LocalFolioColors.current

    var titleInput by remember(goal) { mutableStateOf(goal?.title.orEmpty()) }
    var targetInput by remember(goal, currency.code) {
        mutableStateOf(goal?.let { MoneyFormatter.centsToInputString(it.targetAmountCents, currency) }.orEmpty())
    }
    var savedInput by remember(goal, currency.code) {
        mutableStateOf(
            goal?.takeIf { it.savedAmountCents > 0L }
                ?.let { MoneyFormatter.centsToInputString(it.savedAmountCents, currency) }
                .orEmpty()
        )
    }
    var selectedPreset by remember(goal) {
        mutableStateOf(
            goal?.let { GoalIconPreset.fromKeyOrTitle(it.categoryIconName, it.title) }
        )
    }
    var validationError by remember { mutableStateOf<String?>(null) }

    val effectiveIconPreset = selectedPreset ?: GoalIconPreset.fromKeyOrTitle(null, titleInput)
    val parsedTargetCents = remember(targetInput, currency) {
        MoneyFormatter.parseAmountToCents(targetInput, currency)
    }
    val parsedSavedCents = remember(savedInput, currency) {
        MoneyFormatter.parseOptionalNonNegativeAmountToCents(savedInput, currency) ?: 0L
    }
    val quickDeltasMajor = remember(currency) { quickSaveMajorAmounts(currency) }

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
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (goal == null) "New Savings Goal" else "Edit Savings Goal",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onDismiss) {
                    Icon(imageVector = Icons.Rounded.Close, contentDescription = "Close sheet")
                }
            }

            OutlinedTextField(
                value = titleInput,
                onValueChange = {
                    titleInput = it.take(80)
                    validationError = null
                },
                label = { Text("Goal Title") },
                placeholder = { Text("e.g., Buy a car, New dress, Medicine") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Next
                ),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("goal_title_input")
            )

            // Icon / Category Picker
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Goal Category",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    GoalIconPreset.entries.forEach { preset ->
                        val isSelected = effectiveIconPreset == preset
                        FilterChip(
                            selected = isSelected,
                            onClick = { selectedPreset = preset },
                            label = { Text(preset.label) },
                            leadingIcon = {
                                Icon(
                                    imageVector = if (isSelected) Icons.Rounded.Check else preset.icon,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            modifier = Modifier.testTag("goal_icon_${preset.key}")
                        )
                    }
                }
            }

            OutlinedTextField(
                value = targetInput,
                onValueChange = { raw ->
                    val cleaned = sanitizeMoneyInput(raw, currency)
                    if (cleaned != null) {
                        targetInput = cleaned
                        validationError = null
                    }
                },
                label = { Text("Target Amount (${currency.code})") },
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
                    .testTag("goal_target_input")
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = savedInput,
                    onValueChange = { raw ->
                        val cleaned = sanitizeMoneyInput(raw, currency)
                        if (cleaned != null) {
                            savedInput = cleaned
                            validationError = null
                        }
                    },
                    label = { Text("Saved So Far (${currency.code})") },
                    placeholder = { Text(currency.samplePlaceholder) },
                    prefix = { Text("${currency.symbol} ") },
                    supportingText = {
                        Text("Leave blank or 0 if starting fresh, or add deposits anytime.")
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = if (currency.fractionDigits == 0) KeyboardType.Number else KeyboardType.Decimal,
                        imeAction = ImeAction.Done
                    ),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("goal_saved_input")
                )

                // Quick deposit & Mark Complete helper chips inside the sheet
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    quickDeltasMajor.forEach { major ->
                        AssistChip(
                            onClick = {
                                val nextCents = (parsedSavedCents + major * 100L)
                                    .coerceIn(0L, 10_000_000_000_000L)
                                savedInput = MoneyFormatter.centsToInputString(nextCents, currency)
                                validationError = null
                            },
                            label = { Text("+${MoneyFormatter.formatMajor(major, currency)}") },
                            modifier = Modifier.testTag("sheet_goal_add_$major")
                        )
                    }
                    if (parsedTargetCents != null && parsedSavedCents < parsedTargetCents) {
                        AssistChip(
                            onClick = {
                                savedInput = MoneyFormatter.centsToInputString(parsedTargetCents, currency)
                                validationError = null
                            },
                            label = { Text("Mark 100%") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            modifier = Modifier.testTag("sheet_goal_mark_complete")
                        )
                    }
                }
            }

            // Live Goal Progress Preview
            if (parsedTargetCents != null && parsedTargetCents > 0L) {
                val previewFraction = (parsedSavedCents.toFloat() / parsedTargetCents.toFloat()).coerceIn(0f, 1f)
                val previewPct = ((parsedSavedCents * 100.0) / parsedTargetCents).toInt().coerceIn(0, 100)
                val previewDone = parsedSavedCents >= parsedTargetCents
                val remaining = (parsedTargetCents - parsedSavedCents).coerceAtLeast(0L)

                Surface(
                    color = if (previewDone) {
                        folioColors.healthyContainer.copy(alpha = 0.65f)
                    } else {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                    },
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (previewDone) "Goal Completed!" else "${MoneyFormatter.formatCents(remaining, currency)} left to go",
                                style = MaterialTheme.typography.titleSmall,
                                color = if (previewDone) folioColors.onHealthyContainer else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "$previewPct%",
                                style = MoneyCompactStyle.copy(fontWeight = FontWeight.Bold),
                                color = if (previewDone) folioColors.healthy else MaterialTheme.colorScheme.primary
                            )
                        }
                        LinearProgressIndicator(
                            progress = { previewFraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(CircleShape),
                            color = if (previewDone) folioColors.healthy else MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                            strokeCap = StrokeCap.Round,
                        )
                    }
                }
            }

            if (validationError != null) {
                Text(
                    text = validationError.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.testTag("goal_validation_error")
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
                        val title = titleInput.trim()
                        val targetCents = MoneyFormatter.parseAmountToCents(targetInput, currency)
                        val savedCents = MoneyFormatter.parseOptionalNonNegativeAmountToCents(savedInput, currency)
                        when {
                            title.isEmpty() -> validationError = "Enter a goal title (e.g. Car, Dress, Medicine)."
                            targetCents == null -> validationError = "Enter a valid target amount greater than 0."
                            savedCents == null -> validationError = "Enter a valid saved amount (0 or greater)."
                            else -> {
                                onSave(
                                    goal?.id,
                                    title,
                                    targetCents,
                                    savedCents,
                                    effectiveIconPreset.key,
                                )
                            }
                        }
                    },
                    modifier = Modifier
                        .weight(1.5f)
                        .height(50.dp)
                        .testTag("save_goal_button"),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Text(if (goal == null) "Create Goal" else "Save Changes")
                }
            }

            if (goal != null) {
                TextButton(
                    onClick = { onDelete(goal.id) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("delete_goal_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Delete Savings Goal", color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}
