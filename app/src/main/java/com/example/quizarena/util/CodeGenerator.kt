package com.example.quizarena.util

import kotlin.random.Random

object CodeGenerator {

    private const val ALLOWED_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"

    /**
     * Generates a 6-character room code in the format "QA-XXXX"
     * avoiding confusing characters (like 0, O, 1, I).
     */
    fun generateRoomCode(): String {
        val randomPart = (1..4)
            .map { ALLOWED_CHARS[Random.nextInt(ALLOWED_CHARS.length)] }
            .joinToString("")
        return "QA-$randomPart"
    }
}
