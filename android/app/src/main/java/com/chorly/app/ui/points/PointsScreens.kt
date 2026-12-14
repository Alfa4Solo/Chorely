
package com.chorly.app.ui.points

import android.content.Context
import android.content.SharedPreferences
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.chorly.app.R
import com.chorly.app.data.family.FamilyMemberResponse
import com.chorly.app.data.family.FamilyRatingResponse
import com.chorly.app.data.family.PointsHistoryResponse
import com.chorly.app.navigation.AppRoutes
import com.chorly.app.ui.components.ChorlyBottomBar
import com.chorly.app.ui.components.StarIcon
import com.chorly.app.ui.components.StarAmount
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private val PointsPurple = Color(0xFF6840C8)
private val PointsDark = Color(0xFF30205C)
private val PointsMuted = Color(0xFF817493)
private val PointsLavender = Color(0xFFF0E9FF)
private val PointsBackground = Color(0xFFFBF8FF)

@Composable
fun PointsScreen(
    familyGroupId: Long,
    currentUserId: Long,
    viewModel: PointsViewModel,
    onOpenHistory: () -> Unit,
    onFamilyClick: () -> Unit,
    onTasksClick: () -> Unit,
    onWishesClick: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(familyGroupId) {
        viewModel.load(familyGroupId)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PointsBackground)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            val starAreaHeight = maxHeight * 0.31f
            Image(
                painter = painterResource(R.drawable.points_background),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.FillBounds
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 17.dp)
            ) {
                Text(
                    text = "Рейтинг семьи",
                    color = PointsDark,
                    fontSize = 25.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 30.dp),
                    textAlign = TextAlign.Center
                )

                // Оставляем свободное место для Звёздика на фоне.
                Spacer(
                    modifier = Modifier.height(starAreaHeight)
                )

                if (state.isLoading && state.ratings.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = PointsPurple)
                    }
                }

                state.error?.let {
                    Text(
                        text = it,
                        color = Color(0xFFB3261E),
                        fontSize = 13.sp,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                }

                LazyColumn(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(9.dp),
                    contentPadding = PaddingValues(bottom = 8.dp)
                ) {
                    itemsIndexed(
                        items = state.ratings,
                        key = { _, item -> item.userId }
                    ) { _, rating ->
                        val familyMember = state.members.firstOrNull {
                            it.userId == rating.userId
                        }

                        RatingRow(
                            rating = rating,
                            familyMember = familyMember,
                            isMe = rating.userId == currentUserId
                        )
                    }
                }

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp, bottom = 10.dp),
                    color = Color.White.copy(alpha = 0.88f),
                    shape = RoundedCornerShape(22.dp),
                    onClick = onOpenHistory
                ) {
                    Row(
                        modifier = Modifier.padding(
                            horizontal = 17.dp,
                            vertical = 14.dp
                        ),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = PointsPurple,
                            shape = CircleShape
                        ) {
                            Text(
                                text = "◷",
                                color = Color.White,
                                fontSize = 25.sp,
                                modifier = Modifier.padding(
                                    horizontal = 11.dp,
                                    vertical = 5.dp
                                )
                            )
                        }

                        Text(
                            text = "История начислений",
                            color = PointsDark,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .weight(1f)
                                .padding(start = 12.dp)
                        )

                        Text(
                            text = "›",
                            color = PointsPurple,
                            fontSize = 30.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Общая нижняя панель приложения остаётся без изменений.
        ChorlyBottomBar(
            selectedRoute = AppRoutes.POINTS,
            onFamilyClick = onFamilyClick,
            onTasksClick = onTasksClick,
            onPointsClick = {},
            onWishesClick = onWishesClick
        )
    }
}

