package com.chorly.app.ui.splash

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chorly.app.R

private val SplashLight = Color(0xFF9B78D0)
private val SplashDark = Color(0xFF8060B8)
private val SplashYellow = Color(0xFFFFD34E)

@Composable
fun SplashScreen(error: String?, onRetry: () -> Unit) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(SplashLight, SplashDark)
                )
            ),
        contentAlignment = Alignment.TopCenter
    ) {
        // Название приложения
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .offset(y = maxHeight * 0.235f),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "✦",
                fontSize = 34.sp,
                color = SplashYellow,
                modifier = Modifier.padding(end = 8.dp)
            )

            Text(
                text = stringResource(R.string.app_name),
                fontSize = 48.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White
            )

            Text(
                text = "✦",
                fontSize = 34.sp,
                color = SplashYellow,
                modifier = Modifier.padding(start = 8.dp)
            )
        }

        // Подпись
        Text(
            text = "Дела семьи —\nвместе и в радость",
            modifier = Modifier
                .fillMaxWidth()
                .offset(y = maxHeight * 0.365f)
                .padding(horizontal = 32.dp),
            fontSize = 18.sp,
            lineHeight = 24.sp,
            fontWeight = FontWeight.Medium,
            color = Color.White,
            textAlign = TextAlign.Center
        )

        // Большая губка
        Image(
            painter = painterResource(R.drawable.email_mascot),
            contentDescription = "Маскот Chorely!",
            modifier = Modifier
                .size(250.dp)
                .offset(y = maxHeight * 0.49f),
            contentScale = ContentScale.Fit
        )

        if (error == null) {
            CircularProgressIndicator(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = maxHeight * 0.83f)
                    .size(48.dp),
                color = Color.White,
                trackColor = Color.White.copy(alpha = 0.35f),
                strokeWidth = 4.dp
            )
        } else {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(error, color = Color.White, textAlign = TextAlign.Center)
                Button(onClick = onRetry) { Text("Повторить") }
            }
        }
    }
}
