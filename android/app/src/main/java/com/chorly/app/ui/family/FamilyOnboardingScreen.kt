package com.chorly.app.ui.family

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chorly.app.R

private val ChorlyPurple = Color(0xFF6840C8)
private val ChorlyLightPurple = Color(0xFFEDE5FF)
private val ChorlyBackground = Color(0xFFFCF9FF)
private val ChorlyText = Color(0xFF30205C)

@Composable
fun FamilyOnboardingScreen(
    onCreateFamily: () -> Unit,
    onJoinFamily: () -> Unit,
    onProfile: (() -> Unit)? = null
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ChorlyBackground)
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {

        Spacer(modifier = Modifier.height(12.dp))

        // Название приложения
        Text(
            text = "✦Chorely!✦",
            fontSize = 34.sp,
            fontWeight = FontWeight.ExtraBold,
            color = ChorlyPurple
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Приветствие
        Text(
            text = "Вместе делаем\nдом уютнее!",
            fontSize = 21.sp,
            fontWeight = FontWeight.Bold,
            color = ChorlyText,
            textAlign = TextAlign.Center,
            lineHeight = 27.sp
        )

        Spacer(modifier = Modifier.height(20.dp))

        // Маскоты: Звёздик и Швабрик
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                painter = painterResource(id = R.drawable.email_mascot),
                contentDescription = "Звёздик",
                modifier = Modifier.size(145.dp),
                contentScale = ContentScale.Fit
            )

            Image(
                painter = painterResource(id = R.drawable.shvabrik_mascot),
                contentDescription = "Швабрик",
                modifier = Modifier.size(165.dp),
                contentScale = ContentScale.Fit
            )
        }

        Spacer(modifier = Modifier.height(28.dp))

        Text(
            text = "Создайте новую семью — или войдите в уже существующую по коду приглашения от её участника",
            fontSize = 14.sp,
            color = ChorlyText.copy(alpha = 0.75f),
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Создать семью
        Button(
            onClick = onCreateFamily,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            shape = RoundedCornerShape(28.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = ChorlyPurple
            )
        ) {
            Text(
                text = "Создать семью",
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Присоединиться по коду
        Button(
            onClick = onJoinFamily,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            shape = RoundedCornerShape(28.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = ChorlyLightPurple,
                contentColor = ChorlyPurple
            )
        ) {
            Text(
                text = "Присоединиться по коду",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "Ваша семья — одна команда! 💜",
            fontSize = 13.sp,
            color = ChorlyText.copy(alpha = 0.7f),
            textAlign = TextAlign.Center
        )

        if (onProfile != null) {
            TextButton(onClick = onProfile) {
                Text("Профиль", color = ChorlyPurple)
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}
