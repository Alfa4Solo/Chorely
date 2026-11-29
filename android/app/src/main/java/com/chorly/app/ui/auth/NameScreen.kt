
package com.chorly.app.ui.auth

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chorly.app.R

private val NamePurple = Color(0xFF7655A5)
private val NameText = Color(0xFF182724)
private val NameMuted = Color(0xFF63716D)
private val NameField = Color(0xFFF0F6F3)

@Composable
fun NameScreen(
    onContinue: (String) -> Unit = {}
) {
    var name by remember { mutableStateOf("") }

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
            text = "Как вас зовут?",
            fontSize = 29.sp,
            fontWeight = FontWeight.SemiBold,
            color = NameText
        )

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "Введите имя, чтобы семья знала, кто выполняет задания.",
            fontSize = 15.sp,
            color = NameMuted
        )

        Spacer(modifier = Modifier.height(42.dp))

        Text(
            text = "Ваше имя",
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = NameText
        )

        Spacer(modifier = Modifier.height(10.dp))

        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            modifier = Modifier
                .fillMaxWidth()
                .height(57.dp),
            placeholder = {
                Text(
                    text = "Например, Маша",
                    fontSize = 14.sp,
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
                unfocusedBorderColor = NamePurple,
                focusedContainerColor = NameField,
                unfocusedContainerColor = NameField,
                focusedTextColor = NameText,
                unfocusedTextColor = NameText,
                cursorColor = NamePurple
            )
        )

        Spacer(modifier = Modifier.weight(1f))

        Button(
            onClick = { onContinue(name.trim()) },
            enabled = name.isNotBlank(),
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            shape = RoundedCornerShape(28.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = NamePurple,
                disabledContainerColor = NamePurple
            )
        ) {
            Text(
                text = "Продолжить",
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.White
            )
        }

        Spacer(modifier = Modifier.height(36.dp))
    }
}
