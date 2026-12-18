package com.initforjesus.datenightquestions.ui

import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.initforjesus.datenightquestions.ui.home.HomeRoute
import com.initforjesus.datenightquestions.ui.question.QuestionRoute
import kotlinx.serialization.Serializable

@Serializable
internal object HomeDestination

@Serializable
internal object QuestionDestination

@Composable
fun DateNightNavHost() {
    val navController = rememberNavController()
    NavHost(navController = navController, startDestination = HomeDestination) {
        composable<HomeDestination> {
            HomeRoute(onDrawQuestion = { navController.navigate(QuestionDestination) })
        }
        composable<QuestionDestination> {
            QuestionRoute(onLeave = { navController.popBackStack() })
        }
    }
}
