package com.example.quizarena.ui.navigation

sealed class Screen(val route: String) {
    data object Home : Screen("home")
    data object QuestionBank : Screen("question_bank")
    data object CreateSet : Screen("create_set")
    data object ConfigureRoom : Screen("configure_room/{setId}") {
        fun createRoute(setId: Long) = "configure_room/$setId"
    }
    data object HostRoom : Screen("host_room/{roomId}") {
        fun createRoute(roomId: String) = "host_room/$roomId"
    }
    data object JoinRoom : Screen("join_room")
    data object QuizPreview : Screen("quiz_preview/{roomId}/{participantName}") {
        fun createRoute(roomId: String, participantName: String) = "quiz_preview/$roomId/$participantName"
    }
    data object QuizPlay : Screen("quiz_play/{roomId}/{participantName}") {
        fun createRoute(roomId: String, participantName: String) = "quiz_play/$roomId/$participantName"
    }
    data object SoloPlay : Screen("solo_play/{setId}") {
        fun createRoute(setId: Long) = "solo_play/$setId"
    }
    data object Result : Screen("result/{score}/{totalQuestions}/{correct}/{wrong}/{timeTaken}") {
        fun createRoute(
            score: Float,
            totalQuestions: Int,
            correct: Int,
            wrong: Int,
            timeTaken: String
        ) = "result/$score/$totalQuestions/$correct/$wrong/$timeTaken"
    }
}
