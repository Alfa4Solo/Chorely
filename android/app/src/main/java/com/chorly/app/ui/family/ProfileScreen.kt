
package com.chorly.app.ui.family

import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.chorly.app.R

private val ProfilePurple = Color(0xFF7042D2)
private val ProfileDark = Color(0xFF30205C)
private val ProfileBackground = Color(0xFFF8F4FF)
private val ProfilePink = Color(0xFFFFDCEC)
private val ProfileMint = Color(0xFFD8F6ED)
private val ProfileYellow = Color(0xFFFFEBAE)
private val ProfileMuted = Color(0xFF827493)
private val ProfileDivider = Color(0xFFE9DFF7)

private data class AvatarOption(
    val name: String,
    val drawableId: Int
)

@Composable
fun ProfileScreen(
    member: FamilyMemberUi,
    currentUserId: Long,
    onBackClick: () -> Unit,
    onSaveName: (String) -> Unit,
    isSavingName: Boolean = false,
    nameSaveError: String? = null,
    nameSaved: Boolean = false,
    canManageRoles: Boolean = false,
    onChangeRole: (String) -> Unit = {},
    isChangingRole: Boolean = false,
    roleChangeError: String? = null,
    hasFamily: Boolean = true,
    onDeleteAccount: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val isOwnProfile = member.userId == currentUserId
    val preferences = remember {
        context.getSharedPreferences("chorly_profile", android.content.Context.MODE_PRIVATE)
    }

    var selectedAvatar by remember(member.userId) {
        mutableStateOf(
            preferences.getString("avatar_${member.userId}", "sponge") ?: "sponge"
        )
    }

    var galleryUri by remember(member.userId) {
        mutableStateOf(
            preferences.getString("avatar_gallery_${member.userId}", null)
        )
    }

    var showAvatarPicker by remember { mutableStateOf(false) }
    var showRoleDialog by remember(member.userId) { mutableStateOf(false) }
    var wasChangingRole by remember(member.userId) { mutableStateOf(false) }

    var isEditingName by remember(member.userId) {
        mutableStateOf(false)
    }
    var editedName by remember(member.userId) {
        mutableStateOf(member.name)
    }

    LaunchedEffect(member.name, nameSaved) {
        if (nameSaved) {
            isEditingName = false
            editedName = member.name
        }
    }

    // Закрываем окно только после успешного ответа сервера.
    LaunchedEffect(isChangingRole, roleChangeError) {
        if (isChangingRole) {
            wasChangingRole = true
        } else if (wasChangingRole && roleChangeError == null) {
            showRoleDialog = false
            wasChangingRole = false
        }
    }

    val isParent = member.role.equals("PARENT", ignoreCase = true)

    val roleText = member.roleDisplayName
        ?.takeIf { it.isNotBlank() }
        ?: if (isParent) "Родитель" else "Ребёнок"

    val visibleEmail = if (isOwnProfile) {
        member.email
    } else {
        maskEmail(member.email)
    }

    val avatarOptions = listOf(
        AvatarOption("Губкин", R.drawable.sponge),
        AvatarOption("Швабрик", R.drawable.seal),
        AvatarOption("Звёздик", R.drawable.star),
        AvatarOption("Картоня", R.drawable.cat),
        AvatarOption("Джуди", R.drawable.bunny),
        AvatarOption("Алисик", R.drawable.fox),
        AvatarOption("Миша", R.drawable.bear),
        AvatarOption("Пороро", R.drawable.penguin)
    )

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Exception) {
                // Некоторые источники не поддерживают постоянное разрешение.
            }

            galleryUri = uri.toString()
            selectedAvatar = "gallery"

            preferences.edit()
                .putString("avatar_${member.userId}", "gallery")
                .putString("avatar_gallery_${member.userId}", uri.toString())
                .apply()
        }
    }

    val galleryBitmap = remember(galleryUri) {
        try {
            galleryUri?.let { uriString ->
                context.contentResolver.openInputStream(
                    android.net.Uri.parse(uriString)
                )?.use { input ->
                    BitmapFactory.decodeStream(input)?.asImageBitmap()
                }
            }
        } catch (_: Exception) {
            null
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ProfileBackground)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp)
            .padding(bottom = 28.dp)
    ) {
        // Верхняя панель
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
                    .background(Color.White)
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

        Spacer(modifier = Modifier.height(22.dp))

        // Аватар
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(142.dp)
                    .border(5.dp, ProfilePurple, CircleShape)
                    .clip(CircleShape)
                    .background(Color.White),
                contentAlignment = Alignment.Center
            ) {
                if (selectedAvatar == "gallery" && galleryBitmap != null) {
                    Image(
                        bitmap = galleryBitmap,
                        contentDescription = "Аватар из галереи",
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    val avatarResource = when (selectedAvatar) {
                        "seal" -> R.drawable.seal
                        "star" -> R.drawable.star
                        "cat" -> R.drawable.cat
                        "bunny" -> R.drawable.bunny
                        "fox" -> R.drawable.fox
                        "bear" -> R.drawable.bear
                        "penguin" -> R.drawable.penguin
                        else -> R.drawable.sponge
                    }

                    Image(
                        painter = painterResource(avatarResource),
                        contentDescription = "Аватар участника",
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (isOwnProfile) {
                Surface(
                    color = ProfilePurple,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.clickable {
                        showAvatarPicker = true
                    }
                ) {
                    Text(
                        text = "Изменить аватар",
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(
                            horizontal = 18.dp,
                            vertical = 10.dp
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Имя и его редактирование
            if (isOwnProfile && isEditingName) {
                OutlinedTextField(
                    value = editedName,
                    onValueChange = { editedName = it },
                    label = { Text("Ваше имя") },
                    singleLine = true,
                    enabled = !isSavingName
                )

                Spacer(modifier = Modifier.height(8.dp))

                Button(
                    onClick = {
                        onSaveName(editedName.trim())
                    },
                    enabled = editedName.trim().isNotBlank() && !isSavingName
                ) {
                    Text(
                        if (isSavingName) "Сохраняем..." else "Сохранить"
                    )
                }

                if (nameSaveError != null) {
                    Text(
                        text = nameSaveError,
                        color = Color.Red,
                        fontSize = 13.sp
                    )
                }
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = member.name,
                        color = ProfileDark,
                        fontSize = 27.sp,
                        fontWeight = FontWeight.Bold
                    )

                    if (isOwnProfile) {
                        Spacer(modifier = Modifier.width(8.dp))

                        Text(
                            text = "✎",
                            color = ProfilePurple,
                            fontSize = 22.sp,
                            modifier = Modifier.clickable {
                                editedName = member.name
                                isEditingName = true
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (hasFamily) {
                Surface(
                    color = if (member.isOwner) ProfileYellow else ProfileMint,
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(
                        text = if (member.isOwner) "Владелец" else roleText,
                        modifier = Modifier.padding(
                            horizontal = 18.dp,
                            vertical = 8.dp
                        ),
                        color = ProfileDark,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(30.dp))

        // Карточка информации
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = Color.White,
            shape = RoundedCornerShape(24.dp),
            shadowElevation = 3.dp
        ) {
            Column(
                modifier = Modifier.padding(20.dp)
            ) {
                Text(
                    text = "Информация",
                    color = ProfileDark,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(20.dp))

                Text(
                    text = "Имя",
                    color = ProfileMuted,
                    fontSize = 13.sp
                )

                Spacer(modifier = Modifier.height(5.dp))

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

                Spacer(modifier = Modifier.height(5.dp))

                Text(
                    text = visibleEmail,
                    color = ProfileDark,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium
                )

                if (hasFamily) {
                    Spacer(modifier = Modifier.height(18.dp))
                    HorizontalDivider(color = ProfileDivider)
                    Spacer(modifier = Modifier.height(18.dp))

                    Text(
                        text = "Роль в семье",
                        color = ProfileMuted,
                        fontSize = 13.sp
                    )

                    Spacer(modifier = Modifier.height(5.dp))

                    Text(
                        text = if (member.isOwner) "Владелец" else roleText,
                        color = ProfileDark,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium
                    )

                    if (canManageRoles) {
                        Spacer(modifier = Modifier.height(14.dp))

                        Button(
                            onClick = {
                                showRoleDialog = true
                            },
                            enabled = !isChangingRole,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Изменить роль")
                        }

                        if (roleChangeError != null) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = roleChangeError,
                                color = Color(0xFFB3261E),
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            }
        }

        if (isOwnProfile && onDeleteAccount != null) {
            Spacer(modifier = Modifier.height(20.dp))
            OutlinedButton(
                onClick = onDeleteAccount,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFB3261E))
            ) {
                Text("Удалить аккаунт", fontWeight = FontWeight.SemiBold)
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

    // Окно изменения роли участника
    if (showRoleDialog && canManageRoles) {
        AlertDialog(
            onDismissRequest = {
                if (!isChangingRole) {
                    showRoleDialog = false
                }
            },
            title = {
                Text(
                    text = "Изменить роль",
                    color = ProfileDark,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column {
                    Text(
                        text = if (member.isOwner) {
                            "Владелец семьи остаётся родителем до передачи прав."
                        } else {
                            "Выберите роль для участника «${member.name}»."
                        },
                        color = ProfileDark
                    )

                    if (isChangingRole) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Сохраняем изменения...",
                            color = ProfileMuted,
                            fontSize = 13.sp
                        )
                    }

                    if (roleChangeError != null) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = roleChangeError,
                            color = Color(0xFFB3261E),
                            fontSize = 13.sp
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { onChangeRole("parent") },
                    enabled = !isChangingRole
                ) {
                    Text("Родитель", color = ProfilePurple)
                }
            },
            dismissButton = {
                Row {
                    if (!member.isOwner) {
                        TextButton(
                            onClick = { onChangeRole("child") },
                            enabled = !isChangingRole
                        ) {
                            Text("Ребёнок", color = ProfilePurple)
                        }
                    }

                    TextButton(
                        onClick = { showRoleDialog = false },
                        enabled = !isChangingRole
                    ) {
                        Text("Отмена", color = ProfileMuted)
                    }
                }
            },
            containerColor = Color.White
        )
    }

    // Окно выбора аватара
    if (showAvatarPicker && isOwnProfile) {
        Dialog(
            onDismissRequest = { showAvatarPicker = false }
        ) {
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = Color.White
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Выбери аватар",
                        color = ProfileDark,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 390.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Первый элемент — выбор из галереи
                        item {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        showAvatarPicker = false
                                        galleryLauncher.launch(arrayOf("image/*"))
                                    },
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(76.dp)
                                        .clip(CircleShape)
                                        .background(ProfilePink)
                                        .border(2.dp, ProfilePurple, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "+",
                                        color = ProfilePurple,
                                        fontSize = 38.sp,
                                        fontWeight = FontWeight.Light
                                    )
                                }

                                Spacer(modifier = Modifier.height(5.dp))

                                Text(
                                    text = "Из галереи",
                                    color = ProfileDark,
                                    fontSize = 11.sp,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }

                        items(avatarOptions) { avatar ->
                            val resource = avatar.drawableId
                            val avatarKey = when (avatar.name) {
                                "Губкин" -> "sponge"
                                "Швабрик" -> "seal"
                                "Звёздик" -> "star"
                                "Картоня" -> "cat"
                                "Джуди" -> "bunny"
                                "Алисик" -> "fox"
                                "Миша" -> "bear"
                                else -> "penguin"
                            }

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selectedAvatar = avatarKey
                                        galleryUri = null

                                        preferences.edit()
                                            .putString(
                                                "avatar_${member.userId}",
                                                avatarKey
                                            )
                                            .remove(
                                                "avatar_gallery_${member.userId}"
                                            )
                                            .apply()

                                        showAvatarPicker = false
                                    },
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Image(
                                    painter = painterResource(resource),
                                    contentDescription = avatar.name,
                                    modifier = Modifier
                                        .size(76.dp)
                                        .clip(CircleShape)
                                        .border(
                                            width = if (selectedAvatar == avatarKey) 3.dp else 1.dp,
                                            color = if (selectedAvatar == avatarKey) {
                                                ProfilePurple
                                            } else {
                                                ProfileDivider
                                            },
                                            shape = CircleShape
                                        )
                                )

                                Spacer(modifier = Modifier.height(5.dp))

                                Text(
                                    text = avatar.name,
                                    color = ProfileDark,
                                    fontSize = 12.sp,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    TextButton(
                        onClick = { showAvatarPicker = false }
                    ) {
                        Text(
                            text = "Закрыть",
                            color = ProfilePurple
                        )
                    }
                }
            }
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
