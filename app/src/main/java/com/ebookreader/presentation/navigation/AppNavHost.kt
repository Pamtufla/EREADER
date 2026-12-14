package com.ebookreader.presentation.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.IntOffset
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.ebookreader.presentation.library.LibraryScreen
import com.ebookreader.presentation.placeholder.EmptyPanelScreen
import com.ebookreader.reader.ReaderScreen
import com.ebookreader.presentation.settings.SettingsScreen
import com.ebookreader.ui.components.AppDivider
import com.ebookreader.ui.components.AppTab
import com.ebookreader.ui.theme.AppTheme

object Routes {
    const val LIBRARY = "library"
    const val ACTIVITY = "activity"
    const val ANNOTATIONS = "annotations"
    const val SETTINGS = "settings"
    const val READER = "reader/{bookId}"
    fun reader(bookId: Long) = "reader/$bookId"
}

private val TopLevel = listOf(
    Routes.LIBRARY to "Biblioteca",
    Routes.ACTIVITY to "Actividad",
    Routes.ANNOTATIONS to "Anotaciones",
    Routes.SETTINGS to "Ajustes",
)

@Composable
fun AppNavHost() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val route = backStackEntry?.destination?.route
    val showBar = route != null && TopLevel.any { it.first == route }
    val colors = AppTheme.colors
    val motion = AppTheme.motion

    Column(Modifier.fillMaxSize().background(colors.background)) {
        NavHost(
            navController = navController,
            startDestination = Routes.LIBRARY,
            modifier = Modifier.weight(1f),
            enterTransition = {
                fadeIn(motion.interfaceIn<Float>()) +
                    slideInHorizontally(motion.interfaceIn<IntOffset>()) { it / 16 }
            },
            exitTransition = { fadeOut(motion.interfaceOut<Float>()) },
            popEnterTransition = { fadeIn(motion.interfaceIn<Float>()) },
            popExitTransition = {
                fadeOut(motion.interfaceOut<Float>()) +
                    slideOutHorizontally(motion.interfaceOut<IntOffset>()) { it / 16 }
            },
        ) {
            composable(Routes.LIBRARY) {
                LibraryScreen(onOpenBook = { navController.navigate(Routes.reader(it)) })
            }
            composable(Routes.ACTIVITY) {
                EmptyPanelScreen(
                    title = "Actividad",
                    message = "Aquí verás tu tiempo de lectura, tus rachas y tus objetivos.",
                )
            }
            composable(Routes.ANNOTATIONS) {
                EmptyPanelScreen(
                    title = "Anotaciones",
                    message = "Tus marcadores, subrayados y notas aparecerán aquí.",
                )
            }
            composable(Routes.SETTINGS) { SettingsScreen() }
            composable(
                route = Routes.READER,
                arguments = listOf(navArgument("bookId") { type = NavType.LongType }),
            ) {
                ReaderScreen(onBack = { navController.popBackStack() })
            }
        }

        AnimatedVisibility(
            visible = showBar,
            enter = fadeIn(motion.interfaceIn<Float>()),
            exit = fadeOut(motion.interfaceOut<Float>()),
        ) {
            Column(Modifier.fillMaxWidth().background(colors.background).navigationBarsPadding()) {
                AppDivider()
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    TopLevel.forEach { (target, label) ->
                        AppTab(
                            label = label,
                            selected = route == target,
                            onClick = {
                                if (route != target) {
                                    navController.navigate(target) {
                                        popUpTo(Routes.LIBRARY) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}
