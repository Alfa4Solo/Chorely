
package com.chorly.app.navigation

import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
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
import com.chorly.app.data.wishes.WishViewModel
import com.chorly.app.data.wishes.WishResponse
import com.chorly.app.ui.PrivacyPolicyScreen
import com.chorly.app.ui.SettingsScreen
import com.chorly.app.ui.SettingsViewModel
import com.chorly.app.ui.auth.AccountDeletionDialog
import com.chorly.app.ui.auth.AccountDeletionViewModel
import com.chorly.app.ui.auth.AuthViewModel
import com.chorly.app.ui.auth.CheckMailScreen
import com.chorly.app.ui.auth.EmailScreen
import com.chorly.app.ui.auth.NameScreen
import com.chorly.app.ui.components.ChorlyBottomBar
import com.chorly.app.ui.family.CreateFamilyScreen
import com.chorly.app.ui.family.FamilyActions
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
import com.chorly.app.ui.wishes.ChooseGoalScreen
import com.chorly.app.ui.wishes.WishPurchaseScreen
import com.chorly.app.ui.wishes.WishUi

@Composable
fun AppNavHost(authCompleted: Boolean = false) {
    val navController = rememberNavController()
    val context = LocalContext.current
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    val wishesViewModel: WishViewModel = hiltViewModel()
    val wishesState by wishesViewModel.uiState.collectAsState()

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
    var wishToEdit by remember {
        mutableStateOf<WishUi?>(null)
    }
    var wishToPurchase by remember { mutableStateOf<WishUi?>(null) }
    var wishPurchaseCompleted by rememberSaveable { mutableStateOf(false) }
    var showExistingFamilyDialog by rememberSaveable {
        mutableStateOf(false)
    }

    fun clearSessionAndOpenSignIn() {
        enteredEmail = ""
        currentFamilyName = "Наша семья"
        createdFamily = null
        createdMembers = emptyList()
        createdRatings = emptyList()
        wishToEdit = null
        wishToPurchase = null
        wishPurchaseCompleted = false
        showExistingFamilyDialog = false
        wishesViewModel.clearSession()
        listOf(AppRoutes.FAMILY_MEMBERS, AppRoutes.TASKS, AppRoutes.POINTS, AppRoutes.WISHES)
            .forEach { navController.clearBackStack(it) }

        navController.navigate(AppRoutes.EMAIL) {
            popUpTo(navController.graph.id) { inclusive = true }
            launchSingleTop = true
        }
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

    // После входа по magic link смотрим на профиль и ведём туда,
    // где реально нужен пользователь: вернувшийся попадает сразу
    // в свою семью, без повторного онбординга.
    val postAuthViewModel: AuthViewModel = hiltViewModel()
    val postAuthState by postAuthViewModel.uiState.collectAsState()
    val postAuthFamilyViewModel: FamilyViewModel = hiltViewModel()
    val postAuthFamilyState by postAuthFamilyViewModel.uiState.collectAsState()

    LaunchedEffect(authCompleted) {
        if (authCompleted) {
            enteredEmail = ""
            currentFamilyName = "Наша семья"
            createdFamily = null
            createdMembers = emptyList()
            createdRatings = emptyList()
            showExistingFamilyDialog = false

            postAuthViewModel.resetState()
            postAuthViewModel.restoreSession()
        }
    }

    LaunchedEffect(authCompleted, postAuthState.sessionChecked, postAuthState.profile) {
        if (!authCompleted || !postAuthState.sessionChecked) return@LaunchedEffect

        val profile = postAuthState.profile
        val destination = when {
            profile == null -> AppRoutes.EMAIL
            profile.name.isBlank() -> AppRoutes.NAME
            profile.familyGroupId == null -> AppRoutes.FAMILY_ONBOARDING
            else -> null
        }

        if (destination != null) {
            navController.navigate(destination) {
                popUpTo(navController.graph.id) { inclusive = true }
                launchSingleTop = true
            }
        } else {
            postAuthFamilyViewModel.loadCurrentFamily()
        }
    }

    LaunchedEffect(postAuthFamilyState.family) {
        val family = postAuthFamilyState.family
        if (!authCompleted || family == null) return@LaunchedEffect
        if (postAuthState.profile?.familyGroupId == null) return@LaunchedEffect

        createdFamily = family
        currentFamilyName = family.name

        createdMembers = postAuthFamilyState.members.map { member ->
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

        createdRatings = postAuthFamilyState.ratings.map { rating ->
            FamilyRatingUi(
                userId = rating.userId,
                name = rating.name,
                roleDisplayName = rating.roleDisplayName ?: "",
                points = rating.points,
                rank = rating.rank
            )
        }

        navController.navigate(AppRoutes.FAMILY_MEMBERS) {
            popUpTo(navController.graph.id) { inclusive = true }
            launchSingleTop = true
        }
    }

    LaunchedEffect(postAuthState.error) {
        if (authCompleted && postAuthState.error != null) {
            Toast.makeText(
                context,
                "Не удалось проверить вход. Проверьте интернет.",
                Toast.LENGTH_LONG
            ).show()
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
                    val privacyUrl = "https://chorly-app.shkillers.ru/privacy-policy".toUri()
                    try {
                        context.startActivity(Intent(Intent.ACTION_VIEW, privacyUrl))
                    } catch (_: ActivityNotFoundException) {
                        Toast.makeText(context, "Не удалось открыть браузер", Toast.LENGTH_SHORT).show()
                    }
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

            // «Назад» возвращает на ввод email, а не закрывает приложение.
            BackHandler {
                authViewModel.resetState()
                navController.popBackStack()
            }

            // Список установленных почтовых приложений для собственного меню выбора.
            var mailAppChoices by remember { mutableStateOf<List<Pair<String, String>>>(emptyList()) }

            CheckMailScreen(
                email = enteredEmail,
                onOpenMail = {
                    val selector = Intent.makeMainSelectorActivity(
                        Intent.ACTION_MAIN,
                        Intent.CATEGORY_APP_EMAIL
                    )
                    val packageManager = context.packageManager
                    // Системный chooser молча открывает почту по умолчанию,
                    // поэтому собираем список сами и показываем своё меню.
                    val apps = packageManager
                        .queryIntentActivities(selector, PackageManager.MATCH_ALL)
                        .map { resolveInfo ->
                            resolveInfo.loadLabel(packageManager).toString() to
                                resolveInfo.activityInfo.packageName
                        }
                        .distinctBy { it.second }
                        .sortedBy { it.first.lowercase() }
                    when {
                        apps.isEmpty() -> Toast.makeText(
                            context,
                            "На устройстве не найдено почтовое приложение",
                            Toast.LENGTH_SHORT
                        ).show()
                        apps.size == 1 -> {
                            val launch = packageManager.getLaunchIntentForPackage(apps.first().second)
                            if (launch != null) {
                                context.startActivity(launch)
                            }
                        }
                        else -> mailAppChoices = apps
                    }
                },
                onChangeEmail = {
                    authViewModel.resetState()
                    navController.popBackStack()
                }
            )

            if (mailAppChoices.isNotEmpty()) {
                AlertDialog(
                    onDismissRequest = { mailAppChoices = emptyList() },
                    title = { Text("Выберите почтовое приложение") },
                    text = {
                        Column {
                            mailAppChoices.forEach { (label, packageName) ->
                                TextButton(
                                    onClick = {
                                        mailAppChoices = emptyList()
                                        val launch = context.packageManager
                                            .getLaunchIntentForPackage(packageName)
                                        if (launch != null) {
                                            context.startActivity(launch)
                                        } else {
                                            Toast.makeText(
                                                context,
                                                "Не удалось открыть $label",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = label,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    },
                    confirmButton = {},
                    dismissButton = {
                        TextButton(onClick = { mailAppChoices = emptyList() }) {
                            Text("Отмена")
                        }
                    }
                )
            }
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
            val authViewModel: AuthViewModel = hiltViewModel()
            val authState by authViewModel.uiState.collectAsState()
            LaunchedEffect(Unit) { authViewModel.restoreSession() }

            FamilyOnboardingScreen(
                onCreateFamily = {
                    navController.navigate(AppRoutes.CREATE_FAMILY)
                },
                onJoinFamily = {
                    navController.navigate(AppRoutes.JOIN_FAMILY)
                },
                onProfile = authState.profile?.userId?.let { userId ->
                    { navController.navigate(AppRoutes.profile(userId)) }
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

            val familyViewModel: FamilyViewModel = hiltViewModel()
            val familyState by familyViewModel.uiState.collectAsState()

            val deletionViewModel: AccountDeletionViewModel = hiltViewModel()
            val deletionState by deletionViewModel.state.collectAsState()
            var showDeletionDialog by rememberSaveable { mutableStateOf(false) }

            LaunchedEffect(Unit) { authViewModel.restoreSession() }
            LaunchedEffect(authState.profile?.familyGroupId) {
                if (authState.profile?.familyGroupId != null) familyViewModel.loadCurrentFamily()
            }
            LaunchedEffect(deletionState.isComplete) {
                if (deletionState.isComplete) clearSessionAndOpenSignIn()
            }
            LaunchedEffect(showDeletionDialog) {
                if (showDeletionDialog && deletionState.profile == null) deletionViewModel.loadAccount()
            }

            // Обновляем локальный список участников после загрузки семьи
            // или успешного изменения роли.
            LaunchedEffect(familyState.family, familyState.members) {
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
                }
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

            val currentProfile = authState.profile
            val hasFamily = currentProfile?.familyGroupId != null
            val member = if (hasFamily) {
                createdMembers.firstOrNull { it.userId == userId }
            } else {
                currentProfile?.takeIf { it.userId == userId }?.let { profile ->
                    FamilyMemberUi(
                        userId = profile.userId,
                        email = profile.email,
                        name = profile.name,
                        role = profile.role,
                        roleDisplayName = profile.roleDisplayName,
                        isOwner = false,
                        familyJoinedAt = ""
                    )
                }
            }

            val currentMember = createdMembers.firstOrNull {
                it.userId == currentProfile?.userId
            }

            val canManageRoles =
                currentProfile?.role.equals("PARENT", ignoreCase = true) ||
                        currentMember?.isOwner == true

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

                currentProfile == null -> {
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
                        currentUserId = currentProfile.userId,
                        onBackClick = {
                            navController.popBackStack()
                        },
                        onSaveName = { newName ->
                            authViewModel.saveName(newName)
                        },
                        isSavingName = authState.isLoading,
                        nameSaveError = authState.error,
                        nameSaved = authState.isNameSaved,

                        // Управление ролями
                        canManageRoles = canManageRoles,
                        onChangeRole = { newRole ->
                            familyViewModel.updateMemberRole(
                                userId = member.userId,
                                role = newRole
                            )
                        },
                        isChangingRole = familyState.isLoading,
                        roleChangeError = familyState.error,
                        hasFamily = hasFamily,
                        onDeleteAccount = if (member.userId == currentProfile.userId) {
                            {
                                showDeletionDialog = true
                                deletionViewModel.loadAccount()
                            }
                        } else null
                    )
                }
            }

            if (showDeletionDialog) {
                AccountDeletionDialog(
                    state = deletionState,
                    onDismiss = { showDeletionDialog = false },
                    onDelete = deletionViewModel::deleteAccount,
                    onManageFamily = {
                        showDeletionDialog = false
                        navController.navigate(AppRoutes.SETTINGS)
                    },
                    onRetry = deletionViewModel::loadAccount,
                    onRetryLocalCleanup = deletionViewModel::retryLocalCleanup
                )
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
                    currentUserId = profile.userId,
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

        // Желания загружаются с backend для текущего пользователя и его семьи.
        composable(AppRoutes.WISHES) {
            LaunchedEffect(Unit) { wishesViewModel.loadWishes() }

            val currentUserId = wishesState.userId ?: 0L
            val childMembers = createdMembers.filter { member ->
                member.role.equals("CHILD", ignoreCase = true) ||
                        member.roleDisplayName.equals("Ребёнок", ignoreCase = true)
            }
            val childUserIds = childMembers.map { it.userId }.toSet()
            val visibleWishes = if (wishesState.isParent) {
                wishesState.wishes.filter { it.createdBy == null || it.createdBy in childUserIds }
            } else {
                wishesState.wishes.filter { it.createdBy == currentUserId }
            }
            val personalWishes = visibleWishes.map { wish ->
                wish.toWishUi().copy(
                    authorName = if (wishesState.isParent) {
                        if (wish.createdBy == null) "Удалённый участник"
                        else childMembers.firstOrNull { it.userId == wish.createdBy }?.name
                    } else null
                )
            }
            val personalBalance = wishesState.starBalance

            if (wishesState.isLoading && wishesState.userId == null) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = Color(0xFF7044B5))
                }
            } else {
                Column(modifier = Modifier.fillMaxSize()) {
                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        WishesScreen(
                            wishes = personalWishes,
                            starBalance = personalBalance,
                            isParent = wishesState.isParent,
                            pendingApprovalCount = if (wishesState.isParent) {
                                visibleWishes.count {
                                    it.createdBy != null && it.status.equals("pending", ignoreCase = true)
                                }
                            } else 0,
                            onAddWish = {
                                if (!wishesState.isParent) {
                                    wishToEdit = null
                                    navController.navigate(AppRoutes.ADD_WISH)
                                }
                            },
                            onBuyWish = { wish ->
                                if (!wishesState.isParent && wish.status.equals("Одобрено", ignoreCase = true)) {
                                    wishToPurchase = wish
                                    wishPurchaseCompleted = false
                                    navController.navigate(AppRoutes.WISH_PURCHASE)
                                }
                            },
                            onEditWish = { wish ->
                                wishToEdit = wish
                                navController.navigate(AppRoutes.ADD_WISH)
                            },
                            onWishClick = { wishId ->
                                if (!wishesState.isParent && wishesState.wishes.any {
                                        it.wishId == wishId && it.createdBy == currentUserId
                                    }) {
                                    navController.navigate(AppRoutes.MY_GOAL)
                                }
                            },
                            onOpenGoal = {
                                if (!wishesState.isParent) navController.navigate(AppRoutes.MY_GOAL)
                            },
                            onOpenApproval = {
                                if (wishesState.isParent) navController.navigate(AppRoutes.WISH_APPROVAL)
                            },
                            errorMessage = wishesState.error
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

        // Отправка желания на сервер. Возврат назад происходит только после успешного сохранения.
        composable(AppRoutes.ADD_WISH) {
            LaunchedEffect(Unit) { wishesViewModel.loadWishes() }
            AddWishScreen(
                initialWish = wishToEdit,
                isSaving = wishesState.isLoading,
                errorMessage = wishesState.error,
                onBackClick = {
                    wishToEdit = null
                    navController.popBackStack()
                },
                onSaveWish = { title, description, price ->
                    if (wishToEdit == null) {
                        wishesViewModel.createWish(title, description, price) {
                            navController.popBackStack()
                        }
                    } else {
                        wishesViewModel.updateWish(
                            wishId = wishToEdit!!.id,
                            title = title,
                            description = description,
                            price = price
                        ) {
                            wishToEdit = null
                            navController.popBackStack()
                        }
                    }
                }
            )
        }

        // Родитель получает pending-желания семьи непосредственно с backend.
        composable(AppRoutes.WISH_APPROVAL) {
            LaunchedEffect(Unit) { wishesViewModel.loadWishes() }
            val childUserIds = createdMembers
                .filter { member ->
                    member.role.equals("CHILD", ignoreCase = true) ||
                            member.roleDisplayName.equals("Ребёнок", ignoreCase = true)
                }
                .map { it.userId }
                .toSet()

            val pendingWishes = wishesState.wishes
                .filter { wish ->
                    wish.status.equals("pending", ignoreCase = true) &&
                            wish.createdBy in childUserIds
                }
                .map { wish ->
                    WishApprovalUi(
                        id = wish.wishId,
                        title = wish.title,
                        description = wish.description.orEmpty(),
                        price = wish.price,
                        authorName = createdMembers
                            .firstOrNull { it.userId == wish.createdBy }
                            ?.name ?: "Участник семьи"
                    )
                }

            if (!wishesState.isParent) {
                LaunchedEffect(Unit) { navController.popBackStack() }
            } else {
                WishApprovalScreen(
                    wishes = pendingWishes,
                    isLoading = wishesState.isLoading,
                    errorMessage = wishesState.error,
                    onApprove = { wishesViewModel.approveWish(it) },
                    onReject = { wishesViewModel.rejectWish(it) },
                    onBackClick = { navController.popBackStack() }
                )
            }
        }

        // Личная цель хранится отдельно для каждого пользователя на устройстве.
        composable(AppRoutes.MY_GOAL) {
            val goal = wishesState.selectedGoal
            val currentUserId = wishesState.userId
            LaunchedEffect(Unit) { wishesViewModel.loadWishes() }
            MyGoalScreen(
                goalTitle = goal?.title,
                goalDescription = goal?.description.orEmpty(),
                requiredStars = goal?.price ?: 0,
                currentStars = wishesState.starBalance,
                onChooseWish = { navController.navigate("choose_goal") },
                onRequestReward = {
                    goal?.let { selectedWish ->
                        wishToPurchase = selectedWish.toWishUi()
                        wishPurchaseCompleted = false
                        navController.navigate(AppRoutes.WISH_PURCHASE)
                    }
                },
                onBackClick = { navController.popBackStack() }
            )
        }

        // Выбор только одобренных желаний текущего ребёнка.
        composable("choose_goal") {
            LaunchedEffect(Unit) { wishesViewModel.loadWishes() }
            val currentUserId = wishesState.userId
            val approvedWishes = wishesState.wishes
                .filter {
                    it.createdBy == currentUserId &&
                            it.status.equals("approved", ignoreCase = true)
                }
                .map { it.toWishUi() }

            ChooseGoalScreen(
                wishes = approvedWishes,
                onSelectWish = { wish ->
                    wishesViewModel.selectGoal(wish.id) {
                        navController.popBackStack()
                    }
                },
                onBackClick = { navController.popBackStack() }
            )
        }

        // Подтверждение и результат покупки желания за личные звёзды.
        composable(AppRoutes.WISH_PURCHASE) {
            LaunchedEffect(Unit) { wishesViewModel.loadWishes() }
            val wish = wishToPurchase
            if (wish == null) {
                LaunchedEffect(Unit) { navController.popBackStack() }
            } else {
                val latestWish = wishesState.wishes.firstOrNull { it.wishId == wish.id }
                WishPurchaseScreen(
                    wish = latestWish?.toWishUi() ?: wish,
                    starBalance = wishesState.starBalance,
                    isLoading = wishesState.isLoading,
                    errorMessage = wishesState.error,
                    isPurchased = wishPurchaseCompleted,
                    onConfirmPurchase = {
                        wishesViewModel.buyWish(wish.id) { wishPurchaseCompleted = true }
                    },
                    onBackClick = {
                        if (wishPurchaseCompleted) {
                            wishToPurchase = null
                            wishPurchaseCompleted = false
                            navController.popBackStack(AppRoutes.WISHES, false)
                        } else {
                            navController.popBackStack()
                        }
                    }
                )
            }
        }

        // Настройки
        composable(AppRoutes.SETTINGS) {
            val settingsViewModel: SettingsViewModel = hiltViewModel()
            val isLoggedOut by settingsViewModel.isLoggedOut.collectAsState()
            val familyViewModel: FamilyViewModel = hiltViewModel()
            val familyState by familyViewModel.uiState.collectAsState()

            LaunchedEffect(Unit) {
                familyViewModel.loadFamilyManagement()
            }

            LaunchedEffect(familyState.family?.name) {
                familyState.family?.name?.let { currentFamilyName = it }
            }

            val familyActionInProgress = familyState.isLoading && familyState.family != null
            BackHandler(enabled = familyActionInProgress) {}

            LaunchedEffect(familyState.familyRemoved) {
                if (familyState.familyRemoved) {
                    createdFamily = null
                    createdMembers = emptyList()
                    createdRatings = emptyList()
                    currentFamilyName = "Наша семья"
                    wishToEdit = null
                    wishToPurchase = null
                    wishPurchaseCompleted = false

                    navController.navigate(AppRoutes.FAMILY_ONBOARDING) {
                        popUpTo(navController.graph.id) { inclusive = true }
                        launchSingleTop = true
                    }
                }
            }

            LaunchedEffect(isLoggedOut) {
                if (isLoggedOut) clearSessionAndOpenSignIn()
            }

            SettingsScreen(
                onBack = {
                    navController.popBackStack()
                },
                onLogout = {
                    settingsViewModel.logout()
                },
                actionsEnabled = !isLoggedOut && !familyState.familyRemoved && !familyActionInProgress,
                familyActions = {
                    FamilyActions(
                        state = familyState,
                        onLeave = familyViewModel::leaveFamily,
                        onDelete = familyViewModel::deleteFamily,
                        onReload = familyViewModel::loadFamilyManagement,
                        onRename = familyViewModel::renameFamily
                    )
                }
            )
        }
    }
}


private fun WishResponse.toWishUi(): WishUi = WishUi(
    id = wishId,
    title = title,
    description = description.orEmpty(),
    price = price,
    status = when (status.lowercase()) {
        "pending" -> "На проверке"
        "approved" -> "Одобрено"
        "rejected" -> "Отклонено"
        "purchased" -> "Куплено"
        "fulfilled" -> "Исполнено"
        else -> status
    }
)
