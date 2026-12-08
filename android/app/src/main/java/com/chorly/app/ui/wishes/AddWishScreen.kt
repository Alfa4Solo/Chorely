
package com.chorly.app.ui.wishes

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chorly.app.ui.components.StarIcon

private val AddWishPurple = Color(0xFF7044B5)
private val AddWishDark = Color(0xFF39205F)
private val AddWishBackground = Color(0xFFF7F3FF)
private val AddWishMuted = Color(0xFF817493)

@Composable
fun AddWishScreen(
    onBackClick: () -> Unit,
    onSaveWish: (title: String, description: String, price: Int) -> Unit,
    initialWish: WishUi? = null,
    isSaving: Boolean = false,
    errorMessage: String? = null
) {
    var title by remember(initialWish?.id) {
        mutableStateOf(initialWish?.title ?: "")
    }
    var description by remember(initialWish?.id) {
        mutableStateOf(initialWish?.description ?: "")
    }
    var price by remember(initialWish?.id) {
        mutableStateOf(initialWish?.price?.toString() ?: "")
    }
    val validPrice = price.toIntOrNull()
    val canSave = title.isNotBlank() && validPrice != null && validPrice > 0

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AddWishBackground)
            .statusBarsPadding()
            .imePadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp)
            .padding(top = 14.dp, bottom = 20.dp)
    ) {
        TextButton(onClick = onBackClick) {
            Text("← Назад", color = AddWishPurple, fontSize = 15.sp)
        }

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = if (initialWish == null) "Новое желание" else "Редактирование ✏️",
            color = AddWishDark,
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(7.dp))

        Text(
            text = "Запиши то, о чём мечтаешь!",
            color = AddWishMuted,
            fontSize = 14.sp
        )

        Spacer(modifier = Modifier.height(26.dp))

        WishInputLabel("Название желания")

        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Например, новая настольная игра") },
            shape = RoundedCornerShape(16.dp),
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = AddWishPurple,
                unfocusedBorderColor = Color(0xFFE2D9EF),
                focusedContainerColor = Color.White,
                unfocusedContainerColor = Color.White
            )
        )

        Spacer(modifier = Modifier.height(18.dp))

        WishInputLabel("Описание")

        OutlinedTextField(
            value = description,
            onValueChange = { description = it },
            modifier = Modifier
                .fillMaxWidth()
                .height(125.dp),
            placeholder = { Text("Расскажи немного о своём желании...") },
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = AddWishPurple,
                unfocusedBorderColor = Color(0xFFE2D9EF),
                focusedContainerColor = Color.White,
                unfocusedContainerColor = Color.White
            )
        )

        Spacer(modifier = Modifier.height(18.dp))

        WishInputLabel("Сколько звёзд нужно?")

        OutlinedTextField(
            value = price,
            onValueChange = { value ->
                if (value.all { it.isDigit() } && value.length <= 6) {
                    price = value
                }
            },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Например, 100") },
            trailingIcon = {
                Box(Modifier.padding(end = 14.dp)) { StarIcon(22.dp) }
            },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Number
            ),
            shape = RoundedCornerShape(16.dp),
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = AddWishPurple,
                unfocusedBorderColor = Color(0xFFE2D9EF),
                focusedContainerColor = Color.White,
                unfocusedContainerColor = Color.White
            )
        )

        Spacer(modifier = Modifier.weight(1f))

        Text(
            text = "После отправки желание попадёт родителям на проверку 💜",
            color = AddWishMuted,
            fontSize = 13.sp,
            lineHeight = 19.sp
        )

        if (errorMessage != null) {
            Text(
                text = errorMessage,
                color = Color(0xFFB3261E),
                fontSize = 13.sp
            )
            Spacer(modifier = Modifier.height(8.dp))
        }

        Spacer(modifier = Modifier.height(14.dp))

        Button(
            onClick = {
                if (canSave) {
                    onSaveWish(
                        title.trim(),
                        description.trim(),
                        validPrice!!
                    )
                }
            },
            enabled = canSave && !isSaving,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = AddWishPurple,
                disabledContainerColor = Color(0xFFD8CDE8)
            )
        ) {
            if (isSaving) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    color = Color.White,
                    strokeWidth = 2.dp
                )
                Spacer(modifier = Modifier.width(10.dp))
            }
            Text(
                text = if (isSaving) "Сохраняем..." else if (initialWish == null) "Отправить на проверку" else "Сохранить изменения",
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun WishInputLabel(text: String) {
    Text(
        text = text,
        color = AddWishDark,
        fontSize = 15.sp,
        fontWeight = FontWeight.SemiBold
    )
    Spacer(modifier = Modifier.height(8.dp))
}
