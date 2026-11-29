package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Palette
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
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.example.data.CurrencyOption
import com.example.data.MonetizationDefaults
import com.example.data.MoneyFormatter
import com.example.data.UserMonetizationState
import com.example.ui.theme.AppColorPalette
import com.example.ui.theme.AppThemeSettings
import com.example.ui.theme.BlogColorPalettes
import com.example.ui.theme.ThemeColorUtils
import com.example.ui.theme.ThemeMode
import java.util.UUID

private enum class CustomColorSlot(val label: String) {
    PRIMARY("Primary"),
    SECONDARY("Accent"),
    BACKGROUND("Background"),
    SURFACE("Surface"),
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ThemeCustomizerSheet(
    themeSettings: AppThemeSettings,
    previewCurrency: CurrencyOption = CurrencyOption.USD,
    monetizationState: UserMonetizationState = UserMonetizationState(),
    enforceCoinLocks: Boolean = false,
    onUnlockPresetPalette: (AppColorPalette) -> Unit = {},
    onUnlockCustomBuilder: () -> Unit = {},
    onOpenRewardsSheet: () -> Unit = {},
    onSelectThemeMode: (ThemeMode) -> Unit,
    onSelectPalette: (AppColorPalette) -> Unit,
    onSaveCustomPalette: (AppColorPalette) -> Unit,
    onDeleteCustomPalette: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val systemDark = isSystemInDarkTheme()

    var showCustomBuilder by remember { mutableStateOf(false) }
    val draftId = remember(showCustomBuilder) { "custom_${UUID.randomUUID().toString().take(8)}" }
    var customName by remember { mutableStateOf("") }
    var activeSlot by remember { mutableStateOf(CustomColorSlot.PRIMARY) }

    val seedPalette = themeSettings.activePalette
    var customPrimaryHex by remember(seedPalette.id) { mutableLongStateOf(seedPalette.primaryHex) }
    var customSecondaryHex by remember(seedPalette.id) { mutableLongStateOf(seedPalette.secondaryHex) }
    var customBgHex by remember(seedPalette.id) { mutableLongStateOf(seedPalette.previewBackgroundHex) }
    var customSurfaceHex by remember(seedPalette.id) { mutableLongStateOf(seedPalette.previewSurfaceHex) }

    fun getSlotHex(slot: CustomColorSlot): Long = when (slot) {
        CustomColorSlot.PRIMARY -> customPrimaryHex
        CustomColorSlot.SECONDARY -> customSecondaryHex
        CustomColorSlot.BACKGROUND -> customBgHex
        CustomColorSlot.SURFACE -> customSurfaceHex
    }

    fun setSlotHex(slot: CustomColorSlot, value: Long) {
        when (slot) {
            CustomColorSlot.PRIMARY -> customPrimaryHex = value
            CustomColorSlot.SECONDARY -> customSecondaryHex = value
            CustomColorSlot.BACKGROUND -> customBgHex = value
            CustomColorSlot.SURFACE -> customSurfaceHex = value
        }
    }

    val currentSlotHex = getSlotHex(activeSlot)
    var hexInput by remember(activeSlot, currentSlotHex) {
        mutableStateOf(ThemeColorUtils.formatHex(currentSlotHex))
    }
    var hexError by remember(activeSlot) { mutableStateOf<String?>(null) }

    val (initHue, initSat, initVal) = remember(activeSlot, currentSlotHex) {
        ThemeColorUtils.argbToHsv(currentSlotHex)
    }
    var hue by remember(activeSlot, currentSlotHex) { mutableFloatStateOf(initHue) }
    var saturation by remember(activeSlot, currentSlotHex) { mutableFloatStateOf(initSat) }
    var brightness by remember(activeSlot, currentSlotHex) { mutableFloatStateOf(initVal) }

    val draftCustomPalette = remember(
        draftId,
        customName,
        customPrimaryHex,
        customSecondaryHex,
        customBgHex,
        customSurfaceHex,
    ) {
        ThemeColorUtils.buildCustomPalette(
            id = draftId,
            name = customName.ifBlank { "My Custom Theme" },
            primaryHex = customPrimaryHex,
            secondaryHex = customSecondaryHex,
            backgroundHex = customBgHex,
            surfaceHex = customSurfaceHex,
        )
    }

    val previewPalette = if (showCustomBuilder) draftCustomPalette else themeSettings.activePalette
    val previewDark = if (showCustomBuilder) {
        ThemeColorUtils.isDarkColor(customBgHex)
    } else {
        when (themeSettings.themeMode) {
            ThemeMode.SYSTEM -> systemDark
            ThemeMode.LIGHT -> false
            ThemeMode.DARK -> true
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Palette,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "App Theme & Colors",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close theme settings"
                    )
                }
            }

