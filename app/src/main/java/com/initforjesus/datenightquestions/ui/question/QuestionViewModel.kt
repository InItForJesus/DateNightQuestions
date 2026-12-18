package com.initforjesus.datenightquestions.ui.question

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.initforjesus.datenightquestions.appContainer
import com.initforjesus.datenightquestions.data.AppSettings
import com.initforjesus.datenightquestions.data.Question
import com.initforjesus.datenightquestions.data.QuestionRepository
import com.initforjesus.datenightquestions.data.SettingsRepository
import com.initforjesus.datenightquestions.data.matching
import com.initforjesus.datenightquestions.data.pickQuestion
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class QuestionUiState(
    val isLoading: Boolean = true,
    val loadFailed: Boolean = false,
    val question: Question? = null,
    /** True once the shown question has been marked answered on this screen. */
    val isAnswered: Boolean = false,
    /** Whether to teach the swipe gesture: the user has never swiped a card. */
    val showSwipeHints: Boolean = false,
)

class QuestionViewModel(
    private val repository: QuestionRepository,
    private val settingsRepository: SettingsRepository,
) : ViewModel() {

    private var questions: List<Question> = emptyList()
    private val settings = settingsRepository.settings
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val _uiState = MutableStateFlow(QuestionUiState())
    val uiState: StateFlow<QuestionUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            _uiState.value = try {
                questions = repository.getAllQuestions()
                val firstSettings = settings.filterNotNull().first()
                QuestionUiState(
                    isLoading = false,
                    question = pick(null, firstSettings),
                    showSwipeHints = !firstSettings.hasSwiped,
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                QuestionUiState(isLoading = false, loadFailed = true)
            }
        }
    }

    private fun pick(previous: Question?, appSettings: AppSettings? = settings.value): Question? {
        val current = appSettings ?: AppSettings()
        return pickQuestion(
            questions = questions.matching(current.filter),
            previous = previous,
            rules = current.pickRules,
            now = repository.now(),
        )
    }

    private fun replace(updated: Question) {
        questions = questions.map { if (it.id == updated.id) updated else it }
        _uiState.update { if (it.question?.id == updated.id) it.copy(question = updated) else it }
    }

    fun nextQuestion() {
        _uiState.update { it.copy(question = pick(it.question), isAnswered = false) }
    }

    /** Counts a skip for the shown question, then moves on. */
    fun skip() {
        val state = _uiState.value
        val question = state.question ?: return
        if (state.isAnswered) return nextQuestion()
        replace(question.copy(skipCount = question.skipCount + 1))
        nextQuestion()
        viewModelScope.launch { repository.skip(question) }
    }

    fun markAnswered() {
        val question = _uiState.value.question ?: return
        if (_uiState.value.isAnswered) return
        replace(question.copy(lastAnsweredAt = repository.now(), skipCount = 0))
        _uiState.update { it.copy(isAnswered = true) }
        viewModelScope.launch { repository.markAnswered(question) }
    }

    /** Marks the shown question answered and moves straight on, as a swipe does. */
    fun answerAndNext() {
        markAnswered()
        nextQuestion()
    }

    /** A card was swiped away: the user has learned the gesture, so stop the hints. */
    fun swiped() {
        if (!_uiState.value.showSwipeHints) return
        _uiState.update { it.copy(showSwipeHints = false) }
        viewModelScope.launch { settingsRepository.setHasSwiped() }
    }

    fun toggleFavorite() {
        val question = _uiState.value.question ?: return
        val favorite = !question.isFavorite
        replace(question.copy(isFavorite = favorite))
        viewModelScope.launch { repository.setFavorite(question, favorite) }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                QuestionViewModel(appContainer.questionRepository, appContainer.settingsRepository)
            }
        }
    }
}
