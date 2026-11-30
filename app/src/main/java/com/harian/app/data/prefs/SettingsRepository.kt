package com.harian.app.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.harian.app.core.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "harian_settings")

class SettingsRepository(private val context: Context) {
    companion object {
        val THEME = stringPreferencesKey("theme_mode")
        val USER_NAME = stringPreferencesKey("user_name")
        val TIME_24 = booleanPreferencesKey("time_24")
        val CURRENCY = stringPreferencesKey("currency")
        val LANGUAGE = stringPreferencesKey("language")
        val NOTIF_ENABLED = booleanPreferencesKey("notif_enabled")
        val SNOOZE_DEFAULT = stringPreferencesKey("snooze_default")
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val MUSIC_VOLUME = floatPreferencesKey("music_volume")
    }

    val themeMode: Flow<ThemeMode> = context.dataStore.data.map { prefs ->
        when (prefs[THEME]) {
            "LIGHT" -> ThemeMode.LIGHT
            "DARK" -> ThemeMode.DARK
            else -> ThemeMode.SYSTEM
        }
    }
    val userName: Flow<String> = context.dataStore.data.map { it[USER_NAME] ?: "Pengguna" }
    val is24Hour: Flow<Boolean> = context.dataStore.data.map { it[TIME_24] ?: true }
    val currency: Flow<String> = context.dataStore.data.map { it[CURRENCY] ?: "IDR" }
    val language: Flow<String> = context.dataStore.data.map { it[LANGUAGE] ?: "id" }
    val notificationsEnabled: Flow<Boolean> = context.dataStore.data.map { it[NOTIF_ENABLED] ?: true }
    val snoozeDefault: Flow<Int> = context.dataStore.data.map { it[SNOOZE_DEFAULT]?.toIntOrNull() ?: 5 }
    val onboardingDone: Flow<Boolean> = context.dataStore.data.map { it[ONBOARDING_DONE] ?: false }
    val musicVolume: Flow<Float> = context.dataStore.data.map { it[MUSIC_VOLUME] ?: 1f }

    suspend fun setTheme(mode: ThemeMode) {
        context.dataStore.edit { it[THEME] = mode.name }
    }
    suspend fun setUserName(name: String) {
        context.dataStore.edit { it[USER_NAME] = name }
    }
    suspend fun set24Hour(value: Boolean) {
        context.dataStore.edit { it[TIME_24] = value }
    }
    suspend fun setCurrency(value: String) {
        context.dataStore.edit { it[CURRENCY] = value }
    }
    suspend fun setLanguage(value: String) {
        context.dataStore.edit { it[LANGUAGE] = value }
    }
    suspend fun setNotificationsEnabled(value: Boolean) {
        context.dataStore.edit { it[NOTIF_ENABLED] = value }
    }
    suspend fun setSnoozeDefault(minutes: Int) {
        context.dataStore.edit { it[SNOOZE_DEFAULT] = minutes.toString() }
    }
    suspend fun setOnboardingDone(value: Boolean) {
        context.dataStore.edit { it[ONBOARDING_DONE] = value }
    }
    suspend fun setMusicVolume(value: Float) {
        context.dataStore.edit { it[MUSIC_VOLUME] = value }
    }
}