@Composable
private fun RatingRow(
    rating: FamilyRatingResponse,
    familyMember: FamilyMemberResponse?,
    isMe: Boolean
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = if (isMe) PointsLavender.copy(alpha = 0.96f)
        else Color.White.copy(alpha = 0.94f),
        shape = RoundedCornerShape(22.dp),
        tonalElevation = 1.dp
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = 12.dp,
                vertical = 10.dp
            ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MemberAvatar(
                userId = rating.userId,
                name = rating.name,
                modifier = Modifier.size(58.dp)
            )

            Text(
                text = rating.name + if (isMe) " (ты)" else "",
                color = PointsDark,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 13.dp)
            )

            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                StarIcon(23.dp)

                Spacer(Modifier.width(5.dp))

                Text(
                    text = rating.points.toString(),
                    color = PointsDark,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            Spacer(Modifier.width(9.dp))

            Text(
                text = "›",
                color = PointsPurple,
                fontSize = 27.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

/**
 * Используем ту же систему аватаров, что и на экране семьи.
 * Настройки хранятся отдельно для каждого userId.
 */
@Composable
private fun MemberAvatar(
    userId: Long,
    name: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    val preferences = remember {
        context.getSharedPreferences(
            "chorly_profile",
            Context.MODE_PRIVATE
        )
    }

    var avatarType by remember(userId) {
        mutableStateOf(
            preferences.getString("avatar_$userId", "sponge") ?: "sponge"
        )
    }

    var galleryUri by remember(userId) {
        mutableStateOf(
            preferences.getString("avatar_gallery_$userId", null)
        )
    }

    DisposableEffect(preferences, userId) {
        val listener =
            SharedPreferences.OnSharedPreferenceChangeListener { prefs, key ->
                if (key == "avatar_$userId") {
                    avatarType = prefs.getString(key, "sponge") ?: "sponge"
                }

                if (key == "avatar_gallery_$userId") {
                    galleryUri = prefs.getString(key, null)
                }
            }

        preferences.registerOnSharedPreferenceChangeListener(listener)

        onDispose {
            preferences.unregisterOnSharedPreferenceChangeListener(listener)
        }
    }

    val avatarResource = when (avatarType) {
        "sponge" -> R.drawable.sponge
        "seal" -> R.drawable.seal
        "star" -> R.drawable.star
        "cat" -> R.drawable.cat
        "bunny" -> R.drawable.bunny
        "fox" -> R.drawable.fox
        "bear" -> R.drawable.bear
        "penguin" -> R.drawable.penguin
        else -> R.drawable.sponge
    }

    val galleryBitmap = remember(galleryUri, avatarType) {
        if (avatarType == "gallery" && galleryUri != null) {
            runCatching {
                context.contentResolver.openInputStream(
                    android.net.Uri.parse(galleryUri)
                )?.use { input ->
                    BitmapFactory.decodeStream(input)?.asImageBitmap()
                }
            }.getOrNull()
        } else {
            null
        }
    }

    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(PointsLavender),
        contentAlignment = Alignment.Center
    ) {
        if (avatarType == "gallery" && galleryBitmap != null) {
            Image(
                bitmap = galleryBitmap,
                contentDescription = "Аватар $name",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        } else {
            Image(
                painter = painterResource(id = avatarResource),
                contentDescription = "Аватар $name",
                modifier = Modifier
                    .fillMaxSize()
                    .padding(2.dp),
                contentScale = ContentScale.Crop
            )
        }
    }
}

@Composable
fun PointsHistoryScreen(
    familyGroupId: Long,
    viewModel: PointsViewModel,
    onBackClick: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(familyGroupId) {
        viewModel.load(familyGroupId)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PointsBackground)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 18.dp)
    ) {
        TextButton(
            onClick = onBackClick,
            modifier = Modifier.padding(top = 8.dp)
        ) {
            Text(
                "← Назад",
                color = PointsPurple,
                fontWeight = FontWeight.SemiBold
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(top = 4.dp)
        ) {
            Text(
                "История баллов",
                color = PointsDark,
                fontSize = 27.sp,
                fontWeight = FontWeight.ExtraBold
            )

            Spacer(Modifier.width(8.dp))
            StarIcon(24.dp)
        }

        Text(
            "Все твои маленькие победы в одном месте",
            color = PointsMuted,
            fontSize = 13.sp,
            modifier = Modifier.padding(top = 5.dp, bottom = 18.dp)
        )

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = PointsLavender
        ) {
            Row(
                Modifier.padding(horizontal = 15.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("✨", fontSize = 21.sp)

                Column(Modifier.padding(start = 10.dp)) {
                    Text(
                        "Твои достижения",
                        color = PointsDark,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )

                    Text(
                        "Здесь собраны начисления за задачи",
                        color = PointsMuted,
                        fontSize = 11.sp
                    )
                }
            }
        }

        Spacer(Modifier.height(15.dp))

        state.error?.let {
            Text(
                it,
                color = Color(0xFFB3261E),
                modifier = Modifier.padding(vertical = 8.dp)
            )
        }

        if (state.isLoading && state.history.isEmpty()) {
            Box(
                Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = PointsPurple)
            }
        } else if (state.history.isEmpty() && state.error == null) {
            Box(
                Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("⭐", fontSize = 42.sp)

                    Text(
                        "Пока нет начислений",
                        color = PointsDark,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 12.dp)
                    )

                    Text(
                        "Выполняй задания, и твои звёздочки появятся здесь!",
                        color = PointsMuted,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    bottom = 20.dp,
                    top = 2.dp
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                itemsIndexed(
                    state.history,
                    key = { index, item -> "${item.taskId}_$index" }
                ) { _, item ->
                    HistoryRow(item, state.members)
                }
            }
        }
    }
}

@Composable
private fun HistoryRow(
    item: PointsHistoryResponse,
    members: List<FamilyMemberResponse>
) {
    val performer = members.firstOrNull {
        it.userId == item.assigneeId
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Color.White,
        shape = RoundedCornerShape(22.dp),
        tonalElevation = 1.dp
    ) {
        Column(
            Modifier.padding(15.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = Color(0xFFE2F5EB),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(
                        "✓",
                        color = Color(0xFF438B64),
                        fontSize = 19.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(10.dp)
                    )
                }

                Column(
                    Modifier
                        .weight(1f)
                        .padding(start = 11.dp)
                ) {
                    Text(
                        item.name,
                        color = PointsDark,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )

                    Text(
                        formatDate(item.completedAt),
                        color = PointsMuted,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(top = 3.dp)
                    )
                }

                Surface(
                    color = PointsLavender,
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Row(
                        Modifier.padding(
                            horizontal = 10.dp,
                            vertical = 8.dp
                        ),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "+${item.points}",
                            color = PointsPurple,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.sp
                        )

                        Spacer(Modifier.width(5.dp))
                        StarIcon(17.dp)
                    }
                }
            }

            Spacer(Modifier.height(13.dp))

            Surface(
                color = Color(0xFFF8F5FC),
                shape = RoundedCornerShape(13.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    Modifier.padding(
                        horizontal = 11.dp,
                        vertical = 9.dp
                    ),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Выполнил(а):",
                        color = PointsMuted,
                        fontSize = 12.sp
                    )

                    Text(
                        performer?.name ?: if (item.assigneeId == null) "Удалённый участник" else "Участник семьи",
                        color = PointsDark,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(start = 5.dp)
                    )
                }
            }
        }
    }
}

private fun formatDate(value: String): String = try {
    OffsetDateTime.parse(value).format(
        DateTimeFormatter.ofPattern(
            "d MMM, HH:mm",
            Locale.forLanguageTag("ru-RU")
        )
    )
} catch (_: Exception) {
    value
}
