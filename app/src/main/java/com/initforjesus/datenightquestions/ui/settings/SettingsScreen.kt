package com.initforjesus.datenightquestions.ui.settings

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.text.format.DateFormat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.initforjesus.datenightquestions.R
import com.initforjesus.datenightquestions.data.AppSettings
import com.initforjesus.datenightquestions.data.ReminderSettings
import com.initforjesus.datenightquestions.data.RepeatRule
import com.initforjesus.datenightquestions.data.ThemeMode
import com.initforjesus.datenightquestions.ui.components.BackTopBar
import com.initforjesus.datenightquestions.ui.theme.DateNightTheme
import java.time.DayOfWeek
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle

@Composable
fun SettingsRoute(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = viewModel(factory = SettingsViewModel.Factory),
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    SettingsScreen(
        settings = settings,
        onBack = onBack,
        onRepeatRule = viewModel::setRepeatRule,
        onFewerSkipped = viewModel::setFewerSkipped,
        onThemeMode = viewModel::setThemeMode,
        onWallpaperColors = viewModel::setWallpaperColors,
        reminderActions = ReminderActions(
            onEnabled = viewModel::setReminderEnabled,
            onDay = viewModel::setReminderDay,
            onMinuteOfDay = viewModel::setReminderMinute,
        ),
    )
}

data class ReminderActions(
    val onEnabled: (Boolean) -> Unit = {},
    val onDay: (DayOfWeek) -> Unit = {},
    val onMinuteOfDay: (Int) -> Unit = {},
)

@Composable
fun SettingsScreen(
    settings: AppSettings?,
    onBack: () -> Unit,
    onRepeatRule: (RepeatRule) -> Unit,
    onFewerSkipped: (Boolean) -> Unit,
    onThemeMode: (ThemeMode) -> Unit,
    onWallpaperColors: (Boolean) -> Unit,
    reminderActions: ReminderActions = ReminderActions(),
) {
    Scaffold(
        topBar = { BackTopBar(title = stringResource(R.string.settings), onBack = onBack) },
    ) { innerPadding ->
        if (settings == null) return@Scaffold
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState()),
        ) {
            SectionHeader(R.string.settings_questions)
            Text(
                text = stringResource(R.string.repeat_rule_title),
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )
            Column(Modifier.selectableGroup()) {
                RepeatRule.entries.forEach { rule ->
                    RadioRow(
                        label = stringResource(rule.label),
                        selected = settings.repeatRule == rule,
                        onClick = { onRepeatRule(rule) },
                    )
                }
            }
            SwitchRow(
                title = stringResource(R.string.fewer_skipped_title),
                description = stringResource(R.string.fewer_skipped_description),
                checked = settings.fewerSkipped,
                onCheckedChange = onFewerSkipped,
            )

            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            SectionHeader(R.string.settings_reminder)
            ReminderSection(settings.reminder, reminderActions)

            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            SectionHeader(R.string.settings_appearance)
            Column(Modifier.selectableGroup()) {
                ThemeMode.entries.forEach { mode ->
                    RadioRow(
                        label = stringResource(mode.label),
                        selected = settings.themeMode == mode,
                        onClick = { onThemeMode(mode) },
                    )
                }
            }
            val wallpaperSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
            SwitchRow(
                title = stringResource(R.string.wallpaper_colors_title),
                description = stringResource(
                    if (wallpaperSupported) R.string.wallpaper_colors_description
                    else R.string.wallpaper_colors_unsupported,
                ),
                checked = settings.wallpaperColors && wallpaperSupported,
                enabled = wallpaperSupported,
                onCheckedChange = onWallpaperColors,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun ReminderSection(reminder: ReminderSettings, actions: ReminderActions) {
    val context = LocalContext.current
    val locale = LocalConfiguration.current.locales[0]
    var permissionDenied by rememberSaveable { mutableStateOf(false) }
    var pickingTime by rememberSaveable { mutableStateOf(false) }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        permissionDenied = !granted
        if (granted) actions.onEnabled(true)
    }

    SwitchRow(
        title = stringResource(R.string.reminder_switch_title),
        description = stringResource(
            if (permissionDenied) R.string.reminder_permission_denied else R.string.reminder_switch_description,
        ),
        checked = reminder.enabled,
        onCheckedChange = { on ->
            val needsPermission = on && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
                PackageManager.PERMISSION_GRANTED
            if (needsPermission) {
                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                actions.onEnabled(on)
            }
        },
    )
    if (!reminder.enabled) return

    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(horizontal = 16.dp),
    ) {
        DayOfWeek.entries.forEach { day ->
            FilterChip(
                selected = reminder.day == day,
                onClick = { actions.onDay(day) },
                label = { Text(day.getDisplayName(TextStyle.SHORT, locale)) },
            )
        }
    }
    val time = LocalTime.of(reminder.minuteOfDay / 60, reminder.minuteOfDay % 60)
    ListItem(
        supportingContent = { Text(time.format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(locale))) },
        modifier = Modifier.clickable { pickingTime = true },
    ) {
        Text(stringResource(R.string.reminder_time))
    }

    if (pickingTime) {
        val timeState = rememberTimePickerState(
            initialHour = time.hour,
            initialMinute = time.minute,
            is24Hour = DateFormat.is24HourFormat(context),
        )
        AlertDialog(
            onDismissRequest = { pickingTime = false },
            confirmButton = {
                TextButton(onClick = {
                    actions.onMinuteOfDay(timeState.hour * 60 + timeState.minute)
                    pickingTime = false
                }) { Text(stringResource(R.string.ok)) }
            },
            dismissButton = {
                TextButton(onClick = { pickingTime = false }) { Text(stringResource(R.string.cancel)) }
            },
            text = { TimePicker(state = timeState) },
        )
    }
}

@get:StringRes
private val RepeatRule.label: Int
    get() = when (this) {
        RepeatRule.AfterAllUsed -> R.string.repeat_after_all
        RepeatRule.After30Days -> R.string.repeat_after_30_days
        RepeatRule.After90Days -> R.string.repeat_after_90_days
        RepeatRule.AfterOneYear -> R.string.repeat_after_year
    }

@get:StringRes
private val ThemeMode.label: Int
    get() = when (this) {
        ThemeMode.System -> R.string.theme_system
        ThemeMode.Light -> R.string.theme_light
        ThemeMode.Dark -> R.string.theme_dark
    }

@Composable
private fun SectionHeader(@StringRes text: Int) {
    Text(
        text = stringResource(text),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp),
    )
}

@Composable
private fun RadioRow(label: String, selected: Boolean, onClick: () -> Unit) {
    ListItem(
        leadingContent = { RadioButton(selected = selected, onClick = null) },
        modifier = Modifier.selectable(selected = selected, onClick = onClick, role = Role.RadioButton),
    ) {
        Text(label)
    }
}

@Composable
private fun SwitchRow(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true,
) {
    ListItem(
        supportingContent = { Text(description) },
        trailingContent = { Switch(checked = checked, onCheckedChange = null, enabled = enabled) },
        modifier = Modifier.toggleable(
            value = checked,
            enabled = enabled,
            role = Role.Switch,
            onValueChange = onCheckedChange,
        ),
    ) {
        Text(title)
    }
}

@Preview(showBackground = true)
@Composable
private fun SettingsPreview() {
    DateNightTheme(dynamicColor = false) {
        SettingsScreen(AppSettings(), {}, {}, {}, {}, {})
    }
}
