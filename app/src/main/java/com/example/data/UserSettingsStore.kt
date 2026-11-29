package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.AppColorPalette
import com.example.ui.theme.AppThemeSettings
import com.example.ui.theme.BlogColorPalettes
import com.example.ui.theme.ThemeColorUtils
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

private val Context.folioSettingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "folio_user_settings"
)

interface UserSettingsStore {
    fun observePrimaryCurrency(userId: String): Flow<CurrencyOption?>
    suspend fun savePrimaryCurrency(userId: String, currency: CurrencyOption)

    fun observeResidenceCountry(userId: String): Flow<String?>
    suspend fun saveResidenceCountry(userId: String, countryCode: String)

    fun observeSyncedCalendarEvents(userId: String, monthKey: String): Flow<List<CalendarHolidayEvent>>
    suspend fun saveSyncedCalendarEvents(userId: String, monthKey: String, events: List<CalendarHolidayEvent>)

    fun observeThemeSettings(): Flow<AppThemeSettings>
    suspend fun saveThemeMode(mode: ThemeMode)
    suspend fun selectPalette(palette: AppColorPalette, switchModeToRecommended: Boolean = true)
    suspend fun saveCustomPalette(palette: AppColorPalette, switchModeToRecommended: Boolean = true)
    suspend fun deleteCustomPalette(paletteId: String)

    fun observeMonetizationState(userId: String): Flow<UserMonetizationState>
    suspend fun saveProfileDisplayName(userId: String, name: String)
    suspend fun saveProfilePhotoPath(userId: String, path: String?)
    suspend fun addCoins(userId: String, amount: Int): Int
    suspend fun setCoins(userId: String, amount: Int)
    suspend fun unlockPresetThemeWithCoins(
        userId: String,
        paletteId: String,
        cost: Int = MonetizationDefaults.PRESET_THEME_COIN_COST,
    ): UnlockResult
    suspend fun unlockCustomThemeBuilderWithCoins(
        userId: String,
        cost: Int = MonetizationDefaults.CUSTOM_THEME_BUILDER_COIN_COST,
    ): UnlockResult
    suspend fun unlockPerkWithCoins(userId: String, perk: PremiumPerk): UnlockResult
    suspend fun activateSubscription(
        userId: String,
        plan: SubscriptionPlan,
        nowMillis: Long = System.currentTimeMillis(),
    )
    suspend fun resetMonetizationTestState(userId: String)
}

