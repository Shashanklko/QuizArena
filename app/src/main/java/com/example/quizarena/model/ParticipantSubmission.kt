package com.example.quizarena.model

import kotlinx.serialization.Serializable

@Serializable
data class ParticipantSubmission(
    val participantId: String,
    val participantName: String,
    val submittedAt: Long = System.currentTimeMillis(),
    val score: Double,
    val maxScore: Double,
    val percentage: Int,
    val correctCount: Int,
    val wrongCount: Int,
    val unattemptedCount: Int,
    val timeTakenSeconds: Int
)
