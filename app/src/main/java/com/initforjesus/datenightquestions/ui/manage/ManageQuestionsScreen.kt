package com.initforjesus.datenightquestions.ui.manage

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.initforjesus.datenightquestions.R
import com.initforjesus.datenightquestions.data.Question
import com.initforjesus.datenightquestions.ui.components.BackTopBar
import com.initforjesus.datenightquestions.ui.theme.DateNightTheme

@Composable
fun ManageQuestionsRoute(
    onBack: () -> Unit,
    onAddQuestion: () -> Unit,
    onEditQuestion: (Question) -> Unit,
    viewModel: ManageQuestionsViewModel = viewModel(factory = ManageQuestionsViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let(viewModel::importFrom)
    }
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri -> uri?.let(viewModel::exportTo) }
    val exportName = stringResource(R.string.export_file_name)

    ManageQuestionsScreen(
        state = state,
        message = message,
        onMessageShown = viewModel::messageShown,
        onBack = onBack,
        onAddQuestion = onAddQuestion,
        onEditQuestion = onEditQuestion,
        onDeleteQuestion = viewModel::delete,
        onImport = { importLauncher.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) },
        onExport = { exportLauncher.launch(exportName) },
    )
}

@Composable
fun ManageQuestionsScreen(
    state: ManageQuestionsUiState,
    onBack: () -> Unit,
    onAddQuestion: () -> Unit,
    onEditQuestion: (Question) -> Unit,
    onDeleteQuestion: (Question) -> Unit,
    message: PackMessage? = null,
    onMessageShown: () -> Unit = {},
    onImport: () -> Unit = {},
    onExport: () -> Unit = {},
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val messageText = message?.let { packMessageText(it) }
    LaunchedEffect(message) {
        if (messageText != null) {
            snackbarHostState.showSnackbar(messageText)
            onMessageShown()
        }
    }
    var pendingDelete by remember { mutableStateOf<Question?>(null) }

    pendingDelete?.let { question ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text(stringResource(R.string.delete_question_title)) },
            text = { Text(question.text) },
            confirmButton = {
                TextButton(onClick = {
                    pendingDelete = null
                    onDeleteQuestion(question)
                }) { Text(stringResource(R.string.delete)) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }

    Scaffold(
        topBar = {
            BackTopBar(
                title = stringResource(R.string.manage_questions),
                onBack = onBack,
                actions = { PackMenu(onImport, onExport) },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onAddQuestion,
                icon = { Icon(painterResource(R.drawable.ic_add), contentDescription = null) },
                text = { Text(stringResource(R.string.add_question)) },
            )
        },
    ) { innerPadding ->
        if (state.isLoading) {
            Box(Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = innerPadding.calculateTopPadding(),
                bottom = innerPadding.calculateBottomPadding() + 88.dp,
            ),
        ) {
            item { SectionHeader(stringResource(R.string.your_questions, state.yours.size)) }
            if (state.yours.isEmpty()) {
                item {
                    Text(
                        text = stringResource(R.string.no_custom_questions),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                }
            }
            items(state.yours, key = { it.id }) { question ->
                QuestionRow(
                    question = question,
                    onEdit = { onEditQuestion(question) },
                    onDelete = { pendingDelete = question },
                )
            }
            item {
                HorizontalDivider(Modifier.padding(vertical = 8.dp))
                SectionHeader(stringResource(R.string.starter_questions, state.starter.size))
            }
            items(state.starter, key = { it.id }) { question -> QuestionRow(question) }
        }
    }
}

@Composable
private fun PackMenu(onImport: () -> Unit, onExport: () -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(painterResource(R.drawable.ic_more_vert), stringResource(R.string.more_options))
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.import_questions)) },
                onClick = {
                    expanded = false
                    onImport()
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.export_questions)) },
                onClick = {
                    expanded = false
                    onExport()
                },
            )
        }
    }
}

@Composable
private fun packMessageText(message: PackMessage): String = when (message) {
    is PackMessage.Imported -> if (message.alreadyThere == 0) {
        pluralStringResource(R.plurals.imported_questions, message.added, message.added)
    } else {
        pluralStringResource(R.plurals.imported_questions, message.added, message.added) + " " +
            pluralStringResource(R.plurals.already_there, message.alreadyThere, message.alreadyThere)
    }
    PackMessage.InvalidFile -> stringResource(R.string.import_invalid)
    PackMessage.Exported -> stringResource(R.string.export_done)
    PackMessage.FileError -> stringResource(R.string.file_error)
}

@Composable
private fun SectionHeader(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp),
    )
}

@Composable
private fun QuestionRow(
    question: Question,
    onEdit: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
) {
    ListItem(
        supportingContent = { Text(question.category) },
        trailingContent = if (onEdit != null && onDelete != null) {
            {
                Row {
                    IconButton(onClick = onEdit) {
                        Icon(painterResource(R.drawable.ic_edit), stringResource(R.string.edit))
                    }
                    IconButton(onClick = onDelete) {
                        Icon(painterResource(R.drawable.ic_delete), stringResource(R.string.delete))
                    }
                }
            }
        } else {
            null
        },
    ) {
        Text(question.text, maxLines = 3, overflow = TextOverflow.Ellipsis)
    }
}

@Preview(showBackground = true)
@Composable
private fun ManageQuestionsPreview() {
    DateNightTheme(dynamicColor = false) {
        ManageQuestionsScreen(
            state = ManageQuestionsUiState(
                isLoading = false,
                yours = listOf(Question(1, "Where should we travel next?", "General", null, null, null, isCustom = true)),
                starter = listOf(Question(2, "How can I pray for you?", "Faith", "The Romantic Vineyard", null, null)),
            ),
            onBack = {},
            onAddQuestion = {},
            onEditQuestion = {},
            onDeleteQuestion = {},
        )
    }
}
