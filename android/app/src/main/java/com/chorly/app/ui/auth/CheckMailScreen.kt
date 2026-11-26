package com.chorly.app.ui.auth

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chorly.app.R
import kotlinx.coroutines.delay

private val MailPurple = Color(0xFF65438D)
private val MailText = Color(0xFF182724)
private val MailMuted = Color(0xFF63716D)
private val MailBorder = Color(0xFFC8D8D2)

@Composable
fun CheckMailScreen(
    email: String,
    onOpenMail: () -> Unit = {},
    onResend: () -> Unit = {},
    onChangeEmail: () -> Unit = {}
) {
    var secondsLeft by remember { mutableIntStateOf(45) }

    LaunchedEffect(secondsLeft) {
        if (secondsLeft > 0) {
            delay(1000)
            secondsLeft--
        }
    }

    val timerText = "0:${secondsLeft.toString().padStart(2, '0')}"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(120.dp))

        Image(
            painter = painterResource(R.drawable.check_mail_illustration),
            contentDescription = "Конверт",
            modifier = Modifier.size(120.dp)
        )

        Spacer(modifier = Modifier.height(30.dp))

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
            color = MailMuted,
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
            border = androidx.compose.foundation.BorderStroke(
                2.dp,
                MailBorder
            )
        ) {
            Text(
                text = if (secondsLeft > 0) {
                    "Отправить ещё раз через $timerText"
                } else {
                    "Отправить ссылку повторно"
                },
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        TextButton(
            onClick = onChangeEmail,
            modifier = Modifier.padding(bottom = 22.dp)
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