class DataStoreUserSettingsStore(
    context: Context,
) : UserSettingsStore {
    private val dataStore = context.applicationContext.folioSettingsDataStore

    private fun keyForUser(userId: String) = stringPreferencesKey("primary_currency_$userId")
    private fun countryKeyForUser(userId: String) = stringPreferencesKey("residence_country_$userId")
    private fun syncedCalKey(userId: String, monthKey: String) =
        stringPreferencesKey("gcal_events_${userId}_$monthKey")

    private fun displayNameKey(userId: String) = stringPreferencesKey("profile_display_name_$userId")
    private fun photoPathKey(userId: String) = stringPreferencesKey("profile_photo_path_$userId")
    private fun coinBalanceKey(userId: String) = intPreferencesKey("coin_balance_$userId")
    private fun unlockedThemesKey(userId: String) = stringPreferencesKey("unlocked_themes_$userId")
    private fun customBuilderUnlockedKey(userId: String) = booleanPreferencesKey("custom_builder_unlocked_$userId")
    private fun unlockedPerksKey(userId: String) = stringPreferencesKey("unlocked_perks_$userId")
    private fun subscriptionPlanKey(userId: String) = stringPreferencesKey("subscription_plan_$userId")
    private fun subscriptionExpiresKey(userId: String) = longPreferencesKey("subscription_expires_$userId")

    private val themeModeKey = stringPreferencesKey("app_theme_mode")
    private val selectedPaletteKey = stringPreferencesKey("app_selected_palette_id")
    private val customPalettesKey = stringPreferencesKey("app_custom_palettes_json")

    override fun observePrimaryCurrency(userId: String): Flow<CurrencyOption?> {
        val key = keyForUser(userId)
        return dataStore.data.map { prefs ->
            prefs[key]?.let { CurrencyOption.fromCode(it) }
        }
    }

    override suspend fun savePrimaryCurrency(userId: String, currency: CurrencyOption) {
        val key = keyForUser(userId)
        dataStore.edit { prefs ->
            prefs[key] = currency.code
        }
    }

    override fun observeResidenceCountry(userId: String): Flow<String?> {
        val key = countryKeyForUser(userId)
        return dataStore.data.map { prefs ->
            prefs[key]?.takeIf { it.length == 2 }
        }
    }

    override suspend fun saveResidenceCountry(userId: String, countryCode: String) {
        val clean = countryCode.trim().uppercase()
        if (clean.length != 2) return
        val key = countryKeyForUser(userId)
        dataStore.edit { prefs ->
            prefs[key] = clean
        }
    }

    override fun observeSyncedCalendarEvents(userId: String, monthKey: String): Flow<List<CalendarHolidayEvent>> {
        val key = syncedCalKey(userId, monthKey)
        return dataStore.data.map { prefs ->
            CalendarEventStorageCodec.decode(prefs[key])
        }
    }

    override suspend fun saveSyncedCalendarEvents(
        userId: String,
        monthKey: String,
        events: List<CalendarHolidayEvent>,
    ) {
        val key = syncedCalKey(userId, monthKey)
        dataStore.edit { prefs ->
            if (events.isEmpty()) {
                prefs.remove(key)
            } else {
                prefs[key] = CalendarEventStorageCodec.encode(events)
            }
        }
    }

    override fun observeThemeSettings(): Flow<AppThemeSettings> {
        return dataStore.data.map { prefs ->
            val mode = ThemeMode.fromName(prefs[themeModeKey])
            val customList = ThemeColorUtils.deserializeCustomPalettes(prefs[customPalettesKey])
            val selectedId = prefs[selectedPaletteKey] ?: BlogColorPalettes.FOLIO_EMERALD.id
            AppThemeSettings(
                themeMode = mode,
                selectedPaletteId = selectedId,
                customPalettes = customList,
            )
        }
    }

    override suspend fun saveThemeMode(mode: ThemeMode) {
        dataStore.edit { prefs ->
            prefs[themeModeKey] = mode.name
        }
    }

    override suspend fun selectPalette(palette: AppColorPalette, switchModeToRecommended: Boolean) {
        dataStore.edit { prefs ->
            prefs[selectedPaletteKey] = palette.id
            if (switchModeToRecommended && palette.preferredDarkMode != null) {
                prefs[themeModeKey] = if (palette.preferredDarkMode) ThemeMode.DARK.name else ThemeMode.LIGHT.name
            }
        }
    }

    override suspend fun saveCustomPalette(palette: AppColorPalette, switchModeToRecommended: Boolean) {
        dataStore.edit { prefs ->
            val current = ThemeColorUtils.deserializeCustomPalettes(prefs[customPalettesKey]).toMutableList()
            val existingIdx = current.indexOfFirst { it.id == palette.id }
            if (existingIdx >= 0) {
                current[existingIdx] = palette
            } else {
                current.add(0, palette)
            }
            prefs[customPalettesKey] = ThemeColorUtils.serializeCustomPalettes(current)
            prefs[selectedPaletteKey] = palette.id
            if (switchModeToRecommended && palette.preferredDarkMode != null) {
                prefs[themeModeKey] = if (palette.preferredDarkMode) ThemeMode.DARK.name else ThemeMode.LIGHT.name
            }
        }
    }

    override suspend fun deleteCustomPalette(paletteId: String) {
        dataStore.edit { prefs ->
            val current = ThemeColorUtils.deserializeCustomPalettes(prefs[customPalettesKey])
            val updated = current.filterNot { it.id == paletteId }
            prefs[customPalettesKey] = ThemeColorUtils.serializeCustomPalettes(updated)
            if (prefs[selectedPaletteKey] == paletteId) {
                prefs[selectedPaletteKey] = BlogColorPalettes.FOLIO_EMERALD.id
            }
        }
    }

    override fun observeMonetizationState(userId: String): Flow<UserMonetizationState> {
        val nameKey = displayNameKey(userId)
        val photoKey = photoPathKey(userId)
        val coinsKey = coinBalanceKey(userId)
        val themesKey = unlockedThemesKey(userId)
        val builderKey = customBuilderUnlockedKey(userId)
        val perksKey = unlockedPerksKey(userId)
        val planKey = subscriptionPlanKey(userId)
        val expiresKey = subscriptionExpiresKey(userId)

        return dataStore.data.map { prefs ->
            UserMonetizationState(
                displayNameOverride = prefs[nameKey]?.takeIf { it.isNotBlank() },
                profilePhotoPath = prefs[photoKey]?.takeIf { it.isNotBlank() },
                coinBalance = (prefs[coinsKey] ?: 0).coerceAtLeast(0),
                unlockedPresetThemeIds = decodeIdSet(prefs[themesKey]),
                customThemeBuilderUnlocked = prefs[builderKey] ?: false,
                unlockedPerks = decodeIdSet(prefs[perksKey]),
                subscriptionPlan = SubscriptionPlan.fromId(prefs[planKey]),
                subscriptionExpiresAtMillis = prefs[expiresKey] ?: 0L,
            )
        }
    }

    override suspend fun saveProfileDisplayName(userId: String, name: String) {
        val clean = name.trim().take(48)
        val key = displayNameKey(userId)
        dataStore.edit { prefs ->
            if (clean.isEmpty()) prefs.remove(key) else prefs[key] = clean
        }
    }

    override suspend fun saveProfilePhotoPath(userId: String, path: String?) {
        val key = photoPathKey(userId)
        dataStore.edit { prefs ->
            if (path.isNullOrBlank()) prefs.remove(key) else prefs[key] = path
        }
    }

    override suspend fun addCoins(userId: String, amount: Int): Int {
        if (amount <= 0) return 0
        val key = coinBalanceKey(userId)
        var next = 0
        dataStore.edit { prefs ->
            val current = (prefs[key] ?: 0).coerceAtLeast(0)
            next = (current + amount).coerceAtMost(999_999)
            prefs[key] = next
        }
        return next
    }

    override suspend fun setCoins(userId: String, amount: Int) {
        val key = coinBalanceKey(userId)
        dataStore.edit { prefs ->
            prefs[key] = amount.coerceIn(0, 999_999)
        }
    }

    override suspend fun unlockPresetThemeWithCoins(
        userId: String,
        paletteId: String,
        cost: Int,
    ): UnlockResult {
        val coinsKey = coinBalanceKey(userId)
        val themesKey = unlockedThemesKey(userId)
        val planKey = subscriptionPlanKey(userId)
        val expiresKey = subscriptionExpiresKey(userId)
        var result: UnlockResult = UnlockResult.InsufficientCoins(cost, 0)

        dataStore.edit { prefs ->
            val currentCoins = (prefs[coinsKey] ?: 0).coerceAtLeast(0)
            val unlocked = decodeIdSet(prefs[themesKey]).toMutableSet()
            val plan = SubscriptionPlan.fromId(prefs[planKey])
            val expires = prefs[expiresKey] ?: 0L
            val subscribed = plan != SubscriptionPlan.FREE && (expires == 0L || expires > System.currentTimeMillis())

            if (subscribed || paletteId == BlogColorPalettes.FOLIO_EMERALD.id || paletteId in unlocked) {
                result = UnlockResult.Unlocked(remainingCoins = currentCoins, alreadyUnlocked = true)
                return@edit
            }
            if (currentCoins < cost) {
                result = UnlockResult.InsufficientCoins(requiredCoins = cost, currentCoins = currentCoins)
                return@edit
            }
            val remaining = currentCoins - cost
            unlocked.add(paletteId)
            prefs[coinsKey] = remaining
            prefs[themesKey] = unlocked.joinToString(",")
            result = UnlockResult.Unlocked(remainingCoins = remaining, alreadyUnlocked = false)
        }
        return result
    }

    override suspend fun unlockCustomThemeBuilderWithCoins(userId: String, cost: Int): UnlockResult {
        val coinsKey = coinBalanceKey(userId)
        val builderKey = customBuilderUnlockedKey(userId)
        val planKey = subscriptionPlanKey(userId)
        val expiresKey = subscriptionExpiresKey(userId)
        var result: UnlockResult = UnlockResult.InsufficientCoins(cost, 0)

        dataStore.edit { prefs ->
            val currentCoins = (prefs[coinsKey] ?: 0).coerceAtLeast(0)
            val already = prefs[builderKey] ?: false
            val plan = SubscriptionPlan.fromId(prefs[planKey])
            val expires = prefs[expiresKey] ?: 0L
            val subscribed = plan != SubscriptionPlan.FREE && (expires == 0L || expires > System.currentTimeMillis())

            if (subscribed || already) {
                result = UnlockResult.Unlocked(remainingCoins = currentCoins, alreadyUnlocked = true)
                return@edit
            }
            if (currentCoins < cost) {
                result = UnlockResult.InsufficientCoins(requiredCoins = cost, currentCoins = currentCoins)
                return@edit
            }
            val remaining = currentCoins - cost
            prefs[coinsKey] = remaining
            prefs[builderKey] = true
            result = UnlockResult.Unlocked(remainingCoins = remaining, alreadyUnlocked = false)
        }
        return result
    }

    override suspend fun unlockPerkWithCoins(userId: String, perk: PremiumPerk): UnlockResult {
        val coinsKey = coinBalanceKey(userId)
        val perksKey = unlockedPerksKey(userId)
        val planKey = subscriptionPlanKey(userId)
        val expiresKey = subscriptionExpiresKey(userId)
        var result: UnlockResult = UnlockResult.InsufficientCoins(perk.coinCost, 0)

        dataStore.edit { prefs ->
            val currentCoins = (prefs[coinsKey] ?: 0).coerceAtLeast(0)
            val unlocked = decodeIdSet(prefs[perksKey]).toMutableSet()
            val plan = SubscriptionPlan.fromId(prefs[planKey])
            val expires = prefs[expiresKey] ?: 0L
            val subscribed = plan != SubscriptionPlan.FREE && (expires == 0L || expires > System.currentTimeMillis())

            if (subscribed || perk.id in unlocked) {
                result = UnlockResult.Unlocked(remainingCoins = currentCoins, alreadyUnlocked = true)
                return@edit
            }
            if (currentCoins < perk.coinCost) {
                result = UnlockResult.InsufficientCoins(requiredCoins = perk.coinCost, currentCoins = currentCoins)
                return@edit
            }
            val remaining = currentCoins - perk.coinCost
            unlocked.add(perk.id)
            prefs[coinsKey] = remaining
            prefs[perksKey] = unlocked.joinToString(",")
            result = UnlockResult.Unlocked(remainingCoins = remaining, alreadyUnlocked = false)
        }
        return result
    }

    override suspend fun activateSubscription(
        userId: String,
        plan: SubscriptionPlan,
        nowMillis: Long,
    ) {
        val planKey = subscriptionPlanKey(userId)
        val expiresKey = subscriptionExpiresKey(userId)
        val coinsKey = coinBalanceKey(userId)

        dataStore.edit { prefs ->
            val previousPlan = SubscriptionPlan.fromId(prefs[planKey])
            prefs[planKey] = plan.id
            if (plan == SubscriptionPlan.FREE) {
                prefs[expiresKey] = 0L
            } else {
                val durationMillis = plan.durationDays.toLong() * 86_400_000L
                prefs[expiresKey] = nowMillis + durationMillis
                if (previousPlan == SubscriptionPlan.FREE) {
                    val currentCoins = (prefs[coinsKey] ?: 0).coerceAtLeast(0)
                    prefs[coinsKey] = currentCoins + MonetizationDefaults.SUBSCRIPTION_BONUS_COINS
                }
            }
        }
    }

    override suspend fun resetMonetizationTestState(userId: String) {
        dataStore.edit { prefs ->
            prefs[coinBalanceKey(userId)] = 0
            prefs.remove(unlockedThemesKey(userId))
            prefs[customBuilderUnlockedKey(userId)] = false
            prefs.remove(unlockedPerksKey(userId))
            prefs[subscriptionPlanKey(userId)] = SubscriptionPlan.FREE.id
            prefs[subscriptionExpiresKey(userId)] = 0L
            prefs[selectedPaletteKey] = BlogColorPalettes.FOLIO_EMERALD.id
        }
    }

    private fun decodeIdSet(raw: String?): Set<String> =
        raw?.split(',')
            ?.map { it.trim() }
            ?.filter { it.isNotEmpty() }
            ?.toSet()
            ?: emptySet()
}

