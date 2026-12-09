package com.chorly.app.ui.wishes

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chorly.app.R
import com.chorly.app.ui.components.StarIcon

private val PurchasePurple = Color(0xFF7044B5)
private val PurchaseDark = Color(0xFF39205F)
private val PurchaseBackground = Color(0xFFF7F3FF)
private val PurchaseMuted = Color(0xFF817493)
private val PurchaseMint = Color(0xFFDDF5E9)

@Composable
fun WishPurchaseScreen(
    wish: WishUi,
    starBalance: Int,
    isLoading: Boolean,
    errorMessage: String?,
    isPurchased: Boolean,
    onConfirmPurchase: () -> Unit,
    onBackClick: () -> Unit
) {
    val missingStars = (wish.price - starBalance).coerceAtLeast(0)
    val canAfford = missingStars == 0

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PurchaseBackground)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 22.dp)
            .padding(top = 12.dp, bottom = 22.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBackClick, enabled = !isLoading) {
                Text("← Назад", color = PurchasePurple, fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.weight(1f))
            Text("МАГАЗИН ЖЕЛАНИЙ", color = PurchaseMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
        }

        Spacer(Modifier.height(20.dp))

        if (isPurchased) {
            Box(
                modifier = Modifier
                    .size(104.dp)
                    .background(PurchaseMint, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(R.drawable.seal),
                    contentDescription = "Швабрик",
                    modifier = Modifier.size(82.dp)
                )
            }
            Spacer(Modifier.height(22.dp))
            Text("Мечта стала ближе!", color = PurchaseDark, fontSize = 27.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            Spacer(Modifier.height(8.dp))
            Text("Ты успешно купил это желание. Звёздочки списаны, а желание теперь ждёт исполнения!", color = PurchaseMuted, fontSize = 14.sp, lineHeight = 21.sp, textAlign = TextAlign.Center)
        } else {
            Text("Почти твоё!", color = PurchaseDark, fontSize = 27.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(7.dp))
            Text("Проверь детали и подтверди покупку", color = PurchaseMuted, fontSize = 14.sp, textAlign = TextAlign.Center)
            Spacer(Modifier.height(24.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Column(Modifier.fillMaxWidth().padding(22.dp)) {
                    Box(
                        modifier = Modifier.fillMaxWidth().height(116.dp)
                            .background(Color(0xFFF0E9FF), RoundedCornerShape(20.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            when {
                                wish.title.contains("игр", true) -> "🎮"
                                wish.title.contains("науш", true) -> "🎧"
                                wish.title.contains("книг", true) -> "📚"
                                wish.title.contains("игруш", true) -> "🧸"
                                wish.title.contains("велосип", true) -> "🚲"
                                else -> "🎁"
                            },
                            fontSize = 48.sp
                        )
                    }
                    Spacer(Modifier.height(18.dp))
                    Text(wish.title, color = PurchaseDark, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                    if (wish.description.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(wish.description, color = PurchaseMuted, fontSize = 14.sp, lineHeight = 20.sp)
                    }
                    Spacer(Modifier.height(18.dp))
                    HorizontalDivider(color = Color(0xFFEFEAF5))
                    Spacer(Modifier.height(16.dp))
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("Стоимость", color = PurchaseMuted, fontSize = 14.sp)
                        Spacer(Modifier.weight(1f))
                        Text(wish.price.toString(), color = PurchaseDark, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.width(5.dp))
                        StarIcon(21.dp)
                    }
                    Spacer(Modifier.height(13.dp))
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("Твой баланс", color = PurchaseMuted, fontSize = 14.sp)
                        Spacer(Modifier.weight(1f))
                        Text(starBalance.toString(), color = PurchasePurple, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.width(5.dp))
                        StarIcon(18.dp)
                    }
                    if (!canAfford) {
                        Spacer(Modifier.height(14.dp))
                        Surface(color = Color(0xFFFFF1E8), shape = RoundedCornerShape(14.dp)) {
                            Text(
                                "Не хватает $missingStars звёзд. Продолжай выполнять задания — и скоро покупка станет доступна!",
                                modifier = Modifier.padding(13.dp), color = Color(0xFF9A5429), fontSize = 13.sp, lineHeight = 19.sp
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(18.dp))
            if (errorMessage != null) {
                Text(errorMessage, color = Color(0xFFB3261E), fontSize = 13.sp, textAlign = TextAlign.Center)
                Spacer(Modifier.height(8.dp))
            }
            Text(
                if (canAfford) "После покупки спишется ${wish.price} звёздочек" else "Покупка пока недоступна",
                color = PurchaseMuted, fontSize = 13.sp, textAlign = TextAlign.Center
            )
        }

        Spacer(Modifier.weight(1f))
        if (isPurchased) {
            Button(
                onClick = onBackClick,
                modifier = Modifier.fillMaxWidth().height(54.dp),
                shape = RoundedCornerShape(17.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PurchasePurple)
            ) { Text("К моим желаниям", fontSize = 16.sp, fontWeight = FontWeight.Bold) }
        } else if (canAfford) {
            Button(
                onClick = onConfirmPurchase,
                enabled = !isLoading,
                modifier = Modifier.fillMaxWidth().height(54.dp),
                shape = RoundedCornerShape(17.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PurchasePurple)
            ) {
                if (isLoading) CircularProgressIndicator(modifier = Modifier.size(22.dp), color = Color.White, strokeWidth = 2.dp)
                else Text("Подтвердить покупку", fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
            TextButton(onClick = onBackClick, enabled = !isLoading) { Text("Я пока подумаю", color = PurchaseMuted) }
        } else {
            OutlinedButton(
                onClick = onBackClick,
                modifier = Modifier.fillMaxWidth().height(54.dp),
                shape = RoundedCornerShape(17.dp)
            ) { Text("Вернуться к желаниям", color = PurchasePurple, fontSize = 16.sp, fontWeight = FontWeight.Bold) }
        }
    }
}
