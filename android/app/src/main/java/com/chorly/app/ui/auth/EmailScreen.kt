
package com.chorly.app.ui.auth

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chorly.app.R

private val ChorlyPurple = Color(0xFF65438D)
private val ChorlyText = Color(0xFF182724)
private val ChorlyMuted = Color(0xFF63716D)
private val ChorlyField = Color(0xFFF0F6F3)

@Composable
fun EmailScreen(
    onGetLink: (String) -> Unit = {}
) {
    var email by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.Start
    ) {
        Spacer(modifier = Modifier.height(58.dp))

        Image(
            painter = painterResource(R.drawable.email_mascot),
            contentDescription = "Маскот Chorly",
            modifier = Modifier.size(width = 104.dp, height = 81.dp)
        )

        Spacer(modifier = Modifier.height(34.dp))

        Text(
            text = "Вход или\nрегистрация",
            fontSize = 29.sp,
            lineHeight = 36.sp,
            fontWeight = FontWeight.SemiBold,
            color = ChorlyText
        )

        Spacer(modifier = Modifier.height(22.dp))

        Text(
            text = "Введите email — пришлём ссылку для входа.",
            fontSize = 15.sp,
            color = ChorlyMuted
        )

        Spacer(modifier = Modifier.height(58.dp))

        Text(
            text = "Email",
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = ChorlyText
        )

        Spacer(modifier = Modifier.height(10.dp))

        OutlinedTextField(
            value = email,
            onValueChange = { email = it },
            modifier = Modifier
                .fillMaxWidth()
                .height(57.dp),
            placeholder = {
                Text(
                    text = "name@example.com",
                    fontSize = 14.sp,
                    color = ChorlyMuted
                )
            },
            singleLine = true,
            shape = RoundedCornerShape(18.dp),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Email
            ),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = ChorlyPurple,
                unfocusedBorderColor = ChorlyPurple,
                focusedContainerColor = ChorlyField,
                unfocusedContainerColor = ChorlyField,
                focusedTextColor = ChorlyText,
                unfocusedTextColor = ChorlyText,
                cursorColor = ChorlyPurple
            )
        )

        Spacer(modifier = Modifier.height(23.dp))

        Button(
            onClick = { onGetLink(email.trim()) },
            enabled = email.isNotBlank(),
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            shape = RoundedCornerShape(28.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = ChorlyPurple,
                disabledContainerColor = ChorlyPurple
            )
        ) {
            Text(
                text = "Получить ссылку",
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.White
            )
        }

        Spacer(modifier = Modifier.weight(1f))

        Text(
            text = "Продолжая, вы соглашаетесь с условиями использования\nи политикой конфиденциальности",
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 36.dp),
            fontSize = 12.sp,
            lineHeight = 19.sp,
            color = ChorlyMuted,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
    }
}

