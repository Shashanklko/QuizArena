package com.example.quizarena.ui.screens.bank

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.quizarena.QuizArenaApplication
import com.example.quizarena.model.QuestionSet
import com.example.quizarena.util.QuestionParser
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class QuestionBankViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = (application as QuizArenaApplication).questionRepository

    val questionSets: StateFlow<List<QuestionSet>> = repository.getAllQuestionSets()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun deleteSet(setId: Long) {
        viewModelScope.launch {
            repository.deleteQuestionSet(setId)
        }
    }

    suspend fun importJsonContent(jsonText: String, customTitle: String? = null): Result<Long> {
        val parseResult = QuestionParser.parseJson(jsonText)
        if (parseResult.isFailure) {
            return Result.failure(parseResult.exceptionOrNull() ?: Exception("Failed to parse JSON"))
        }
        val questions = parseResult.getOrThrow()
        val title = customTitle?.takeIf { it.isNotBlank() } ?: "Imported Quiz (${questions.size} Questions)"
        val setId = repository.saveQuestionSet(
            title = title,
            description = "Imported from JSON",
            questions = questions
        )
        return Result.success(setId)
    }

    suspend fun importBulkTextContent(rawText: String, customTitle: String? = null): Result<Long> {
        val parseResult = QuestionParser.parseBulkText(rawText)
        if (parseResult.isFailure) {
            return Result.failure(parseResult.exceptionOrNull() ?: Exception("Failed to parse Text"))
        }
        val questions = parseResult.getOrThrow()
        val title = customTitle?.takeIf { it.isNotBlank() } ?: "Imported Quiz (${questions.size} Questions)"
        val setId = repository.saveQuestionSet(
            title = title,
            description = "Imported from structured text",
            questions = questions
        )
        return Result.success(setId)
    }

    suspend fun loadSampleQuiz(): Result<Long> {
        return importJsonContent(QuestionParser.SAMPLE_JSON, "Android Fundamentals (Sample)")
    }
}
