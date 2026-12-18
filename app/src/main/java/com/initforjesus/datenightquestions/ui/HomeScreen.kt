package com.initforjesus.datenightquestions.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.initforjesus.datenightquestions.R
import com.initforjesus.datenightquestions.data.Question
import com.initforjesus.datenightquestions.ui.theme.DateNightTheme

@Composable
fun HomeRoute(viewModel: QuestionViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    HomeScreen(state = state, onDrawQuestion = viewModel::drawQuestion)
}

@Composable
fun HomeScreen(state: QuestionUiState, onDrawQuestion: () -> Unit) {
    Scaffold { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        ) {
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center,
            )
            Text(
                text = stringResource(R.string.home_tagline),
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(8.dp))

            when (state) {
                QuestionUiState.Loading -> {
                    CircularProgressIndicator()
                    Text(stringResource(R.string.loading))
                }
                QuestionUiState.Error -> Text(
                    text = stringResource(R.string.load_error),
                    color = MaterialTheme.colorScheme.error,
                )
                is QuestionUiState.Ready -> ReadyContent(state, onDrawQuestion)
            }
        }
    }
}

@Composable
private fun ReadyContent(state: QuestionUiState.Ready, onDrawQuestion: () -> Unit) {
    AnimatedContent(targetState = state.current, label = "question") { question ->
        if (question != null) QuestionCard(question)
    }
    Button(onClick = onDrawQuestion, enabled = state.questionCount > 0) {
        Text(
            stringResource(
                if (state.current == null) R.string.draw_question else R.string.next_question,
            ),
        )
    }
    Text(
        text = stringResource(R.string.questions_available, state.questionCount),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun QuestionCard(question: Question) {
    val uriHandler = LocalUriHandler.current
    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 220.dp)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        ) {
            SuggestionChip(onClick = {}, label = { Text(question.category) })
            Text(
                text = question.text,
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center,
            )
            val sourceText = stringResource(R.string.source_label, question.sourceName)
            val url = question.sourceUrl
            if (url != null) {
                TextButton(onClick = { uriHandler.openUri(url) }) { Text(sourceText) }
            } else {
                Text(sourceText, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun HomeScreenPreview() {
    DateNightTheme {
        HomeScreen(
            state = QuestionUiState.Ready(
                questionCount = 94,
                current = Question(
                    text = "What is your favorite time of day and why?",
                    category = "General",
                    sourceName = "The Romantic Vineyard",
                    sourceUrl = "https://theromanticvineyard.com/",
                ),
            ),
            onDrawQuestion = {},
        )
    }
}
