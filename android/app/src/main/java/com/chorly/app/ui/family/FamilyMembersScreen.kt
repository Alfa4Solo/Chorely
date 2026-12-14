
package com.chorly.app.ui.family

import android.content.SharedPreferences
import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.runtime.DisposableEffect
import com.chorly.app.R
import com.chorly.app.navigation.AppRoutes
import com.chorly.app.ui.components.ChorlyBottomBar

data class FamilyMemberUi(
    val userId: Long,
    val email: String,
    val name: String,
    val role: String,
    val roleDisplayName: String?,
    val isOwner: Boolean,
    val familyJoinedAt: String
)

data class FamilyRatingUi(
    val userId: Long,
    val name: String,
    val roleDisplayName: String?,
    val points: Int,
    val rank: Int
)

data class FamilyUi(
    val familyGroupId: Long,
    val name: String,
    val ownerId: Long,
    val inviteCode: String?,
    val createdAt: String
)

private val Purple = Color(0xFF7042D2)
private val DarkPurple = Color(0xFF30205C)
private val Background = Color(0xFFF4EDFF)
private val LightPurple = Color(0xFFE9DEFF)
private val BorderPurple = Color(0xFFD4C0F5)
private val Muted = Color(0xFF827493)
private val Mint = Color(0xFFD8F6ED)
private val Pink = Color(0xFFFFE1EF)
private val Yellow = Color(0xFFFFEBAE)
private val AppFont = FontFamily.SansSerif

@Composable
fun FamilyMembersScreen(
    family: FamilyUi?,
    members: List<FamilyMemberUi>,
    ratings: List<FamilyRatingUi>,
    error: String?,
    onRetry: () -> Unit,
    onSettingsClick: () -> Unit = {},
    onMemberClick: (Long) -> Unit = {},
    onCopyInviteCode: (String) -> Unit = {},
    onCopyInviteLink: () -> Unit = {},
    onHomeClick: () -> Unit = {},
    onTasksClick: () -> Unit = {},
    onPointsClick: () -> Unit = {},
    onWishesClick: () -> Unit = {}
) {
    val ratingByUserId = ratings.associateBy { it.userId }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Background)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 18.dp, end = 20.dp, top = 8.dp, bottom = 10.dp)
                .height(58.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Spacer(Modifier.width(42.dp))

            Text(
                text = family?.name ?: "Семья",
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 10.dp),
                color = DarkPurple,
                fontFamily = AppFont,
                fontSize = 24.sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.75f))
                    .clickable(onClick = onSettingsClick),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.settings),
                    contentDescription = "Настройки семьи",
                    modifier = Modifier.size(25.dp)
                )
            }
        }

        if (family == null) {
            Box(
                modifier = Modifier.weight(1f).fillMaxWidth().padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                if (error == null) {
                    CircularProgressIndicator(color = Purple)
                } else {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(error, color = DarkPurple, textAlign = TextAlign.Center)
                        TextButton(onClick = onRetry) { Text("Повторить") }
                    }
                }
            }
        } else {
            Text(
                text = "Участники семьи (${members.size})",
                modifier = Modifier.padding(start = 23.dp, top = 18.dp, bottom = 8.dp),
                color = DarkPurple,
                fontFamily = AppFont,
                fontSize = 19.sp,
                fontWeight = FontWeight.ExtraBold
            )

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(
                    start = 18.dp,
                    end = 18.dp,
                    bottom = 12.dp
                ),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                itemsIndexed(
                    items = members,
                    key = { _, member -> member.userId }
                ) { _, member ->
                    val rating = ratingByUserId[member.userId]

                    MemberRow(
                        member = member,
                        points = rating?.points,
                        onClick = { onMemberClick(member.userId) }
                    )
                }
            }

            family.inviteCode?.takeIf { it.isNotBlank() }?.let { code ->
                InviteCodeCard(
                    code = code,
                    onCopy = { onCopyInviteCode(code) },
                    onInviteFriends = onCopyInviteLink,
                    modifier = Modifier.padding(
                        start = 18.dp,
                        end = 18.dp,
                        top = 2.dp,
                        bottom = 10.dp
                    )
                )
            }
        }

        ChorlyBottomBar(
            selectedRoute = AppRoutes.FAMILY_MEMBERS,
            onFamilyClick = onHomeClick,
            onTasksClick = onTasksClick,
            onPointsClick = onPointsClick,
            onWishesClick = onWishesClick
        )
    }
}

