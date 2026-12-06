package com.example.quizarena.model

import kotlinx.serialization.Serializable

@Serializable
data class QuestionReviewItem(
    val questionText: String,
    val questionType: QuestionType,
    val userAnswer: String,
    val correctAnswer: String,
    val isCorrect: Boolean,
    val isUnattempted: Boolean
)

@Serializable
data class QuizResult(
    val score: Double,
    val maxScore: Double,
    val totalQuestions: Int,
    val correctCount: Int,
    val wrongCount: Int,
    val unattemptedCount: Int,
    val timeTakenSeconds: Int,
    val percentage: Int,
    val reviews: List<QuestionReviewItem> = emptyList()
)
