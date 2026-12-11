package com.chorly.app.ui.family

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.chorly.app.data.family.FamilyMemberResponse

private enum class FamilyAction { Leave, Delete }

@Composable
fun FamilyActions(
    state: FamilyUiState,
    onLeave: (successorUserId: Long?, confirmDeletion: Boolean) -> Unit,
    onDelete: () -> Unit,
    onReload: () -> Unit,
    onRename: (String) -> Unit = {}
) {
    if (state.isLoading) {
        LinearProgressIndicator(Modifier.fillMaxWidth().padding(top = 16.dp))
    }
    state.error?.let {
        Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 16.dp))
    }

    val family = state.family
    if (family == null) {
        if (state.error != null) {
            TextButton(onClick = onReload) { Text("Обновить данные семьи") }
        }
        return
    }

    val isOwner = family.ownerId == state.currentUserId
    val isParent = state.members.firstOrNull { it.userId == state.currentUserId }?.role == "parent"
    val candidates = state.members.filter { it.role == "parent" && it.userId != state.currentUserId }
    var action by remember(family.familyGroupId, isOwner, candidates) {
        mutableStateOf<FamilyAction?>(null)
    }
    var successorUserId by remember(action) { mutableStateOf<Long?>(null) }
    var showRenameDialog by remember { mutableStateOf(false) }

    val purple = Color(0xFF6840C8)
    val destructive = Color(0xFFE34D5B)
    val buttonShape = RoundedCornerShape(18.dp)

    if (isParent) {
        OutlinedButton(
            onClick = { showRenameDialog = true },
            enabled = !state.isLoading,
            modifier = Modifier.fillMaxWidth().padding(top = 20.dp).heightIn(min = 54.dp),
            shape = buttonShape,
            border = BorderStroke(1.dp, purple.copy(alpha = if (state.isLoading) 0.35f else 1f)),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = purple)
        ) {
            Text("Переименовать семью", fontWeight = FontWeight.SemiBold)
        }
    }

    OutlinedButton(
        onClick = { action = FamilyAction.Leave },
        enabled = !state.isLoading,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = if (isParent) 10.dp else 20.dp)
            .heightIn(min = 54.dp),
        shape = buttonShape,
        border = BorderStroke(1.dp, purple.copy(alpha = if (state.isLoading) 0.35f else 1f)),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = purple)
    ) {
        Text("Выйти из семьи", fontWeight = FontWeight.SemiBold)
    }
    if (isOwner) {
        Button(
            onClick = { action = FamilyAction.Delete },
            enabled = !state.isLoading,
            modifier = Modifier.fillMaxWidth().padding(top = 10.dp).heightIn(min = 54.dp),
            shape = buttonShape,
            colors = ButtonDefaults.buttonColors(containerColor = destructive, contentColor = Color.White)
        ) {
            Text("Удалить семью", fontWeight = FontWeight.SemiBold)
        }
    }

    if (showRenameDialog) {
        var newName by rememberSaveable { mutableStateOf(family.name) }
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            title = { Text("Название семьи") },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { if (it.length <= 100) newName = it },
                    singleLine = true,
                    label = { Text("Новое название") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    enabled = !state.isLoading && newName.isNotBlank(),
                    onClick = {
                        showRenameDialog = false
                        onRename(newName)
                    }
                ) {
                    Text("Сохранить", color = purple, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = false }) { Text("Отмена") }
            }
        )
    }

    val pendingAction = action ?: return
    val delete = pendingAction == FamilyAction.Delete
    val chooseSuccessor = !delete && isOwner && candidates.isNotEmpty()
    val deleteOnLeave = !delete && isOwner && candidates.isEmpty()

    AlertDialog(
        onDismissRequest = { action = null },
        title = {
            Text(
                when {
                    delete -> "Удалить семью?"
                    chooseSuccessor -> "Кому передать права владельца семьи?"
                    else -> "Выйти из семьи?"
                }
            )
        },
        text = {
            when {
                delete -> Text(
                    "Все участники потеряют доступ к семье. Задачи, желания и история очков будут удалены."
                )
                chooseSuccessor -> FamilySuccessorPicker(candidates, successorUserId) {
                    successorUserId = it
                }
                deleteOnLeave -> Text(
                    "Вы единственный родитель в семье. Если вы выйдете, семья, её задачи, желания " +
                        "и история очков будут удалены. Чтобы сохранить семью, сначала назначьте " +
                        "другого участника родителем."
                )
                else -> Text("Чтобы вернуться, вам понадобится приглашение.")
            }
        },
        confirmButton = {
            TextButton(
                enabled = !state.isLoading && (!chooseSuccessor || successorUserId != null),
                onClick = {
                    action = null
                    if (delete) onDelete() else onLeave(successorUserId, deleteOnLeave)
                }
            ) {
                Text(
                    when {
                        delete -> "Удалить семью"
                        chooseSuccessor -> "Передать права и выйти"
                        deleteOnLeave -> "Выйти и удалить семью"
                        else -> "Выйти"
                    },
                    color = if (delete || deleteOnLeave) MaterialTheme.colorScheme.error
                            else MaterialTheme.colorScheme.primary
                )
            }
        },
        dismissButton = {
            TextButton(onClick = { action = null }) { Text("Отмена") }
        }
    )
}

@Composable
internal fun FamilySuccessorPicker(
    candidates: List<FamilyMemberResponse>,
    successorUserId: Long?,
    onSelect: (Long) -> Unit
) {
    LazyColumn(modifier = Modifier.heightIn(max = 240.dp).selectableGroup()) {
        items(candidates, key = { it.userId }) { parent ->
            val selected = successorUserId == parent.userId
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .selectable(
                        selected = selected,
                        onClick = { onSelect(parent.userId) },
                        role = Role.RadioButton
                    )
                    .padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioButton(selected = selected, onClick = null)
                Column(Modifier.padding(start = 12.dp)) {
                    Text(parent.name.ifBlank { parent.email })
                    if (parent.name.isNotBlank()) {
                        Text(parent.email, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}
