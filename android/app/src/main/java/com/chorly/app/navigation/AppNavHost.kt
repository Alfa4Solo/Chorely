
package com.chorly.app.navigation

import android.content.ActivityNotFoundException
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.chorly.app.R
import com.chorly.app.data.family.FamilyResponse
import com.chorly.app.ui.PrivacyPolicyScreen
import com.chorly.app.ui.SettingsScreen
import com.chorly.app.ui.SettingsViewModel
import com.chorly.app.ui.auth.AuthViewModel
import com.chorly.app.ui.auth.CheckMailScreen
import com.chorly.app.ui.auth.EmailScreen
import com.chorly.app.ui.auth.NameScreen
import com.chorly.app.ui.components.ChorlyBottomBar
import com.chorly.app.ui.family.CreateFamilyScreen
import com.chorly.app.ui.family.FamilyMembersScreen
import com.chorly.app.ui.family.FamilyOnboardingScreen
import com.chorly.app.ui.family.FamilyMemberUi
import com.chorly.app.ui.family.FamilyRatingUi
import com.chorly.app.ui.family.FamilyUi
import com.chorly.app.ui.family.JoinFamilyScreen
import com.chorly.app.ui.family.FamilyJoinPreviewUi
import com.chorly.app.ui.family.FamilyViewModel
import com.chorly.app.ui.health.HealthScreen
import com.chorly.app.ui.splash.SplashScreen
import com.chorly.app.ui.tasks.TaskViewModel
import com.chorly.app.ui.tasks.TasksScreen
import com.chorly.app.ui.tasks.TaskAssigneeUi
import com.chorly.app.ui.points.PointsViewModel
import com.chorly.app.ui.points.PointsScreen
import com.chorly.app.ui.points.PointsHistoryScreen
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.seconds
import androidx.navigation.NavType
import androidx.navigation.navArgument
import com.chorly.app.ui.family.ProfileScreen
import androidx.compose.foundation.layout.Box
import com.chorly.app.ui.wishes.WishesScreen
import com.chorly.app.ui.wishes.AddWishScreen
import androidx.compose.foundation.layout.fillMaxWidth
import com.chorly.app.ui.wishes.WishApprovalScreen
import com.chorly.app.ui.wishes.WishApprovalUi
import com.chorly.app.ui.wishes.MyGoalScreen
import com.chorly.app.ui.wishes.WishUi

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

    var createdFamily by remember {
        mutableStateOf<FamilyResponse?>(null)
    }

    var createdMembers by remember {
        mutableStateOf<List<FamilyMemberUi>>(emptyList())
    }

    var createdRatings by remember {
        mutableStateOf<List<FamilyRatingUi>>(emptyList())
    }
    // Черновики желаний разделены по userId: у каждого участника свой список.
    var wishesByUserId by remember {
        mutableStateOf<Map<Long, List<WishUi>>>(emptyMap())
    }
    var wishOwnerId by rememberSaveable { mutableStateOf(0L) }
    var goalsByUserId by remember {
        mutableStateOf<Map<Long, WishUi>>(emptyMap())
    }
    var wishToEdit by remember {
        mutableStateOf<WishUi?>(null)
    }

    var showExistingFamilyDialog by rememberSaveable {
        mutableStateOf(false)
    }

    // Переключение между основными вкладками
    fun navigateToTab(route: String) {
        navController.navigate(route) {
            popUpTo(AppRoutes.FAMILY_MEMBERS) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    LaunchedEffect(authCompleted) {
        if (authCompleted) {
            enteredEmail = ""
            currentFamilyName = "Наша семья"
            createdFamily = null
            createdMembers = emptyList()
            createdRatings = emptyList()
            showExistingFamilyDialog = false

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
            val sessionAuthViewModel: AuthViewModel = hiltViewModel()
            val sessionState by sessionAuthViewModel.uiState.collectAsState()

            val sessionFamilyViewModel: FamilyViewModel = hiltViewModel()
            val sessionFamilyState by sessionFamilyViewModel.uiState.collectAsState()

            LaunchedEffect(Unit) {
                delay(2.seconds)
                sessionAuthViewModel.restoreSession()
            }

            LaunchedEffect(
                sessionState.sessionChecked,
                sessionState.profile
            ) {
                if (sessionState.sessionChecked) {
                    val profile = sessionState.profile

                    when {
                        profile == null -> {
                            navController.navigate(AppRoutes.EMAIL) {
                                popUpTo(AppRoutes.SPLASH) {
                                    inclusive = true
                                }
                            }
                        }

                        profile.name.isBlank() -> {
                            navController.navigate(AppRoutes.NAME) {
                                popUpTo(AppRoutes.SPLASH) {
                                    inclusive = true
                                }
                            }
                        }

                        profile.familyGroupId == null -> {
                            navController.navigate(AppRoutes.FAMILY_ONBOARDING) {
                                popUpTo(AppRoutes.SPLASH) {
                                    inclusive = true
                                }
                            }
                        }

                        else -> {
                            sessionFamilyViewModel.loadCurrentFamily()
                        }
                    }
                }
            }

            LaunchedEffect(sessionFamilyState.family) {
                val family = sessionFamilyState.family

                if (family != null && sessionState.profile?.familyGroupId != null) {
                    createdFamily = family
                    currentFamilyName = family.name

                    createdMembers = sessionFamilyState.members.map { member ->
                        FamilyMemberUi(
                            userId = member.userId,
                            email = member.email,
                            name = member.name,
                            role = member.role,
                            roleDisplayName = member.roleDisplayName ?: member.role,
                            isOwner = member.isOwner,
                            familyJoinedAt = member.familyJoinedAt
                        )
                    }

                    createdRatings = sessionFamilyState.ratings.map { rating ->
                        FamilyRatingUi(
                            userId = rating.userId,
                            name = rating.name,
                            roleDisplayName = rating.roleDisplayName ?: "",
                            points = rating.points,
                            rank = rating.rank
                        )
                    }

                    navController.navigate(AppRoutes.FAMILY_MEMBERS) {
                        popUpTo(AppRoutes.SPLASH) {
                            inclusive = true
                        }
                        launchSingleTop = true
                    }
                }
            }

            LaunchedEffect(sessionState.error) {
                if (sessionState.error != null) {
                    Toast.makeText(
                        context,
                        "Не удалось проверить вход. Проверьте интернет.",
                        Toast.LENGTH_LONG
                    ).show()

                    navController.navigate(AppRoutes.EMAIL) {
                        popUpTo(AppRoutes.SPLASH) {
                            inclusive = true
                        }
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
            val authViewModel: AuthViewModel = hiltViewModel()
            val nameState by authViewModel.uiState.collectAsState()

            LaunchedEffect(nameState.isNameSaved) {
                if (nameState.isNameSaved) {
                    navController.navigate(AppRoutes.FAMILY_ONBOARDING) {
                        popUpTo(AppRoutes.NAME) {
                            inclusive = true
                        }
                    }
                }
            }

            LaunchedEffect(nameState.error) {
                nameState.error?.let { message ->
                    Toast.makeText(
                        context,
                        message,
                        Toast.LENGTH_LONG
                    ).show()
                }
            }

            NameScreen(
                onContinue = { name ->
                    authViewModel.saveName(name)
                },
                isLoading = nameState.isLoading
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
        composable(AppRoutes.CREATE_FAMILY) { backStackEntry ->
            val familyViewModel: FamilyViewModel =
                hiltViewModel(backStackEntry)

            val familyState by familyViewModel.uiState.collectAsState()

            LaunchedEffect(familyState.error) {
                if (familyState.error == "Вы уже состоите в семье.") {
                    showExistingFamilyDialog = true
                    familyViewModel.loadCurrentFamily()
                }
            }

            LaunchedEffect(
                familyState.family,
                showExistingFamilyDialog
            ) {
                val family = familyState.family

                if (family != null && !showExistingFamilyDialog) {
                    createdFamily = family
                    currentFamilyName = family.name

                    createdMembers = familyState.members.map { member ->
                        FamilyMemberUi(
                            userId = member.userId,
                            email = member.email,
                            name = member.name,
                            role = member.role,
                            roleDisplayName = member.roleDisplayName
                                ?: member.role,
                            isOwner = member.isOwner,
                            familyJoinedAt = member.familyJoinedAt
                        )
                    }

                    createdRatings = familyState.ratings.map { rating ->
                        FamilyRatingUi(
                            userId = rating.userId,
                            name = rating.name,
                            roleDisplayName = rating.roleDisplayName ?: "",
                            points = rating.points,
                            rank = rating.rank
                        )
                    }

                    navController.navigate(AppRoutes.FAMILY_MEMBERS)
                    familyViewModel.clearState()
                }
            }

            CreateFamilyScreen(
                onBack = {
                    navController.popBackStack()
                },
                onCreate = { familyName ->
                    familyViewModel.createFamily(familyName)
                },
                isLoading = familyState.isLoading,
                error = familyState.error
            )

            if (showExistingFamilyDialog) {
                AlertDialog(
                    modifier = Modifier.border(
                        width = 2.dp,
                        color = Color(0xFFB99AE8),
                        shape = RoundedCornerShape(28.dp)
                    ),
                    onDismissRequest = {},
                    shape = RoundedCornerShape(28.dp),
                    containerColor = Color.White,
                    tonalElevation = 6.dp,
                    title = {
                        Text(
                            text = "Швабрик",
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF39205F)
                        )
                    },
                    text = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .border(
                                        width = 1.5.dp,
                                        color = Color(0xFFC5A9EC),
                                        shape = RoundedCornerShape(22.dp)
                                    ),
                                color = Color(0xFFF2EDFF),
                                shape = RoundedCornerShape(22.dp)
                            ) {
                                Text(
                                    text = "Ой! Кажется, вы уже состоите в семье. " +
                                            "Я открыл вашу прежнюю семью, " +
                                            "чтобы ничего не потерялось!",
                                    modifier = Modifier.padding(14.dp),
                                    color = Color(0xFF39205F)
                                )
                            }

                            Surface(
                                modifier = Modifier
                                    .size(112.dp)
                                    .border(
                                        width = 2.dp,
                                        color = Color(0xFF9B78D1),
                                        shape = RoundedCornerShape(22.dp)
                                    ),
                                shape = RoundedCornerShape(22.dp),
                                color = Color.White
                            ) {
                                Image(
                                    painter = painterResource(
                                        id = R.drawable.shvabrik_mascot
                                    ),
                                    contentDescription = "Швабрик",
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(5.dp),
                                    contentScale = ContentScale.Fit
                                )
                            }
                        }
                    },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                showExistingFamilyDialog = false
                            },
                            enabled = familyState.family != null
                        ) {
                            Text(
                                text = "Понятно!",
                                color = Color(0xFF7044A5),
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                )
            }
        }

        // Присоединение к семье
        composable(AppRoutes.JOIN_FAMILY) { backStackEntry ->
            val familyViewModel: FamilyViewModel =
                hiltViewModel(backStackEntry)

            val familyState by familyViewModel.uiState.collectAsState()

            LaunchedEffect(familyState.family) {
                val family = familyState.family

                if (family != null) {
                    createdFamily = family
                    currentFamilyName = family.name

                    createdMembers = familyState.members.map { member ->
                        FamilyMemberUi(
                            userId = member.userId,
                            email = member.email,
                            name = member.name,
                            role = member.role,
                            roleDisplayName = member.roleDisplayName
                                ?: member.role,
                            isOwner = member.isOwner,
                            familyJoinedAt = member.familyJoinedAt
                        )
                    }

                    createdRatings = familyState.ratings.map { rating ->
                        FamilyRatingUi(
                            userId = rating.userId,
                            name = rating.name,
                            roleDisplayName = rating.roleDisplayName ?: "",
                            points = rating.points,
                            rank = rating.rank
                        )
                    }

                    familyViewModel.clearState()
                    navController.navigate(AppRoutes.FAMILY_MEMBERS) {
                        popUpTo(AppRoutes.JOIN_FAMILY) {
                            inclusive = true
                        }
                    }
                }
            }

            JoinFamilyScreen(
                onBack = {
                    navController.popBackStack()
                },
                onCheckCode = { code ->
                    familyViewModel.checkInviteCode(code)
                },
                onJoinFamily = { code ->
                    familyViewModel.joinFamily(code)
                },
                preview = familyState.joinPreview?.let { preview ->
                    FamilyJoinPreviewUi(
                        name = preview.name,
                        memberCount = preview.memberCount
                    )
                },
                errorMessage = familyState.error,
                isLoading = familyState.isLoading
            )
        }

        // Экран участников семьи
        composable(AppRoutes.FAMILY_MEMBERS) {
            val authViewModel: AuthViewModel = hiltViewModel()
            val authState by authViewModel.uiState.collectAsState()

            LaunchedEffect(Unit) {
                authViewModel.restoreSession()
            }
            FamilyMembersScreen(
                family = createdFamily?.let { family ->
                    FamilyUi(
                        familyGroupId = family.familyGroupId,
                        name = family.name,
                        ownerId = family.ownerId,
                        inviteCode = family.inviteCode.orEmpty(),
                        createdAt = family.createdAt
                    )
                } ?: FamilyUi(
                    familyGroupId = 1L,
                    name = currentFamilyName,
                    ownerId = 1L,
                    inviteCode = "AB12CD34",
                    createdAt = ""
                ),
                members = createdMembers,
                ratings = createdRatings,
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
                },
                onSettingsClick = {
                    navController.navigate(AppRoutes.SETTINGS)
                },
                onMemberClick = { userId ->
                    navController.navigate(AppRoutes.profile(userId))
                },
                onHomeClick = {
                    navigateToTab(AppRoutes.FAMILY_MEMBERS)
                },
                onTasksClick = {
                    navigateToTab(AppRoutes.TASKS)
                },
                onPointsClick = {
                    navigateToTab(AppRoutes.POINTS)
                },
                onWishesClick = {
                    navigateToTab(AppRoutes.WISHES)
                }
            )
        }
// Профиль участника семьи
        composable(
            route = AppRoutes.PROFILE,
            arguments = listOf(
                navArgument("userId") {
                    type = NavType.LongType
                }
            )
        ) { backStackEntry ->

            val userId = backStackEntry.arguments?.getLong("userId")

            val authViewModel: AuthViewModel = hiltViewModel()
            val authState by authViewModel.uiState.collectAsState()

            LaunchedEffect(Unit) {
                authViewModel.restoreSession()
            }
            LaunchedEffect(authState.profile) {
                val updatedProfile = authState.profile

                if (updatedProfile != null) {
                    createdMembers = createdMembers.map { member ->
                        if (member.userId == updatedProfile.userId) {
                            member.copy(name = updatedProfile.name)
                        } else {
                            member
                        }
                    }
                }
            }

            val member = createdMembers.find {
                it.userId == userId
            }

            when {
                !authState.sessionChecked -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            color = Color(0xFF7044B5)
                        )
                    }
                }

                authState.profile == null -> {
                    Text("Не удалось загрузить профиль пользователя.")
                }

                member == null -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text("Участник не найден")

                        TextButton(
                            onClick = {
                                navController.popBackStack()
                            }
                        ) {
                            Text("Вернуться к семье")
                        }
                    }
                }

                else -> {
                    ProfileScreen(
                        member = member,
                        currentUserId = authState.profile!!.userId,
                        onBackClick = {
                            navController.popBackStack()
                        },
                        onSaveName = { newName ->
                            authViewModel.saveName(newName)
                        },
                        isSavingName = authState.isLoading,
                        nameSaveError = authState.error,
                        nameSaved = authState.isNameSaved
                    )
                }
            }
        }
        // Задачи Kanban
        composable(AppRoutes.TASKS) {
            val authViewModel: AuthViewModel = hiltViewModel()
            val authState by authViewModel.uiState.collectAsState()

            val taskViewModel: TaskViewModel = hiltViewModel()

            LaunchedEffect(Unit) {
                authViewModel.restoreSession()
            }

            val profile = authState.profile
            val familyGroupId = createdFamily?.familyGroupId
                ?: profile?.familyGroupId

            if (!authState.sessionChecked) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    CircularProgressIndicator(
                        color = Color(0xFF7044B5)
                    )
                    Text(
                        text = "Загружаем ваш профиль...",
                        modifier = Modifier.padding(top = 12.dp),
                        color = Color(0xFF827493)
                    )
                }
            } else if (profile == null || familyGroupId == null) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "Не удалось загрузить данные семьи.",
                        color = Color(0xFF39205F)
                    )
                    TextButton(
                        onClick = {
                            navController.navigate(AppRoutes.FAMILY_MEMBERS) {
                                popUpTo(AppRoutes.TASKS) {
                                    inclusive = true
                                }
                            }
                        }
                    ) {
                        Text("Вернуться в семью")
                    }
                }
            } else {
                TasksScreen(
                    familyGroupId = familyGroupId,
                    isParent = profile.role.equals(
                        "PARENT",
                        ignoreCase = true
                    ),
                    viewModel = taskViewModel,
                    members = createdMembers.map { member ->
                        TaskAssigneeUi(userId = member.userId, name = member.name)
                    },
                    onFamilyClick = {
                        navigateToTab(AppRoutes.FAMILY_MEMBERS)
                    },
                    onPointsClick = {
                        navigateToTab(AppRoutes.POINTS)
                    },
                    onWishesClick = {
                        navigateToTab(AppRoutes.WISHES)
                    }
                )
            }
        }

        // Личные звёздочки участника и рейтинг семьи
        composable(AppRoutes.POINTS) {
            val authViewModel: AuthViewModel = hiltViewModel()
            val authState by authViewModel.uiState.collectAsState()
            val pointsViewModel: PointsViewModel = hiltViewModel()

            LaunchedEffect(Unit) { authViewModel.restoreSession() }
            val profile = authState.profile
            val familyGroupId = createdFamily?.familyGroupId ?: profile?.familyGroupId

            if (!authState.sessionChecked || profile == null || familyGroupId == null) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = Color(0xFF7044B5))
                }
            } else {
                PointsScreen(
                    familyGroupId = familyGroupId,
                    currentUserId = profile.userId,
                    viewModel = pointsViewModel,
                    onOpenHistory = { navController.navigate(AppRoutes.POINTS_HISTORY) },
                    onFamilyClick = { navigateToTab(AppRoutes.FAMILY_MEMBERS) },
                    onTasksClick = { navigateToTab(AppRoutes.TASKS) },
                    onWishesClick = { navigateToTab(AppRoutes.WISHES) }
                )
            }
        }

        // История личных начислений
        composable(AppRoutes.POINTS_HISTORY) {
            val authViewModel: AuthViewModel = hiltViewModel()
            val authState by authViewModel.uiState.collectAsState()
            val pointsViewModel: PointsViewModel = hiltViewModel()

            LaunchedEffect(Unit) { authViewModel.restoreSession() }
            val profile = authState.profile
            val familyGroupId = createdFamily?.familyGroupId ?: profile?.familyGroupId

            if (!authState.sessionChecked || profile == null || familyGroupId == null) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = Color(0xFF7044B5))
                }
            } else {
                PointsHistoryScreen(
                    familyGroupId = familyGroupId,
                    viewModel = pointsViewModel,
                    onBackClick = { navController.popBackStack() }
                )
            }
        }


        // Личный список желаний текущего участника
        composable(AppRoutes.WISHES) {
            val authViewModel: AuthViewModel = hiltViewModel()
            val authState by authViewModel.uiState.collectAsState()
            LaunchedEffect(Unit) { authViewModel.restoreSession() }
            val currentUserId = authState.profile?.userId ?: 0L
            val personalWishes = wishesByUserId[currentUserId].orEmpty()
            val personalBalance = createdRatings.firstOrNull { it.userId == currentUserId }?.points ?: 0

            if (!authState.sessionChecked || currentUserId == 0L) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = Color(0xFF7044B5))
                }
            } else {
                Column(modifier = Modifier.fillMaxSize()) {
                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        WishesScreen(
                            wishes = personalWishes,
                            starBalance = personalBalance,
                            onAddWish = {
                                wishOwnerId = currentUserId
                                wishToEdit = null
                                navController.navigate(AppRoutes.ADD_WISH)
                            },
                            onEditWish = { wish ->
                                wishOwnerId = currentUserId
                                wishToEdit = wish
                                navController.navigate(AppRoutes.ADD_WISH)
                            },
                            onWishClick = { wishId ->
                                personalWishes.firstOrNull { it.id == wishId }?.let { wish ->
                                    goalsByUserId = goalsByUserId + (currentUserId to wish)
                                    navController.navigate(AppRoutes.MY_GOAL)
                                }
                            },
                            onOpenGoal = { navController.navigate(AppRoutes.MY_GOAL) },
                            onOpenApproval = { navController.navigate(AppRoutes.WISH_APPROVAL) }
                        )
                    }
                    ChorlyBottomBar(
                        selectedRoute = AppRoutes.WISHES,
                        onFamilyClick = { navigateToTab(AppRoutes.FAMILY_MEMBERS) },
                        onTasksClick = { navigateToTab(AppRoutes.TASKS) },
                        onPointsClick = { navigateToTab(AppRoutes.POINTS) },
                        onWishesClick = { navigateToTab(AppRoutes.WISHES) }
                    )
                }
            }
        }

        // Добавление желания в личный список текущего пользователя
        composable(AppRoutes.ADD_WISH) {
            AddWishScreen(
                initialWish = wishToEdit,
                onBackClick = {
                    wishToEdit = null
                    navController.popBackStack()
                },
                onSaveWish = { title, description, price ->
                    val ownerId = wishOwnerId
                    val ownerWishes = wishesByUserId[ownerId].orEmpty()
                    val editingWish = wishToEdit
                    val updated = if (editingWish != null) {
                        ownerWishes.map { wish ->
                            if (wish.id == editingWish.id) wish.copy(
                                title = title,
                                description = description,
                                price = price
                            ) else wish
                        }
                    } else {
                        ownerWishes + WishUi(
                            id = System.currentTimeMillis(),
                            title = title,
                            description = description,
                            price = price,
                            status = "На проверке"
                        )
                    }
                    wishesByUserId = wishesByUserId + (ownerId to updated)
                    wishToEdit = null
                    navController.popBackStack()
                }
            )
        }

        // Одобрение пока работает с локальными желаниями; серверного wishes API в backend нет.
        composable(AppRoutes.WISH_APPROVAL) {
            val pendingWishes = wishesByUserId.flatMap { (ownerId, ownerWishes) ->
                ownerWishes.filter { it.status == "На проверке" }.map { wish ->
                    WishApprovalUi(
                        id = wish.id,
                        title = wish.title,
                        description = wish.description,
                        price = wish.price,
                        authorName = createdMembers.firstOrNull { it.userId == ownerId }?.name ?: "Участник семьи"
                    )
                }
            }
            WishApprovalScreen(
                wishes = pendingWishes,
                isLoading = false,
                onApprove = { wishId ->
                    wishesByUserId = wishesByUserId.mapValues { (_, list) ->
                        list.map { if (it.id == wishId) it.copy(status = "Одобрено") else it }
                    }
                },
                onReject = { wishId ->
                    wishesByUserId = wishesByUserId.mapValues { (_, list) ->
                        list.map { if (it.id == wishId) it.copy(status = "Отклонено") else it }
                    }
                },
                onBackClick = { navController.popBackStack() }
            )
        }

        // Личная цель выбранного желания и личный баланс звёздочек
        composable(AppRoutes.MY_GOAL) {
            val authViewModel: AuthViewModel = hiltViewModel()
            val authState by authViewModel.uiState.collectAsState()
            LaunchedEffect(Unit) { authViewModel.restoreSession() }
            val currentUserId = authState.profile?.userId ?: 0L
            val goal = goalsByUserId[currentUserId]
            val personalBalance = createdRatings.firstOrNull { it.userId == currentUserId }?.points ?: 0
            MyGoalScreen(
                goalTitle = goal?.title,
                goalDescription = goal?.description.orEmpty(),
                requiredStars = goal?.price ?: 0,
                currentStars = personalBalance,
                onChooseWish = { navController.navigate(AppRoutes.WISHES) },
                onRequestReward = { /* Подключим запрос награды после появления wishes API на backend. */ },
                onBackClick = { navController.popBackStack() }
            )
        }

        // Настройки
        composable(AppRoutes.SETTINGS) {
            val settingsViewModel: SettingsViewModel = hiltViewModel()
            val isLoggedOut by settingsViewModel.isLoggedOut.collectAsState()

            LaunchedEffect(isLoggedOut) {
                if (isLoggedOut) {
                    enteredEmail = ""
                    createdFamily = null
                    createdMembers = emptyList()
                    createdRatings = emptyList()
                    currentFamilyName = "Наша семья"

                    navController.navigate(AppRoutes.EMAIL) {
                        popUpTo(navController.graph.id) {
                            inclusive = true
                        }
                        launchSingleTop = true
                    }
                }
            }

            SettingsScreen(
                onBack = {
                    navController.popBackStack()
                },
                onLogout = {
                    settingsViewModel.logout()
                }
            )
        }
    }
}

@Composable
private fun TemporaryTabScreen(
    title: String,
    subtitle: String,
    selectedRoute: String,
    onFamilyClick: () -> Unit,
    onTasksClick: () -> Unit,
    onPointsClick: () -> Unit,
    onWishesClick: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = title,
                color = Color(0xFF39205F),
                fontWeight = FontWeight.Bold
            )
            Text(
                text = subtitle,
                modifier = Modifier.padding(16.dp),
                color = Color(0xFF827493)
            )
        }

        ChorlyBottomBar(
            selectedRoute = selectedRoute,
            onFamilyClick = onFamilyClick,
            onTasksClick = onTasksClick,
            onPointsClick = onPointsClick,
            onWishesClick = onWishesClick
        )
    }
}
