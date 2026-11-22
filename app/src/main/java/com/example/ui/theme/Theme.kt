package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = ForestEmerald,
    onPrimary = Color.White,
    primaryContainer = ForestTintContainer,
    onPrimaryContainer = OnForestTint,
    secondary = MutedSage,
    onSecondary = Color.White,
    secondaryContainer = WarmPaperContainer,
    onSecondaryContainer = InkCharcoal,
    tertiary = WarmGold,
    onTertiary = Color.White,
    tertiaryContainer = WarmGoldContainer,
    onTertiaryContainer = Color(0xFF422900),
    background = ParchmentBackground,
    onBackground = InkCharcoal,
    surface = CreamSurface,
    onSurface = InkCharcoal,
    surfaceVariant = WarmPaperContainer,
    onSurfaceVariant = SlateSecondary,
    surfaceContainerLowest = CreamSurface,
    surfaceContainerLow = ParchmentBackground,
    surfaceContainer = WarmPaperContainer,
    surfaceContainerHigh = SoftStoneContainer,
    outline = LedgerOutline,
    outlineVariant = LedgerOutlineVariant,
    error = ExceededTerracottaLight,
    onError = Color.White,
    errorContainer = ExceededTerracottaContainerLight,
    onErrorContainer = Color(0xFF7F1D1D),
)

private val DarkColorScheme = darkColorScheme(
    primary = SageEmerald,
    onPrimary = OnSageEmerald,
    primaryContainer = DeepEmeraldContainer,
    onPrimaryContainer = SoftMintContainer,
    secondary = Color(0xFFA7B8AE),
    onSecondary = Color(0xFF1A2A22),
    secondaryContainer = SlateContainer,
    onSecondaryContainer = WarmBone,
    tertiary = Color(0xFFFCD34D),
    onTertiary = Color(0xFF3A2800),
    tertiaryContainer = Color(0xFF4A3509),
    onTertiaryContainer = Color(0xFFFDE68A),
    background = ObsidianLedger,
    onBackground = WarmBone,
    surface = SlateSurface,
    onSurface = WarmBone,
    surfaceVariant = SlateContainer,
    onSurfaceVariant = MutedAsh,
    surfaceContainerLowest = ObsidianLedger,
    surfaceContainerLow = SlateSurface,
    surfaceContainer = SlateContainer,
    surfaceContainerHigh = SlateContainerHigh,
    outline = DarkLedgerOutline,
    outlineVariant = DarkLedgerOutlineVariant,
    error = ExceededTerracottaDark,
    onError = Color(0xFF4C1414),
    errorContainer = ExceededTerracottaContainerDark,
    onErrorContainer = Color(0xFFFECACA),
)

val FolioShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun FolioTheme(
    themeSettings: AppThemeSettings = AppThemeSettings(),
    content: @Composable () -> Unit,
) {
    val darkTheme = when (themeSettings.themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val palette = themeSettings.activePalette
    val colorScheme = if (palette.id == BlogColorPalettes.FOLIO_EMERALD.id) {
        if (darkTheme) DarkColorScheme else LightColorScheme
    } else {
        ThemeColorUtils.buildMaterialColorScheme(palette, darkTheme)
    }
    val baseSemantic = if (darkTheme) DarkFolioSemanticColors else LightFolioSemanticColors
    val semanticColors = if (palette.id == BlogColorPalettes.FOLIO_EMERALD.id) {
        baseSemantic
    } else {
        baseSemantic.copy(
            aiSparkle = colorScheme.secondary,
            aiSparkleContainer = colorScheme.secondaryContainer,
        )
    }

    CompositionLocalProvider(LocalFolioColors provides semanticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = FolioTypography,
            shapes = FolioShapes,
            content = content,
        )
    }
}