class InMemoryUserSettingsStore(
    initialCurrency: CurrencyOption? = null,
    initialResidenceCountry: String? = null,
    initialThemeSettings: AppThemeSettings = AppThemeSettings(),
    initialMonetizationState: UserMonetizationState = UserMonetizationState(),
) : UserSettingsStore {
    private val currencyState = MutableStateFlow(initialCurrency)
    private val countryState = MutableStateFlow(initialResidenceCountry)
    private val syncedCalendarEvents = MutableStateFlow<Map<String, List<CalendarHolidayEvent>>>(emptyMap())
    private val themeState = MutableStateFlow(initialThemeSettings)
    private val monetizationState = MutableStateFlow(initialMonetizationState)

    override fun observePrimaryCurrency(userId: String): Flow<CurrencyOption?> = currencyState

    override suspend fun savePrimaryCurrency(userId: String, currency: CurrencyOption) {
        currencyState.value = currency
    }

    override fun observeResidenceCountry(userId: String): Flow<String?> = countryState

    override suspend fun saveResidenceCountry(userId: String, countryCode: String) {
        countryState.value = countryCode.trim().uppercase()
    }

    override fun observeSyncedCalendarEvents(userId: String, monthKey: String): Flow<List<CalendarHolidayEvent>> {
        return syncedCalendarEvents.map { it[monthKey].orEmpty() }
    }

    override suspend fun saveSyncedCalendarEvents(
        userId: String,
        monthKey: String,
        events: List<CalendarHolidayEvent>,
    ) {
        syncedCalendarEvents.value = syncedCalendarEvents.value + (monthKey to events)
    }

    override fun observeThemeSettings(): Flow<AppThemeSettings> = themeState

    override suspend fun saveThemeMode(mode: ThemeMode) {
        themeState.value = themeState.value.copy(themeMode = mode)
    }

    override suspend fun selectPalette(palette: AppColorPalette, switchModeToRecommended: Boolean) {
        val nextMode = if (switchModeToRecommended && palette.preferredDarkMode != null) {
            if (palette.preferredDarkMode) ThemeMode.DARK else ThemeMode.LIGHT
        } else {
            themeState.value.themeMode
        }
        themeState.value = themeState.value.copy(
            selectedPaletteId = palette.id,
            themeMode = nextMode,
        )
    }

    override suspend fun saveCustomPalette(palette: AppColorPalette, switchModeToRecommended: Boolean) {
        val updated = listOf(palette) + themeState.value.customPalettes.filterNot { it.id == palette.id }
        val nextMode = if (switchModeToRecommended && palette.preferredDarkMode != null) {
            if (palette.preferredDarkMode) ThemeMode.DARK else ThemeMode.LIGHT
        } else {
            themeState.value.themeMode
        }
        themeState.value = themeState.value.copy(
            customPalettes = updated,
            selectedPaletteId = palette.id,
            themeMode = nextMode,
        )
    }

    override suspend fun deleteCustomPalette(paletteId: String) {
        val updated = themeState.value.customPalettes.filterNot { it.id == paletteId }
        val nextId = if (themeState.value.selectedPaletteId == paletteId) {
            BlogColorPalettes.FOLIO_EMERALD.id
        } else {
            themeState.value.selectedPaletteId
        }
        themeState.value = themeState.value.copy(
            customPalettes = updated,
            selectedPaletteId = nextId,
        )
    }

    override fun observeMonetizationState(userId: String): Flow<UserMonetizationState> = monetizationState

    override suspend fun saveProfileDisplayName(userId: String, name: String) {
        val clean = name.trim().take(48).ifEmpty { null }
        monetizationState.value = monetizationState.value.copy(displayNameOverride = clean)
    }

    override suspend fun saveProfilePhotoPath(userId: String, path: String?) {
        monetizationState.value = monetizationState.value.copy(profilePhotoPath = path?.takeIf { it.isNotBlank() })
    }

    override suspend fun addCoins(userId: String, amount: Int): Int {
        if (amount <= 0) return monetizationState.value.coinBalance
        val next = (monetizationState.value.coinBalance + amount).coerceAtMost(999_999)
        monetizationState.value = monetizationState.value.copy(coinBalance = next)
        return next
    }

    override suspend fun setCoins(userId: String, amount: Int) {
        monetizationState.value = monetizationState.value.copy(coinBalance = amount.coerceIn(0, 999_999))
    }

    override suspend fun unlockPresetThemeWithCoins(
        userId: String,
        paletteId: String,
        cost: Int,
    ): UnlockResult {
        val current = monetizationState.value
        if (current.isPaletteUnlocked(paletteId)) {
            return UnlockResult.Unlocked(current.coinBalance, alreadyUnlocked = true)
        }
        if (current.coinBalance < cost) {
            return UnlockResult.InsufficientCoins(cost, current.coinBalance)
        }
        val remaining = current.coinBalance - cost
        monetizationState.value = current.copy(
            coinBalance = remaining,
            unlockedPresetThemeIds = current.unlockedPresetThemeIds + paletteId,
        )
        return UnlockResult.Unlocked(remaining, alreadyUnlocked = false)
    }

    override suspend fun unlockCustomThemeBuilderWithCoins(userId: String, cost: Int): UnlockResult {
        val current = monetizationState.value
        if (current.canUseCustomThemeBuilder) {
            return UnlockResult.Unlocked(current.coinBalance, alreadyUnlocked = true)
        }
        if (current.coinBalance < cost) {
            return UnlockResult.InsufficientCoins(cost, current.coinBalance)
        }
        val remaining = current.coinBalance - cost
        monetizationState.value = current.copy(
            coinBalance = remaining,
            customThemeBuilderUnlocked = true,
        )
        return UnlockResult.Unlocked(remaining, alreadyUnlocked = false)
    }

    override suspend fun unlockPerkWithCoins(userId: String, perk: PremiumPerk): UnlockResult {
        val current = monetizationState.value
        if (current.isPerkUnlocked(perk)) {
            return UnlockResult.Unlocked(current.coinBalance, alreadyUnlocked = true)
        }
        if (current.coinBalance < perk.coinCost) {
            return UnlockResult.InsufficientCoins(perk.coinCost, current.coinBalance)
        }
        val remaining = current.coinBalance - perk.coinCost
        monetizationState.value = current.copy(
            coinBalance = remaining,
            unlockedPerks = current.unlockedPerks + perk.id,
        )
        return UnlockResult.Unlocked(remaining, alreadyUnlocked = false)
    }

    override suspend fun activateSubscription(userId: String, plan: SubscriptionPlan, nowMillis: Long) {
        val current = monetizationState.value
        val wasFree = current.subscriptionPlan == SubscriptionPlan.FREE
        val expiresAt = if (plan == SubscriptionPlan.FREE) 0L else nowMillis + plan.durationDays.toLong() * 86_400_000L
        val bonus = if (wasFree && plan != SubscriptionPlan.FREE) MonetizationDefaults.SUBSCRIPTION_BONUS_COINS else 0
        monetizationState.value = current.copy(
            subscriptionPlan = plan,
            subscriptionExpiresAtMillis = expiresAt,
            coinBalance = current.coinBalance + bonus,
        )
    }

    override suspend fun resetMonetizationTestState(userId: String) {
        val current = monetizationState.value
        monetizationState.value = current.copy(
            coinBalance = 0,
            unlockedPresetThemeIds = emptySet(),
            customThemeBuilderUnlocked = false,
            unlockedPerks = emptySet(),
            subscriptionPlan = SubscriptionPlan.FREE,
            subscriptionExpiresAtMillis = 0L,
        )
        themeState.value = themeState.value.copy(selectedPaletteId = BlogColorPalettes.FOLIO_EMERALD.id)
    }
}
