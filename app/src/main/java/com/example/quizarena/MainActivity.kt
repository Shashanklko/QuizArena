package com.example.quizarena

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.navigation.compose.rememberNavController
import com.example.quizarena.ui.navigation.QuizArenaNavGraph
import com.example.quizarena.ui.theme.QuizArenaTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            QuizArenaTheme {
                val navController = rememberNavController()
                QuizArenaNavGraph(navController = navController)
            }
        }
    }
}
