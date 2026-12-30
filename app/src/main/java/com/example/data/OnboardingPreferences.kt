package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.AppThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.teuGostoDataStore by preferencesDataStore(name = "teu_gosto_prefs")

class OnboardingPreferences(private val context: Context) {
    private val onboardingDoneKey = booleanPreferencesKey("onboarding_done")
    private val soundEnabledKey = booleanPreferencesKey("sound_enabled")
    private val vibrationEnabledKey = booleanPreferencesKey("vibration_enabled")
    private val themeModeKey = stringPreferencesKey("theme_mode")

    val onboardingCompleted: Flow<Boolean> = context.teuGostoDataStore.data
        .map { prefs -> prefs[onboardingDoneKey] ?: false }

    val soundEnabled: Flow<Boolean> = context.teuGostoDataStore.data
        .map { prefs -> prefs[soundEnabledKey] ?: true }

    val vibrationEnabled: Flow<Boolean> = context.teuGostoDataStore.data
        .map { prefs -> prefs[vibrationEnabledKey] ?: true }

    val themeMode: Flow<AppThemeMode> = context.teuGostoDataStore.data
        .map { prefs -> AppThemeMode.fromKey(prefs[themeModeKey]) }

    suspend fun markOnboardingCompleted() {
        context.teuGostoDataStore.edit { prefs ->
            prefs[onboardingDoneKey] = true
        }
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.teuGostoDataStore.edit { prefs ->
            prefs[soundEnabledKey] = enabled
        }
    }

    suspend fun setVibrationEnabled(enabled: Boolean) {
        context.teuGostoDataStore.edit { prefs ->
            prefs[vibrationEnabledKey] = enabled
        }
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.teuGostoDataStore.edit { prefs ->
            prefs[themeModeKey] = mode.key
        }
    }
}
