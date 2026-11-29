package com.example.data

import com.example.ui.theme.BlogColorPalettes

object MonetizationDefaults {
    const val PRESET_THEME_COIN_COST = 10
    const val CUSTOM_THEME_BUILDER_COIN_COST = 15
    const val REWARDED_AD_COIN_REWARD = 5
    const val SUBSCRIPTION_BONUS_COINS = 25
    const val FREE_SAVINGS_GOAL_LIMIT = 2
    const val FREE_BUDGET_CATEGORY_LIMIT = 3
}

enum class SubscriptionPlan(
    val id: String,
    val label: String,
    val priceLabel: String,
    val durationLabel: String,
    val durationDays: Int,
    val badgeText: String? = null,
) {
    FREE(
        id = "free",
        label = "Free Plan",
        priceLabel = "$0",
        durationLabel = "Ad-supported coin unlocks",
        durationDays = 0,
        badgeText = null,
    ),
    SIX_MONTHS(
        id = "six_months",
        label = "6 Months Pass",
        priceLabel = "$0.99",
        durationLabel = "6 months access",
        durationDays = 180,
        badgeText = null,
    ),
    TWELVE_MONTHS(
        id = "twelve_months",
        label = "12 Months Pass",
        priceLabel = "$1.99",
        durationLabel = "12 months access",
        durationDays = 365,
        badgeText = "Best Value",
    );

    companion object {
        fun fromId(raw: String?): SubscriptionPlan =
            entries.firstOrNull { it.id.equals(raw?.trim(), ignoreCase = true) } ?: FREE
    }
}

enum class PremiumPerk(
    val id: String,
    val title: String,
    val description: String,
    val coinCost: Int,
    val featureArea: String,
) {
    UNLIMITED_SAVINGS_GOALS(
        id = "unlimited_savings_goals",
        title = "Unlimited Savings Goals",
        description = "Create more than 2 active savings targets (car, travel, emergency & more) in Ledger.",
        coinCost = 15,
        featureArea = "Ledger",
    ),
    UNLIMITED_BUDGET_CATEGORIES(
        id = "unlimited_budget_categories",
        title = "Unlimited Category Budgets",
        description = "Set monthly spending caps across all categories instead of the 3-category free cap.",
        coinCost = 15,
        featureArea = "Budgets",
    ),
    WORK_CALENDAR_PRO(
        id = "work_calendar_pro",
        title = "Holiday Sync & Travel Projection",
        description = "Sync country holidays & Poya days to Work calendar and view full monthly workday cost projections.",
        coinCost = 15,
        featureArea = "Work",
    );

    companion object {
        fun fromId(raw: String?): PremiumPerk? =
            entries.firstOrNull { it.id == raw?.trim() }
    }
}

data class UserMonetizationState(
    val displayNameOverride: String? = null,
    val profilePhotoPath: String? = null,
    val coinBalance: Int = 0,
    val unlockedPresetThemeIds: Set<String> = emptySet(),
    val customThemeBuilderUnlocked: Boolean = false,
    val unlockedPerks: Set<String> = emptySet(),
    val subscriptionPlan: SubscriptionPlan = SubscriptionPlan.FREE,
    val subscriptionExpiresAtMillis: Long = 0L,
) {
    fun isSubscriptionActive(nowMillis: Long = System.currentTimeMillis()): Boolean =
        subscriptionPlan != SubscriptionPlan.FREE &&
            (subscriptionExpiresAtMillis == 0L || subscriptionExpiresAtMillis > nowMillis)

    val isSubscribed: Boolean
        get() = isSubscriptionActive()

    fun isPaletteUnlocked(paletteId: String): Boolean =
        isSubscribed ||
            paletteId == BlogColorPalettes.FOLIO_EMERALD.id ||
            paletteId.startsWith("custom_") ||
            paletteId in unlockedPresetThemeIds

    val canUseCustomThemeBuilder: Boolean
        get() = isSubscribed || customThemeBuilderUnlocked

    fun isPerkUnlocked(perk: PremiumPerk): Boolean =
        isSubscribed || perk.id in unlockedPerks
}

sealed interface UnlockResult {
    data class Unlocked(
        val remainingCoins: Int,
        val alreadyUnlocked: Boolean = false,
    ) : UnlockResult

    data class InsufficientCoins(
        val requiredCoins: Int,
        val currentCoins: Int,
    ) : UnlockResult
}
