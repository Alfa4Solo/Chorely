
package com.chorly.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val SettingsPurple = Color(0xFF6840C8)
private val SettingsDarkPurple = Color(0xFF30205C)
private val SettingsBackground = Color(0xFFFBF8FF)
private val SettingsMuted = Color(0xFF827493)
private val LogoutRed = Color(0xFFE34D5B)

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onLogout: () -> Unit,
    actionsEnabled: Boolean = true,
    familyActions: @Composable () -> Unit = {}
) {
    var showLogoutDialog by remember {
        mutableStateOf(false)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SettingsBackground)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 22.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(68.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Настройки",
                modifier = Modifier.weight(1f),
                color = SettingsDarkPurple,
                fontSize = 25.sp,
                fontWeight = FontWeight.Bold
            )

            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFF0E8FF))
                    .clickable(enabled = actionsEnabled, onClick = onBack),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "×",
                    color = SettingsPurple,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "Здесь можно управлять своим аккаунтом.",
            color = SettingsMuted,
            fontSize = 15.sp
        )

        familyActions()

        Spacer(modifier = Modifier.weight(1f))

        Button(
            enabled = actionsEnabled,
            onClick = {
                showLogoutDialog = true
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp),
            shape = RoundedCornerShape(18.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = LogoutRed,
                contentColor = Color.White
            )
        ) {
            Text(
                text = "Выйти из аккаунта",
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(20.dp))
    }

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = {
                showLogoutDialog = false
            },
            containerColor = Color.White,
            shape = RoundedCornerShape(24.dp),
            title = {
                Text(
                    text = "Выйти из аккаунта?",
                    color = SettingsDarkPurple,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "Для входа в другой аккаунт потребуется указать его почту и перейти по ссылке из письма.",
                    color = SettingsMuted
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showLogoutDialog = false
                        onLogout()
                    }
                ) {
                    Text(
                        text = "Выйти",
                        color = LogoutRed,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showLogoutDialog = false
                    }
                ) {
                    Text(
                        text = "Отмена",
                        color = SettingsPurple
                    )
                }
            }
        )
    }
}
