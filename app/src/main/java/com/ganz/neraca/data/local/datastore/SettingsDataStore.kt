package com.ganz.neraca.data.local.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.ganz.neraca.domain.model.AppSettings
import com.ganz.neraca.domain.model.ThemeMode
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.neracaDataStore: DataStore<Preferences> by preferencesDataStore(name = "neraca_preferences")

@Singleton
class SettingsDataStore @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private object Keys {
        val USER_NAME = stringPreferencesKey("user_name")
        val CURRENCY_CODE = stringPreferencesKey("currency_code")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACTIVE_PERIOD_ID = stringPreferencesKey("active_period_id")
        val LAST_SPLASH_DATE = stringPreferencesKey("last_splash_date")
    }

    val settingsFlow: Flow<AppSettings> = context.neracaDataStore.data.map { prefs ->
        AppSettings(
            userName = prefs[Keys.USER_NAME] ?: "Pengguna NERACA",
            currencyCode = prefs[Keys.CURRENCY_CODE] ?: "IDR",
            themeMode = prefs[Keys.THEME_MODE]?.let {
                runCatching { ThemeMode.valueOf(it) }.getOrNull()
            } ?: ThemeMode.SYSTEM,
            activePeriodId = prefs[Keys.ACTIVE_PERIOD_ID],
            lastSplashDate = prefs[Keys.LAST_SPLASH_DATE]
        )
    }

    suspend fun getSettings(): AppSettings = settingsFlow.first()

    suspend fun updateUserName(name: String) {
        context.neracaDataStore.edit { it[Keys.USER_NAME] = name.trim().ifBlank { "Pengguna NERACA" } }
    }

    suspend fun updateCurrency(currencyCode: String) {
        context.neracaDataStore.edit { it[Keys.CURRENCY_CODE] = currencyCode }
    }

    suspend fun updateThemeMode(themeMode: ThemeMode) {
        context.neracaDataStore.edit { it[Keys.THEME_MODE] = themeMode.name }
    }

    suspend fun updateActivePeriodId(periodId: String?) {
        context.neracaDataStore.edit { prefs ->
            if (periodId == null) prefs.remove(Keys.ACTIVE_PERIOD_ID)
            else prefs[Keys.ACTIVE_PERIOD_ID] = periodId
        }
    }

    suspend fun updateLastSplashDate(isoDate: String) {
        context.neracaDataStore.edit { it[Keys.LAST_SPLASH_DATE] = isoDate }
    }

    suspend fun applyAll(settings: AppSettings) {
        context.neracaDataStore.edit { prefs ->
            prefs[Keys.USER_NAME] = settings.userName
            prefs[Keys.CURRENCY_CODE] = settings.currencyCode
            prefs[Keys.THEME_MODE] = settings.themeMode.name
            if (settings.activePeriodId != null) {
                prefs[Keys.ACTIVE_PERIOD_ID] = settings.activePeriodId
            } else {
                prefs.remove(Keys.ACTIVE_PERIOD_ID)
            }
            if (settings.lastSplashDate != null) {
                prefs[Keys.LAST_SPLASH_DATE] = settings.lastSplashDate
            }
        }
    }
}
