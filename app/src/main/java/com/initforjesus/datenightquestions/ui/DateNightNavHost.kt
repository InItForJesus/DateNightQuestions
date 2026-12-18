package com.initforjesus.datenightquestions.ui

import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.initforjesus.datenightquestions.ui.about.AboutScreen
import com.initforjesus.datenightquestions.ui.history.HistoryRoute
import com.initforjesus.datenightquestions.ui.home.HomeMenuActions
import com.initforjesus.datenightquestions.ui.home.HomeRoute
import com.initforjesus.datenightquestions.ui.manage.EditQuestionRoute
import com.initforjesus.datenightquestions.ui.manage.ManageQuestionsRoute
import com.initforjesus.datenightquestions.ui.question.QuestionRoute
import com.initforjesus.datenightquestions.ui.settings.SettingsRoute
import kotlinx.serialization.Serializable

@Serializable
internal object HomeDestination

@Serializable
internal object QuestionDestination

@Serializable
internal object ManageQuestionsDestination

/** Adds a question when [questionId] is [NEW], otherwise edits that question. */
@Serializable
internal data class EditQuestionDestination(val questionId: Long = NEW) {
    companion object {
        const val NEW = -1L
    }
}

@Serializable
internal object SettingsDestination

@Serializable
internal object HistoryDestination

@Serializable
internal object AboutDestination

@Composable
fun DateNightNavHost() {
    val navController = rememberNavController()
    val back: () -> Unit = { navController.popBackStack() }
    NavHost(navController = navController, startDestination = HomeDestination) {
        composable<HomeDestination> {
            HomeRoute(
                onDrawQuestion = { navController.navigate(QuestionDestination) },
                menuActions = HomeMenuActions(
                    onManageQuestions = { navController.navigate(ManageQuestionsDestination) },
                    onHistory = { navController.navigate(HistoryDestination) },
                    onSettings = { navController.navigate(SettingsDestination) },
                    onAbout = { navController.navigate(AboutDestination) },
                ),
            )
        }
        composable<QuestionDestination> { QuestionRoute(onLeave = back) }
        composable<ManageQuestionsDestination> {
            ManageQuestionsRoute(
                onBack = back,
                onAddQuestion = { navController.navigate(EditQuestionDestination()) },
                onEditQuestion = { navController.navigate(EditQuestionDestination(it.id)) },
            )
        }
        composable<EditQuestionDestination> { EditQuestionRoute(onDone = back) }
        composable<SettingsDestination> { SettingsRoute(onBack = back) }
        composable<HistoryDestination> { HistoryRoute(onBack = back) }
        composable<AboutDestination> { AboutScreen(onBack = back) }
    }
}
