package com.initforjesus.datenightquestions.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.initforjesus.datenightquestions.appContainer
import com.initforjesus.datenightquestions.data.AppSettings
import com.initforjesus.datenightquestions.data.RepeatRule
import com.initforjesus.datenightquestions.data.SettingsRepository
import com.initforjesus.datenightquestions.data.ThemeMode
import java.time.DayOfWeek
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(private val repository: SettingsRepository) : ViewModel() {

    val settings: StateFlow<AppSettings?> = repository.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun setRepeatRule(rule: RepeatRule) = launch { repository.setRepeatRule(rule) }
    fun setFewerSkipped(on: Boolean) = launch { repository.setFewerSkipped(on) }
    fun setThemeMode(mode: ThemeMode) = launch { repository.setThemeMode(mode) }
    fun setWallpaperColors(on: Boolean) = launch { repository.setWallpaperColors(on) }
    fun setReminderEnabled(on: Boolean) = launch { repository.setReminderEnabled(on) }
    fun setReminderDay(day: DayOfWeek) = launch { repository.setReminderDay(day) }
    fun setReminderMinute(minuteOfDay: Int) = launch { repository.setReminderMinute(minuteOfDay) }

    private fun launch(block: suspend () -> Unit) {
        viewModelScope.launch { block() }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer { SettingsViewModel(appContainer.settingsRepository) }
        }
    }
}
