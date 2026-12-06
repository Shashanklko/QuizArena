package com.example.quizarena.data.remote

import com.example.quizarena.data.repository.QuizRoomRepository
import com.example.quizarena.model.ParticipantSubmission
import com.example.quizarena.model.Question
import com.example.quizarena.model.QuestionSet
import com.example.quizarena.model.QuestionType
import com.example.quizarena.model.QuizResult
import com.example.quizarena.model.QuizRoom
import com.example.quizarena.model.QuizRules
import com.example.quizarena.model.RoomStatus
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.util.UUID

class FirestoreQuizRoomRepository(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(),
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) : QuizRoomRepository {

    private suspend fun ensureAuthenticated() {
        if (auth.currentUser == null) {
            try {
                auth.signInAnonymously().await()
            } catch (_: Exception) {
                // If offline or anonymous auth not enabled yet, proceed with guest access
            }
        }
    }

    override suspend fun publishRoom(
        roomId: String,
        set: QuestionSet,
        rules: QuizRules,
        hostName: String
    ): Result<String> {
        return runCatching {
            ensureAuthenticated()
            val normalizedCode = roomId.trim().uppercase()

            val questionsPayload = set.questions.map { q ->
                mapOf(
                    "id" to q.id,
                    "text" to q.text,
                    "type" to q.type.name,
                    "options" to q.options,
                    "correctAnswer" to q.correctAnswer
                )
            }

            val rulesPayload = mapOf(
                "timeLimitMinutes" to rules.timeLimitMinutes,
                "negativeMarking" to rules.negativeMarking,
                "penaltyPerWrong" to rules.penaltyPerWrong,
                "shuffleQuestions" to rules.shuffleQuestions,
                "shuffleOptions" to rules.shuffleOptions,
                "preventBacktrack" to rules.preventBacktrack
            )

            val roomData = mapOf(
                "roomId" to normalizedCode,
                "title" to set.title,
                "description" to set.description,
                "hostName" to hostName,
                "createdAt" to System.currentTimeMillis(),
                "status" to RoomStatus.OPEN.name,
                "rules" to rulesPayload,
                "questions" to questionsPayload
            )

            firestore.collection("rooms")
                .document(normalizedCode)
                .set(roomData)
                .await()

            normalizedCode
        }
    }

    @Suppress("UNCHECKED_CAST")
    override suspend fun getRoom(roomId: String): Result<QuizRoom> {
        return runCatching {
            ensureAuthenticated()
            val normalizedCode = roomId.trim().uppercase()
            val snapshot = firestore.collection("rooms")
                .document(normalizedCode)
                .get()
                .await()

            if (!snapshot.exists()) {
                throw IllegalArgumentException("Room '$roomId' not found. Please verify the code.")
            }

            val statusStr = snapshot.getString("status") ?: RoomStatus.OPEN.name
            if (statusStr == RoomStatus.CLOSED.name) {
                throw IllegalStateException("This quiz room has been closed by the host.")
            }

            val title = snapshot.getString("title") ?: "Quiz Room"
            val description = snapshot.getString("description") ?: ""
            val hostName = snapshot.getString("hostName") ?: "Host"
            val createdAt = snapshot.getLong("createdAt") ?: System.currentTimeMillis()

            val rulesMap = snapshot.get("rules") as? Map<String, Any> ?: emptyMap()
            val rules = QuizRules(
                timeLimitMinutes = (rulesMap["timeLimitMinutes"] as? Long)?.toInt() ?: 10,
                negativeMarking = rulesMap["negativeMarking"] as? Boolean ?: false,
                penaltyPerWrong = (rulesMap["penaltyPerWrong"] as? Double) ?: 0.25,
                shuffleQuestions = rulesMap["shuffleQuestions"] as? Boolean ?: true,
                shuffleOptions = rulesMap["shuffleOptions"] as? Boolean ?: true,
                preventBacktrack = rulesMap["preventBacktrack"] as? Boolean ?: false
            )

            val rawQuestions = snapshot.get("questions") as? List<Map<String, Any>> ?: emptyList()
            val questions = rawQuestions.mapIndexed { index, qMap ->
                val typeStr = qMap["type"] as? String ?: "MCQ"
                val type = if (typeStr == "FILL_BLANK") QuestionType.FILL_BLANK else QuestionType.MCQ
                val rawOptions = qMap["options"] as? List<String> ?: emptyList()
                Question(
                    id = (qMap["id"] as? Long) ?: (index + 1).toLong(),
                    text = qMap["text"] as? String ?: "",
                    type = type,
                    options = rawOptions,
                    correctAnswer = qMap["correctAnswer"] as? String ?: ""
                )
            }

            QuizRoom(
                roomId = normalizedCode,
                title = title,
                description = description,
                hostName = hostName,
                createdAt = createdAt,
                status = RoomStatus.valueOf(statusStr),
                rules = rules,
                questions = questions
            )
        }
    }

    override fun observeRoomSubmissions(roomId: String): Flow<List<ParticipantSubmission>> = callbackFlow {
        val normalizedCode = roomId.trim().uppercase()
        val listener = firestore.collection("rooms")
            .document(normalizedCode)
            .collection("submissions")
            .orderBy("score", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }

                val list = snapshot?.documents?.mapNotNull { doc ->
                    val participantId = doc.getString("participantId") ?: doc.id
                    val participantName = doc.getString("participantName") ?: "Participant"
                    val submittedAt = doc.getLong("submittedAt") ?: System.currentTimeMillis()
                    val score = doc.getDouble("score") ?: 0.0
                    val maxScore = doc.getDouble("maxScore") ?: 0.0
                    val percentage = doc.getLong("percentage")?.toInt() ?: 0
                    val correctCount = doc.getLong("correctCount")?.toInt() ?: 0
                    val wrongCount = doc.getLong("wrongCount")?.toInt() ?: 0
                    val unattemptedCount = doc.getLong("unattemptedCount")?.toInt() ?: 0
                    val timeTakenSeconds = doc.getLong("timeTakenSeconds")?.toInt() ?: 0

                    ParticipantSubmission(
                        participantId = participantId,
                        participantName = participantName,
                        submittedAt = submittedAt,
                        score = score,
                        maxScore = maxScore,
                        percentage = percentage,
                        correctCount = correctCount,
                        wrongCount = wrongCount,
                        unattemptedCount = unattemptedCount,
                        timeTakenSeconds = timeTakenSeconds
                    )
                } ?: emptyList()

                trySend(list)
            }

        awaitClose {
            listener.remove()
        }
    }

    override suspend fun submitParticipantResult(
        roomId: String,
        participantName: String,
        result: QuizResult
    ): Result<Unit> {
        return runCatching {
            ensureAuthenticated()
            val normalizedCode = roomId.trim().uppercase()
            val participantId = UUID.randomUUID().toString()

            val submissionData = mapOf(
                "participantId" to participantId,
                "participantName" to participantName.ifBlank { "Anonymous Student" },
                "submittedAt" to System.currentTimeMillis(),
                "score" to result.score,
                "maxScore" to result.maxScore,
                "percentage" to result.percentage,
                "correctCount" to result.correctCount,
                "wrongCount" to result.wrongCount,
                "unattemptedCount" to result.unattemptedCount,
                "timeTakenSeconds" to result.timeTakenSeconds
            )

            firestore.collection("rooms")
                .document(normalizedCode)
                .collection("submissions")
                .document(participantId)
                .set(submissionData)
                .await()

            Unit
        }
    }

    override suspend fun closeRoom(roomId: String): Result<Unit> {
        return runCatching {
            ensureAuthenticated()
            val normalizedCode = roomId.trim().uppercase()
            firestore.collection("rooms")
                .document(normalizedCode)
                .update("status", RoomStatus.CLOSED.name)
                .await()
            Unit
        }
    }
}
