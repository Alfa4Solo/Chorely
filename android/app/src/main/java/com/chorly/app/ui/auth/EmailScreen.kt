
package com.chorly.app.ui.auth

import android.util.Patterns
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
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
    onGetLink: (String) -> Unit = {},
    isLoading: Boolean = false,
    error: String? = null,
    onPrivacyPolicy: () -> Unit = {}
) {
    var email by rememberSaveable {
        mutableStateOf("")
    }
    var privacyAccepted by rememberSaveable { mutableStateOf(false) }
    val trimmedEmail = email.trim()
    val canContinue = privacyAccepted && Patterns.EMAIL_ADDRESS.matcher(trimmedEmail).matches() && !isLoading

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.Start
    ) {
        Spacer(modifier = Modifier.height(30.dp))

        Image(
            painter = painterResource(R.drawable.email_mascot),
            contentDescription = "Маскот Chorely!",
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

        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(
                checked = privacyAccepted,
                onCheckedChange = { privacyAccepted = it },
                modifier = Modifier.semantics {
                    contentDescription = "Согласие с политикой конфиденциальности"
                }
            )
            Column {
                Text(
                    text = "Политика конфиденциальности",
                    modifier = Modifier.clickable(onClick = onPrivacyPolicy).padding(vertical = 8.dp),
                    color = ChorlyMuted,
                    textDecoration = TextDecoration.Underline
                )
            }
        }

        Button(
            onClick = {
                if (canContinue) onGetLink(trimmedEmail)
            },
            enabled = canContinue,
            modifier = Modifier
                .fillMaxWidth()
                .height(62.dp),
            shape = RoundedCornerShape(32.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = ChorlyPurple,
                disabledContainerColor = Color(0xFF757575),
                disabledContentColor = Color.White
            )
        ) {
            Text(
                text = if (isLoading) "Отправляем..." else "Далее",
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.White
            )
        }

        if (error != null) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = error,
                color = Color(0xFFD04444),
                fontSize = 13.sp
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}
