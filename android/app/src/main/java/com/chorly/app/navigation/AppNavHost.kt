package com.chorly.app.navigation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.chorly.app.ui.splash.SplashScreen

@Composable
fun AppNavHost() {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = AppRoutes.SPLASH,
        modifier = Modifier.fillMaxSize()
    ) {
        composable(AppRoutes.SPLASH) {
            SplashScreen()
        }

        composable(AppRoutes.HOME) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Button(
                    onClick = {
                        navController.navigate(AppRoutes.DETAILS)
                    }
                ) {
                    Text("Перейти на второй экран")
                }
            }
        }

        composable(AppRoutes.DETAILS) {
            Button(
                onClick = {
                    navController.popBackStack()
                }
            ) {
                Text("Вернуться назад")
            }
        }
    }
}