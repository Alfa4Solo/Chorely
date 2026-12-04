
package com.chorly.app.navigation

import android.content.ActivityNotFoundException
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.ClipEntry
import androidx.core.net.toUri
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.chorly.app.ui.PrivacyPolicyScreen
import com.chorly.app.ui.auth.AuthViewModel
import com.chorly.app.ui.auth.CheckMailScreen
import com.chorly.app.ui.auth.EmailScreen
import com.chorly.app.ui.auth.NameScreen
import com.chorly.app.ui.family.CreateFamilyScreen
import com.chorly.app.ui.family.FamilyMembersScreen
import com.chorly.app.ui.family.FamilyOnboardingScreen
import com.chorly.app.ui.family.FamilyMemberUi
import com.chorly.app.ui.family.FamilyRatingUi
import com.chorly.app.ui.family.FamilyUi
import com.chorly.app.ui.family.JoinFamilyScreen
import com.chorly.app.ui.health.HealthScreen
import com.chorly.app.ui.splash.SplashScreen
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.seconds

@Composable
fun AppNavHost(authCompleted: Boolean = false) {
    val navController = rememberNavController()
    val context = LocalContext.current

    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()

    var enteredEmail by rememberSaveable {
        mutableStateOf("")
    }

    var currentFamilyName by rememberSaveable {
        mutableStateOf("Наша семья")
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
        // Проверка соединения с backend
        composable(AppRoutes.HEALTH) {
            HealthScreen(
                viewModel = hiltViewModel()
            )
        }

        // Заставка
        composable(AppRoutes.SPLASH) {
            LaunchedEffect(Unit) {
                delay(2.seconds)

                navController.navigate(AppRoutes.EMAIL) {
                    popUpTo(AppRoutes.SPLASH) {
                        inclusive = true
                    }
                }
            }

            SplashScreen()
        }

        // Ввод почты и отправка magic-link
        composable(AppRoutes.EMAIL) {
            val authViewModel: AuthViewModel = hiltViewModel()
            val uiState by authViewModel.uiState.collectAsState()

            LaunchedEffect(uiState.isSuccess) {
                if (uiState.isSuccess) {
                    navController.navigate(AppRoutes.CHECK_MAIL)
                }
            }

            EmailScreen(
                onGetLink = { email ->
                    enteredEmail = email
                    authViewModel.sendMagicLink(email)
                },
                isLoading = uiState.isLoading,
                error = uiState.error,
                onPrivacyPolicy = {
                    navController.navigate(AppRoutes.PRIVACY_POLICY)
                }
            )
        }

        // Политика конфиденциальности
        composable(AppRoutes.PRIVACY_POLICY) {
            PrivacyPolicyScreen(
                onBack = {
                    navController.popBackStack()
                }
            )
        }

        // Проверка почты
        composable(AppRoutes.CHECK_MAIL) { checkMailEntry ->
            val emailEntry = remember(checkMailEntry) {
                navController.getBackStackEntry(AppRoutes.EMAIL)
            }

            val authViewModel: AuthViewModel = hiltViewModel(emailEntry)

            CheckMailScreen(
                email = enteredEmail,

                onOpenMail = {
                    val emailIntent = Intent(
                        Intent.ACTION_SENDTO,
                        "mailto:".toUri()
                    )

                    try {
                        context.startActivity(
                            Intent.createChooser(
                                emailIntent,
                                "Выберите почтовое приложение"
                            )
                        )
                    } catch (_: ActivityNotFoundException) {
                        Toast.makeText(
                            context,
                            "На устройстве не найдено почтовое приложение",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                },

                onChangeEmail = {
                    authViewModel.resetState()
                    navController.popBackStack()
                },

                onTestContinue = {
                    navController.navigate(AppRoutes.NAME)
                }
            )
        }

        // Ввод имени
        composable(AppRoutes.NAME) {
            NameScreen(
                onContinue = { _ ->
                    navController.navigate(AppRoutes.FAMILY_ONBOARDING) {
                        popUpTo(AppRoutes.NAME) {
                            inclusive = true
                        }
                    }
                }
            )
        }

        // Выбор семейного действия
        composable(AppRoutes.FAMILY_ONBOARDING) {
            FamilyOnboardingScreen(
                onCreateFamily = {
                    navController.navigate(AppRoutes.CREATE_FAMILY)
                },
                onJoinFamily = {
                    navController.navigate(AppRoutes.JOIN_FAMILY)
                }
            )
        }

        // Создание семьи
        composable(AppRoutes.CREATE_FAMILY) {
            CreateFamilyScreen(
                onBack = {
                    navController.popBackStack()
                },
                onCreate = { familyName ->
                    currentFamilyName = familyName
                    navController.navigate(AppRoutes.FAMILY_MEMBERS)
                }
            )
        }

        // Присоединение к семье
        composable(AppRoutes.JOIN_FAMILY) {
            JoinFamilyScreen(
                onBack = {
                    navController.popBackStack()
                },
                onCheckCode = { _ ->
                    // Позже подключим проверку кода через backend.
                },
                onJoinFamily = { _ ->
                    currentFamilyName = "Наша семья"
                    navController.navigate(AppRoutes.FAMILY_MEMBERS)
                }
            )
        }

        // Экран участников семьи
        composable(AppRoutes.FAMILY_MEMBERS) {
            FamilyMembersScreen(
                family = FamilyUi(
                    familyGroupId = 1L,
                    name = currentFamilyName,
                    ownerId = 1L,
                    inviteCode = "AB12CD34",
                    createdAt = ""
                ),

                members = listOf(
                    FamilyMemberUi(
                        userId = 1L,
                        email = "parent@example.com",
                        name = "Мама",
                        role = "PARENT",
                        roleDisplayName = "Родитель",
                        isOwner = true,
                        familyJoinedAt = ""
                    ),
                    FamilyMemberUi(
                        userId = 2L,
                        email = "child@example.com",
                        name = "Алиса",
                        role = "CHILD",
                        roleDisplayName = "Ребёнок",
                        isOwner = false,
                        familyJoinedAt = ""
                    ),
                    FamilyMemberUi(
                        userId = 3L,
                        email = "child2@example.com",
                        name = "Саша",
                        role = "CHILD",
                        roleDisplayName = "Ребёнок",
                        isOwner = false,
                        familyJoinedAt = ""
                    )
                ),

                ratings = listOf(
                    FamilyRatingUi(
                        userId = 1L,
                        name = "Мама",
                        roleDisplayName = "Родитель",
                        points = 120,
                        rank = 1
                    ),
                    FamilyRatingUi(
                        userId = 2L,
                        name = "Алиса",
                        roleDisplayName = "Ребёнок",
                        points = 85,
                        rank = 2
                    ),
                    FamilyRatingUi(
                        userId = 3L,
                        name = "Саша",
                        roleDisplayName = "Ребёнок",
                        points = 60,
                        rank = 3
                    )
                ),

                onCopyInviteCode = { code ->
                    scope.launch {
                        clipboard.setClipEntry(
                            ClipEntry(
                                android.content.ClipData.newPlainText(
                                    "Код семьи",
                                    code
                                )
                            )
                        )
                    }
                },

                onCopyInviteLink = {
                    scope.launch {
                        clipboard.setClipEntry(
                            ClipEntry(
                                android.content.ClipData.newPlainText(
                                    "Ссылка на RuStore",
                                    "Ссылка на RuStore"
                                )
                            )
                        )
                    }
                }
            )
        }
    }
}
