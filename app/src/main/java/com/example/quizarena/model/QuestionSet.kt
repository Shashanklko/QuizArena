package com.example.quizarena.model

data class QuestionSet(
    val id: Long = 0,
    val title: String,
    val description: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val questions: List<Question> = emptyList()
)
