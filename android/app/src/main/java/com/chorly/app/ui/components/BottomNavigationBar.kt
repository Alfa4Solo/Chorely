
package com.chorly.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chorly.app.navigation.AppRoutes

private val Purple = Color(0xFF6840C8)
private val Muted = Color(0xFF827493)
private val Unselected = Color(0xFFB8ACCE)

@Composable
fun ChorlyBottomBar(
    selectedRoute: String,
    onFamilyClick: () -> Unit,
    onTasksClick: () -> Unit,
    onPointsClick: () -> Unit,
    onWishesClick: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Color.White,
        shadowElevation = 7.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(
                    top = 9.dp,
                    bottom = 8.dp
                ),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            BottomItem(
                icon = "⌂",
                title = "Семья",
                selected = selectedRoute == AppRoutes.FAMILY_MEMBERS,
                onClick = onFamilyClick
            )

            BottomItem(
                icon = "☑",
                title = "Задачи",
                selected = selectedRoute == AppRoutes.TASKS,
                onClick = onTasksClick
            )

            BottomItem(
                icon = "★",
                title = "Очки",
                selected = selectedRoute == AppRoutes.POINTS,
                onClick = onPointsClick
            )

            BottomItem(
                icon = "♡",
                title = "Желания",
                selected = selectedRoute == AppRoutes.WISHES,
                onClick = onWishesClick
            )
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
            .background(
                if (selected) Color(0xFFF0E8FF)
                else Color.Transparent
            )
            .padding(
                horizontal = 13.dp,
                vertical = 5.dp
            ),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = icon,
            color = if (selected) Purple else Unselected,
            fontSize = 30.sp,
            fontWeight = FontWeight.Bold
        )

        Text(
            text = title,
            color = if (selected) Purple else Muted,
            fontSize = 13.sp,
            fontWeight = if (selected) {
                FontWeight.Bold
            } else {
                FontWeight.Medium
            }
        )
    }
}
