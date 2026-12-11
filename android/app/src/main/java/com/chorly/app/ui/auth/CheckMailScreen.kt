package com.chorly.app.ui.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chorly.app.R
import kotlinx.coroutines.delay

private val MailPurple = Color(0xFF7655A5)
private val MailText = Color(0xFF392477)
private val MailMuted = Color(0xFF8069A9)
private val MailBorder = Color(0xFFDCCBFA)
private val BubbleBackground = Color(0xFFFCF9FF)

@Composable
fun CheckMailScreen(
    email: String,
    onOpenMail: () -> Unit = {},
    onResend: () -> Unit = {},
    onChangeEmail: () -> Unit = {}
) {
    var secondsLeft by remember {
        mutableIntStateOf(45)
    }

    LaunchedEffect(secondsLeft) {
        if (secondsLeft > 0) {
            delay(1000)
            secondsLeft--
        }
    }

    val timerText = "0:${secondsLeft.toString().padStart(2, '0')}"

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .heightIn(min = maxHeight)
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(65.dp))

            // Конверт и Швабрик
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(185.dp)
            ) {
                Image(
                    painter = painterResource(R.drawable.mail_envelope),
                    contentDescription = "Конверт",
                    modifier = Modifier
                        .size(155.dp)
                        .align(Alignment.CenterStart)
                        .offset(x = 10.dp),
                    contentScale = ContentScale.Fit
                )

                Image(
                    painter = painterResource(R.drawable.shvabrik_mascot),
                    contentDescription = "Швабрик",
                    modifier = Modifier
                        .width(145.dp)
                        .height(155.dp)
                        .align(Alignment.BottomEnd)
                        .offset(x = (-18).dp),
                    contentScale = ContentScale.Fit
                )

                // Облачко Швабрика
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(end = 4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(15.dp)
                            .align(Alignment.BottomEnd)
                            .offset(x = (-28).dp, y = 5.dp)
                            .rotate(45f)
                            .background(
                                BubbleBackground,
                                RoundedCornerShape(3.dp)
                            )
                    )

                    Surface(
                        shape = RoundedCornerShape(28.dp),
                        color = BubbleBackground,
                        border = BorderStroke(2.dp, MailBorder)
                    ) {
                        Text(
                            text = "Письмо уже\nотправлено!",
                            modifier = Modifier.padding(
                                horizontal = 17.dp,
                                vertical = 13.dp
                            ),
                            fontSize = 14.sp,
                            lineHeight = 18.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MailPurple,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = "Проверьте почту",
                fontSize = 29.sp,
                lineHeight = 36.sp,
                fontWeight = FontWeight.SemiBold,
                color = MailText,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "Мы отправили ссылку для входа на",
                fontSize = 15.sp,
                color = MailText,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = email,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = MailText,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = "Откройте письмо и нажмите на ссылку —\nвы сразу попадёте в приложение.\nНе видите письма? Загляните в «Спам».",
                fontSize = 14.sp,
                lineHeight = 20.sp,
                color = MailMuted,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.weight(1f))

            Button(
                onClick = onOpenMail,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(57.dp),
                shape = RoundedCornerShape(30.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MailPurple
                )
            ) {
                Text(
                    text = "Открыть почту",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedButton(
                onClick = {
                    onResend()
                    secondsLeft = 45
                },
                enabled = secondsLeft == 0,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(57.dp),
                shape = RoundedCornerShape(30.dp),
                border = BorderStroke(2.dp, MailPurple)
            ) {
                Text(
                    text = if (secondsLeft > 0) {
                        "Отправить ещё раз через $timerText"
                    } else {
                        "Отправить ссылку повторно"
                    },
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MailPurple
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            TextButton(
                onClick = onChangeEmail,
                modifier = Modifier.padding(bottom = 4.dp)
            ) {
                Text(
                    text = "Изменить email",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MailPurple
                )
            }
        }
    }
}
