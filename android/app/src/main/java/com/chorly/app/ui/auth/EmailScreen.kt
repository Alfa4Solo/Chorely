package com.chorly.app.ui.auth

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chorly.app.R

private val ChorlyPurple = Color(0xFF8B65C5)
private val ChorlyText = Color(0xFF392477)
private val ChorlyMuted = Color(0xFF8069A9)
private val ChorlyField = Color(0xFFFCF9FF)
private val ChorlyBorder = Color(0xFFDCCBFA)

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
            modifier = Modifier.size(118.dp),
            contentScale = ContentScale.Fit
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Вход или\nрегистрация",
            fontSize = 29.sp,
            lineHeight = 36.sp,
            fontWeight = FontWeight.Bold,
            color = ChorlyText
        )

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "Введите email — пришлём\nссылку для входа.",
            fontSize = 16.sp,
            lineHeight = 21.sp,
            color = ChorlyMuted
        )

        Spacer(modifier = Modifier.height(34.dp))

        Text(
            text = "Email",
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = ChorlyText
        )

        Spacer(modifier = Modifier.height(8.dp))

        OutlinedTextField(
            value = email,
            onValueChange = { email = it },
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp),
            placeholder = {
                Text(
                    text = "name@example.com",
                    fontSize = 16.sp,
                    color = Color(0xFFB99AEF)
                )
            },
            singleLine = true,
            shape = RoundedCornerShape(24.dp),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Email
            ),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = ChorlyBorder,
                unfocusedBorderColor = ChorlyBorder,
                focusedContainerColor = ChorlyField,
                unfocusedContainerColor = ChorlyField,
                focusedTextColor = ChorlyText,
                unfocusedTextColor = ChorlyText,
                cursorColor = ChorlyPurple
            )
        )

        Spacer(modifier = Modifier.height(20.dp))

        Button(
            onClick = { onGetLink(email.trim()) },
            enabled = email.isNotBlank(),
            modifier = Modifier
                .fillMaxWidth()
                .height(62.dp),
            shape = RoundedCornerShape(32.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = ChorlyPurple,
                disabledContainerColor = ChorlyPurple
            )
        ) {
            Text(
                text = "Получить ссылку",
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.White
            )
        }

        Spacer(modifier = Modifier.weight(1f))

        Text(
            text = "Продолжая, вы соглашаетесь\nс политикой конфиденциальности",
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 36.dp),
            fontSize = 12.sp,
            lineHeight = 18.sp,
            color = ChorlyMuted,
            textAlign = TextAlign.Center
        )
    }
}


