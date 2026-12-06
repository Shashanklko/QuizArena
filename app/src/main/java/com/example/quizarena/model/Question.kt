package com.example.quizarena.model

import kotlinx.serialization.Serializable

@Serializable
data class Question(
    val id: Long = 0,
    val setId: Long = 0,
    val text: String,
    val type: QuestionType,
    val options: List<String> = emptyList(),
    val correctAnswer: String
)