            if (enforceCoinLocks) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MonetizationOn,
                                contentDescription = null,
                                tint = Color(0xFFD97706),
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = if (monetizationState.isSubscribed) {
                                    "Folio Pass Active • All Themes Unlocked"
                                } else {
                                    "${monetizationState.coinBalance} Coins available"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        if (!monetizationState.isSubscribed) {
                            TextButton(onClick = onOpenRewardsSheet) {
                                Text("Get Coins")
                            }
                        }
                    }
                }
            }

            // 1. Theme Mode Selector (System / Light / Dark)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Appearance Mode",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ThemeMode.entries.forEachIndexed { index, mode ->
                        SegmentedButton(
                            selected = themeSettings.themeMode == mode,
                            onClick = { onSelectThemeMode(mode) },
                            shape = SegmentedButtonDefaults.itemShape(
                                index = index,
                                count = ThemeMode.entries.size
                            ),
                            modifier = Modifier.testTag("theme_mode_${mode.name.lowercase()}")
                        ) {
                            Text(mode.label)
                        }
                    }
                }
            }

            // 2. Live 60-30-10 Preview Card
            ThemeLivePreviewCard(
                palette = previewPalette,
                darkTheme = previewDark,
                currency = previewCurrency,
            )

            // 3. InspoAI Blog Palettes
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Curated Mobile Palettes",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                BlogColorPalettes.all.forEach { palette ->
                    val unlocked = !enforceCoinLocks || monetizationState.isPaletteUnlocked(palette.id)
                    PaletteChoiceCard(
                        palette = palette,
                        selected = !showCustomBuilder && themeSettings.activePalette.id == palette.id,
                        lockCoinCost = if (unlocked) null else MonetizationDefaults.PRESET_THEME_COIN_COST,
                        onSelect = {
                            if (unlocked) {
                                showCustomBuilder = false
                                onSelectPalette(palette)
                            } else {
                                onUnlockPresetPalette(palette)
                            }
                        },
                        onDelete = null,
                    )
                }
            }

            // 4. Saved Custom Palettes + Create Custom Button
            val builderUnlocked = !enforceCoinLocks || monetizationState.canUseCustomThemeBuilder
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Your Custom Colors",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    OutlinedButton(
                        onClick = {
                            if (builderUnlocked) {
                                showCustomBuilder = !showCustomBuilder
                            } else {
                                onUnlockCustomBuilder()
                            }
                        },
                        modifier = Modifier.testTag("open_custom_color_builder_button")
                    ) {
                        Icon(
                            imageVector = when {
                                !builderUnlocked -> Icons.Rounded.Lock
                                showCustomBuilder -> Icons.Rounded.Close
                                else -> Icons.Rounded.Add
                            },
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            when {
                                !builderUnlocked -> "Custom (${MonetizationDefaults.CUSTOM_THEME_BUILDER_COIN_COST} Coins)"
                                showCustomBuilder -> "Hide Builder"
                                else -> "Add Custom Colors"
                            }
                        )
                    }
                }

                if (themeSettings.customPalettes.isEmpty() && !showCustomBuilder) {
                    Text(
                        text = "Create your own color combination using hex codes or color sliders.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                themeSettings.customPalettes.forEach { palette ->
                    PaletteChoiceCard(
                        palette = palette,
                        selected = !showCustomBuilder && themeSettings.activePalette.id == palette.id,
                        onSelect = {
                            showCustomBuilder = false
                            onSelectPalette(palette)
                        },
                        onDelete = { onDeleteCustomPalette(palette.id) },
                    )
                }
            }

            // 5. Custom Color Studio Builder
            AnimatedVisibility(visible = showCustomBuilder) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Custom Color Studio",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        OutlinedTextField(
                            value = customName,
                            onValueChange = { customName = it.take(32) },
                            label = { Text("Theme name") },
                            placeholder = { Text("e.g. Midnight Mint or Sunset") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Words,
                                imeAction = ImeAction.Done
                            ),
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("custom_palette_name_input")
                        )

                        // Target Slot Selector
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            CustomColorSlot.entries.forEach { slot ->
                                val slotColor = Color(getSlotHex(slot))
                                FilterChip(
                                    selected = activeSlot == slot,
                                    onClick = { activeSlot = slot },
                                    label = { Text(slot.label) },
                                    leadingIcon = {
                                        Box(
                                            modifier = Modifier
                                                .size(16.dp)
                                                .clip(CircleShape)
                                                .background(slotColor)
                                                .border(
                                                    width = 1.dp,
                                                    color = MaterialTheme.colorScheme.outline,
                                                    shape = CircleShape
                                                )
                                        )
                                    },
                                    modifier = Modifier.testTag("custom_slot_${slot.name.lowercase()}")
                                )
                            }
                        }

                        // Hex Input + Live Swatch
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(Color(getSlotHex(activeSlot)))
                                    .border(
                                        width = 1.5.dp,
                                        color = MaterialTheme.colorScheme.outline,
                                        shape = CircleShape
                                    )
                            )
                            OutlinedTextField(
                                value = hexInput,
                                onValueChange = { raw ->
                                    val normalized = if (raw.startsWith("#")) raw.take(7) else "#${raw.take(6)}"
                                    hexInput = normalized.uppercase()
                                    val parsed = ThemeColorUtils.parseHexColor(normalized)
                                    if (parsed != null) {
                                        hexError = null
                                        setSlotHex(activeSlot, parsed)
                                        val (h, s, v) = ThemeColorUtils.argbToHsv(parsed)
                                        hue = h
                                        saturation = s
                                        brightness = v
                                    } else {
                                        hexError = "Enter 6 hex digits (e.g. #3B82F6)"
                                    }
                                },
                                label = { Text("${activeSlot.label} Hex") },
                                isError = hexError != null,
                                supportingText = hexError?.let { err -> { Text(err) } },
                                singleLine = true,
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("custom_color_hex_input")
                            )
                        }

                        // Quick Preset Swatches for the active slot
                        val quickSwatches = remember(activeSlot) {
                            when (activeSlot) {
                                CustomColorSlot.PRIMARY, CustomColorSlot.SECONDARY -> listOf(
                                    0xFF3B82F6L,
                                    0xFFF97316L,
                                    0xFF4F46E5L,
                                    0xFF2D6A4FL,
                                    0xFFEC4899L,
                                    0xFF0EA5E9L,
                                    0xFFEAB308L,
                                    0xFF8B5CF6L,
                                )
                                CustomColorSlot.BACKGROUND -> listOf(
                                    0xFFFFFFFFL,
                                    0xFFFAF8F4L,
                                    0xFFFFF7EDL,
                                    0xFFF4F7F4L,
                                    0xFF0F172AL,
                                    0xFF18181BL,
                                    0xFF1C1917L,
                                    0xFF090D16L,
                                )
                                CustomColorSlot.SURFACE -> listOf(
                                    0xFFFFFFFFL,
                                    0xFFF8FAFCL,
                                    0xFFFFFBF5L,
                                    0xFFF3EFE6L,
                                    0xFF1E293BL,
                                    0xFF27272AL,
                                    0xFF292524L,
                                    0xFF151C2CL,
                                )
                            }
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            quickSwatches.forEach { swatchArgb ->
                                val isCurrent = getSlotHex(activeSlot) == swatchArgb
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(Color(swatchArgb))
                                        .border(
                                            width = if (isCurrent) 2.5.dp else 1.dp,
                                            color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                            shape = CircleShape
                                        )
                                        .clickable {
                                            setSlotHex(activeSlot, swatchArgb)
                                            hexInput = ThemeColorUtils.formatHex(swatchArgb)
                                            hexError = null
                                            val (h, s, v) = ThemeColorUtils.argbToHsv(swatchArgb)
                                            hue = h
                                            saturation = s
                                            brightness = v
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isCurrent) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = "Selected color",
                                            tint = Color(ThemeColorUtils.bestOnColor(swatchArgb)),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // HSV Color Sliders
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Hue",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Canvas(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(10.dp)
                                    .clip(CircleShape)
                            ) {
                                val spectrum = listOf(
                                    Color(0xFFFF0000),
                                    Color(0xFFFFFF00),
                                    Color(0xFF00FF00),
                                    Color(0xFF00FFFF),
                                    Color(0xFF0000FF),
                                    Color(0xFFFF00FF),
                                    Color(0xFFFF0000),
                                )
                                drawRect(brush = Brush.horizontalGradient(spectrum))
                            }
                            Slider(
                                value = hue,
                                onValueChange = { newHue ->
                                    hue = newHue
                                    val argb = ThemeColorUtils.hsvToArgb(hue, saturation, brightness)
                                    setSlotHex(activeSlot, argb)
                                    hexInput = ThemeColorUtils.formatHex(argb)
                                    hexError = null
                                },
                                valueRange = 0f..360f,
                            )

                            Text(
                                text = "Saturation",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Slider(
                                value = saturation,
                                onValueChange = { newSat ->
                                    saturation = newSat
                                    val argb = ThemeColorUtils.hsvToArgb(hue, saturation, brightness)
                                    setSlotHex(activeSlot, argb)
                                    hexInput = ThemeColorUtils.formatHex(argb)
                                    hexError = null
                                },
                                valueRange = 0f..1f,
                            )

                            Text(
                                text = "Brightness",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Slider(
                                value = brightness,
                                onValueChange = { newVal ->
                                    brightness = newVal
                                    val argb = ThemeColorUtils.hsvToArgb(hue, saturation, brightness)
                                    setSlotHex(activeSlot, argb)
                                    hexInput = ThemeColorUtils.formatHex(argb)
                                    hexError = null
                                },
                                valueRange = 0.05f..1f,
                            )
                        }

                        Button(
                            onClick = {
                                onSaveCustomPalette(draftCustomPalette)
                                customName = ""
                                showCustomBuilder = false
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("save_custom_palette_button"),
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Text("Save & Apply Custom Theme")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ThemeLivePreviewCard(
    palette: AppColorPalette,
    darkTheme: Boolean,
    currency: CurrencyOption,
) {
    val scheme = remember(palette, darkTheme) {
        ThemeColorUtils.buildMaterialColorScheme(palette, darkTheme)
    }
    val previewAmountText = remember(currency) {
        val sampleCents = if (currency.fractionDigits == 0) 125_000_00L else 124_800L
        MoneyFormatter.formatCents(sampleCents, currency)
    }
    Surface(
        color = scheme.background,
        shape = MaterialTheme.shapes.large,
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant,
                shape = MaterialTheme.shapes.large
            )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Preview • ${palette.name}",
                    style = MaterialTheme.typography.labelMedium,
                    color = scheme.onBackground
                )
                Surface(
                    color = scheme.secondaryContainer,
                    shape = CircleShape
                ) {
                    Text(
                        text = if (darkTheme) "Dark" else "Light",
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Surface(
                color = scheme.surface,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "MONTH SPEND",
                            style = MaterialTheme.typography.labelSmall,
                            color = scheme.onSurfaceVariant
                        )
                        Text(
                            text = previewAmountText,
                            style = MaterialTheme.typography.titleLarge,
                            color = scheme.onSurface
                        )
                        LinearProgressIndicator(
                            progress = { 0.64f },
                            color = scheme.primary,
                            trackColor = scheme.surfaceVariant,
                            strokeCap = StrokeCap.Round,
                            modifier = Modifier
                                .width(130.dp)
                                .height(6.dp)
                                .clip(CircleShape)
                        )
                    }
                    Surface(
                        color = scheme.primary,
                        shape = MaterialTheme.shapes.small
                    ) {
                        Text(
                            text = "+ Add",
                            style = MaterialTheme.typography.labelLarge,
                            color = scheme.onPrimary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PaletteChoiceCard(
    palette: AppColorPalette,
    selected: Boolean,
    lockCoinCost: Int? = null,
    onSelect: () -> Unit,
    onDelete: (() -> Unit)?,
) {
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = if (selected) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
            } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                shape = MaterialTheme.shapes.medium
            )
            .clickable(onClick = onSelect)
            .testTag("palette_${palette.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(modifier = Modifier.width(66.dp)) {
                    SwatchDot(color = Color(palette.previewBackgroundHex), modifier = Modifier.offset(x = 0.dp))
                    SwatchDot(color = Color(palette.previewSurfaceHex), modifier = Modifier.offset(x = 16.dp))
                    SwatchDot(color = Color(palette.primaryHex), modifier = Modifier.offset(x = 32.dp))
                    SwatchDot(color = Color(palette.secondaryHex), modifier = Modifier.offset(x = 46.dp))
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = palette.name,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = palette.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (onDelete != null) {
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("delete_custom_palette_${palette.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete ${palette.name}",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                if (lockCoinCost != null) {
                    Surface(
                        color = Color(0xFFFFF8E1),
                        shape = CircleShape,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = "Locked",
                                tint = Color(0xFFB45309),
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "$lockCoinCost",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color(0xFF92400E)
                            )
                        }
                    }
                } else if (selected) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "Selected palette",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SwatchDot(
    color: Color,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(22.dp)
            .clip(CircleShape)
            .background(color)
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f), CircleShape)
    )
}
