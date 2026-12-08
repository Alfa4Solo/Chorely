
package com.chorly.app.ui.family

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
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

private val FamilyPurple = Color(0xFF6840C8)
private val FamilyBackground = Color(0xFFFCF9FF)
private val FamilyText = Color(0xFF30205C)
private val FamilyField = Color(0xFFF5F0FF)

@Composable
fun CreateFamilyScreen(
    onBack: () -> Unit,
    onCreate: (String) -> Unit,
    isLoading: Boolean = false,
    error: String? = null
) {
    var familyName by remember {
        mutableStateOf("")
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FamilyBackground)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(12.dp))

        TextButton(
            onClick = onBack,
            enabled = !isLoading,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            contentPadding = PaddingValues(0.dp)
        ) {
            Text(
                text = "← Назад",
                modifier = Modifier.fillMaxWidth(),
                color = FamilyPurple,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Start
            )
        }

        Spacer(modifier = Modifier.height(28.dp))

        Image(
            painter = painterResource(R.drawable.onboarding_house),
            contentDescription = "Домик Chorely!",
            modifier = Modifier.size(150.dp)
        )

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "Создаём семью!",
            fontSize = 27.sp,
            fontWeight = FontWeight.Bold,
            color = FamilyText,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "Придумайте название для вашей\nсемейной команды",
            fontSize = 15.sp,
            color = FamilyText.copy(alpha = 0.7f),
            textAlign = TextAlign.Center,
            lineHeight = 22.sp
        )

        Spacer(modifier = Modifier.height(32.dp))

        Text(
            text = "Название семьи",
            modifier = Modifier.fillMaxWidth(),
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = FamilyText
        )

        Spacer(modifier = Modifier.height(10.dp))

        OutlinedTextField(
            value = familyName,
            onValueChange = {
                if (it.length <= 100) familyName = it
            },
            enabled = !isLoading,
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp),
            placeholder = {
                Text(
                    text = "Например, Семья Соколовых",
                    fontSize = 14.sp,
                    color = FamilyText.copy(alpha = 0.45f)
                )
            },
            singleLine = true,
            shape = RoundedCornerShape(18.dp),
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences
            ),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = FamilyPurple,
                unfocusedBorderColor = Color(0xFFDCCBFA),
                focusedContainerColor = FamilyField,
                unfocusedContainerColor = FamilyField,
                focusedTextColor = FamilyText,
                unfocusedTextColor = FamilyText,
                cursorColor = FamilyPurple,
                disabledTextColor = FamilyText,
                disabledContainerColor = FamilyField,
                disabledBorderColor = Color(0xFFDCCBFA)
            )
        )

        if (error != null) {
            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = error,
                modifier = Modifier.fillMaxWidth(),
                color = Color(0xFFB3261E),
                fontSize = 13.sp,
                textAlign = TextAlign.Start
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        Button(
            onClick = {
                if (familyName.isNotBlank() && !isLoading) {
                    onCreate(familyName.trim())
                }
            },
            enabled = familyName.isNotBlank() && !isLoading,
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp),
            shape = RoundedCornerShape(29.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = FamilyPurple,
                contentColor = Color.White,
                disabledContainerColor = FamilyPurple.copy(alpha = 0.65f),
                disabledContentColor = Color.White
            )
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    color = Color.White,
                    strokeWidth = 2.dp
                )
            } else {
                Text(
                    text = "Создать семью",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}
