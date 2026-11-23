package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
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
}

class DataStoreUserSettingsStore(
    context: Context,
) : UserSettingsStore {
    private val dataStore = context.applicationContext.folioSettingsDataStore

    private fun keyForUser(userId: String) = stringPreferencesKey("primary_currency_$userId")
    private fun countryKeyForUser(userId: String) = stringPreferencesKey("residence_country_$userId")
    private fun syncedCalKey(userId: String, monthKey: String) =
        stringPreferencesKey("gcal_events_${userId}_$monthKey")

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
}

class InMemoryUserSettingsStore(
    initialCurrency: CurrencyOption? = null,
    initialResidenceCountry: String? = null,
    initialThemeSettings: AppThemeSettings = AppThemeSettings(),
) : UserSettingsStore {
    private val currencyState = MutableStateFlow(initialCurrency)
    private val countryState = MutableStateFlow(initialResidenceCountry)
    private val syncedCalendarEvents = MutableStateFlow<Map<String, List<CalendarHolidayEvent>>>(emptyMap())
    private val themeState = MutableStateFlow(initialThemeSettings)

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
}
