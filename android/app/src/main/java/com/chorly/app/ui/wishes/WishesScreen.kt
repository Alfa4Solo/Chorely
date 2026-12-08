
package com.chorly.app.ui.wishes

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chorly.app.ui.components.StarIcon

private val WishPurple = Color(0xFF7044B5)
private val WishDark = Color(0xFF39205F)
private val WishBackground = Color(0xFFF7F3FF)
private val WishMuted = Color(0xFF817493)
private val WishMint = Color(0xFFDDF5E9)

data class WishUi(
    val id: Long,
    val title: String,
    val description: String,
    val price: Int,
    val status: String
)

@Composable
fun WishesScreen(
    wishes: List<WishUi> = emptyList(),
    starBalance: Int = 0,
    onAddWish: () -> Unit = {},
    onWishClick: (Long) -> Unit = {},
    onEditWish: (WishUi) -> Unit = {},
    onOpenGoal: () -> Unit = {},
    onOpenApproval: () -> Unit = {}
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(WishBackground)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(top = 18.dp, bottom = 28.dp)
    ) {
        Text(
            text = "Мои желания",
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            color = WishDark
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = "Маленькие шаги — большие мечты!",
            fontSize = 14.sp,
            color = WishMuted
        )

        Spacer(modifier = Modifier.height(22.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(
                containerColor = WishPurple
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Мои звёздочки",
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 14.sp
                    )

                    Spacer(modifier = Modifier.height(5.dp))

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(text = starBalance.toString(), color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.width(6.dp))
                        StarIcon(29.dp)
                    }

                    Text(
                        text = "Твои старания превращаются в мечты",
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 12.sp
                    )
                }

                StarIcon(48.dp)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = onOpenGoal,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(15.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = WishPurple
            )
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 5.dp)) {
                StarIcon(18.dp)
                Spacer(Modifier.width(6.dp))
                Text("Моя текущая цель")
            }
        }

        OutlinedButton(
            onClick = onOpenApproval,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(15.dp)
        ) {
            Text(
                text = "Проверка желаний (для родителей)",
                color = WishPurple,
                modifier = Modifier.padding(vertical = 5.dp)
            )
        }

        Spacer(modifier = Modifier.height(26.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Мой список",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = WishDark,
                modifier = Modifier.weight(1f)
            )

            Text(
                text = "${wishes.size} желаний",
                fontSize = 13.sp,
                color = WishMuted
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (wishes.isEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(
                    containerColor = Color.White
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 30.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(76.dp)
                            .background(WishMint, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        StarIcon(42.dp)
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = "Здесь появятся твои мечты!",
                        color = WishDark,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "Добавь желание, укажи его стоимость в звёздах и постепенно копи на него.",
                        color = WishMuted,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center,
                        lineHeight = 19.sp
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    Button(
                        onClick = onAddWish,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = WishPurple
                        ),
                        shape = RoundedCornerShape(15.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "+ Добавить желание",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(vertical = 5.dp)
                        )
                    }
                }
            }
        } else {
            wishes.forEach { wish ->
                Card(
                    onClick = { onWishClick(wish.id) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = Color.White
                    )
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = wish.title,
                            color = WishDark,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold
                        )

                        if (wish.description.isNotBlank()) {
                            Spacer(modifier = Modifier.height(5.dp))
                            Text(
                                text = wish.description,
                                color = WishMuted,
                                fontSize = 13.sp
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(text = wish.price.toString(), color = WishPurple, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.width(4.dp))
                                StarIcon(17.dp)
                            }

                            Spacer(modifier = Modifier.weight(1f))

                            Text(
                                text = wish.status,
                                color = WishMuted,
                                fontSize = 12.sp
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        OutlinedButton(
                            onClick = { onEditWish(wish) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = "✏️ Редактировать",
                                color = WishPurple
                            )
                        }
                    }
                }
            }
        }

        if (wishes.isNotEmpty()) {
            OutlinedButton(
                onClick = onAddWish,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                shape = RoundedCornerShape(15.dp)
            ) {
                Text(
                    text = "+ Добавить желание",
                    color = WishPurple,
                    modifier = Modifier.padding(vertical = 5.dp)
                )
            }
        }
    }
}
