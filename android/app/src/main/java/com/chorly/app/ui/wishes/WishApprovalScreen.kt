
package com.chorly.app.ui.wishes

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chorly.app.ui.components.StarIcon

private val ApprovalPurple = Color(0xFF7044B5)
private val ApprovalDark = Color(0xFF39205F)
private val ApprovalBackground = Color(0xFFF7F3FF)
private val ApprovalMuted = Color(0xFF817493)

data class WishApprovalUi(
    val id: Long,
    val title: String,
    val description: String,
    val price: Int,
    val authorName: String
)

@Composable
fun WishApprovalScreen(
    wishes: List<WishApprovalUi>,
    isLoading: Boolean = false,
    errorMessage: String? = null,
    onApprove: (Long) -> Unit,
    onReject: (Long) -> Unit,
    onBackClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ApprovalBackground)
            .statusBarsPadding()
            .padding(horizontal = 20.dp)
            .padding(top = 14.dp, bottom = 20.dp)
    ) {
        TextButton(onClick = onBackClick) {
            Text("← Назад", color = ApprovalPurple)
        }

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "Проверка желаний",
            color = ApprovalDark,
            fontSize = 27.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = "Посмотри, о чём мечтают дети, и одобри или отклони их желания.",
            color = ApprovalMuted,
            fontSize = 14.sp
        )

        Spacer(modifier = Modifier.height(22.dp))

        if (errorMessage != null) {
            Text(
                text = errorMessage,
                color = Color(0xFFB3261E),
                fontSize = 13.sp
            )
            Spacer(modifier = Modifier.height(10.dp))
        }

        if (isLoading) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = ApprovalPurple)
            }
        } else if (wishes.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = 50.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    StarIcon(58.dp)
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "Пока нет новых желаний",
                        color = ApprovalDark,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Когда дети отправят желания, они появятся здесь.",
                        color = ApprovalMuted,
                        fontSize = 13.sp
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                wishes.forEach { wish ->
                    WishApprovalCard(
                        wish = wish,
                        onApprove = { onApprove(wish.id) },
                        onReject = { onReject(wish.id) }
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                }
            }
        }
    }
}

@Composable
private fun WishApprovalCard(
    wish: WishApprovalUi,
    onApprove: () -> Unit,
    onReject: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFFF0E8FF)
                ) {
                    Box(Modifier.padding(11.dp)) { StarIcon(25.dp) }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = wish.title,
                        color = ApprovalDark,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "От: ${wish.authorName}",
                        color = ApprovalMuted,
                        fontSize = 13.sp
                    )
                }
            }

            if (wish.description.isNotBlank()) {
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = wish.description,
                    color = ApprovalMuted,
                    fontSize = 14.sp,
                    lineHeight = 20.sp
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "${wish.price} звёзд",
                color = ApprovalPurple,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onReject,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(13.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = Color(0xFFC65365)
                    )
                ) {
                    Text("Отклонить")
                }

                Button(
                    onClick = onApprove,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(13.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ApprovalPurple
                    )
                ) {
                    Text("Одобрить")
                }
            }
        }
    }
}
