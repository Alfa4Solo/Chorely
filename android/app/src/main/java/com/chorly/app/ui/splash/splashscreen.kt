package com.chorly.app.ui.splash

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.chorly.app.R

private val SplashPurple = Color(0xFF5F418B)

@Composable
fun SplashScreen() {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(SplashPurple)
    ) {
        // Размеры макета Figma
        val designWidth = 390f
        val designHeight = 844f

        // Масштабируем изображение равномерно, без искажения пропорций
        val scale = minOf(
            maxWidth.value / designWidth,
            maxHeight.value / designHeight
        )

        val imageWidth = 390.dp * scale
        val imageHeight = 844.dp * scale

        // Положение изображения по центру экрана
        val imageLeft = (maxWidth - imageWidth) / 2
        val imageTop = (maxHeight - imageHeight) / 2

        Image(
            painter = painterResource(R.drawable.splash_screen),
            contentDescription = "Экран загрузки Chorly",
            modifier = Modifier
                .size(imageWidth, imageHeight)
                .align(Alignment.Center),
            contentScale = ContentScale.Fit
        )

        // Центр кружка загрузки на исходном макете
        val spinnerCenterX = imageLeft + imageWidth * (195f / designWidth)
        val spinnerCenterY = imageTop + imageHeight * (700f / designHeight)

        val spinnerSize = 36.dp * scale
        val coverSize = 52.dp * scale

        // Закрываем неподвижный кружок, который уже нарисован в PNG
        Box(
            modifier = Modifier
                .offset(
                    x = spinnerCenterX - coverSize / 2,
                    y = spinnerCenterY - coverSize / 2
                )
                .size(coverSize)
                .background(SplashPurple, CircleShape)
        )

        // Рисуем новый, вращающийся кружок
        CircularProgressIndicator(
            modifier = Modifier
                .offset(
                    x = spinnerCenterX - spinnerSize / 2,
                    y = spinnerCenterY - spinnerSize / 2
                )
                .size(spinnerSize),
            color = Color(0xFFFFB938),
            trackColor = Color(0xFF9278B1),
            strokeWidth = 4.dp * scale
        )
    }
}