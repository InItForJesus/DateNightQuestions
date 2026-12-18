package com.initforjesus.datenightquestions.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.initforjesus.datenightquestions.data.Question
import com.initforjesus.datenightquestions.data.QuestionRepository
import com.initforjesus.datenightquestions.data.pickQuestion
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface QuestionUiState {
    data object Loading : QuestionUiState
    data object Error : QuestionUiState
    data class Ready(val questionCount: Int, val current: Question?) : QuestionUiState
}

class QuestionViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = QuestionRepository(application)
    private var questions: List<Question> = emptyList()

    private val _uiState = MutableStateFlow<QuestionUiState>(QuestionUiState.Loading)
    val uiState: StateFlow<QuestionUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            _uiState.value = try {
                questions = repository.loadStarterQuestions()
                QuestionUiState.Ready(questions.size, current = null)
            } catch (e: Exception) {
                QuestionUiState.Error
            }
        }
    }

    fun drawQuestion() {
        _uiState.update { state ->
            if (state is QuestionUiState.Ready) {
                state.copy(current = pickQuestion(questions, previous = state.current))
            } else {
                state
            }
        }
    }
}
