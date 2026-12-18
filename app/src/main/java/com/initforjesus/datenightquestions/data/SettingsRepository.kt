package com.initforjesus.datenightquestions.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class ThemeMode { System, Light, Dark }

/** When an answered question can come up again. */
enum class RepeatRule(val days: Int?) {
    AfterAllUsed(null),
    After30Days(30),
    After90Days(90),
    AfterOneYear(365),
}

data class AppSettings(
    val repeatRule: RepeatRule = RepeatRule.AfterAllUsed,
    val fewerSkipped: Boolean = true,
    val themeMode: ThemeMode = ThemeMode.System,
    val wallpaperColors: Boolean = true,
) {
    val pickRules: PickRules get() = PickRules(repeatRule.days, fewerSkipped)
}

class SettingsRepository(private val dataStore: DataStore<Preferences>) {

    val settings: Flow<AppSettings> = dataStore.data.map { prefs ->
        val defaults = AppSettings()
        AppSettings(
            repeatRule = prefs[REPEAT_RULE].toEnum(defaults.repeatRule),
            fewerSkipped = prefs[FEWER_SKIPPED] ?: defaults.fewerSkipped,
            themeMode = prefs[THEME_MODE].toEnum(defaults.themeMode),
            wallpaperColors = prefs[WALLPAPER_COLORS] ?: defaults.wallpaperColors,
        )
    }

    suspend fun setRepeatRule(rule: RepeatRule) = dataStore.edit { it[REPEAT_RULE] = rule.name }
    suspend fun setFewerSkipped(on: Boolean) = dataStore.edit { it[FEWER_SKIPPED] = on }
    suspend fun setThemeMode(mode: ThemeMode) = dataStore.edit { it[THEME_MODE] = mode.name }
    suspend fun setWallpaperColors(on: Boolean) = dataStore.edit { it[WALLPAPER_COLORS] = on }

    private companion object {
        val REPEAT_RULE = stringPreferencesKey("repeat_rule")
        val FEWER_SKIPPED = booleanPreferencesKey("fewer_skipped")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val WALLPAPER_COLORS = booleanPreferencesKey("wallpaper_colors")
    }
}

private inline fun <reified T : Enum<T>> String?.toEnum(default: T): T =
    enumValues<T>().firstOrNull { it.name == this } ?: default
