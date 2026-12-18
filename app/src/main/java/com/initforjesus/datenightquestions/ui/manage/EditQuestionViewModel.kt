package com.initforjesus.datenightquestions.ui.manage

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.toRoute
import com.initforjesus.datenightquestions.appContainer
import com.initforjesus.datenightquestions.data.QuestionRepository
import com.initforjesus.datenightquestions.data.SaveResult
import com.initforjesus.datenightquestions.ui.EditQuestionDestination
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class EditQuestionUiState(
    val isNew: Boolean = true,
    val isLoading: Boolean = false,
    val text: String = "",
    val category: String = "",
    val error: SaveResult? = null,
    val isSaving: Boolean = false,
    val saved: Boolean = false,
)

class EditQuestionViewModel(
    savedStateHandle: SavedStateHandle,
    private val repository: QuestionRepository,
) : ViewModel() {

    private val questionId: Long? = savedStateHandle.toRoute<EditQuestionDestination>()
        .questionId.takeIf { it != EditQuestionDestination.NEW }

    private val _uiState = MutableStateFlow(
        EditQuestionUiState(isNew = questionId == null, isLoading = questionId != null),
    )
    val uiState: StateFlow<EditQuestionUiState> = _uiState.asStateFlow()

    val categories: StateFlow<List<String>> = repository.categories
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        if (questionId != null) {
            viewModelScope.launch {
                val question = repository.getQuestion(questionId)
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        text = question?.text.orEmpty(),
                        category = question?.category.orEmpty(),
                    )
                }
            }
        }
    }

    fun onTextChange(text: String) = _uiState.update { it.copy(text = text, error = null) }

    fun onCategoryChange(category: String) = _uiState.update { it.copy(category = category, error = null) }

    fun save() {
        val state = _uiState.value
        if (state.isSaving) return
        _uiState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            val result = repository.saveCustomQuestion(questionId, state.text, state.category)
            _uiState.update {
                it.copy(
                    isSaving = false,
                    saved = result == SaveResult.Saved,
                    error = result.takeIf { r -> r != SaveResult.Saved },
                )
            }
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer { EditQuestionViewModel(createSavedStateHandle(), appContainer.questionRepository) }
        }
    }
}
