package com.initforjesus.datenightquestions.ui.manage

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.initforjesus.datenightquestions.R
import com.initforjesus.datenightquestions.data.SaveResult
import com.initforjesus.datenightquestions.ui.components.BackTopBar
import com.initforjesus.datenightquestions.ui.theme.DateNightTheme

@Composable
fun EditQuestionRoute(
    onDone: () -> Unit,
    viewModel: EditQuestionViewModel = viewModel(factory = EditQuestionViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    LaunchedEffect(state.saved) { if (state.saved) onDone() }
    EditQuestionScreen(
        state = state,
        categories = categories,
        onTextChange = viewModel::onTextChange,
        onCategoryChange = viewModel::onCategoryChange,
        onSave = viewModel::save,
        onBack = onDone,
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditQuestionScreen(
    state: EditQuestionUiState,
    categories: List<String>,
    onTextChange: (String) -> Unit,
    onCategoryChange: (String) -> Unit,
    onSave: () -> Unit,
    onBack: () -> Unit,
) {
    Scaffold(
        topBar = {
            BackTopBar(
                title = stringResource(if (state.isNew) R.string.add_question else R.string.edit_question),
                onBack = onBack,
            )
        },
    ) { innerPadding ->
        if (state.isLoading) {
            Box(Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }
        val categorySupport: @Composable () -> Unit =
            errorText(state.error, SaveResult.BlankCategory) ?: { Text(stringResource(R.string.category_hint)) }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            OutlinedTextField(
                value = state.text,
                onValueChange = onTextChange,
                label = { Text(stringResource(R.string.question_label)) },
                isError = state.error == SaveResult.BlankText || state.error == SaveResult.Duplicate,
                supportingText = errorText(state.error, SaveResult.BlankText, SaveResult.Duplicate),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                minLines = 3,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = state.category,
                onValueChange = onCategoryChange,
                label = { Text(stringResource(R.string.category_label)) },
                isError = state.error == SaveResult.BlankCategory,
                supportingText = categorySupport,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                categories.forEach { category ->
                    FilterChip(
                        selected = category.equals(state.category.trim(), ignoreCase = true),
                        onClick = { onCategoryChange(category) },
                        label = { Text(category) },
                    )
                }
            }
            Button(
                onClick = onSave,
                enabled = !state.isSaving,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
            ) { Text(stringResource(R.string.save)) }
        }
    }
}

/** The error message for [error] when it is one of [shownHere], or null. */
private fun errorText(error: SaveResult?, vararg shownHere: SaveResult): (@Composable () -> Unit)? {
    if (error == null || error !in shownHere) return null
    val message = when (error) {
        SaveResult.BlankText -> R.string.error_blank_question
        SaveResult.BlankCategory -> R.string.error_blank_category
        SaveResult.Duplicate -> R.string.error_duplicate_question
        SaveResult.Saved -> return null
    }
    return { Text(stringResource(message), color = MaterialTheme.colorScheme.error) }
}

@Preview(showBackground = true)
@Composable
private fun EditQuestionPreview() {
    DateNightTheme(dynamicColor = false) {
        EditQuestionScreen(
            state = EditQuestionUiState(text = "Where should we travel next?", category = "General"),
            categories = listOf("Childhood", "Faith", "General", "Intimate"),
            onTextChange = {},
            onCategoryChange = {},
            onSave = {},
            onBack = {},
        )
    }
}
