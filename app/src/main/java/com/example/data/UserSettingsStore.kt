package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

private val Context.folioSettingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "folio_user_settings"
)

interface UserSettingsStore {
    fun observePrimaryCurrency(userId: String): Flow<CurrencyOption?>
    suspend fun savePrimaryCurrency(userId: String, currency: CurrencyOption)
}

class DataStoreUserSettingsStore(
    context: Context,
) : UserSettingsStore {
    private val dataStore = context.applicationContext.folioSettingsDataStore

    private fun keyForUser(userId: String) = stringPreferencesKey("primary_currency_$userId")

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
}

class InMemoryUserSettingsStore(
    initialCurrency: CurrencyOption? = null,
) : UserSettingsStore {
    private val state = MutableStateFlow(initialCurrency)

    override fun observePrimaryCurrency(userId: String): Flow<CurrencyOption?> = state

    override suspend fun savePrimaryCurrency(userId: String, currency: CurrencyOption) {
        state.value = currency
    }
}
