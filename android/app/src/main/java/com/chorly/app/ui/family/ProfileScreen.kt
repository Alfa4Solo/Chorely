
package com.chorly.app.ui.family

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val ProfilePurple = Color(0xFF6840C8)
private val ProfileDark = Color(0xFF30205C)
private val ProfileBackground = Color(0xFFFBF8FF)
private val ProfileLight = Color(0xFFF0E8FF)
private val ProfileMuted = Color(0xFF827493)
private val ProfileDivider = Color(0xFFE9DFF7)

@Composable
fun ProfileScreen(
    member: FamilyMemberUi,
    currentUserId: Long,
    onBackClick: () -> Unit
) {
    val isOwnProfile = member.userId == currentUserId
    val isParent = member.role.equals("PARENT", ignoreCase = true)

    val roleText = member.roleDisplayName
        ?.takeIf { it.isNotBlank() }
        ?: if (isParent) "Родитель" else "Ребёнок"

    val visibleEmail = if (isOwnProfile) {
        member.email
    } else {
        maskEmail(member.email)
    }

    val initials = member.name
        .trim()
        .split("\\s+".toRegex())
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.first().uppercase() }

    val avatarBackground = when {
        member.isOwner -> Color(0xFFFFE6D8)
        isParent -> Color(0xFFE7E0FF)
        else -> Color(0xFFDDF5F0)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ProfileBackground)
            .statusBarsPadding()
            .padding(horizontal = 22.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(68.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(ProfileLight)
                    .clickable(onClick = onBackClick),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "‹",
                    color = ProfileDark,
                    fontSize = 36.sp
                )
            }

            Text(
                text = if (isOwnProfile) "Мой профиль" else "Профиль",
                modifier = Modifier.weight(1f),
                color = ProfileDark,
                fontSize = 23.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.size(44.dp))
        }

        Spacer(modifier = Modifier.height(30.dp))

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(116.dp)
                    .clip(CircleShape)
                    .background(avatarBackground),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = initials.ifBlank { "?" },
                    color = ProfilePurple,
                    fontSize = 38.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = member.name,
                color = ProfileDark,
                fontSize = 27.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(10.dp))

            Surface(
                color = ProfileLight,
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = if (member.isOwner) "Владелец" else roleText,
                    modifier = Modifier.padding(
                        horizontal = 15.dp,
                        vertical = 7.dp
                    ),
                    color = ProfilePurple,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Spacer(modifier = Modifier.height(38.dp))

        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = Color.White,
            shape = RoundedCornerShape(22.dp),
            shadowElevation = 2.dp
        ) {
            Column(
                modifier = Modifier.padding(20.dp)
            ) {
                Text(
                    text = "Информация",
                    color = ProfileDark,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(20.dp))

                Text(
                    text = "Имя",
                    color = ProfileMuted,
                    fontSize = 13.sp
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = member.name,
                    color = ProfileDark,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium
                )

                Spacer(modifier = Modifier.height(18.dp))

                HorizontalDivider(color = ProfileDivider)

                Spacer(modifier = Modifier.height(18.dp))

                Text(
                    text = "Электронная почта",
                    color = ProfileMuted,
                    fontSize = 13.sp
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = visibleEmail,
                    color = ProfileDark,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium
                )

                Spacer(modifier = Modifier.height(18.dp))

                HorizontalDivider(color = ProfileDivider)

                Spacer(modifier = Modifier.height(18.dp))

                Text(
                    text = "Роль в семье",
                    color = ProfileMuted,
                    fontSize = 13.sp
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = roleText,
                    color = ProfileDark,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        if (!isOwnProfile) {
            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = "Вы просматриваете профиль другого участника семьи",
                modifier = Modifier.fillMaxWidth(),
                color = ProfileMuted,
                fontSize = 13.sp,
                textAlign = TextAlign.Center
            )
        }
    }
}

private fun maskEmail(email: String): String {
    val atIndex = email.indexOf('@')

    if (atIndex <= 0 || atIndex == email.lastIndex) {
        return email
    }

    val name = email.substring(0, atIndex)
    val domain = email.substring(atIndex)

    val maskedName = when {
        name.length <= 2 -> "${name.first()}***"
        else -> "${name.first()}***${name.last()}"
    }

    return maskedName + domain
}
