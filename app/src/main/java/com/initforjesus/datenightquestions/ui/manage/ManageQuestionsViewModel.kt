package com.initforjesus.datenightquestions.ui.manage

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.initforjesus.datenightquestions.appContainer
import com.initforjesus.datenightquestions.data.Question
import com.initforjesus.datenightquestions.data.QuestionRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ManageQuestionsUiState(
    val isLoading: Boolean = true,
    val yours: List<Question> = emptyList(),
    val starter: List<Question> = emptyList(),
)

class ManageQuestionsViewModel(private val repository: QuestionRepository) : ViewModel() {

    val uiState: StateFlow<ManageQuestionsUiState> = repository.allQuestions
        .map { all ->
            val (yours, starter) = all.partition { it.isCustom }
            ManageQuestionsUiState(isLoading = false, yours = yours, starter = starter)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ManageQuestionsUiState())

    fun delete(question: Question) {
        viewModelScope.launch { repository.deleteCustomQuestion(question.id) }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer { ManageQuestionsViewModel(appContainer.questionRepository) }
        }
    }
}
