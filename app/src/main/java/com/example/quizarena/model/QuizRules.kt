package com.example.quizarena.model

import kotlinx.serialization.Serializable

@Serializable
data class QuizRules(
    val timeLimitMinutes: Int = 10,
    val individualQuestionTimeSeconds: Int = 0, // 0 means disabled
    val negativeMarking: Boolean = false,
    val penaltyPerWrong: Double = 0.25,
    val shuffleQuestions: Boolean = true,
    val shuffleOptions: Boolean = true,
    val preventBacktrack: Boolean = false
)
