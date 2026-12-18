package com.initforjesus.datenightquestions.ui.settings

import android.os.Build
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.initforjesus.datenightquestions.R
import com.initforjesus.datenightquestions.data.AppSettings
import com.initforjesus.datenightquestions.data.RepeatRule
import com.initforjesus.datenightquestions.data.ThemeMode
import com.initforjesus.datenightquestions.ui.components.BackTopBar
import com.initforjesus.datenightquestions.ui.theme.DateNightTheme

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
    )
}

@Composable
fun SettingsScreen(
    settings: AppSettings?,
    onBack: () -> Unit,
    onRepeatRule: (RepeatRule) -> Unit,
    onFewerSkipped: (Boolean) -> Unit,
    onThemeMode: (ThemeMode) -> Unit,
    onWallpaperColors: (Boolean) -> Unit,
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
        headlineContent = { Text(label) },
        leadingContent = { RadioButton(selected = selected, onClick = null) },
        modifier = Modifier.selectable(selected = selected, onClick = onClick, role = Role.RadioButton),
    )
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
        headlineContent = { Text(title) },
        supportingContent = { Text(description) },
        trailingContent = { Switch(checked = checked, onCheckedChange = null, enabled = enabled) },
        modifier = Modifier.toggleable(
            value = checked,
            enabled = enabled,
            role = Role.Switch,
            onValueChange = onCheckedChange,
        ),
    )
}

@Preview(showBackground = true)
@Composable
private fun SettingsPreview() {
    DateNightTheme(dynamicColor = false) {
        SettingsScreen(AppSettings(), {}, {}, {}, {}, {})
    }
}
