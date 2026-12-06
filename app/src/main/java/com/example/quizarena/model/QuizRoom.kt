package com.example.quizarena.model

import kotlinx.serialization.Serializable

@Serializable
enum class RoomStatus {
    OPEN,
    CLOSED
}

@Serializable
data class QuizRoom(
    val roomId: String,
    val title: String,
    val description: String = "",
    val hostName: String = "Host",
    val createdAt: Long = System.currentTimeMillis(),
    val status: RoomStatus = RoomStatus.OPEN,
    val rules: QuizRules = QuizRules(),
    val questions: List<Question> = emptyList()
)
