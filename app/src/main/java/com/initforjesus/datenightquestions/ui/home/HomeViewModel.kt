package com.initforjesus.datenightquestions.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.initforjesus.datenightquestions.appContainer
import com.initforjesus.datenightquestions.data.QuestionRepository
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HomeUiState(
    val isLoading: Boolean = true,
    val loadFailed: Boolean = false,
    val questionCount: Int = 0,
    val answeredCount: Int = 0,
)

class HomeViewModel(repository: QuestionRepository) : ViewModel() {

    private enum class Load { Running, Done, Failed }

    private val load = MutableStateFlow(Load.Running)

    val uiState: StateFlow<HomeUiState> = combine(
        repository.questionCount,
        repository.answeredCount,
        load,
    ) { total, answered, load ->
        HomeUiState(
            isLoading = load == Load.Running,
            loadFailed = load == Load.Failed,
            questionCount = total,
            answeredCount = answered,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    init {
        viewModelScope.launch {
            load.value = try {
                repository.ensureStarterQuestions()
                Load.Done
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Load.Failed
            }
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer { HomeViewModel(appContainer.questionRepository) }
        }
    }
}
