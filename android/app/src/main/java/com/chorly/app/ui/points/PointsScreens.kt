package com.chorly.app.ui.points

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chorly.app.data.family.FamilyRatingResponse
import com.chorly.app.data.family.PointsHistoryResponse
import com.chorly.app.navigation.AppRoutes
import com.chorly.app.ui.components.ChorlyBottomBar
import com.chorly.app.ui.components.StarIcon
import com.chorly.app.ui.components.StarAmount
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private val PointsPurple = Color(0xFF7044B5)
private val PointsDark = Color(0xFF39205F)
private val PointsBackground = Color(0xFFF7F3FF)
private val PointsMuted = Color(0xFF817493)

@Composable
fun PointsScreen(
    familyGroupId: Long,
    currentUserId: Long,
    viewModel: PointsViewModel,
    onOpenHistory: () -> Unit,
    onFamilyClick: () -> Unit,
    onTasksClick: () -> Unit,
    onWishesClick: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    LaunchedEffect(familyGroupId) { viewModel.load(familyGroupId) }
    val mine = state.ratings.firstOrNull { it.userId == currentUserId }

    Column(Modifier.fillMaxSize().background(PointsBackground)) {
        Column(
            Modifier.weight(1f).fillMaxWidth().padding(horizontal = 18.dp)
        ) {
            Row(
                modifier = Modifier.padding(top = 22.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Мои звёздочки", color = PointsDark, fontSize = 27.sp, fontWeight = FontWeight.ExtraBold)
                Spacer(Modifier.width(7.dp))
                StarIcon(25.dp)
            }
            Text(
                "Твои старания превращаются в награды",
                color = PointsMuted,
                fontSize = 13.sp,
                modifier = Modifier.padding(top = 5.dp, bottom = 18.dp)
            )

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(26.dp),
                colors = CardDefaults.cardColors(containerColor = PointsPurple)
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("ТВОЙ БАЛАНС", color = Color.White.copy(alpha = .8f), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Text("${mine?.points ?: 0}", color = Color.White, fontSize = 42.sp, fontWeight = FontWeight.ExtraBold)
                        Text("звёздочек", color = Color.White.copy(alpha = .9f), fontSize = 14.sp)
                    }
                    StarIcon(58.dp)
                }
            }

            Spacer(Modifier.height(20.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Рейтинг семьи", color = PointsDark, fontSize = 19.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Text("За текущий период", color = PointsMuted, fontSize = 11.sp)
            }
            Spacer(Modifier.height(10.dp))

            if (state.isLoading && state.ratings.isEmpty()) {
                Box(Modifier.fillMaxWidth().padding(28.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = PointsPurple)
                }
            }
            state.error?.let { Text(it, color = Color(0xFFB3261E), modifier = Modifier.padding(vertical = 8.dp)) }

            LazyColumn(
                modifier = Modifier.weight(1f, fill = false).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                itemsIndexed(state.ratings, key = { _, item -> item.userId }) { index, member ->
                    RatingRow(member, index, member.userId == currentUserId)
                }
            }

            TextButton(onClick = onOpenHistory, modifier = Modifier.fillMaxWidth()) {
                Text("Посмотреть историю начислений  →", color = PointsPurple, fontWeight = FontWeight.Bold)
            }
        }
        ChorlyBottomBar(
            selectedRoute = AppRoutes.POINTS,
            onFamilyClick = onFamilyClick,
            onTasksClick = onTasksClick,
            onPointsClick = {},
            onWishesClick = onWishesClick
        )
    }
}

@Composable
private fun RatingRow(member: FamilyRatingResponse, index: Int, isMe: Boolean) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = if (isMe) Color(0xFFEDE4FF) else Color.White,
        shape = RoundedCornerShape(18.dp),
        tonalElevation = if (isMe) 1.dp else 0.dp
    ) {
        Row(
            Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(color = Color(0xFFFFE7A8), shape = CircleShape) {
                Text("${member.rank}", modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp), color = PointsDark, fontWeight = FontWeight.Bold)
            }
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                Text(member.name + if (isMe) " (ты)" else "", color = PointsDark, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                member.roleDisplayName?.takeIf { it.isNotBlank() }?.let {
                    Text(it, color = PointsMuted, fontSize = 11.sp)
                }
            }
            StarAmount("${member.points} ", color = PointsPurple, size = 17.dp)
        }
    }
}

@Composable
fun PointsHistoryScreen(
    familyGroupId: Long,
    viewModel: PointsViewModel,
    onBackClick: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    LaunchedEffect(familyGroupId) { viewModel.load(familyGroupId) }

    Column(Modifier.fillMaxSize().background(PointsBackground).padding(horizontal = 18.dp)) {
        TextButton(onClick = onBackClick, modifier = Modifier.padding(top = 8.dp)) {
            Text("← Назад", color = PointsPurple)
        }
        Text("История баллов", color = PointsDark, fontSize = 27.sp, fontWeight = FontWeight.ExtraBold)
        Text("Выполненные и подтверждённые задачи", color = PointsMuted, fontSize = 13.sp, modifier = Modifier.padding(top = 5.dp, bottom = 16.dp))

        state.error?.let {
            Text(it, color = Color(0xFFB3261E), modifier = Modifier.padding(vertical = 8.dp))
        }
        if (state.isLoading && state.history.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = PointsPurple) }
        } else if (state.history.isEmpty() && state.error == null) {
            Text("Пока здесь нет начислений. Выполненные задачи появятся в этой истории!", color = PointsMuted, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 40.dp))
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                itemsIndexed(state.history, key = { _, item -> item.taskId }) { _, item -> HistoryRow(item) }
            }
        }
    }
}

@Composable
private fun HistoryRow(item: PointsHistoryResponse) {
    Surface(color = Color.White, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(color = Color(0xFFDDF4E5), shape = CircleShape) {
                Text("✓", color = Color(0xFF39804C), fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(10.dp))
            }
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                Text(item.name, color = PointsDark, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text(formatDate(item.completedAt), color = PointsMuted, fontSize = 11.sp)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("+${item.points} ", color = PointsPurple, fontWeight = FontWeight.ExtraBold)
                StarIcon(17.dp)
            }
        }
    }
}

private fun formatDate(value: String): String = try {
    OffsetDateTime.parse(value).format(DateTimeFormatter.ofPattern("d MMM, HH:mm", Locale("ru")))
} catch (_: Exception) {
    value
}
