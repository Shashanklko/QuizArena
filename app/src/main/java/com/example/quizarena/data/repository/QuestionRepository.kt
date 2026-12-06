package com.example.quizarena.data.repository

import com.example.quizarena.data.local.dao.QuestionDao
import com.example.quizarena.data.local.entity.QuestionEntity
import com.example.quizarena.data.local.entity.QuestionSetEntity
import com.example.quizarena.model.Question
import com.example.quizarena.model.QuestionSet
import com.example.quizarena.model.QuestionType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class QuestionRepository(private val questionDao: QuestionDao) {

    fun getAllQuestionSets(): Flow<List<QuestionSet>> {
        return questionDao.getAllQuestionSets().map { entities ->
            entities.map { entity ->
                QuestionSet(
                    id = entity.id,
                    title = entity.title,
                    description = entity.description,
                    createdAt = entity.createdAt
                )
            }
        }
    }

    fun getQuestionCountForSet(setId: Long): Flow<Int> {
        return questionDao.getQuestionCountForSet(setId)
    }

    suspend fun getQuestionSetWithQuestions(setId: Long): QuestionSet? {
        val setEntity = questionDao.getQuestionSetById(setId) ?: return null
        val questionEntities = questionDao.getQuestionsForSetSync(setId)
        val questions = questionEntities.map { entity ->
            val options = listOfNotNull(entity.optionA, entity.optionB, entity.optionC, entity.optionD)
            Question(
                id = entity.id,
                setId = entity.setId,
                text = entity.questionText,
                type = if (entity.questionType == "FILL_BLANK") QuestionType.FILL_BLANK else QuestionType.MCQ,
                options = options,
                correctAnswer = entity.correctAnswer
            )
        }
        return QuestionSet(
            id = setEntity.id,
            title = setEntity.title,
            description = setEntity.description,
            createdAt = setEntity.createdAt,
            questions = questions
        )
    }

    suspend fun saveQuestionSet(
        title: String,
        description: String,
        questions: List<Question>
    ): Long {
        val setEntity = QuestionSetEntity(
            title = title,
            description = description
        )
        val questionEntities = questions.map { q ->
            val optA = q.options.getOrNull(0)
            val optB = q.options.getOrNull(1)
            val optC = q.options.getOrNull(2)
            val optD = q.options.getOrNull(3)
            QuestionEntity(
                setId = 0,
                questionText = q.text,
                questionType = q.type.name,
                optionA = optA,
                optionB = optB,
                optionC = optC,
                optionD = optD,
                correctAnswer = q.correctAnswer
            )
        }
        return questionDao.saveFullQuestionSet(setEntity, questionEntities)
    }

    suspend fun deleteQuestionSet(setId: Long) {
        questionDao.deleteQuestionSetById(setId)
    }
}
