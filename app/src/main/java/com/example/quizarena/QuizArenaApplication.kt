package com.example.quizarena

import android.app.Application
import com.example.quizarena.data.local.QuizDatabase
import com.example.quizarena.data.remote.FirestoreQuizRoomRepository
import com.example.quizarena.data.repository.QuestionRepository
import com.example.quizarena.data.repository.QuizRoomRepository

class QuizArenaApplication : Application() {

    val database: QuizDatabase by lazy {
        QuizDatabase.getInstance(this)
    }

    val questionRepository: QuestionRepository by lazy {
        QuestionRepository(database.questionDao())
    }

    val quizRoomRepository: QuizRoomRepository by lazy {
        FirestoreQuizRoomRepository()
    }
}
