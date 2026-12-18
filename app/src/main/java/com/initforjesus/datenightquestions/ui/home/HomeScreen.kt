package com.initforjesus.datenightquestions.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.initforjesus.datenightquestions.R
import com.initforjesus.datenightquestions.ui.theme.DateNightTheme

/** Where the home screen's menu can take the user. */
data class HomeMenuActions(
    val onManageQuestions: () -> Unit = {},
    val onSettings: () -> Unit = {},
    val onHistory: () -> Unit = {},
    val onAbout: () -> Unit = {},
)

@Composable
fun HomeRoute(
    onDrawQuestion: () -> Unit,
    menuActions: HomeMenuActions,
    viewModel: HomeViewModel = viewModel(factory = HomeViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    HomeScreen(
        state = state,
        onDrawQuestion = onDrawQuestion,
        menuActions = menuActions,
        onCategoryShown = viewModel::setCategoryShown,
        onFavoritesOnly = viewModel::setFavoritesOnly,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    state: HomeUiState,
    onDrawQuestion: () -> Unit,
    menuActions: HomeMenuActions = HomeMenuActions(),
    onCategoryShown: (category: String, shown: Boolean) -> Unit = { _, _ -> },
    onFavoritesOnly: (Boolean) -> Unit = {},
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {},
                actions = { HomeMenu(menuActions) },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterVertically),
        ) {
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center,
            )
            Text(
                text = stringResource(R.string.home_tagline),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(8.dp))
            when {
                state.isLoading -> CircularProgressIndicator()
                state.loadFailed -> Text(
                    text = stringResource(R.string.load_error),
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center,
                )
                else -> {
                    Stats(state)
                    Filters(state, onCategoryShown, onFavoritesOnly)
                    Button(
                        onClick = onDrawQuestion,
                        enabled = state.matchingCount > 0,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.draw_question),
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeMenu(actions: HomeMenuActions) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(
                painter = painterResource(R.drawable.ic_more_vert),
                contentDescription = stringResource(R.string.more_options),
            )
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            listOf(
                R.string.manage_questions to actions.onManageQuestions,
                R.string.history to actions.onHistory,
                R.string.settings to actions.onSettings,
                R.string.about to actions.onAbout,
            ).forEach { (label, onClick) ->
                DropdownMenuItem(
                    text = { Text(stringResource(label)) },
                    onClick = {
                        expanded = false
                        onClick()
                    },
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Filters(
    state: HomeUiState,
    onCategoryShown: (String, Boolean) -> Unit,
    onFavoritesOnly: (Boolean) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = stringResource(R.string.draw_from),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            state.categories.forEach { category ->
                val shown = category !in state.filter.hiddenCategories
                FilterChip(
                    selected = shown,
                    onClick = { onCategoryShown(category, !shown) },
                    label = { Text(category) },
                )
            }
            FilterChip(
                selected = state.filter.favoritesOnly,
                onClick = { onFavoritesOnly(!state.filter.favoritesOnly) },
                label = { Text(stringResource(R.string.favorites_only, state.favoriteCount)) },
                leadingIcon = {
                    Icon(
                        painter = painterResource(R.drawable.ic_favorite),
                        contentDescription = null,
                        modifier = Modifier.size(FilterChipDefaults.IconSize),
                    )
                },
            )
        }
        if (state.filter.isActive) {
            Text(
                text = pluralStringResource(R.plurals.questions_match, state.matchingCount, state.matchingCount),
                style = MaterialTheme.typography.bodyMedium,
                color = if (state.matchingCount == 0) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
        }
    }
}

@Composable
private fun Stats(state: HomeUiState) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 20.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            Stat(
                value = state.questionCount,
                label = pluralStringResource(R.plurals.questions_label, state.questionCount),
            )
            Stat(value = state.answeredCount, label = stringResource(R.string.answered_label))
        }
    }
}

@Composable
private fun Stat(value: Int, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = value.toString(), style = MaterialTheme.typography.headlineMedium)
        Text(text = label, style = MaterialTheme.typography.labelLarge)
    }
}

@Preview(showBackground = true)
@Composable
private fun HomeScreenPreview() {
    DateNightTheme(dynamicColor = false) {
        HomeScreen(
            state = HomeUiState(
                isLoading = false,
                questionCount = 94,
                answeredCount = 12,
                favoriteCount = 5,
                categories = listOf("Childhood", "Faith", "General", "Intimate"),
                matchingCount = 94,
            ),
            onDrawQuestion = {},
        )
    }
}
