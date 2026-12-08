
package com.chorly.app.ui.tasks

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chorly.app.data.tasks.CreateTaskRequest
import com.chorly.app.data.tasks.TaskResponse
import com.chorly.app.navigation.AppRoutes
import com.chorly.app.ui.components.StarIcon
import com.chorly.app.ui.components.ChorlyBottomBar
import java.time.Instant
import java.time.ZoneOffset

private val TasksPurple = Color(0xFF7044B5)
private val TasksPurpleDark = Color(0xFF4B2B83)
private val TasksBackground = Color(0xFFF7F3FF)
private val TasksText = Color(0xFF39205F)
private val TasksMuted = Color(0xFF817493)

data class TaskAssigneeUi(
    val userId: Long,
    val name: String
)

private data class TaskColumnInfo(
    val status: String,
    val title: String,
    val color: Color,
    val accent: Color
)

private val taskColumns = listOf(
    TaskColumnInfo("todo", "Надо", Color(0xFFFFF0D8), Color(0xFFE9A83D)),
    TaskColumnInfo("in_progress", "В работе", Color(0xFFEDE6FF), Color(0xFF8962D2)),
    TaskColumnInfo("pending_approve", "На проверке", Color(0xFFFFE8ED), Color(0xFFD66C87)),
    TaskColumnInfo("done", "Готово", Color(0xFFE3F5E8), Color(0xFF55A66C))
)

@Composable
fun TasksScreen(
    familyGroupId: Long,
    isParent: Boolean,
    viewModel: TaskViewModel,
    members: List<TaskAssigneeUi> = emptyList(),
    onFamilyClick: () -> Unit,
    onPointsClick: () -> Unit,
    onWishesClick: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    var showCreateDialog by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(familyGroupId) {
        viewModel.loadTasks(familyGroupId)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(TasksBackground)
            .statusBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(top = 16.dp, bottom = 12.dp)
        ) {
            // Фиолетовая шапка
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = RoundedCornerShape(26.dp),
                colors = CardDefaults.cardColors(
                    containerColor = TasksPurple
                ),
                elevation = CardDefaults.cardElevation(
                    defaultElevation = 5.dp
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = 20.dp,
                            end = 16.dp,
                            top = 19.dp,
                            bottom = 19.dp
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Surface(
                            color = Color.White.copy(alpha = 0.18f),
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = "НАША СЕМЬЯ · НАШИ ДЕЛА",
                                color = Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp,
                                modifier = Modifier.padding(
                                    horizontal = 10.dp,
                                    vertical = 6.dp
                                )
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = "Наши задачи",
                            color = Color.White,
                            fontSize = 29.sp,
                            lineHeight = 34.sp,
                            fontWeight = FontWeight.ExtraBold
                        )

                        Spacer(modifier = Modifier.height(3.dp))

                        Text(
                            text = "Маленькие дела — большие победы!",
                            color = Color.White.copy(alpha = 0.9f),
                            fontSize = 13.sp,
                            lineHeight = 18.sp
                        )
                    }

                    if (isParent) {
                        Spacer(modifier = Modifier.width(8.dp))

                        Button(
                            onClick = { showCreateDialog = true },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.White,
                                contentColor = TasksPurpleDark
                            ),
                            shape = RoundedCornerShape(15.dp)
                        ) {
                            Text(
                                text = "+ Создать",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            if (uiState.isLoading && uiState.tasks.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = TasksPurple)
                }
            }

            uiState.error?.let { message ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = Color(0xFFFFE8E8)
                    ),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text(
                        text = message,
                        color = Color(0xFF9B3030),
                        fontSize = 14.sp,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }

            uiState.successMessage?.let { message ->
                Text(
                    text = message,
                    color = Color(0xFF39804C),
                    fontSize = 14.sp,
                    modifier = Modifier.padding(horizontal = 20.dp),
                    fontWeight = FontWeight.SemiBold
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = 18.dp,
                        end = 18.dp,
                        bottom = 11.dp
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Доска семьи",
                        color = TasksText,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        text = "Листай колонки, чтобы увидеть все задачи",
                        color = TasksMuted,
                        fontSize = 12.sp
                    )
                }

                Surface(
                    color = Color.White,
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(
                        1.dp,
                        Color(0xFFE8DDF8)
                    )
                ) {
                    Text(
                        text = "${uiState.tasks.size} всего",
                        color = TasksPurple,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(
                            horizontal = 11.dp,
                            vertical = 7.dp
                        )
                    )
                }
            }

            Row(
                modifier = Modifier.horizontalScroll(
                    rememberScrollState()
                ),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Spacer(modifier = Modifier.width(5.dp))

                taskColumns.forEach { column ->
                    TaskColumn(
                        info = column,
                        tasks = uiState.tasks.filter {
                            it.status == column.status
                        },
                        isParent = isParent,
                        isActionLoading = uiState.isActionLoading,
                        onStart = viewModel::startTask,
                        onComplete = viewModel::completeTask,
                        onApprove = viewModel::approveTask,
                        onReject = viewModel::rejectTask,
                        members = members
                    )
                }

                Spacer(modifier = Modifier.width(5.dp))
            }
        }

        ChorlyBottomBar(
            selectedRoute = AppRoutes.TASKS,
            onFamilyClick = onFamilyClick,
            onTasksClick = {},
            onPointsClick = onPointsClick,
            onWishesClick = onWishesClick
        )
    }

    if (showCreateDialog) {
        CreateTaskDialog(
            familyGroupId = familyGroupId,
            members = members,
            isLoading = uiState.isActionLoading,
            onDismiss = {
                showCreateDialog = false
            },
            onCreate = { request ->
                viewModel.createTask(request)
                showCreateDialog = false
            }
        )
    }
}

