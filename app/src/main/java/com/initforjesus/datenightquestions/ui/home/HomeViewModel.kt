package com.initforjesus.datenightquestions.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.initforjesus.datenightquestions.appContainer
import com.initforjesus.datenightquestions.data.QuestionFilter
import com.initforjesus.datenightquestions.data.QuestionRepository
import com.initforjesus.datenightquestions.data.SettingsRepository
import com.initforjesus.datenightquestions.data.matching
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
    val favoriteCount: Int = 0,
    val categories: List<String> = emptyList(),
    val filter: QuestionFilter = QuestionFilter(),
    /** How many questions the current filter lets through. */
    val matchingCount: Int = 0,
)

class HomeViewModel(
    repository: QuestionRepository,
    private val settingsRepository: SettingsRepository,
) : ViewModel() {

    private enum class Load { Running, Done, Failed }

    private val load = MutableStateFlow(Load.Running)

    val uiState: StateFlow<HomeUiState> = combine(
        repository.allQuestions,
        repository.categories,
        settingsRepository.settings,
        load,
    ) { questions, categories, settings, load ->
        HomeUiState(
            isLoading = load == Load.Running,
            loadFailed = load == Load.Failed,
            questionCount = questions.size,
            answeredCount = questions.count { it.lastAnsweredAt != null },
            favoriteCount = questions.count { it.isFavorite },
            categories = categories,
            filter = settings.filter,
            matchingCount = questions.matching(settings.filter).size,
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

    fun setCategoryShown(category: String, shown: Boolean) {
        viewModelScope.launch { settingsRepository.setCategoryShown(category, shown) }
    }

    fun setFavoritesOnly(on: Boolean) {
        viewModelScope.launch { settingsRepository.setFavoritesOnly(on) }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer { HomeViewModel(appContainer.questionRepository, appContainer.settingsRepository) }
        }
    }
}
