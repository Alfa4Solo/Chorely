
package com.chorly.app.ui.tasks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.chorly.app.data.remote.TaskApi
import com.chorly.app.data.tasks.CreateTaskRequest
import com.chorly.app.data.tasks.TaskResponse
import dagger.hilt.android.lifecycle.HiltViewModel
import io.ktor.client.plugins.ClientRequestException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class TaskUiState(
    val isLoading: Boolean = false,
    val isActionLoading: Boolean = false,
    val tasks: List<TaskResponse> = emptyList(),
    val error: String? = null,
    val successMessage: String? = null,
    val completionTaskName: String? = null
)

@HiltViewModel
class TaskViewModel @Inject constructor(
    private val taskApi: TaskApi
) : ViewModel() {

    private val _uiState = MutableStateFlow(TaskUiState())
    val uiState: StateFlow<TaskUiState> = _uiState.asStateFlow()

    // Загрузка задач семьи
    fun loadTasks(familyGroupId: Long) {
        if (_uiState.value.isLoading) return

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isLoading = true,
                error = null
            )

            try {
                val tasks = taskApi.getTasks(familyGroupId)

                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    tasks = tasks
                )
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = exception.message
                        ?: "Не удалось загрузить задачи"
                )
            }
        }
    }

    // Создание задачи
    fun createTask(request: CreateTaskRequest) {
        if (_uiState.value.isActionLoading) return

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isActionLoading = true,
                error = null,
                successMessage = null
            )

            try {
                taskApi.createTask(request)

                val tasks = taskApi.getTasks(request.familyGroupId)

                _uiState.value = _uiState.value.copy(
                    isActionLoading = false,
                    tasks = tasks,
                    successMessage = "Задача создана!"
                )
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                _uiState.value = _uiState.value.copy(
                    isActionLoading = false,
                    error = exception.message
                        ?: "Не удалось создать задачу"
                )
            }
        }
    }

    // Взять задачу в работу
    fun startTask(taskId: Long) {
        performTaskAction(
            taskId = taskId,
            successText = "Задача взята в работу"
        ) {
            taskApi.startTask(taskId)
        }
    }

    // Отправить задачу на проверку
    fun completeTask(taskId: Long) {
        val taskName = _uiState.value.tasks
            .firstOrNull { it.taskId == taskId }
            ?.name ?: "Задание"

        performTaskAction(
            taskId = taskId,
            successText = "Задача отправлена на проверку",
            completionTaskName = taskName
        ) {
            taskApi.completeTask(taskId)
        }
    }

    // Подтвердить выполнение
    fun approveTask(taskId: Long) {
        performTaskAction(
            taskId = taskId,
            successText = "Выполнение подтверждено"
        ) {
            taskApi.approveTask(taskId)
        }
    }

    // Отклонить выполнение
    fun rejectTask(taskId: Long) {
        performTaskAction(
            taskId = taskId,
            successText = "Задача возвращена в работу"
        ) {
            taskApi.rejectTask(taskId)
        }
    }

    // Редактирование задачи
    fun updateTask(
        taskId: Long,
        name: String,
        description: String?,
        points: Int,
        assigneeId: Long?,
        dueAt: String?
    ) {
        performTaskAction(
            taskId = taskId,
            successText = "Задача обновлена"
        ) {
            taskApi.updateTask(taskId, name, description, points, assigneeId, dueAt)
        }
    }

    // Общая обработка действий с задачами
    private fun performTaskAction(
        taskId: Long,
        successText: String,
        completionTaskName: String? = null,
        action: suspend () -> Unit
    ) {
        if (_uiState.value.isActionLoading) return

        val familyGroupId = _uiState.value.tasks
            .firstOrNull { it.taskId == taskId }
            ?.familyGroupId

        if (familyGroupId == null) {
            _uiState.value = _uiState.value.copy(
                error = "Не удалось определить семью задачи"
            )
            return
        }

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isActionLoading = true,
                error = null,
                successMessage = null
            )

            try {
                // Выполняем действие на сервере
                action()

                // Получаем актуальные задачи
                val updatedTasks = taskApi.getTasks(familyGroupId)

                _uiState.value = _uiState.value.copy(
                    isActionLoading = false,
                    tasks = updatedTasks,
                    successMessage = successText,
                    completionTaskName = completionTaskName
                )
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: ClientRequestException) {
                _uiState.value = _uiState.value.copy(
                    isActionLoading = false,
                    error = when (exception.response.status.value) {
                        403 -> "Это задача другого участника"
                        404 -> "Задача не найдена или уже удалена"
                        409 -> "Задача уже в другом статусе"
                        else -> "Не удалось выполнить действие"
                    }
                )
            } catch (exception: Exception) {
                _uiState.value = _uiState.value.copy(
                    isActionLoading = false,
                    error = exception.message
                        ?: "Не удалось выполнить действие"
                )
            }
        }
    }

    // Закрыть экран успешного выполнения
    fun clearCompletionScreen() {
        _uiState.value = _uiState.value.copy(
            completionTaskName = null
        )
    }

    // Очистить сообщения
    fun clearMessages() {
        _uiState.value = _uiState.value.copy(
            error = null,
            successMessage = null
        )
    }

    // Полностью очистить состояние
    fun clearState() {
        _uiState.value = TaskUiState()
    }
}
