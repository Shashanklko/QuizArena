package com.example.quizarena.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.example.quizarena.data.local.entity.QuestionEntity
import com.example.quizarena.data.local.entity.QuestionSetEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface QuestionDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuestionSet(set: QuestionSetEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuestions(questions: List<QuestionEntity>)

    @Query("SELECT * FROM question_sets ORDER BY createdAt DESC")
    fun getAllQuestionSets(): Flow<List<QuestionSetEntity>>

    @Query("SELECT * FROM question_sets WHERE id = :setId LIMIT 1")
    suspend fun getQuestionSetById(setId: Long): QuestionSetEntity?

    @Query("SELECT * FROM questions WHERE setId = :setId ORDER BY id ASC")
    fun getQuestionsForSet(setId: Long): Flow<List<QuestionEntity>>

    @Query("SELECT * FROM questions WHERE setId = :setId ORDER BY id ASC")
    suspend fun getQuestionsForSetSync(setId: Long): List<QuestionEntity>

    @Query("SELECT COUNT(*) FROM questions WHERE setId = :setId")
    fun getQuestionCountForSet(setId: Long): Flow<Int>

    @Delete
    suspend fun deleteQuestionSet(set: QuestionSetEntity)

    @Query("DELETE FROM question_sets WHERE id = :setId")
    suspend fun deleteQuestionSetById(setId: Long)

    @Transaction
    suspend fun saveFullQuestionSet(
        set: QuestionSetEntity,
        questions: List<QuestionEntity>
    ): Long {
        val setId = insertQuestionSet(set)
        val linkedQuestions = questions.map { it.copy(setId = setId) }
        insertQuestions(linkedQuestions)
        return setId
    }
}