@Composable
private fun MemberRow(
    member: FamilyMemberUi,
    points: Int?,
    onClick: () -> Unit
) {
    val roleText = familyRoleLabel(member)

    val cardColor = when {
        member.isOwner -> Color(0xFFFFF0D8)
        member.role.equals("PARENT", ignoreCase = true) -> Color(0xFFECE4FF)
        else -> Color(0xFFE2F7F0)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(cardColor)
            .clickable(onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        MemberAvatar(
            member = member,
            modifier = Modifier.size(66.dp)
        )

        Spacer(Modifier.width(13.dp))

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = member.name,
                color = DarkPurple,
                fontFamily = AppFont,
                fontSize = 18.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(Modifier.height(6.dp))

            Surface(
                color = if (member.isOwner) Color(0xFFFFD88A) else Color.White.copy(alpha = 0.75f),
                shape = RoundedCornerShape(9.dp)
            ) {
                Text(
                    text = roleText,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                    color = if (member.isOwner) Color(0xFF80500A) else Purple,
                    fontFamily = AppFont,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        if (points != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(start = 4.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.zvezda),
                    contentDescription = "Звёздочки",
                    modifier = Modifier.size(23.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = points.toString(),
                    color = DarkPurple,
                    fontFamily = AppFont,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }

        Spacer(Modifier.width(5.dp))

        Text(
            text = "›",
            color = Purple,
            fontSize = 29.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

private fun familyRoleLabel(member: FamilyMemberUi): String {
    if (member.isOwner) return "Владелец"

    return when (member.role.trim().uppercase()) {
        "PARENT" -> "Родитель"
        "CHILD" -> "Ребёнок"
        else -> "Участник"
    }
}

@Composable
private fun MemberAvatar(
    member: FamilyMemberUi,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val preferences = remember {
        context.getSharedPreferences("chorly_profile", android.content.Context.MODE_PRIVATE)
    }

    var avatarType by remember(member.userId) {
        mutableStateOf(
            preferences.getString("avatar_${member.userId}", "sponge") ?: "sponge"
        )
    }

    var galleryUri by remember(member.userId) {
        mutableStateOf(
            preferences.getString("avatar_gallery_${member.userId}", null)
        )
    }

    DisposableEffect(preferences, member.userId) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { prefs, key ->
            if (key == "avatar_${member.userId}") {
                avatarType = prefs.getString(key, "sponge") ?: "sponge"
            }
            if (key == "avatar_gallery_${member.userId}") {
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
            .background(Color.White.copy(alpha = 0.8f)),
        contentAlignment = Alignment.Center
    ) {
        if (avatarType == "gallery" && galleryBitmap != null) {
            Image(
                bitmap = galleryBitmap,
                contentDescription = "Аватар ${member.name}",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        } else {
            Image(
                painter = painterResource(id = avatarResource),
                contentDescription = "Аватар ${member.name}",
                modifier = Modifier
                    .fillMaxSize()
                    .padding(3.dp),
                contentScale = ContentScale.Crop
            )
        }
    }
}

@Composable
private fun InviteCodeCard(
    code: String,
    onCopy: () -> Unit,
    onInviteFriends: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(23.dp))
            .background(Color(0xFFE8DEFF))
            .padding(horizontal = 16.dp, vertical = 13.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Пригласить в семью",
            color = DarkPurple,
            fontFamily = AppFont,
            fontSize = 17.sp,
            fontWeight = FontWeight.ExtraBold
        )

        Spacer(Modifier.height(3.dp))

        Text(
            text = "Поделитесь кодом, чтобы близкие присоединились",
            color = Muted,
            fontFamily = AppFont,
            fontSize = 12.sp,
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(10.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Color.White)
                .drawBehind {
                    drawRoundRect(
                        color = BorderPurple,
                        style = Stroke(
                            width = 2.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(
                                floatArrayOf(9.dp.toPx(), 5.dp.toPx())
                            )
                        ),
                        cornerRadius = CornerRadius(16.dp.toPx())
                    )
                }
                .clickable(onClick = onCopy),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = code,
                    color = DarkPurple,
                    fontFamily = AppFont,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 2.sp
                )

                Spacer(Modifier.width(13.dp))

                Image(
                    painter = painterResource(id = R.drawable.copy_code),
                    contentDescription = "Скопировать код",
                    modifier = Modifier.size(25.dp)
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(14.dp))
                .background(Purple)
                .clickable(onClick = onInviteFriends)
                .padding(horizontal = 17.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Пригласить близких",
                color = Color.White,
                fontFamily = AppFont,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.width(9.dp))

            Canvas(modifier = Modifier.size(19.dp)) {
                val strokeWidth = 2.dp.toPx()
                val left = size.width * 0.1f
                val right = size.width * 0.9f
                val top = size.height * 0.2f
                val bottom = size.height * 0.8f

                drawRoundRect(
                    color = Color.White,
                    topLeft = Offset(left, top),
                    size = Size(right - left, bottom - top),
                    cornerRadius = CornerRadius(3.dp.toPx()),
                    style = Stroke(width = strokeWidth)
                )

                val envelopePath = Path().apply {
                    moveTo(left, top + 1.dp.toPx())
                    lineTo(size.width / 2f, size.height * 0.53f)
                    lineTo(right, top + 1.dp.toPx())
                }

                drawPath(
                    path = envelopePath,
                    color = Color.White,
                    style = Stroke(width = strokeWidth)
                )
            }
        }
    }
}
