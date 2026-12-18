package com.initforjesus.datenightquestions.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import java.time.DayOfWeek
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** A weekly date-night reminder. */
data class ReminderSettings(
    val enabled: Boolean = false,
    val day: DayOfWeek = DayOfWeek.FRIDAY,
    /** Minutes after midnight, local time. */
    val minuteOfDay: Int = 19 * 60,
)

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
    val hiddenCategories: Set<String> = emptySet(),
    val favoritesOnly: Boolean = false,
    val reminder: ReminderSettings = ReminderSettings(),
    /** True once the user has swiped a question card, so the swipe hints can stop. */
    val hasSwiped: Boolean = false,
) {
    val pickRules: PickRules get() = PickRules(repeatRule.days, fewerSkipped)
    val filter: QuestionFilter get() = QuestionFilter(hiddenCategories, favoritesOnly)
}

class SettingsRepository(private val dataStore: DataStore<Preferences>) {

    val settings: Flow<AppSettings> = dataStore.data.map { prefs ->
        val defaults = AppSettings()
        AppSettings(
            repeatRule = prefs[REPEAT_RULE].toEnum(defaults.repeatRule),
            fewerSkipped = prefs[FEWER_SKIPPED] ?: defaults.fewerSkipped,
            themeMode = prefs[THEME_MODE].toEnum(defaults.themeMode),
            wallpaperColors = prefs[WALLPAPER_COLORS] ?: defaults.wallpaperColors,
            hiddenCategories = prefs[HIDDEN_CATEGORIES] ?: defaults.hiddenCategories,
            favoritesOnly = prefs[FAVORITES_ONLY] ?: defaults.favoritesOnly,
            reminder = ReminderSettings(
                enabled = prefs[REMINDER_ENABLED] ?: defaults.reminder.enabled,
                day = prefs[REMINDER_DAY].toEnum(defaults.reminder.day),
                minuteOfDay = prefs[REMINDER_MINUTE] ?: defaults.reminder.minuteOfDay,
            ),
            hasSwiped = prefs[HAS_SWIPED] ?: defaults.hasSwiped,
        )
    }

    suspend fun setRepeatRule(rule: RepeatRule) = dataStore.edit { it[REPEAT_RULE] = rule.name }
    suspend fun setFewerSkipped(on: Boolean) = dataStore.edit { it[FEWER_SKIPPED] = on }
    suspend fun setThemeMode(mode: ThemeMode) = dataStore.edit { it[THEME_MODE] = mode.name }
    suspend fun setWallpaperColors(on: Boolean) = dataStore.edit { it[WALLPAPER_COLORS] = on }
    suspend fun setFavoritesOnly(on: Boolean) = dataStore.edit { it[FAVORITES_ONLY] = on }
    suspend fun setHasSwiped() = dataStore.edit { it[HAS_SWIPED] = true }

    suspend fun setReminderEnabled(on: Boolean) = dataStore.edit { it[REMINDER_ENABLED] = on }
    suspend fun setReminderDay(day: DayOfWeek) = dataStore.edit { it[REMINDER_DAY] = day.name }
    suspend fun setReminderMinute(minuteOfDay: Int) = dataStore.edit {
        it[REMINDER_MINUTE] = minuteOfDay.coerceIn(0, 24 * 60 - 1)
    }

    /** Turns one category on or off for drawing questions. */
    suspend fun setCategoryShown(category: String, shown: Boolean) = dataStore.edit {
        val hidden = it[HIDDEN_CATEGORIES].orEmpty()
        it[HIDDEN_CATEGORIES] = if (shown) hidden - category else hidden + category
    }

    private companion object {
        val REPEAT_RULE = stringPreferencesKey("repeat_rule")
        val FEWER_SKIPPED = booleanPreferencesKey("fewer_skipped")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val WALLPAPER_COLORS = booleanPreferencesKey("wallpaper_colors")
        val HIDDEN_CATEGORIES = stringSetPreferencesKey("hidden_categories")
        val FAVORITES_ONLY = booleanPreferencesKey("favorites_only")
        val REMINDER_ENABLED = booleanPreferencesKey("reminder_enabled")
        val REMINDER_DAY = stringPreferencesKey("reminder_day")
        val REMINDER_MINUTE = intPreferencesKey("reminder_minute")
        val HAS_SWIPED = booleanPreferencesKey("has_swiped")
    }
}

private inline fun <reified T : Enum<T>> String?.toEnum(default: T): T =
    enumValues<T>().firstOrNull { it.name == this } ?: default
