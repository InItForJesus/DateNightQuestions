package com.initforjesus.datenightquestions.ui.question

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.initforjesus.datenightquestions.appContainer
import com.initforjesus.datenightquestions.data.Question
import com.initforjesus.datenightquestions.data.QuestionRepository
import com.initforjesus.datenightquestions.data.pickQuestion
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class QuestionUiState(
    val isLoading: Boolean = true,
    val loadFailed: Boolean = false,
    val question: Question? = null,
    /** True once the shown question has been marked answered on this screen. */
    val isAnswered: Boolean = false,
)

class QuestionViewModel(private val repository: QuestionRepository) : ViewModel() {

    private var questions: List<Question> = emptyList()

    private val _uiState = MutableStateFlow(QuestionUiState())
    val uiState: StateFlow<QuestionUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            _uiState.value = try {
                questions = repository.getAllQuestions()
                QuestionUiState(isLoading = false, question = pickQuestion(questions))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                QuestionUiState(isLoading = false, loadFailed = true)
            }
        }
    }

    fun nextQuestion() {
        _uiState.update {
            it.copy(question = pickQuestion(questions, previous = it.question), isAnswered = false)
        }
    }

    fun markAnswered() {
        val question = _uiState.value.question ?: return
        if (_uiState.value.isAnswered) return
        _uiState.update { it.copy(isAnswered = true) }
        viewModelScope.launch {
            val answeredAt = repository.markAnswered(question)
            val updated = question.copy(lastAnsweredAt = answeredAt)
            questions = questions.map { if (it.id == question.id) updated else it }
            _uiState.update { if (it.question?.id == question.id) it.copy(question = updated) else it }
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer { QuestionViewModel(appContainer.questionRepository) }
        }
    }
}
