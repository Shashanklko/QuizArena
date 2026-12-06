package com.example.quizarena.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.quizarena.data.local.dao.QuestionDao
import com.example.quizarena.data.local.entity.QuestionEntity
import com.example.quizarena.data.local.entity.QuestionSetEntity

@Database(
    entities = [QuestionSetEntity::class, QuestionEntity::class],
    version = 1,
    exportSchema = false
)
abstract class QuizDatabase : RoomDatabase() {

    abstract fun questionDao(): QuestionDao

    companion object {
        @Volatile
        private var INSTANCE: QuizDatabase? = null

        fun getInstance(context: Context): QuizDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    QuizDatabase::class.java,
                    "quiz_arena.db"
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
