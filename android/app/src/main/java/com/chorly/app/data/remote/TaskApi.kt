
package com.chorly.app.data.remote

import com.chorly.app.data.tasks.CreateTaskRequest
import com.chorly.app.data.tasks.TaskResponse
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.patch
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import javax.inject.Inject

class TaskApi @Inject constructor(
    private val client: HttpClient
) {

    // Получить все доступные текущему пользователю задачи семьи
    suspend fun getTasks(
        familyGroupId: Long
    ): List<TaskResponse> {
        return client.get("tasks") {
            parameter("family_id", familyGroupId)
        }.body()
    }

    // Создать новую задачу
    suspend fun createTask(
        request: CreateTaskRequest
    ) {
        client.post("tasks") {
            contentType(ContentType.Application.Json)
            setBody(request)
        }
    }


    // Взять задачу в работу
    suspend fun startTask(taskId: Long) {
        client.patch("tasks/$taskId/do")
    }

    // Отметить задачу выполненной
    suspend fun completeTask(taskId: Long) {
        client.patch("tasks/$taskId/complete")
    }

    // Подтвердить выполнение (для родителя)
    suspend fun approveTask(taskId: Long) {
        client.patch("tasks/$taskId/approve")
    }

    // Отклонить выполнение (для родителя)
    suspend fun rejectTask(taskId: Long) {
        client.patch("tasks/$taskId/reject")
    }

    // Редактирование задачи. Null-поля отправляем явно (JsonNull):
    // backend трактует их как «очистить поле», а не «не трогать».
    suspend fun updateTask(
        taskId: Long,
        name: String,
        description: String?,
        points: Int,
        assigneeId: Long?,
        dueAt: String?
    ) {
        val body = buildJsonObject {
            put("name", name)
            put("points", points)
            if (description == null) put("description", JsonNull) else put("description", description)
            if (assigneeId == null) put("assigneeId", JsonNull) else put("assigneeId", assigneeId)
            if (dueAt == null) put("dueAt", JsonNull) else put("dueAt", dueAt)
        }
        client.patch("tasks/$taskId") {
            contentType(ContentType.Application.Json)
            setBody(body)
        }
    }
}
