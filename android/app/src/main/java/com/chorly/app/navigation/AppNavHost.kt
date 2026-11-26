package com.chorly.app.navigation

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.chorly.app.ui.auth.CheckMailScreen
import com.chorly.app.ui.auth.EmailScreen
import com.chorly.app.ui.auth.NameScreen
import com.chorly.app.ui.splash.SplashScreen
import kotlinx.coroutines.delay

@Composable
fun AppNavHost(authCompleted: Boolean = false) {
    val navController = rememberNavController()

    var enteredEmail by rememberSaveable {
        mutableStateOf("")
    }

    LaunchedEffect(authCompleted) {
        if (authCompleted) {
            navController.navigate(AppRoutes.NAME) {
                popUpTo(navController.graph.id) {
                    inclusive = true
                }
                launchSingleTop = true
            }
        }
    }

    NavHost(
        navController = navController,
        startDestination = AppRoutes.SPLASH,
        modifier = Modifier.fillMaxSize()
    ) {
        composable(AppRoutes.SPLASH) {
            LaunchedEffect(Unit) {
                delay(2000)

                navController.navigate(AppRoutes.EMAIL) {
                    popUpTo(AppRoutes.SPLASH) {
                        inclusive = true
                    }
                }
            }

            SplashScreen()
        }

        composable(AppRoutes.EMAIL) {
            EmailScreen(
                onGetLink = { email ->
                    enteredEmail = email
                    navController.navigate(AppRoutes.CHECK_MAIL)
                }
            )
        }

        composable(AppRoutes.CHECK_MAIL) {
            CheckMailScreen(
                email = enteredEmail,
                onChangeEmail = {
                    navController.popBackStack()
                }
            )
        }

        composable(AppRoutes.NAME) {
            NameScreen()
        }
    }
}