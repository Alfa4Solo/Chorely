
package com.chorly.app.ui.family

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import com.chorly.app.R

data class FamilyJoinPreviewUi(
    val name: String,
    val memberCount: Int
)

@Composable
fun JoinFamilyScreen(
    onBack: () -> Unit,
    onCheckCode: (String) -> Unit,
    onJoinFamily: (String) -> Unit,
    preview: FamilyJoinPreviewUi? = null,
    errorMessage: String? = null,
    isLoading: Boolean = false
) {
    var inviteCode by remember { mutableStateOf("") }

    val validCode = inviteCode.length == 8

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFFCF9FF))
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 24.dp)
            .verticalScroll(androidx.compose.foundation.rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(12.dp))

        TextButton(
            onClick = onBack,
            modifier = Modifier
                .align(Alignment.Start)
                .height(48.dp),
            contentPadding = PaddingValues(
                horizontal = 0.dp,
                vertical = 0.dp
            )
        ) {
            Text(
                text = "← Назад",
                color = Color(0xFF6840C8),
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        Spacer(modifier = Modifier.height(35.dp))

        Image(
            painter = painterResource(R.drawable.onboarding_house),
            contentDescription = "Домик Chorely!",
            modifier = Modifier.size(150.dp)
        )

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "Вступаем в семью!",
            fontSize = 27.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF30205C),
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "Попросите родных поделиться\nкодом приглашения",
            fontSize = 15.sp,
            color = Color(0xFF30205C).copy(alpha = 0.7f),
            textAlign = TextAlign.Center,
            lineHeight = 22.sp
        )

        Spacer(modifier = Modifier.height(38.dp))

        Text(
            text = "Код приглашения",
            modifier = Modifier.fillMaxWidth(),
            fontWeight = FontWeight.Bold,
            color = Color(0xFF30205C),
            fontSize = 15.sp
        )

        Spacer(modifier = Modifier.height(10.dp))

        OutlinedTextField(
            value = inviteCode,
            onValueChange = { value ->
                inviteCode = value
                    .filter { it.isLetterOrDigit() && it.code < 128 }
                    .uppercase()
                    .take(8)
            },
            modifier = Modifier.fillMaxWidth(),
            placeholder = {
                Text("Например, AB12CD34")
            },
            singleLine = true,
            shape = RoundedCornerShape(18.dp),
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Characters,
                keyboardType = KeyboardType.Ascii
            ),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Color(0xFF8B65C5),
                unfocusedBorderColor = Color(0xFFDCCBFA),
                focusedContainerColor = Color(0xFFF5F0FF),
                unfocusedContainerColor = Color(0xFFF5F0FF),
                focusedTextColor = Color(0xFF30205C),
                unfocusedTextColor = Color(0xFF30205C),
                cursorColor = Color(0xFF8B65C5)
            )
        )

        Spacer(modifier = Modifier.height(18.dp))

        Button(
            onClick = { onCheckCode(inviteCode) },
            enabled = validCode && !isLoading,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            shape = RoundedCornerShape(27.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFFEDE5FF),
                contentColor = Color(0xFF8B65C5)
            )
        ) {
            Text(
                text = "Проверить код",
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            )
        }

        if (isLoading) {
            Spacer(modifier = Modifier.height(16.dp))
            CircularProgressIndicator(color = Color(0xFF8B65C5))
        }

        if (errorMessage != null) {
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = errorMessage,
                color = MaterialTheme.colorScheme.error,
                textAlign = TextAlign.Center,
                fontSize = 14.sp
            )
        }

        if (preview != null) {
            Spacer(modifier = Modifier.height(24.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = Color(0xFFEDE5FF)
                )
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "💜",
                        fontSize = 32.sp
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = preview.name,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF30205C)
                    )

                    Text(
                        text = "Участников: ${preview.memberCount}",
                        color = Color(0xFF30205C)
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Button(
                onClick = { onJoinFamily(inviteCode) },
                enabled = !isLoading,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(28.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF8B65C5)
                )
            ) {
                Text(
                    text = "Присоединиться к семье",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(modifier = Modifier.height(28.dp))
    }
}
