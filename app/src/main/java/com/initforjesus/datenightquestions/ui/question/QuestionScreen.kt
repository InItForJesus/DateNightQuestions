package com.initforjesus.datenightquestions.ui.question

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.initforjesus.datenightquestions.R
import com.initforjesus.datenightquestions.data.Question
import com.initforjesus.datenightquestions.ui.theme.DateNightTheme
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
fun QuestionRoute(
    onLeave: () -> Unit,
    viewModel: QuestionViewModel = viewModel(factory = QuestionViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    QuestionScreen(
        state = state,
        onAnswered = viewModel::markAnswered,
        onNext = viewModel::nextQuestion,
        onLeave = onLeave,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuestionScreen(
    state: QuestionUiState,
    onAnswered: () -> Unit,
    onNext: () -> Unit,
    onLeave: () -> Unit,
) {
    var confirmLeave by rememberSaveable { mutableStateOf(false) }
    val warnOnLeave = state.question != null && !state.isAnswered
    val tryLeave = { if (warnOnLeave) confirmLeave = true else onLeave() }

    BackHandler(enabled = warnOnLeave) { confirmLeave = true }

    if (confirmLeave) {
        AlertDialog(
            onDismissRequest = { confirmLeave = false },
            title = { Text(stringResource(R.string.leave_title)) },
            text = { Text(stringResource(R.string.leave_message)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmLeave = false
                    onLeave()
                }) { Text(stringResource(R.string.leave_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmLeave = false }) {
                    Text(stringResource(R.string.leave_stay))
                }
            },
        )
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(R.string.app_name)) },
                navigationIcon = {
                    IconButton(onClick = tryLeave) {
                        Icon(
                            painter = painterResource(R.drawable.ic_arrow_back),
                            contentDescription = stringResource(R.string.back),
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 24.dp, vertical = 16.dp),
            contentAlignment = Alignment.Center,
        ) {
            when {
                state.isLoading -> CircularProgressIndicator()
                state.loadFailed -> Text(
                    text = stringResource(R.string.load_error),
                    color = MaterialTheme.colorScheme.error,
                )
                state.question == null -> Text(stringResource(R.string.no_questions))
                else -> QuestionContent(state.question, state.isAnswered, onAnswered, onNext)
            }
        }
    }
}

@Composable
private fun QuestionContent(
    question: Question,
    isAnswered: Boolean,
    onAnswered: () -> Unit,
    onNext: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        AnimatedContent(
            targetState = question,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            contentKey = { it.id },
            modifier = Modifier.weight(1f),
            label = "question",
        ) { shown ->
            QuestionCard(shown)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(
                onClick = onNext,
                modifier = Modifier
                    .weight(1f)
                    .height(56.dp),
            ) { Text(stringResource(R.string.next_question)) }
            Button(
                onClick = onAnswered,
                enabled = !isAnswered,
                modifier = Modifier
                    .weight(1f)
                    .height(56.dp),
            ) {
                Text(stringResource(if (isAnswered) R.string.answered_saved else R.string.answered))
            }
        }
    }
}

@Composable
private fun QuestionCard(question: Question) {
    val uriHandler = LocalUriHandler.current
    ElevatedCard(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterVertically),
        ) {
            SuggestionChip(onClick = {}, label = { Text(question.category) })
            Text(
                text = question.text,
                style = MaterialTheme.typography.headlineMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            question.lastAnsweredAt?.let { answeredAt ->
                Text(
                    text = stringResource(R.string.last_answered, formatDate(answeredAt)),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            question.sourceName?.let { name ->
                val label = stringResource(R.string.source_label, name)
                val url = question.sourceUrl
                if (url != null) {
                    TextButton(onClick = { uriHandler.openUri(url) }) { Text(label) }
                } else {
                    Text(label, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

private val dateFormatter = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)

private fun formatDate(epochMillis: Long): String =
    Instant.ofEpochMilli(epochMillis).atZone(ZoneId.systemDefault()).toLocalDate().format(dateFormatter)

@Preview(showBackground = true)
@Composable
private fun QuestionScreenPreview() {
    DateNightTheme(dynamicColor = false) {
        QuestionScreen(
            state = QuestionUiState(
                isLoading = false,
                question = Question(
                    id = 1,
                    text = "What is your favorite time of day and why?",
                    category = "General",
                    sourceName = "The Romantic Vineyard",
                    sourceUrl = "https://theromanticvineyard.com/",
                    lastAnsweredAt = 1_765_000_000_000,
                ),
            ),
            onAnswered = {},
            onNext = {},
            onLeave = {},
        )
    }
}
