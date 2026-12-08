
package com.chorly.app.ui.auth

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chorly.app.R

private val NamePurple = Color(0xFF8B65C5)
private val NameText = Color(0xFF392477)
private val NameMuted = Color(0xFF8069A9)
private val NameField = Color(0xFFFCF9FF)
private val NameBorder = Color(0xFFDCCBFA)

@Composable
fun NameScreen(
    onContinue: (String) -> Unit = {},
    isLoading: Boolean = false
) {
    var name by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(35.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(245.dp)
        ) {
            Image(
                painter = painterResource(R.drawable.email_mascot),
                contentDescription = "Губка",
                modifier = Modifier
                    .width(230.dp)
                    .height(210.dp)
                    .align(Alignment.BottomCenter)
            )

            Surface(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = 4.dp),
                shape = RoundedCornerShape(28.dp),
                color = NameField,
                border = androidx.compose.foundation.BorderStroke(
                    2.dp,
                    NameBorder
                )
            ) {
                Text(
                    text = "Как тебя\nзовут?",
                    modifier = Modifier.padding(
                        horizontal = 20.dp,
                        vertical = 13.dp
                    ),
                    fontSize = 19.sp,
                    lineHeight = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = NamePurple,
                    textAlign = TextAlign.Center
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "Давай знакомиться!",
            fontSize = 21.sp,
            fontWeight = FontWeight.Bold,
            color = NameText
        )

        Spacer(modifier = Modifier.height(7.dp))

        Text(
            text = "Напиши своё имя, чтобы семья знала,\nкак к тебе обращаться",
            fontSize = 14.sp,
            lineHeight = 20.sp,
            color = NameMuted,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(30.dp))

        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp),
            placeholder = {
                Text(
                    text = "Например, Маша",
                    fontSize = 15.sp,
                    color = NameMuted
                )
            },
            singleLine = true,
            shape = RoundedCornerShape(18.dp),
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words
            ),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = NamePurple,
                unfocusedBorderColor = NameBorder,
                focusedContainerColor = NameField,
                unfocusedContainerColor = NameField,
                focusedTextColor = NameText,
                unfocusedTextColor = NameText,
                cursorColor = NamePurple
            )
        )

        Spacer(modifier = Modifier.height(28.dp))

        Button(
            onClick = {
                onContinue(name.trim())
            },
            enabled = name.isNotBlank() && !isLoading,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            shape = RoundedCornerShape(28.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = NamePurple,
                contentColor = Color.White,
                disabledContainerColor = NamePurple.copy(alpha = 0.65f),
                disabledContentColor = Color.White
            )
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    color = Color.White,
                    strokeWidth = 2.dp
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Сохраняем...",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White
                )
            } else {
                Text(
                    text = "Продолжить",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}
