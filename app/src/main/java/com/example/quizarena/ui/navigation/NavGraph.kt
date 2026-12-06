package com.example.quizarena.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.example.quizarena.ui.screens.bank.QuestionBankScreen
import com.example.quizarena.ui.screens.create.CreateSetScreen
import com.example.quizarena.ui.screens.home.HomeScreen
import com.example.quizarena.ui.screens.host.ConfigureRoomScreen
import com.example.quizarena.ui.screens.host.HostRoomScreen
import com.example.quizarena.ui.screens.join.JoinRoomScreen
import com.example.quizarena.ui.screens.join.QuizPreviewScreen
import com.example.quizarena.ui.screens.play.QuizPlayScreen

@Composable
fun QuizArenaNavGraph(navController: NavHostController) {
    NavHost(
        navController = navController,
        startDestination = Screen.Home.route
    ) {
        composable(Screen.Home.route) {
            HomeScreen(
                onNavigateToBank = { navController.navigate(Screen.QuestionBank.route) },
                onNavigateToCreate = { navController.navigate(Screen.CreateSet.route) },
                onNavigateToJoin = { navController.navigate(Screen.JoinRoom.route) }
            )
        }

        composable(Screen.QuestionBank.route) {
            QuestionBankScreen(
                onNavigateBack = { navController.popBackStack() },
                onNavigateToCreate = { navController.navigate(Screen.CreateSet.route) },
                onHostQuiz = { setId -> navController.navigate(Screen.ConfigureRoom.createRoute(setId)) },
                onSoloPlay = { setId -> navController.navigate(Screen.SoloPlay.createRoute(setId)) }
            )
        }

        composable(Screen.CreateSet.route) {
            CreateSetScreen(
                onNavigateBack = { navController.popBackStack() },
                onSetSaved = { navController.popBackStack() }
            )
        }

        composable(
            route = Screen.ConfigureRoom.route,
            arguments = listOf(navArgument("setId") { type = NavType.LongType })
        ) { backStackEntry ->
            val setId = backStackEntry.arguments?.getLong("setId") ?: 0L
            ConfigureRoomScreen(
                setId = setId,
                onNavigateBack = { navController.popBackStack() },
                onStartSoloPlay = { targetSetId, _ ->
                    navController.navigate(Screen.SoloPlay.createRoute(targetSetId))
                },
                onRoomCreated = { roomId ->
                    navController.navigate(Screen.HostRoom.createRoute(roomId)) {
                        popUpTo(Screen.Home.route)
                    }
                }
            )
        }

        composable(
            route = Screen.HostRoom.route,
            arguments = listOf(navArgument("roomId") { type = NavType.StringType })
        ) { backStackEntry ->
            val roomId = backStackEntry.arguments?.getString("roomId") ?: ""
            HostRoomScreen(
                roomId = roomId,
                onNavigateHome = {
                    navController.popBackStack(Screen.Home.route, inclusive = false)
                }
            )
        }

        composable(
            route = Screen.SoloPlay.route,
            arguments = listOf(navArgument("setId") { type = NavType.LongType })
        ) { backStackEntry ->
            val setId = backStackEntry.arguments?.getLong("setId") ?: 0L
            QuizPlayScreen(
                setId = setId,
                onNavigateBack = { navController.popBackStack() },
                onQuizCompleted = { navController.popBackStack(Screen.Home.route, inclusive = false) }
            )
        }

        composable(Screen.JoinRoom.route) {
            JoinRoomScreen(
                onNavigateBack = { navController.popBackStack() },
                onJoinRoom = { roomId, name ->
                    navController.navigate(Screen.QuizPreview.createRoute(roomId, name))
                }
            )
        }

        composable(
            route = Screen.QuizPreview.route,
            arguments = listOf(
                navArgument("roomId") { type = NavType.StringType },
                navArgument("participantName") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val roomId = backStackEntry.arguments?.getString("roomId") ?: ""
            val participantName = backStackEntry.arguments?.getString("participantName") ?: ""
            QuizPreviewScreen(
                roomId = roomId,
                participantName = participantName,
                onNavigateBack = { navController.popBackStack() },
                onStartQuiz = {
                    navController.navigate(Screen.QuizPlay.createRoute(roomId, participantName))
                }
            )
        }

        composable(
            route = Screen.QuizPlay.route,
            arguments = listOf(
                navArgument("roomId") { type = NavType.StringType },
                navArgument("participantName") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val roomId = backStackEntry.arguments?.getString("roomId") ?: ""
            val participantName = backStackEntry.arguments?.getString("participantName") ?: ""
            QuizPlayScreen(
                roomId = roomId,
                participantName = participantName,
                onNavigateBack = { navController.popBackStack() },
                onQuizCompleted = { navController.popBackStack(Screen.Home.route, inclusive = false) }
            )
        }
    }
}
