
package com.chorly.app.ui.family

import com.chorly.app.navigation.AppRoutes
import com.chorly.app.ui.components.ChorlyBottomBar
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chorly.app.R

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

private val Purple = Color(0xFF6840C8)
private val DarkPurple = Color(0xFF30205C)
private val Background = Color(0xFFFBF8FF)
private val LightPurple = Color(0xFFF0E8FF)
private val BorderPurple = Color(0xFFD4C0F5)
private val Muted = Color(0xFF827493)
private val DividerPurple = Color(0xFFE9DFF7)

private val AppFont = FontFamily.SansSerif

@Composable
fun FamilyMembersScreen(
    family: FamilyUi,
    members: List<FamilyMemberUi>,
    ratings: List<FamilyRatingUi>,
    onBackClick: () -> Unit = {},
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
                .height(68.dp)
                .padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "‹",
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onBackClick)
                    .wrapContentSize(Alignment.Center),
                color = DarkPurple,
                fontFamily = AppFont,
                fontSize = 38.sp
            )

            Text(
                text = family.name,
                modifier = Modifier.weight(1f),
                color = DarkPurple,
                fontFamily = AppFont,
                fontSize = 25.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Image(
                painter = painterResource(id = R.drawable.settings),
                contentDescription = "Настройки семьи",
                modifier = Modifier
                    .size(28.dp)
                    .clickable(onClick = onSettingsClick)
            )
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(
                start = 22.dp,
                end = 22.dp,
                top = 14.dp,
                bottom = 16.dp
            )
        ) {
            itemsIndexed(
                items = members,
                key = { _, member -> member.userId }
            ) { index, member ->
                val rating = ratingByUserId[member.userId]

                MemberRow(
                    member = member,
                    points = rating?.points,
                    onClick = { onMemberClick(member.userId) }
                )

                if (index != members.lastIndex) {
                    HorizontalDivider(
                        modifier = Modifier.padding(start = 82.dp),
                        color = DividerPurple,
                        thickness = 1.5.dp
                    )
                }
            }
        }

        family.inviteCode?.let { code ->
            InviteCodeCard(
                code = code,
                onCopy = { onCopyInviteCode(code) },
                onInviteFriends = onCopyInviteLink,
                modifier = Modifier.padding(
                    start = 22.dp,
                    end = 22.dp,
                    top = 4.dp,
                    bottom = 14.dp
                )
            )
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
    val isParent = member.role.equals("PARENT", ignoreCase = true)

    val avatarBackground = when {
        member.isOwner -> Color(0xFFFFE6D8)
        isParent -> Color(0xFFE7E0FF)
        else -> Color(0xFFDDF5F0)
    }

    val avatarEmoji = when {
        isParent -> "👩🏻"
        member.name.contains("серг", ignoreCase = true) -> "🧹"
        else -> "👦🏻"
    }

    val roleText = member.roleDisplayName
        ?.takeIf { it.isNotBlank() }
        ?: if (isParent) "Родитель" else "Ребёнок"

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 96.dp)
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(68.dp)
                .clip(CircleShape)
                .background(avatarBackground),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = avatarEmoji,
                fontSize = 37.sp
            )
        }

        Spacer(Modifier.width(16.dp))

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = member.name,
                color = DarkPurple,
                fontFamily = AppFont,
                fontSize = 21.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(Modifier.height(5.dp))

            if (member.isOwner) {
                Surface(
                    color = LightPurple,
                    shape = RoundedCornerShape(9.dp)
                ) {
                    Text(
                        text = "Владелец",
                        modifier = Modifier.padding(
                            horizontal = 9.dp,
                            vertical = 4.dp
                        ),
                        color = Purple,
                        fontFamily = AppFont,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            } else {
                Text(
                    text = roleText,
                    color = Muted,
                    fontFamily = AppFont,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        if (points != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    painter = painterResource(id = R.drawable.zvezda),
                    contentDescription = "Баллы",
                    modifier = Modifier.size(24.dp)
                )

                Spacer(Modifier.width(5.dp))

                Text(
                    text = points.toString(),
                    color = DarkPurple,
                    fontFamily = AppFont,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(Modifier.width(9.dp))

        Text(
            text = "›",
            color = Purple,
            fontSize = 30.sp,
            fontWeight = FontWeight.Normal
        )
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
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Код семьи",
            color = DarkPurple,
            fontFamily = AppFont,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(10.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(76.dp)
                .clip(RoundedCornerShape(19.dp))
                .background(Color(0xFFF4EDFF))
                .drawBehind {
                    drawRoundRect(
                        color = BorderPurple,
                        style = Stroke(
                            width = 2.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(
                                floatArrayOf(
                                    10.dp.toPx(),
                                    6.dp.toPx()
                                )
                            )
                        ),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(
                            19.dp.toPx()
                        )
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
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.sp
                )

                Spacer(Modifier.width(16.dp))

                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFE5D8FF)),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.copy_code),
                        contentDescription = "Скопировать код",
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(9.dp))

        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .clickable(onClick = onInviteFriends)
                .padding(horizontal = 12.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Пригласите друзей!",
                color = Purple,
                fontFamily = AppFont,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.width(7.dp))

            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFE9DEFF)),
                contentAlignment = Alignment.Center
            ) {
                Canvas(
                    modifier = Modifier.size(20.dp)
                ) {
                    val strokeWidth = 2.dp.toPx()
                    val left = size.width * 0.1f
                    val right = size.width * 0.9f
                    val top = size.height * 0.2f
                    val bottom = size.height * 0.8f

                    drawRoundRect(
                        color = Purple,
                        topLeft = androidx.compose.ui.geometry.Offset(left, top),
                        size = androidx.compose.ui.geometry.Size(
                            right - left,
                            bottom - top
                        ),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(
                            3.dp.toPx()
                        ),
                        style = Stroke(width = strokeWidth)
                    )

                    val envelopePath = Path().apply {
                        moveTo(left, top + 1.dp.toPx())
                        lineTo(size.width / 2f, size.height * 0.53f)
                        lineTo(right, top + 1.dp.toPx())
                    }

                    drawPath(
                        path = envelopePath,
                        color = Purple,
                        style = Stroke(width = strokeWidth)
                    )
                }
            }
        }
    }
}

@Composable
private fun FamilyBottomBar(
    onHomeClick: () -> Unit,
    onTasksClick: () -> Unit,
    onPointsClick: () -> Unit,
    onWishesClick: () -> Unit
) {
    Surface(
        color = Color.White,
        shadowElevation = 7.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(top = 9.dp, bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            BottomItem("⌂", "Семья", true, onHomeClick)
            BottomItem("☑", "Задачи", false, onTasksClick)
            BottomItem("★", "Очки", false, onPointsClick)
            BottomItem("♔", "Желания", false, onWishesClick)
        }
    }
}

@Composable
private fun BottomItem(
    icon: String,
    title: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(15.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = icon,
            color = if (selected) Purple else Color(0xFFB8ACCE),
            fontSize = 32.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(2.dp))

        Text(
            text = title,
            color = if (selected) Purple else Muted,
            fontFamily = AppFont,
            fontSize = 15.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
        )
    }
}
