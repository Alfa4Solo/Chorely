
package com.chorly.app.ui.tasks

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chorly.app.R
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
    TaskColumnInfo("todo", "Надо", Color(0xFFE1D4FF), Color(0xFF8050D0)),
    TaskColumnInfo("in_progress", "В работе", Color(0xFFFFE5B5), Color(0xFFD98B16)),
    TaskColumnInfo("pending_approve", "На проверке", Color(0xFFCDECEF), Color(0xFF328B98)),
    TaskColumnInfo("done", "Готово", Color(0xFFCFF0D7), Color(0xFF399653))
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

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(TasksBackground)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            // Более выразительный заголовок доски.
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 9.dp, bottom = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Задачи",
                    color = TasksPurpleDark,
                    fontSize = 27.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.3.sp
                )
                Text(
                    text = "Маленькие дела — большие победы!",
                    color = TasksMuted,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            uiState.error?.let { message ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFFE8E8)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = message,
                        color = Color(0xFF9B3030),
                        fontSize = 11.sp,
                        modifier = Modifier.padding(8.dp)
                    )
                }
            }

            uiState.successMessage?.let { message ->
                Text(
                    text = message,
                    color = Color(0xFF39804C),
                    fontSize = 11.sp,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                    fontWeight = FontWeight.SemiBold
                )
            }

            if (uiState.isLoading && uiState.tasks.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = TasksPurple)
                }
            } else {
                // Все четыре колонки одновременно помещаются на экран.
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 5.dp, vertical = 5.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .fillMaxHeight()
                            .horizontalScroll(rememberScrollState())
                            .padding(bottom = if (isParent) 48.dp else 0.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        taskColumns.forEach { column ->
                            TaskColumn(
                                modifier = Modifier
                                    .width(180.dp)
                                    .fillMaxHeight(),
                                info = column,
                                tasks = uiState.tasks.filter { it.status == column.status },
                                isParent = isParent,
                                isActionLoading = uiState.isActionLoading,
                                onStart = viewModel::startTask,
                                onComplete = viewModel::completeTask,
                                onApprove = viewModel::approveTask,
                                onReject = viewModel::rejectTask,
                                members = members
                            )
                        }
                    }

                    // Кнопка создания находится внизу слева над нижней навигацией.
                    if (isParent) {
                        Button(
                            onClick = { showCreateDialog = true },
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(end = 2.dp, bottom = 5.dp),
                            shape = RoundedCornerShape(16.dp),
                            contentPadding = PaddingValues(horizontal = 15.dp, vertical = 9.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = TasksPurple,
                                contentColor = Color.White
                            ),
                            elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp)
                        ) {
                            Text(
                                text = "+ Создать задачу",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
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

        // Экран успеха поверх доски заданий.
        uiState.completionTaskName?.let { taskName ->
            TaskSuccessScreen(
                taskName = taskName,
                onTasksClick = viewModel::clearCompletionScreen
            )
        }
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
private fun TaskSuccessScreen(
    taskName: String,
    onTasksClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(TasksBackground)
    ) {
        // Иллюстрация Швабрика сохраняет исходные пропорции.
        Image(
            painter = painterResource(id = R.drawable.task_success_background),
            contentDescription = "Швабрик с метлой",
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .aspectRatio(960f / 1536f),
            contentScale = ContentScale.Fit
        )

        // Зелёная галочка в правом верхнем углу.
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(top = 12.dp, end = 20.dp)
                .size(52.dp)
                .background(
                    color = Color(0xFF55C987),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "✓",
                color = Color.White,
                fontSize = 36.sp,
                fontWeight = FontWeight.Bold
            )
        }

        // Карточка с результатом выполнения.
        Card(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                // Поднимаем карточку и обе кнопки выше нижней системной панели.
                .padding(horizontal = 20.dp)
                .padding(bottom = 72.dp),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(
                containerColor = Color.White
            ),
            elevation = CardDefaults.cardElevation(
                defaultElevation = 7.dp
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = taskName,
                    color = TasksText,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )

                Spacer(modifier = Modifier.height(7.dp))

                Text(
                    text = "Задача выполнена!",
                    color = TasksText,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Теперь нужно дождаться\nподтверждения родителей ♡",
                    color = TasksMuted,
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )

                Spacer(modifier = Modifier.height(14.dp))

                Button(
                    onClick = onTasksClick,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(50.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = TasksPurple
                    )
                ) {
                    Text(
                        text = "К заданиям",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun TaskColumn(
    modifier: Modifier = Modifier,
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
        modifier = modifier
            .background(info.color.copy(alpha = 0.78f), RoundedCornerShape(12.dp))
            .border(1.dp, info.accent.copy(alpha = 0.22f), RoundedCornerShape(12.dp))
            .verticalScroll(rememberScrollState())
            .padding(4.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(info.color, RoundedCornerShape(9.dp))
                .padding(horizontal = 3.dp, vertical = 7.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = info.title,
                color = TasksText,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                lineHeight = 17.sp,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
            Text(
                text = tasks.size.toString(),
                color = info.accent,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (tasks.isEmpty()) {
            Text(
                text = "Пока пусто",
                color = TasksMuted,
                fontSize = 12.sp,
                lineHeight = 15.sp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 3.dp, vertical = 7.dp),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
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
                Spacer(modifier = Modifier.height(5.dp))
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
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = task.name,
                color = TasksText,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                lineHeight = 18.sp,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )

            if (!task.description.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(3.dp))

                Text(
                    text = task.description,
                    color = Color(0xFF766987),
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            }

            Spacer(modifier = Modifier.height(5.dp))

            Surface(
                color = Color(0xFFFFF1C9),
                shape = RoundedCornerShape(7.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StarIcon(14.dp)
                    Spacer(Modifier.width(2.dp))
                    Text(
                        text = "${task.points} очков",
                        color = Color(0xFF936B16),
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = when {
                    task.assigneeId == null && task.status == "done" -> "Удалённый участник"
                    task.assigneeId == null -> "Не назначено"
                    else -> "Исполнитель: ${members.firstOrNull { it.userId == task.assigneeId }?.name ?: "участник семьи"}"
                },
                color = TasksMuted,
                fontSize = 11.sp,
                lineHeight = 15.sp,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )

            when (task.status) {
                "todo" -> {
                    Spacer(modifier = Modifier.height(4.dp))

                    TaskActionButton(
                        text = "Взять задачу",
                        enabled = !isActionLoading,
                        onClick = onStart
                    )
                }

                "in_progress" -> {
                    Spacer(modifier = Modifier.height(4.dp))

                    TaskActionButton(
                        text = "Готово!",
                        enabled = !isActionLoading,
                        onClick = onComplete
                    )
                }

                "pending_approve" -> {
                    if (isParent) {
                        Spacer(modifier = Modifier.height(4.dp))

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
                                fontSize = 11.sp,
                                lineHeight = 14.sp
                            )
                        }
                    } else {
                        Text(
                            text = "Ожидает проверки родителя",
                            color = Color(0xFFB07835),
                            fontSize = 11.sp,
                            lineHeight = 14.sp,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }

                "done" -> {
                    Text(
                        text = "Выполнено!",
                        color = Color(0xFF39804C),
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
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
        modifier = Modifier
            .fillMaxWidth()
            .height(40.dp),
        contentPadding = PaddingValues(horizontal = 5.dp, vertical = 4.dp),
        shape = RoundedCornerShape(11.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = TasksPurple
        )
    ) {
        Text(
            text = text,
            fontSize = 11.sp,
            lineHeight = 14.sp,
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

