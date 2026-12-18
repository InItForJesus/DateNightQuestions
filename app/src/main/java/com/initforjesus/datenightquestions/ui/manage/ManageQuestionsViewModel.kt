package com.initforjesus.datenightquestions.ui.manage

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.initforjesus.datenightquestions.PackFiles
import com.initforjesus.datenightquestions.appContainer
import com.initforjesus.datenightquestions.data.ImportResult
import com.initforjesus.datenightquestions.data.Question
import com.initforjesus.datenightquestions.data.QuestionRepository
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ManageQuestionsUiState(
    val isLoading: Boolean = true,
    val yours: List<Question> = emptyList(),
    val starter: List<Question> = emptyList(),
)

/** A one-time message about an import or export. */
sealed interface PackMessage {
    data class Imported(val added: Int, val alreadyThere: Int) : PackMessage
    data object InvalidFile : PackMessage
    data object Exported : PackMessage
    data object FileError : PackMessage
}

class ManageQuestionsViewModel(
    private val repository: QuestionRepository,
    private val files: PackFiles,
) : ViewModel() {

    private val _message = MutableStateFlow<PackMessage?>(null)
    val message: StateFlow<PackMessage?> = _message.asStateFlow()

    fun messageShown() {
        _message.value = null
    }

    fun importFrom(uri: Uri) {
        viewModelScope.launch {
            _message.value = try {
                when (val result = repository.importPack(files.read(uri))) {
                    is ImportResult.Imported -> PackMessage.Imported(result.added, result.alreadyThere)
                    ImportResult.Invalid -> PackMessage.InvalidFile
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                PackMessage.FileError
            }
        }
    }

    fun exportTo(uri: Uri) {
        viewModelScope.launch {
            _message.value = try {
                files.write(uri, repository.exportPack())
                PackMessage.Exported
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                PackMessage.FileError
            }
        }
    }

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
            initializer { ManageQuestionsViewModel(appContainer.questionRepository, appContainer.packFiles) }
        }
    }
}
