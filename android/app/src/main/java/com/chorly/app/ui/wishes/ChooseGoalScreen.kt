package com.chorly.app.ui.wishes

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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

private val ChoosePurple = Color(0xFF7044B5)
private val ChooseDark = Color(0xFF39205F)
private val ChooseBackground = Color(0xFFF7F3FF)
private val ChooseMuted = Color(0xFF817493)

@Composable
fun ChooseGoalScreen(
    wishes: List<WishUi>,
    onSelectWish: (WishUi) -> Unit,
    onBackClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ChooseBackground)
            .statusBarsPadding()
            .padding(horizontal = 20.dp)
            .padding(top = 14.dp, bottom = 24.dp)
    ) {
        TextButton(onClick = onBackClick) {
            Text("← Назад", color = ChoosePurple)
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = "Выбери свою цель",
            color = ChooseDark,
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Здесь показаны желания, которые одобрили родители.",
            color = ChooseMuted,
            fontSize = 14.sp
        )
        Spacer(Modifier.height(20.dp))

        if (wishes.isEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    StarIcon(46.dp)
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = "Пока нет одобренных желаний",
                        color = ChooseDark,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Когда родители одобрят желание, оно появится здесь.",
                        color = ChooseMuted,
                        fontSize = 14.sp
                    )
                }
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(wishes, key = { it.id }) { wish ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectWish(wish) },
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = wish.title,
                                    color = ChooseDark,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                if (wish.description.isNotBlank()) {
                                    Spacer(Modifier.height(4.dp))
                                    Text(wish.description, color = ChooseMuted, fontSize = 13.sp)
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = wish.price.toString(),
                                    color = ChoosePurple,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(Modifier.width(4.dp))
                                StarIcon(18.dp)
                            }
                        }
                    }
                }
            }
        }
    }
}
