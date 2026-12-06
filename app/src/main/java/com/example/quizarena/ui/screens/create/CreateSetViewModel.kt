package com.example.quizarena.ui.screens.create

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.example.quizarena.QuizArenaApplication
import com.example.quizarena.model.Question
import com.example.quizarena.model.QuestionType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class CreateSetUiState(
    val title: String = "",
    val description: String = "",
    val questions: List<Question> = emptyList(),
    val isSaving: Boolean = false,
    val errorMessage: String? = null,
    val savedSetId: Long? = null
)

class CreateSetViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = (application as QuizArenaApplication).questionRepository

    private val _uiState = MutableStateFlow(CreateSetUiState())
    val uiState: StateFlow<CreateSetUiState> = _uiState.asStateFlow()

    fun updateTitle(newTitle: String) {
        _uiState.update { it.copy(title = newTitle, errorMessage = null) }
    }

    fun updateDescription(newDesc: String) {
        _uiState.update { it.copy(description = newDesc) }
    }

    fun addQuestion(
        text: String,
        type: QuestionType,
        options: List<String>,
        correctAnswer: String
    ): Boolean {
        if (text.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Question text cannot be empty.") }
            return false
        }
        if (correctAnswer.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Please specify a correct answer.") }
            return false
        }
        if (type == QuestionType.MCQ) {
            val validOptions = options.filter { it.isNotBlank() }
            if (validOptions.size < 2) {
                _uiState.update { it.copy(errorMessage = "MCQ must have at least 2 non-empty options.") }
                return false
            }
            if (!validOptions.any { it.equals(correctAnswer.trim(), ignoreCase = true) }) {
                _uiState.update { it.copy(errorMessage = "Correct answer must match one of the options.") }
                return false
            }
        }

        val newQuestion = Question(
            text = text.trim(),
            type = type,
            options = if (type == QuestionType.MCQ) options.filter { it.isNotBlank() }.map { it.trim() } else emptyList(),
            correctAnswer = correctAnswer.trim()
        )

        _uiState.update {
            it.copy(
                questions = it.questions + newQuestion,
                errorMessage = null
            )
        }
        return true
    }

    fun removeQuestion(index: Int) {
        _uiState.update {
            val list = it.questions.toMutableList()
            if (index in list.indices) {
                list.removeAt(index)
            }
            it.copy(questions = list)
        }
    }

    suspend fun saveSet(): Result<Long> {
        val currentState = _uiState.value
        if (currentState.title.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Please enter a quiz set title.") }
            return Result.failure(IllegalArgumentException("Title is empty"))
        }
        if (currentState.questions.isEmpty()) {
            _uiState.update { it.copy(errorMessage = "Please add at least one question.") }
            return Result.failure(IllegalArgumentException("No questions added"))
        }

        _uiState.update { it.copy(isSaving = true) }
        return try {
            val setId = repository.saveQuestionSet(
                title = currentState.title.trim(),
                description = currentState.description.trim(),
                questions = currentState.questions
            )
            _uiState.update { it.copy(isSaving = false, savedSetId = setId) }
            Result.success(setId)
        } catch (e: Exception) {
            _uiState.update { it.copy(isSaving = false, errorMessage = e.localizedMessage) }
            Result.failure(e)
        }
    }
}
