package com.initforjesus.datenightquestions.ui.question

import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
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
import com.initforjesus.datenightquestions.ui.components.BackTopBar
import com.initforjesus.datenightquestions.ui.theme.DateNightTheme
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import kotlin.math.abs
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** What the question screen can do. */
data class QuestionActions(
    val onAnswered: () -> Unit = {},
    val onSkip: () -> Unit = {},
    /** A swipe right: mark answered and go straight to the next question. */
    val onAnswerAndNext: () -> Unit = {},
    val onToggleFavorite: () -> Unit = {},
    /** Called after either swipe, once the card has flown off. */
    val onSwiped: () -> Unit = {},
    val onLeave: () -> Unit = {},
)

@Composable
fun QuestionRoute(
    onLeave: () -> Unit,
    viewModel: QuestionViewModel = viewModel(factory = QuestionViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    QuestionScreen(
        state = state,
        actions = QuestionActions(
            onAnswered = viewModel::markAnswered,
            onSkip = viewModel::skip,
            onAnswerAndNext = viewModel::answerAndNext,
            onToggleFavorite = viewModel::toggleFavorite,
            onSwiped = viewModel::swiped,
            onLeave = onLeave,
        ),
    )
}

@Composable
fun QuestionScreen(state: QuestionUiState, actions: QuestionActions) {
    val context = LocalContext.current
    var confirmLeave by rememberSaveable { mutableStateOf(false) }
    val warnOnLeave = state.question != null && !state.isAnswered
    val tryLeave = { if (warnOnLeave) confirmLeave = true else actions.onLeave() }

    BackHandler(enabled = warnOnLeave) { confirmLeave = true }

    if (confirmLeave) {
        AlertDialog(
            onDismissRequest = { confirmLeave = false },
            title = { Text(stringResource(R.string.leave_title)) },
            text = { Text(stringResource(R.string.leave_message)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmLeave = false
                    actions.onLeave()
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
            BackTopBar(
                title = stringResource(R.string.app_name),
                onBack = tryLeave,
                actions = {
                    state.question?.let { question ->
                        IconButton(onClick = { shareQuestion(context, question) }) {
                            Icon(painterResource(R.drawable.ic_share), stringResource(R.string.share))
                        }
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
                state.question == null -> Text(
                    text = stringResource(R.string.no_matching_questions),
                    textAlign = TextAlign.Center,
                )
                else -> QuestionContent(
                    question = state.question,
                    isAnswered = state.isAnswered,
                    showSwipeHints = state.showSwipeHints,
                    actions = actions,
                )
            }
        }
    }
}

private fun shareQuestion(context: Context, question: Question) {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, context.getString(R.string.share_text, question.text))
    }
    context.startActivity(Intent.createChooser(send, null))
}

@Composable
private fun QuestionContent(
    question: Question,
    isAnswered: Boolean,
    showSwipeHints: Boolean,
    actions: QuestionActions,
) {
    // Until the user has swiped once, the first card wiggles to show it can move.
    var wiggled by rememberSaveable { mutableStateOf(false) }
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        SwipeableCard(
            key = question.id,
            onSwipeLeft = {
                actions.onSkip()
                actions.onSwiped()
            },
            onSwipeRight = {
                actions.onAnswerAndNext()
                actions.onSwiped()
            },
            wiggle = showSwipeHints && !wiggled,
            onWiggled = { wiggled = true },
            modifier = Modifier.weight(1f),
        ) { swipeProgress ->
            QuestionCard(question, swipeProgress, actions.onToggleFavorite)
        }
        if (showSwipeHints) {
            Text(
                text = stringResource(R.string.swipe_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(
                onClick = actions.onSkip,
                modifier = Modifier
                    .weight(1f)
                    .height(56.dp),
            ) { Text(stringResource(if (isAnswered) R.string.next_question else R.string.skip)) }
            Button(
                onClick = actions.onAnswered,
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

/**
 * A card that can be dragged sideways. Dragging past a third of its width and letting go flies it
 * off screen and calls [onSwipeLeft] or [onSwipeRight]; a shorter drag springs back. [content]
 * gets the drag as a fraction from -1 (left) to 1 (right). A new [key] starts a fresh card.
 * The phone gives a short vibration when the drag crosses the point where letting go counts.
 * When [wiggle] is true the card nudges left and right once to show that it can be swiped,
 * then calls [onWiggled].
 */
@Composable
private fun SwipeableCard(
    key: Long,
    onSwipeLeft: () -> Unit,
    onSwipeRight: () -> Unit,
    wiggle: Boolean,
    onWiggled: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable (swipeProgress: Float) -> Unit,
) {
    val offset = remember(key) { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val swipeLeft by rememberUpdatedState(onSwipeLeft)
    val swipeRight by rememberUpdatedState(onSwipeRight)
    val wiggled by rememberUpdatedState(onWiggled)
    val haptics = LocalHapticFeedback.current

    BoxWithConstraints(modifier = modifier) {
        val width = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val threshold = width / 3

        LaunchedEffect(key, wiggle) {
            if (!wiggle) return@LaunchedEffect
            delay(700)
            val nudge = width * 0.15f
            try {
                offset.animateTo(-nudge, tween(durationMillis = 300))
                offset.animateTo(nudge, tween(durationMillis = 500))
                offset.animateTo(0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
            } finally {
                // Also when a drag interrupts it: the user has found the card moves.
                wiggled()
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationX = offset.value
                    rotationZ = offset.value / width * 10f
                }
                .pointerInput(key) {
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            scope.launch {
                                when {
                                    offset.value > threshold -> {
                                        offset.animateTo(width * 1.5f)
                                        swipeRight()
                                    }
                                    offset.value < -threshold -> {
                                        offset.animateTo(-width * 1.5f)
                                        swipeLeft()
                                    }
                                    else -> offset.animateTo(0f)
                                }
                            }
                        },
                        onDragCancel = { scope.launch { offset.animateTo(0f) } },
                    ) { change, dragAmount ->
                        change.consume()
                        val before = offset.value
                        val after = before + dragAmount
                        if (abs(before) < threshold && abs(after) >= threshold) {
                            haptics.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate)
                        }
                        scope.launch { offset.snapTo(after) }
                    }
                },
        ) {
            content((offset.value / threshold).coerceIn(-1f, 1f))
        }
    }
}

@Composable
private fun QuestionCard(question: Question, swipeProgress: Float, onToggleFavorite: () -> Unit) {
    val uriHandler = LocalUriHandler.current
    ElevatedCard(modifier = Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize()) {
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
            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp),
            ) {
                Icon(
                    painter = painterResource(
                        if (question.isFavorite) R.drawable.ic_favorite else R.drawable.ic_favorite_border,
                    ),
                    contentDescription = stringResource(
                        if (question.isFavorite) R.string.remove_favorite else R.string.add_favorite,
                    ),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
            SwipeLabel(swipeProgress)
        }
    }
}

/**
 * While the card is dragged, tints it (rose toward Answered, grey toward Skip) and fades in a
 * badge with a check mark or an arrow that says what letting go will do.
 */
@Composable
private fun SwipeLabel(swipeProgress: Float) {
    if (swipeProgress == 0f) return
    val answered = swipeProgress > 0
    val strength = abs(swipeProgress)
    val colors = MaterialTheme.colorScheme
    val tint = if (answered) colors.primary else colors.outline
    val badge = if (answered) colors.primary else colors.inverseSurface
    val onBadge = if (answered) colors.onPrimary else colors.inverseOnSurface
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(tint.copy(alpha = 0.22f * strength))
            .padding(20.dp),
        contentAlignment = if (answered) Alignment.TopStart else Alignment.TopEnd,
    ) {
        Row(
            modifier = Modifier
                .graphicsLayer {
                    alpha = strength
                    val scale = 0.8f + 0.2f * strength
                    scaleX = scale
                    scaleY = scale
                    rotationZ = if (answered) -8f else 8f
                }
                .background(badge, RoundedCornerShape(50))
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                painter = painterResource(if (answered) R.drawable.ic_check else R.drawable.ic_arrow_back),
                contentDescription = null,
                tint = onBadge,
            )
            Text(
                text = stringResource(if (answered) R.string.answered else R.string.skip),
                style = MaterialTheme.typography.titleMedium,
                color = onBadge,
            )
        }
    }
}

private val dateFormatter = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)

internal fun formatDate(epochMillis: Long): String =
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
                    isFavorite = true,
                ),
            ),
            actions = QuestionActions(),
        )
    }
}
