package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Warm Editorial Ledger — Light Palette
val ParchmentBackground = Color(0xFFFAF8F4)
val CreamSurface = Color(0xFFFFFFFF)
val WarmPaperContainer = Color(0xFFF3EFE6)
val SoftStoneContainer = Color(0xFFEBE5D9)
val ForestEmerald = Color(0xFF14533C)
val ForestEmeraldLight = Color(0xFF1F6E50)
val ForestTintContainer = Color(0xFFD7EDE2)
val OnForestTint = Color(0xFF0A3022)
val MutedSage = Color(0xFF476457)
val WarmGold = Color(0xFFB47B1B)
val WarmGoldContainer = Color(0xFFF9EBD2)
val InkCharcoal = Color(0xFF1A1C19)
val SlateSecondary = Color(0xFF5A6058)
val LedgerOutline = Color(0xFFDAD4C7)
val LedgerOutlineVariant = Color(0xFFE8E3D7)

// Warm Editorial Ledger — Dark Palette
val ObsidianLedger = Color(0xFF111412)
val SlateSurface = Color(0xFF1A1F1C)
val SlateContainer = Color(0xFF232925)
val SlateContainerHigh = Color(0xFF2D3530)
val SageEmerald = Color(0xFF7BE0B2)
val OnSageEmerald = Color(0xFF073824)
val DeepEmeraldContainer = Color(0xFF1E513C)
val SoftMintContainer = Color(0xFFC2F5DC)
val WarmBone = Color(0xFFF2EFE9)
val MutedAsh = Color(0xFFB3B9B0)
val DarkLedgerOutline = Color(0xFF3A423C)
val DarkLedgerOutlineVariant = Color(0xFF29302B)

// Budget Status & Semantic Alert Tokens
val ApproachingAmberLight = Color(0xFFB45309)
val ApproachingAmberContainerLight = Color(0xFFFEF3C7)
val ApproachingAmberDark = Color(0xFFFBBF24)
val ApproachingAmberContainerDark = Color(0xFF452A08)

val ExceededTerracottaLight = Color(0xFFB91C1C)
val ExceededTerracottaContainerLight = Color(0xFFFEE2E2)
val ExceededTerracottaDark = Color(0xFFFCA5A5)
val ExceededTerracottaContainerDark = Color(0xFF4C1414)

val HealthyEmeraldLight = Color(0xFF15803D)
val HealthyEmeraldContainerLight = Color(0xFFDCFCE7)
val HealthyEmeraldDark = Color(0xFF6EE7B7)
val HealthyEmeraldContainerDark = Color(0xFF123C29)

// Category Accent Tokens (Light / Dark)
val CatGroceries = Color(0xFF2E7D32)
val CatDining = Color(0xFFD97706)
val CatTransport = Color(0xFF0284C7)
val CatUtilities = Color(0xFF4F46E5)
val CatEntertainment = Color(0xFF9333EA)
val CatShopping = Color(0xFFDB2777)
val CatHealth = Color(0xFFDC2626)
val CatHousing = Color(0xFF0F766E)
val CatSubscriptions = Color(0xFF2563EB)
val CatOther = Color(0xFF64748B)

@Immutable
data class FolioSemanticColors(
    val approaching: Color,
    val approachingContainer: Color,
    val onApproachingContainer: Color,
    val exceeded: Color,
    val exceededContainer: Color,
    val onExceededContainer: Color,
    val healthy: Color,
    val healthyContainer: Color,
    val onHealthyContainer: Color,
    val aiSparkle: Color,
    val aiSparkleContainer: Color,
)

val LightFolioSemanticColors = FolioSemanticColors(
    approaching = ApproachingAmberLight,
    approachingContainer = ApproachingAmberContainerLight,
    onApproachingContainer = Color(0xFF78350F),
    exceeded = ExceededTerracottaLight,
    exceededContainer = ExceededTerracottaContainerLight,
    onExceededContainer = Color(0xFF7F1D1D),
    healthy = HealthyEmeraldLight,
    healthyContainer = HealthyEmeraldContainerLight,
    onHealthyContainer = Color(0xFF14532D),
    aiSparkle = WarmGold,
    aiSparkleContainer = WarmGoldContainer,
)

val DarkFolioSemanticColors = FolioSemanticColors(
    approaching = ApproachingAmberDark,
    approachingContainer = ApproachingAmberContainerDark,
    onApproachingContainer = Color(0xFFFDE68A),
    exceeded = ExceededTerracottaDark,
    exceededContainer = ExceededTerracottaContainerDark,
    onExceededContainer = Color(0xFFFECACA),
    healthy = HealthyEmeraldDark,
    healthyContainer = HealthyEmeraldContainerDark,
    onHealthyContainer = Color(0xFFA7F3D0),
    aiSparkle = Color(0xFFFCD34D),
    aiSparkleContainer = Color(0xFF3E2E10),
)

val LocalFolioColors = staticCompositionLocalOf { LightFolioSemanticColors }