@Composable
private fun TaskColumn(
    info: TaskColumnInfo,
    tasks: List<TaskResponse>,
    isParent: Boolean,
    isActionLoading: Boolean,
    onStart: (Long) -> Unit,
    onComplete: (Long) -> Unit,
    onApprove: (Long) -> Unit,
    onReject: (Long) -> Unit,
    members: List<TaskAssigneeUi>
) {
    Column(
        modifier = Modifier
            .width(270.dp)
            .background(
                info.color.copy(alpha = 0.78f),
                RoundedCornerShape(23.dp)
            )
            .border(
                1.dp,
                info.accent.copy(alpha = 0.22f),
                RoundedCornerShape(23.dp)
            )
            .padding(10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    info.color,
                    RoundedCornerShape(16.dp)
                )
                .padding(
                    horizontal = 13.dp,
                    vertical = 12.dp
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .width(8.dp)
                        .height(8.dp)
                        .background(info.accent, CircleShape)
                )

                Spacer(modifier = Modifier.width(8.dp))

                Text(
                    text = info.title,
                    color = TasksText,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp
                )
            }

            Surface(
                color = Color.White.copy(alpha = 0.8f),
                shape = CircleShape
            ) {
                Text(
                    text = tasks.size.toString(),
                    color = TasksText,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(
                        horizontal = 9.dp,
                        vertical = 4.dp
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(11.dp))

        if (tasks.isEmpty()) {
            Text(
                text = "Пока здесь пусто",
                color = TasksMuted,
                fontSize = 14.sp,
                modifier = Modifier.padding(
                    horizontal = 9.dp,
                    vertical = 12.dp
                )
            )
        } else {
            tasks.forEach { task ->
                TaskCard(
                    task = task,
                    members = members,
                    isParent = isParent,
                    isActionLoading = isActionLoading,
                    onStart = { onStart(task.taskId) },
                    onComplete = { onComplete(task.taskId) },
                    onApprove = { onApprove(task.taskId) },
                    onReject = { onReject(task.taskId) }
                )

                Spacer(modifier = Modifier.height(11.dp))
            }
        }
    }
}


@Composable
private fun TaskCard(
    task: TaskResponse,
    members: List<TaskAssigneeUi>,
    isParent: Boolean,
    isActionLoading: Boolean,
    onStart: () -> Unit,
    onComplete: () -> Unit,
    onApprove: () -> Unit,
    onReject: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(
                1.dp,
                Color(0xFFECE5F5),
                RoundedCornerShape(18.dp)
            ),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color.White
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = 3.dp
        )
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = task.name,
                color = TasksText,
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp,
                lineHeight = 21.sp
            )

            if (!task.description.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = task.description,
                    color = Color(0xFF766987),
                    fontSize = 14.sp,
                    lineHeight = 19.sp
                )
            }

            Spacer(modifier = Modifier.height(11.dp))

            Surface(
                color = Color(0xFFFFF1C9),
                shape = RoundedCornerShape(10.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StarIcon(16.dp)
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = "${task.points} очков",
                        color = Color(0xFF936B16),
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(9.dp))

            Text(
                text = when {
                    task.assigneeId == null -> "Пока никто не взял"
                    else -> "Исполнитель: ${members.firstOrNull { it.userId == task.assigneeId }?.name ?: "участник семьи"}"
                },
                color = TasksMuted,
                fontSize = 12.sp
            )

            when (task.status) {
                "todo" -> {
                    Spacer(modifier = Modifier.height(10.dp))

                    TaskActionButton(
                        text = "Взять задачу",
                        enabled = !isActionLoading,
                        onClick = onStart
                    )
                }

                "in_progress" -> {
                    Spacer(modifier = Modifier.height(10.dp))

                    TaskActionButton(
                        text = "Готово!",
                        enabled = !isActionLoading,
                        onClick = onComplete
                    )
                }

                "pending_approve" -> {
                    if (isParent) {
                        Spacer(modifier = Modifier.height(10.dp))

                        TaskActionButton(
                            text = "Подтвердить",
                            enabled = !isActionLoading,
                            onClick = onApprove
                        )

                        TextButton(
                            onClick = onReject,
                            enabled = !isActionLoading,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Вернуть в работу",
                                color = Color(0xFFB34B65),
                                fontSize = 13.sp
                            )
                        }
                    } else {
                        Text(
                            text = "Ожидает проверки родителя",
                            color = Color(0xFFB07835),
                            fontSize = 13.sp
                        )
                    }
                }

                "done" -> {
                    Text(
                        text = "Выполнено!",
                        color = Color(0xFF39804C),
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
            }
        }
    }
}


