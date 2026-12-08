
package com.chorly.app.ui.wishes

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chorly.app.ui.components.StarIcon

private val GoalPurple = Color(0xFF7044B5)
private val GoalDark = Color(0xFF39205F)
private val GoalBackground = Color(0xFFF7F3FF)
private val GoalMuted = Color(0xFF817493)
private val GoalMint = Color(0xFFDDF5E9)

@Composable
fun MyGoalScreen(
    goalTitle: String?,
    goalDescription: String = "",
    requiredStars: Int = 0,
    currentStars: Int = 0,
    onChooseWish: () -> Unit,
    onRequestReward: () -> Unit,
    onBackClick: () -> Unit
) {
    val hasGoal = !goalTitle.isNullOrBlank() && requiredStars > 0
    val safeCurrent = currentStars.coerceAtLeast(0)
    val progress = if (hasGoal) {
        (safeCurrent.toFloat() / requiredStars).coerceIn(0f, 1f)
    } else {
        0f
    }
    val remaining = (requiredStars - safeCurrent).coerceAtLeast(0)
    val goalReached = hasGoal && safeCurrent >= requiredStars

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(GoalBackground)
            .statusBarsPadding()
            .padding(horizontal = 20.dp)
            .padding(top = 14.dp, bottom = 24.dp)
    ) {
        TextButton(onClick = onBackClick) {
            Text("← Назад", color = GoalPurple)
        }

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "Моя цель",
            color = GoalDark,
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = "Каждая выполненная задача приближает мечту!",
            color = GoalMuted,
            fontSize = 14.sp
        )

        Spacer(modifier = Modifier.height(26.dp))

        if (!hasGoal) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = Color.White
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(26.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(86.dp)
                            .background(GoalMint, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        StarIcon(48.dp)
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    Text(
                        text = "Пора выбрать мечту!",
                        color = GoalDark,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "Выбери одно из одобренных желаний, и мы покажем, как копить на него звёзды.",
                        color = GoalMuted,
                        fontSize = 14.sp,
                        lineHeight = 21.sp,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(22.dp))

                    Button(
                        onClick = onChooseWish,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(15.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = GoalPurple
                        )
                    ) {
                        Text(
                            text = "Выбрать желание",
                            modifier = Modifier.padding(vertical = 5.dp),
                            fontSize = 15.sp
                        )
                    }
                }
            }
        } else {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = Color.White
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .background(Color(0xFFF0E8FF), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("🎁", fontSize = 34.sp)
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    Text(
                        text = "МОЯ МЕЧТА",
                        color = GoalMuted,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )

                    Spacer(modifier = Modifier.height(7.dp))

                    Text(
                        text = goalTitle.orEmpty(),
                        color = GoalDark,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold
                    )

                    if (goalDescription.isNotBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = goalDescription,
                            color = GoalMuted,
                            fontSize = 14.sp,
                            lineHeight = 20.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Мой прогресс",
                            color = GoalDark,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold
                        )

                        Spacer(modifier = Modifier.weight(1f))

                        Text(
                            text = "${(progress * 100).toInt()}%",
                            color = GoalPurple,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(12.dp),
                        color = GoalPurple,
                        trackColor = Color(0xFFEAE2F4),
                        strokeCap = androidx.compose.ui.graphics.StrokeCap.Round
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "Накоплено",
                                color = GoalMuted,
                                fontSize = 12.sp
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(text = "$safeCurrent", color = GoalDark, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.width(4.dp))
                                StarIcon(17.dp)
                            }
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "Стоимость",
                                color = GoalMuted,
                                fontSize = 12.sp
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(text = "$requiredStars", color = GoalDark, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.width(4.dp))
                                StarIcon(17.dp)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    HorizontalDivider(color = Color(0xFFEFEAF5))

                    Spacer(modifier = Modifier.height(16.dp))

                    if (goalReached) {
                        Text(
                            text = "Ура! Ты накопил(а) нужное количество звёзд! 🎉",
                            color = GoalDark,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Button(
                            onClick = onRequestReward,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(15.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = GoalPurple
                            )
                        ) {
                            Text(
                                text = "Запросить награду 🎁",
                                modifier = Modifier.padding(vertical = 5.dp)
                            )
                        }
                    } else {
                        Text(
                            text = "Осталось накопить",
                            color = GoalMuted,
                            fontSize = 13.sp
                        )

                        Spacer(modifier = Modifier.height(5.dp))

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(text = "$remaining", color = GoalPurple, fontSize = 25.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.width(6.dp))
                            StarIcon(23.dp)
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = "Продолжай выполнять задачи — и мечта станет ближе!",
                            color = GoalMuted,
                            fontSize = 13.sp,
                            lineHeight = 19.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            OutlinedButton(
                onClick = onChooseWish,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(15.dp)
            ) {
                Text(
                    text = "Изменить цель",
                    color = GoalPurple,
                    modifier = Modifier.padding(vertical = 5.dp)
                )
            }
        }
    }
}
