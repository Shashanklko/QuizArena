package com.example.quizarena.ui.screens.play

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.quizarena.QuizArenaApplication
import com.example.quizarena.model.Question
import com.example.quizarena.model.QuestionReviewItem
import com.example.quizarena.model.QuestionType
import com.example.quizarena.model.QuizResult
import com.example.quizarena.model.QuizRules
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class QuizPlayUiState(
    val title: String = "",
    val questions: List<Question> = emptyList(),
    val currentIndex: Int = 0,
    val userAnswers: Map<Int, String> = emptyMap(),
    val remainingSeconds: Int = 0,
    val totalTimeSeconds: Int = 0,
    val rules: QuizRules = QuizRules(),
    val isSubmitted: Boolean = false,
    val result: QuizResult? = null,
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val roomId: String? = null,
    val participantName: String? = null
)

class QuizPlayViewModel(application: Application) : AndroidViewModel(application) {

    private val questionRepo = (application as QuizArenaApplication).questionRepository
    private val roomRepo = (application as QuizArenaApplication).quizRoomRepository

    private val _uiState = MutableStateFlow(QuizPlayUiState())
    val uiState: StateFlow<QuizPlayUiState> = _uiState.asStateFlow()

    private var timerJob: Job? = null
    private var startTimeMillis: Long = 0

    fun loadQuizFromSet(setId: Long, rules: QuizRules = QuizRules()) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val set = questionRepo.getQuestionSetWithQuestions(setId)
            if (set == null || set.questions.isEmpty()) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = "Quiz set not found or has no questions."
                    )
                }
                return@launch
            }

            initializeQuestionsAndStartTimer(
                title = set.title,
                rawQuestions = set.questions,
                rules = rules,
                roomId = null,
                participantName = null
            )
        }
    }

    fun loadQuizFromRoom(roomId: String, participantName: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val roomResult = roomRepo.getRoom(roomId)
            if (roomResult.isFailure) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = roomResult.exceptionOrNull()?.message ?: "Room not found"
                    )
                }
                return@launch
            }

            val room = roomResult.getOrThrow()
            initializeQuestionsAndStartTimer(
                title = room.title,
                rawQuestions = room.questions,
                rules = room.rules,
                roomId = room.roomId,
                participantName = participantName
            )
        }
    }

    private fun initializeQuestionsAndStartTimer(
        title: String,
        rawQuestions: List<Question>,
        rules: QuizRules,
        roomId: String?,
        participantName: String?
    ) {
        var preparedQuestions = rawQuestions
        if (rules.shuffleQuestions) {
            preparedQuestions = preparedQuestions.shuffled()
        }
        if (rules.shuffleOptions) {
            preparedQuestions = preparedQuestions.map { q ->
                if (q.type == QuestionType.MCQ) {
                    q.copy(options = q.options.shuffled())
                } else {
                    q
                }
            }
        }

        val totalDurationSeconds = (rules.timeLimitMinutes.coerceAtLeast(1)) * 60
        _uiState.update {
            it.copy(
                title = title,
                questions = preparedQuestions,
                currentIndex = 0,
                userAnswers = emptyMap(),
                remainingSeconds = totalDurationSeconds,
                totalTimeSeconds = totalDurationSeconds,
                rules = rules,
                isLoading = false,
                isSubmitted = false,
                result = null,
                roomId = roomId,
                participantName = participantName
            )
        }
        startTimer(totalDurationSeconds)
    }

    private fun startTimer(durationSeconds: Int) {
        timerJob?.cancel()
        startTimeMillis = System.currentTimeMillis()
        timerJob = viewModelScope.launch {
            var timeLeft = durationSeconds
            while (timeLeft > 0) {
                delay(1000)
                timeLeft--
                _uiState.update { it.copy(remainingSeconds = timeLeft) }
            }
            // Auto submit when time runs out
            submitQuiz()
        }
    }

    fun selectAnswer(answer: String) {
        val currentState = _uiState.value
        if (currentState.isSubmitted) return

        val updatedMap = currentState.userAnswers.toMutableMap()
        updatedMap[currentState.currentIndex] = answer.trim()
        _uiState.update { it.copy(userAnswers = updatedMap) }
    }

    fun goToNext() {
        val currentState = _uiState.value
        if (currentState.currentIndex < currentState.questions.lastIndex) {
            _uiState.update { it.copy(currentIndex = it.currentIndex + 1) }
        }
    }

    fun goToPrevious() {
        val currentState = _uiState.value
        if (currentState.rules.preventBacktrack) return
        if (currentState.currentIndex > 0) {
            _uiState.update { it.copy(currentIndex = it.currentIndex - 1) }
        }
    }

    fun jumpToQuestion(index: Int) {
        val currentState = _uiState.value
        if (currentState.rules.preventBacktrack) return
        if (index in currentState.questions.indices) {
            _uiState.update { it.copy(currentIndex = index) }
        }
    }

    fun submitQuiz() {
        val currentState = _uiState.value
        if (currentState.isSubmitted) return

        timerJob?.cancel()
        val questions = currentState.questions
        val userAnswers = currentState.userAnswers
        val rules = currentState.rules

        var correctCount = 0
        var wrongCount = 0
        var unattemptedCount = 0

        val reviews = mutableListOf<QuestionReviewItem>()

        questions.forEachIndexed { index, question ->
            val userAns = userAnswers[index]?.trim() ?: ""
            val isUnattempted = userAns.isBlank()
            val isCorrect = !isUnattempted && userAns.equals(question.correctAnswer.trim(), ignoreCase = true)

            when {
                isUnattempted -> unattemptedCount++
                isCorrect -> correctCount++
                else -> wrongCount++
            }

            reviews.add(
                QuestionReviewItem(
                    questionText = question.text,
                    questionType = question.type,
                    userAnswer = if (isUnattempted) "Unattempted" else userAns,
                    correctAnswer = question.correctAnswer,
                    isCorrect = isCorrect,
                    isUnattempted = isUnattempted
                )
            )
        }

        val penalty = if (rules.negativeMarking) (wrongCount * rules.penaltyPerWrong) else 0.0
        val rawScore = (correctCount * 1.0) - penalty
        val finalScore = rawScore.coerceAtLeast(0.0)
        val maxScore = (questions.size * 1.0)
        val percentage = if (maxScore > 0) ((finalScore / maxScore) * 100).toInt() else 0

        val timeTakenSeconds = ((System.currentTimeMillis() - startTimeMillis) / 1000).toInt()
            .coerceAtMost(currentState.totalTimeSeconds)

        val result = QuizResult(
            score = finalScore,
            maxScore = maxScore,
            totalQuestions = questions.size,
            correctCount = correctCount,
            wrongCount = wrongCount,
            unattemptedCount = unattemptedCount,
            timeTakenSeconds = timeTakenSeconds,
            percentage = percentage,
            reviews = reviews
        )

        _uiState.update {
            it.copy(
                isSubmitted = true,
                result = result
            )
        }

        // Push result to live room if participating in a room session
        val currentRoomId = currentState.roomId
        val currentParticipant = currentState.participantName
        if (!currentRoomId.isNullOrBlank() && !currentParticipant.isNullOrBlank()) {
            viewModelScope.launch {
                roomRepo.submitParticipantResult(
                    roomId = currentRoomId,
                    participantName = currentParticipant,
                    result = result
                )
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
    }
}
