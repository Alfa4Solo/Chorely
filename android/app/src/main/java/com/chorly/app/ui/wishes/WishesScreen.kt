
package com.chorly.app.ui.wishes

import androidx.compose.foundation.Image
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
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chorly.app.R
import com.chorly.app.ui.components.StarIcon

private val WishPurple = Color(0xFF7044B5)
private val WishDark = Color(0xFF39205F)
private val WishBackground = Color(0xFFF1E5FC)
private val WishMuted = Color(0xFF6D5E81)
private val WishMint = Color(0xFFDDF5E9)

data class WishUi(
    val id: Long,
    val title: String,
    val description: String,
    val price: Int,
    val status: String,
    val authorName: String? = null
)

@Composable
fun WishesScreen(
    wishes: List<WishUi> = emptyList(),
    starBalance: Int = 0,
    isParent: Boolean = false,
    onAddWish: () -> Unit = {},
    onWishClick: (Long) -> Unit = {},
    onEditWish: (WishUi) -> Unit = {},
    onBuyWish: (WishUi) -> Unit = {},
    onOpenGoal: () -> Unit = {},
    onOpenApproval: () -> Unit = {},
    pendingApprovalCount: Int = 0,
    errorMessage: String? = null
) {
    val visibleWishes = wishes.filterNot { wish ->
        wish.status.trim().equals("rejected", ignoreCase = true) ||
                wish.status.trim().equals("отклонено", ignoreCase = true)
    }
    WishesBackground {
        Text(
            text = if (isParent) "Желания детей" else "Мои желания",
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            color = WishDark
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = if (isParent)
                "Здесь собраны желания детей. Проверяй их и помогай им исполнять мечты."
            else "Маленькие шаги — большие мечты!",
            fontSize = 14.sp,
            color = WishMuted
        )

        Spacer(modifier = Modifier.height(22.dp))

        if (errorMessage != null) {
            Text(
                text = errorMessage,
                color = Color(0xFFB3261E),
                fontSize = 13.sp
            )
            Spacer(modifier = Modifier.height(12.dp))
        }

        if (!isParent) Card(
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

        if (!isParent) Button(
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

        if (isParent) {
            OutlinedButton(
                onClick = onOpenApproval,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(15.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "Проверка желаний",
                        color = WishPurple,
                        modifier = Modifier.padding(vertical = 5.dp)
                    )

                    if (pendingApprovalCount > 0) {
                        Spacer(modifier = Modifier.width(9.dp))
                        Box(
                            modifier = Modifier
                                .background(Color(0xFFE5484D), CircleShape)
                                .padding(horizontal = 7.dp, vertical = 3.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (pendingApprovalCount > 99) "99+" else pendingApprovalCount.toString(),
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(26.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (isParent) "Все желания детей" else "Мой список",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = WishDark,
                modifier = Modifier.weight(1f)
            )

            Text(
                text = "${visibleWishes.size} желаний",
                fontSize = 13.sp,
                color = WishMuted
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (visibleWishes.isEmpty()) {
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
                        text = if (isParent) "Пока нет желаний от детей" else "Здесь появятся твои мечты!",
                        color = WishDark,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = if (isParent)
                            "Когда дети добавят желания, они появятся здесь. Ты сможешь проверить их и одобрить или отклонить."
                        else "Добавь желание, укажи его стоимость в звёздах и постепенно копи на него.",
                        color = WishMuted,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center,
                        lineHeight = 19.sp
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    if (!isParent) Button(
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

            visibleWishes.chunked(2).forEach { rowWishes ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    rowWishes.forEach { wish ->
                        val isApproved = wish.status.trim().equals("approved", ignoreCase = true) ||
                                wish.status.trim().equals("одобрено", ignoreCase = true)
                        Card(
                            modifier = Modifier
                                .weight(1f)
                                .padding(bottom = 12.dp),
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = Color.White
                            )
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 155.dp)
                                    .padding(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(42.dp)
                                            .background(
                                                Color(0xFFF0E9FF),
                                                RoundedCornerShape(12.dp)
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = when {
                                                wish.title.contains("игр", true) -> "🎮"
                                                wish.title.contains("науш", true) -> "🎧"
                                                wish.title.contains("книг", true) -> "📚"
                                                wish.title.contains("игруш", true) -> "🧸"
                                                wish.title.contains("велосип", true) -> "🚲"
                                                else -> "🎁"
                                            },
                                            fontSize = 23.sp
                                        )
                                    }

                                    Spacer(Modifier.weight(1f))

                                    if (!isParent && !isApproved) {
                                        IconButton(
                                            onClick = { onEditWish(wish) },
                                            modifier = Modifier.size(34.dp)
                                        ) {
                                            Text(
                                                text = "✎",
                                                color = WishPurple,
                                                fontSize = 23.sp
                                            )
                                        }
                                    }
                                }

                                Spacer(Modifier.height(10.dp))

                                if (isParent && !wish.authorName.isNullOrBlank()) {
                                    Text(
                                        text = "От: ${wish.authorName}",
                                        color = WishMuted,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Spacer(Modifier.height(4.dp))
                                }

                                Text(
                                    text = wish.title,
                                    color = WishDark,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )

                                if (wish.description.isNotBlank()) {
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = wish.description,
                                        color = WishMuted,
                                        fontSize = 12.sp,
                                        maxLines = 3
                                    )
                                }

                                Spacer(Modifier.weight(1f))

                                Row(
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = wish.price.toString(),
                                        color = WishPurple,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    StarIcon(16.dp)
                                }

                                Spacer(Modifier.height(5.dp))

                                Text(
                                    text = when (wish.status.lowercase()) {
                                        "pending" -> "На проверке"
                                        "approved", "одобрено" -> "Одобрено"
                                        "rejected" -> "Отклонено"
                                        "purchased", "куплено" -> "Куплено"
                                        "fulfilled", "исполнено" -> "Исполнено"
                                        else -> wish.status
                                    },
                                    color = WishMuted,
                                    fontSize = 11.sp
                                )

                                if (!isParent && isApproved) {
                                    Spacer(Modifier.height(9.dp))
                                    Button(
                                        onClick = { onBuyWish(wish) },
                                        modifier = Modifier.fillMaxWidth(),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 7.dp),
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = WishPurple)
                                    ) {
                                        Text("Купить", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }
                    }

                    if (rowWishes.size == 1) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }

        }

        if (!isParent && visibleWishes.isNotEmpty()) {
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

@Composable
private fun WishesBackground(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(WishBackground)
            .verticalScroll(rememberScrollState())
    ) {
        Image(
            painter = painterResource(R.drawable.wishes_background),
            contentDescription = null,
            alignment = Alignment.TopCenter,
            contentScale = ContentScale.FillWidth,
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .widthIn(max = 480.dp)
                .fillMaxWidth()
                // Show the top 800 pixels of the artwork, through the lavender wave.
                .aspectRatio(941f / 800f)
                .drawWithCache {
                    val fade = Brush.verticalGradient(
                        0.87f to Color.Transparent,
                        1f to WishBackground,
                        endY = size.height
                    )
                    onDrawWithContent {
                        drawContent()
                        drawRect(fade)
                    }
                }
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(top = 18.dp, bottom = 28.dp),
            content = content
        )
    }
}
