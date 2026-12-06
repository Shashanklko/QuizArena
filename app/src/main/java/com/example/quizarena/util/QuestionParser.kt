package com.example.quizarena.util

import com.example.quizarena.model.Question
import com.example.quizarena.model.QuestionType
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

object QuestionParser {

    private val jsonConfig = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
        encodeDefaults = true
    }

    const val SAMPLE_JSON = """[
  {
    "text": "What is the declarative UI toolkit for modern Android development?",
    "type": "MCQ",
    "options": [
      "XML Layouts",
      "Jetpack Compose",
      "Flutter",
      "React Native"
    ],
    "correctAnswer": "Jetpack Compose"
  },
  {
    "text": "Which component in Android Architecture is responsible for holding UI state in a lifecycle-conscious way?",
    "type": "MCQ",
    "options": [
      "Service",
      "BroadcastReceiver",
      "ViewModel",
      "ContentProvider"
    ],
    "correctAnswer": "ViewModel"
  },
  {
    "text": "The primary database abstraction library provided by Android Jetpack is named ____.",
    "type": "FILL_BLANK",
    "options": [],
    "correctAnswer": "Room"
  }
]"""

    const val SAMPLE_TEXT_TEMPLATE = """Q: What is the declarative UI toolkit for modern Android?
A: XML Layouts
B: Jetpack Compose
C: Flutter
D: React Native
ANS: B

Q: The primary database abstraction library provided by Android Jetpack is named ____.
ANS: Room"""

    /**
     * Parses a JSON string containing a list of questions, or an object containing a questions array.
     * Supports various naming conventions:
     * - text, question, questionText, prompt
     * - type (MCQ, MULTIPLE_CHOICE, FILL_BLANK, BLANK, etc.)
     * - options, choices, answers
     * - correctAnswer, answer, correct, correct_answer
     */
    fun parseJson(jsonString: String): Result<List<Question>> {
        return runCatching {
            // Strip UTF-8 BOM if present
            val sanitized = jsonString.trim().removePrefix("\uFEFF").trim()
            if (sanitized.isBlank()) {
                throw IllegalArgumentException("The JSON content is empty.")
            }

            // Try standard deserialization first
            try {
                val list = jsonConfig.decodeFromString<List<Question>>(sanitized)
                if (list.isNotEmpty()) {
                    return@runCatching list.mapIndexed { index, q ->
                        validateAndNormalizeQuestion(q, index + 1)
                    }
                }
            } catch (_: Exception) {
                // Fall back to flexible dynamic element parsing below
            }

            // Dynamic AST parsing to accommodate AI/web export variances
            val rootElement: JsonElement = jsonConfig.parseToJsonElement(sanitized)
            val jsonArray: JsonArray = when {
                rootElement is JsonArray -> rootElement
                rootElement is JsonObject -> {
                    // Look for common wrapper array keys like "questions", "quiz", "data", "items"
                    val foundArray = rootElement["questions"] as? JsonArray
                        ?: rootElement["quiz"] as? JsonArray
                        ?: rootElement["data"] as? JsonArray
                        ?: rootElement["items"] as? JsonArray
                        ?: throw IllegalArgumentException("Could not find a list of questions in the JSON. Root must be a list [ ... ] or contain a 'questions' array.")
                    foundArray
                }
                else -> throw IllegalArgumentException("Invalid JSON format. Expected a JSON Array [ ... ].")
            }

            if (jsonArray.isEmpty()) {
                throw IllegalArgumentException("The JSON file contains 0 questions.")
            }

            jsonArray.mapIndexed { index, elem ->
                parseJsonElementToQuestion(elem, index + 1)
            }
        }
    }

    private fun parseJsonElementToQuestion(elem: JsonElement, index: Int): Question {
        if (elem !is JsonObject) {
            throw IllegalArgumentException("Question #$index is not a valid JSON object.")
        }

        // Flexible key resolution for question text
        val text = elem["text"]?.jsonPrimitive?.content
            ?: elem["question"]?.jsonPrimitive?.content
            ?: elem["questionText"]?.jsonPrimitive?.content
            ?: elem["prompt"]?.jsonPrimitive?.content
            ?: elem["title"]?.jsonPrimitive?.content
            ?: ""

        // Flexible key resolution for options
        val rawOptions = elem["options"]?.jsonArray
            ?: elem["choices"]?.jsonArray
            ?: elem["answers"]?.jsonArray
        val optionsList = rawOptions?.mapNotNull { it.jsonPrimitive.content.trim() }?.filter { it.isNotBlank() } ?: emptyList()

        // Flexible key resolution for correct answer
        val answerRaw = elem["correctAnswer"]?.jsonPrimitive?.content
            ?: elem["answer"]?.jsonPrimitive?.content
            ?: elem["correct"]?.jsonPrimitive?.content
            ?: elem["correct_answer"]?.jsonPrimitive?.content
            ?: ""

        // Flexible question type resolution
        val typeStr = elem["type"]?.jsonPrimitive?.content?.trim()?.uppercase() ?: ""
        val type = when {
            typeStr.contains("FILL") || typeStr.contains("BLANK") -> QuestionType.FILL_BLANK
            typeStr.contains("MCQ") || typeStr.contains("MULTIPLE") || typeStr.contains("CHOICE") -> QuestionType.MCQ
            optionsList.isNotEmpty() -> QuestionType.MCQ
            else -> QuestionType.FILL_BLANK
        }

        val finalAnswer = resolveAnswerValue(answerRaw, optionsList, type, index)

        val question = Question(
            text = text.trim(),
            type = type,
            options = if (type == QuestionType.MCQ) optionsList else emptyList(),
            correctAnswer = finalAnswer
        )

        return validateAndNormalizeQuestion(question, index)
    }

    /**
     * Parses bulk plain text formatted with Q:, A:, B:, C:, D:, ANS: prefixes.
     * Robust against:
     * - Windows CRLF (\r\n) & Linux LF (\n)
     * - Numbered questions: "1. Q: ...", "1) What is...", "Q1: ..."
     * - Numbered options: "1) ...", "1. ...", "A) ...", "A. ...", "(A) ..."
     * - Answer markers: "ANS:", "ANSWER:", "Ans -", "Answer:", "Correct:"
     */
    fun parseBulkText(rawText: String): Result<List<Question>> {
        return runCatching {
            val normalized = rawText.replace("\r\n", "\n").replace("\r", "\n").trim()
            if (normalized.isBlank()) {
                throw IllegalArgumentException("Pasted text is empty. Please paste your questions.")
            }

            // Split on 1 or more consecutive empty lines
            var blocks = normalized.split(Regex("\n\\s*\n+"))
                .map { it.trim() }
                .filter { it.isNotBlank() }

            // If only 1 huge block was formed (e.g. no blank lines), try splitting before each "Q:" or "\d+[\.)]\s"
            if (blocks.size == 1 && (blocks[0].count { it == '\n' } > 6)) {
                val alternativeSplit = blocks[0].split(Regex("(?m)(?=^(?:Q\\s*\\d*[:\\.\\)]|\\d+[\\.\\)]\\s*Q?))"))
                    .map { it.trim() }
                    .filter { it.isNotBlank() }
                if (alternativeSplit.size > 1) {
                    blocks = alternativeSplit
                }
            }

            if (blocks.isEmpty()) {
                throw IllegalArgumentException("No question blocks found. Separate each question with a blank line.")
            }

            blocks.mapIndexed { index, block ->
                parseSingleTextBlock(block, index + 1)
            }
        }
    }

    private fun parseSingleTextBlock(block: String, questionIndex: Int): Question {
        val lines = block.lines().map { it.trim() }.filter { it.isNotBlank() }
        var questionText = ""
        val options = mutableListOf<String>()
        var answerRaw = ""

        for (line in lines) {
            when {
                // Answer line detection: "ANS:", "ANSWER:", "Correct:", "Ans -", etc.
                Regex("^(?i)(ANS|ANSWER|CORRECT(?:\\s*ANSWER)?)\\s*[:\\-=\\)]\\s*(.*)").matches(line) -> {
                    val match = Regex("^(?i)(ANS|ANSWER|CORRECT(?:\\s*ANSWER)?)\\s*[:\\-=\\)]\\s*(.*)").find(line)
                    answerRaw = match?.groupValues?.get(2)?.trim() ?: ""
                }

                // Question line detection: "Q:", "Q1:", "1. Q: ...", "1) What is...", "Q. ..."
                Regex("^(?i)(?:\\d+[\\.\\)]\\s*)?Q\\s*\\d*\\s*[:\\.\\-]?\\s*(.*)").matches(line) -> {
                    val match = Regex("^(?i)(?:\\d+[\\.\\)]\\s*)?Q\\s*\\d*\\s*[:\\.\\-]?\\s*(.*)").find(line)
                    questionText = match?.groupValues?.get(1)?.trim() ?: ""
                }

                // If question line doesn't have "Q:" but starts like "1. What is..." or "1) What is..."
                questionText.isBlank() && Regex("^\\d+[\\.\\)]\\s*(.*)").matches(line) -> {
                    questionText = line.replaceFirst(Regex("^\\d+[\\.\\)]\\s*"), "").trim()
                }

                // MCQ option lines: "A:", "A.", "A)", "(A)", "[A]", "1)", "1."
                Regex("^(?:\\(?([A-Da-d]|[1-4])\\)?[:\\.\\-\\)]|\\[([A-Da-d]|[1-4])\\])\\s*(.*)").matches(line) -> {
                    val optText = line.replaceFirst(Regex("^(?:\\(?([A-Da-d]|[1-4])\\)?[:\\.\\-\\)]|\\[([A-Da-d]|[1-4])\\])\\s*"), "").trim()
                    options.add(optText)
                }

                // Fallback for first line as question text if still blank
                questionText.isBlank() && options.isEmpty() -> {
                    questionText = line
                }
            }
        }

        if (questionText.isBlank()) {
            throw IllegalArgumentException("Question #$questionIndex is missing question text.")
        }
        if (answerRaw.isBlank()) {
            throw IllegalArgumentException("Question #$questionIndex is missing the answer ('ANS:').")
        }

        val type = if (options.isNotEmpty()) QuestionType.MCQ else QuestionType.FILL_BLANK
        val finalAnswer = resolveAnswerValue(answerRaw, options, type, questionIndex)

        val question = Question(
            text = questionText,
            type = type,
            options = options,
            correctAnswer = finalAnswer
        )
        return validateAndNormalizeQuestion(question, questionIndex)
    }

    private fun resolveAnswerValue(answerRaw: String, options: List<String>, type: QuestionType, index: Int): String {
        val trimmed = answerRaw.trim()
        if (type != QuestionType.MCQ) {
            return trimmed
        }

        // Clean out possible prefixes: "A) Paris" -> "A", "Option B" -> "B"
        val letterOnly = when {
            trimmed.matches(Regex("^(?i)(?:Option\\s*)?([A-D])[\\)\\.:]?.*")) -> {
                Regex("^(?i)(?:Option\\s*)?([A-D])[\\)\\.:]?.*").find(trimmed)?.groupValues?.get(1)?.uppercase() ?: ""
            }
            trimmed.matches(Regex("^[1-4]$")) -> {
                when (trimmed) {
                    "1" -> "A"
                    "2" -> "B"
                    "3" -> "C"
                    "4" -> "D"
                    else -> ""
                }
            }
            else -> ""
        }

        val letterIndex = when (letterOnly) {
            "A" -> 0
            "B" -> 1
            "C" -> 2
            "D" -> 3
            else -> -1
        }

        if (letterIndex in options.indices) {
            return options[letterIndex]
        }

        // Check if answer was written verbatim matching an option text
        val matchingOption = options.find { it.equals(trimmed, ignoreCase = true) }
        if (matchingOption != null) {
            return matchingOption
        }

        // If letter was given (e.g. 'A') but options didn't have index, or mismatched
        throw IllegalArgumentException(
            "Question #$index answer '$trimmed' does not match any of the provided options: ${options.joinToString { "'$it'" }}."
        )
    }

    private fun validateAndNormalizeQuestion(question: Question, index: Int): Question {
        if (question.text.isBlank()) {
            throw IllegalArgumentException("Question #$index text cannot be blank.")
        }
        if (question.correctAnswer.isBlank()) {
            throw IllegalArgumentException("Question #$index correct answer cannot be blank.")
        }
        if (question.type == QuestionType.MCQ) {
            if (question.options.size < 2) {
                throw IllegalArgumentException("MCQ Question #$index must have at least 2 options.")
            }
            val match = question.options.any { it.equals(question.correctAnswer.trim(), ignoreCase = true) }
            if (!match) {
                throw IllegalArgumentException("MCQ Question #$index correct answer '${question.correctAnswer}' is not in the options list.")
            }
        }
        return question.copy(
            text = question.text.trim(),
            options = question.options.map { it.trim() },
            correctAnswer = question.correctAnswer.trim()
        )
    }
}
