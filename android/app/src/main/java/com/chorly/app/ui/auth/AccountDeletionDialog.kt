package com.chorly.app.ui.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp
import com.chorly.app.ui.family.FamilySuccessorPicker

@Composable
fun AccountDeletionDialog(
    state: AccountDeletionState,
    onDismiss: () -> Unit,
    onDelete: (Long?) -> Unit,
    onManageFamily: () -> Unit,
    onRetry: () -> Unit,
    onRetryLocalCleanup: () -> Unit
) {
    var successorUserId by remember(state.successors) { mutableStateOf<Long?>(null) }
    val needsSuccessor = state.isOwner
    val hasSuccessors = state.successors.isNotEmpty()
    val waitingForFamily = needsSuccessor && !hasSuccessors
    val isReady = state.profile != null && !state.isLoading

    AlertDialog(
        onDismissRequest = {
            if (!state.isLoading && !state.deletedOnServer) onDismiss()
        },
        title = { Text(if (state.deletedOnServer) "Аккаунт удалён" else "Удалить аккаунт?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (state.isLoading) {
                    LinearProgressIndicator()
                } else if (isReady && !state.deletedOnServer) {
                    if (waitingForFamily) {
                        Text(
                            "Вы единственный родитель в семье. Назначьте другого участника родителем " +
                                "или удалите семью отдельным действием, затем вернитесь к удалению аккаунта."
                        )
                    } else {
                        Text(
                            "Ваш профиль и доступ к аккаунту будут удалены. Семейные задачи, желания " +
                                "и история очков сохранятся без привязки к вам."
                        )
                        if (needsSuccessor) {
                            Text("Кому передать права владельца семьи?")
                            FamilySuccessorPicker(state.successors, successorUserId) { successorUserId = it }
                        }
                    }
                }
                state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            if (!state.isLoading) {
                when {
                    state.deletedOnServer && !state.isComplete ->
                        TextButton(onClick = onRetryLocalCleanup) { Text("Повторить очистку") }
                    state.deletedOnServer -> Unit
                    state.profile == null -> TextButton(onClick = onRetry) { Text("Обновить") }
                    waitingForFamily -> TextButton(onClick = onManageFamily) { Text("Настройки семьи") }
                    else -> TextButton(
                        enabled = !needsSuccessor || successorUserId != null,
                        onClick = {
                            val successor = successorUserId
                            successorUserId = null
                            onDelete(successor)
                        }
                    ) {
                        Text(
                            if (needsSuccessor) "Передать права и удалить" else "Удалить аккаунт",
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        },
        dismissButton = {
            if (!state.deletedOnServer) {
                TextButton(onClick = onDismiss, enabled = !state.isLoading) { Text("Отмена") }
            }
        }
    )
}