@Composable
private fun TaskActionButton(
    text: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(13.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = TasksPurple
        )
    ) {
        Text(
            text = text,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun CreateTaskDialog(
    familyGroupId: Long,
    members: List<TaskAssigneeUi>,
    isLoading: Boolean,
    onDismiss: () -> Unit,
    onCreate: (CreateTaskRequest) -> Unit
) {
    var name by rememberSaveable { mutableStateOf("") }
    var description by rememberSaveable { mutableStateOf("") }
    var pointsText by rememberSaveable { mutableStateOf("10") }
    var assigneeId by rememberSaveable { mutableStateOf<Long?>(null) }
    var dueAt by rememberSaveable { mutableStateOf("") }
    var showDatePicker by rememberSaveable { mutableStateOf(false) }
    val datePickerState = rememberDatePickerState()

    val points = pointsText.toIntOrNull()
    val canCreate = name.isNotBlank() &&
            points != null &&
            points > 0 &&
            !isLoading

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        containerColor = Color.White,
        title = {
            Text(
                text = "Новая задача",
                color = TasksText,
                fontWeight = FontWeight.Bold,
                fontSize = 22.sp
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(
                    rememberScrollState()
                )
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Название задачи") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = {
                        Text("Описание (необязательно)")
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = pointsText,
                    onValueChange = {
                        pointsText = it.filter(Char::isDigit)
                    },
                    label = { Text("Количество очков") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(7.dp))

                Spacer(modifier = Modifier.height(12.dp))
                Text("Кому назначить?", color = TasksText, fontWeight = FontWeight.SemiBold)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = { assigneeId = null }) {
                        Text(if (assigneeId == null) "✓ Не назначено" else "Не назначено", color = TasksPurple)
                    }
                    members.forEach { member ->
                        TextButton(onClick = { assigneeId = member.userId }) {
                            Text(
                                if (assigneeId == member.userId) "✓ ${member.name}" else member.name,
                                color = TasksPurple
                            )
                        }
                    }
                }

                Text("Срок выполнения", color = TasksText, fontWeight = FontWeight.SemiBold)
                TextButton(onClick = { showDatePicker = true }) {
                    Text(if (dueAt.isBlank()) "▦ Выбрать дату" else "▦ $dueAt · Изменить", color = TasksPurple)
                }
                if (dueAt.isNotBlank()) {
                    TextButton(onClick = { dueAt = "" }) {
                        Text("Убрать срок", color = TasksMuted)
                    }
                }
                Text(
                    text = "Задача появится в колонке «Надо».",
                    color = TasksMuted,
                    fontSize = 13.sp
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = canCreate,
                onClick = {
                    onCreate(
                        CreateTaskRequest(
                            familyGroupId = familyGroupId,
                            name = name.trim(),
                            points = points!!,
                            assigneeId = assigneeId,
                            description = description.trim()
                                .takeIf { it.isNotBlank() },
                            dueAt = dueAt.takeIf { it.isNotBlank() }
                        )
                    )
                }
            ) {
                Text(
                    "Создать",
                    color = TasksPurple,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    "Отмена",
                    color = TasksMuted
                )
            }
        }
    )

    if (showDatePicker) {
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    dueAt = datePickerState.selectedDateMillis?.let { millis ->
                        Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate().toString()
                    }.orEmpty()
                    showDatePicker = false
                }) { Text("Выбрать", color = TasksPurple) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Отмена", color = TasksMuted) }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}
