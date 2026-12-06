package com.example.quizarena.model

import kotlinx.serialization.Serializable

@Serializable
enum class QuestionType {
    MCQ,
    FILL_BLANK
}
