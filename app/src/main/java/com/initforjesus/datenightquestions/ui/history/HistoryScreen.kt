package com.initforjesus.datenightquestions.ui.history

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.initforjesus.datenightquestions.R
import com.initforjesus.datenightquestions.data.Question
import com.initforjesus.datenightquestions.ui.components.BackTopBar
import com.initforjesus.datenightquestions.ui.question.formatDate
import com.initforjesus.datenightquestions.ui.theme.DateNightTheme

@Composable
fun HistoryRoute(
    onBack: () -> Unit,
    viewModel: HistoryViewModel = viewModel(factory = HistoryViewModel.Factory),
) {
    val answered by viewModel.answered.collectAsStateWithLifecycle()
    HistoryScreen(answered = answered, onBack = onBack, onClearHistory = viewModel::clearHistory)
}

@Composable
fun HistoryScreen(answered: List<Question>?, onBack: () -> Unit, onClearHistory: () -> Unit) {
    var confirmClear by rememberSaveable { mutableStateOf(false) }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text(stringResource(R.string.clear_history_title)) },
            text = { Text(stringResource(R.string.clear_history_message)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmClear = false
                    onClearHistory()
                }) { Text(stringResource(R.string.clear)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }

    Scaffold(
        topBar = {
            BackTopBar(
                title = stringResource(R.string.history),
                onBack = onBack,
                actions = {
                    if (!answered.isNullOrEmpty()) {
                        TextButton(onClick = { confirmClear = true }) {
                            Text(stringResource(R.string.clear))
                        }
                    }
                },
            )
        },
    ) { innerPadding ->
        when {
            answered == null -> Box(
                Modifier.fillMaxSize().padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) { CircularProgressIndicator() }
            answered.isEmpty() -> Box(
                Modifier.fillMaxSize().padding(innerPadding).padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.history_empty),
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            else -> LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = innerPadding) {
                items(answered, key = { it.id }) { question ->
                    ListItem(
                        supportingContent = {
                            Text(
                                stringResource(
                                    R.string.history_row,
                                    question.category,
                                    formatDate(question.lastAnsweredAt ?: 0),
                                ),
                            )
                        },
                    ) {
                        Text(question.text)
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun HistoryPreview() {
    DateNightTheme(dynamicColor = false) {
        HistoryScreen(
            answered = listOf(
                Question(1, "How can I pray for you?", "Faith", null, null, 1_765_000_000_000),
                Question(2, "What do I do that makes you smile?", "General", null, null, 1_764_000_000_000),
            ),
            onBack = {},
            onClearHistory = {},
        )
    }
}
