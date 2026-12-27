package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material.icons.outlined.RestoreFromTrash
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.StudyTask
import com.example.data.TaskPriority
import com.example.data.TaskStatus
import com.example.data.parseHexColor
import com.example.ui.theme.FrauncesFontFamily
import com.example.ui.theme.SuccessGreen
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun TasksScreen(
    tasks: List<StudyTask>,
    initialStatus: TaskStatus = TaskStatus.PENDING,
    onSaveTask: (existingId: String?, task: StudyTask) -> Unit,
    onSetStatus: (taskId: String, status: TaskStatus) -> Unit,
    onDeleteForever: (taskId: String) -> Unit,
    modifier: Modifier = Modifier
) {
    var statusTab by remember(initialStatus) { mutableStateOf(initialStatus) }
    var priorityFilter by remember { mutableStateOf<TaskPriority?>(null) }
    var query by remember { mutableStateOf("") }
    var editingTask by remember { mutableStateOf<StudyTask?>(null) }
    var showDialog by remember { mutableStateOf(false) }

    val filtered = remember(tasks, statusTab, priorityFilter, query) {
        tasks.filter { t ->
            t.statusEnum() == statusTab &&
                (priorityFilter == null || t.priorityEnum() == priorityFilter) &&
                (query.isBlank() ||
                    t.title.contains(query, ignoreCase = true) ||
                    t.description.contains(query, ignoreCase = true) ||
                    t.category.contains(query, ignoreCase = true))
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                Text(
                    "Task Board",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontFamily = FrauncesFontFamily,
                        fontWeight = FontWeight.SemiBold
                    )
                )
                Text(
                    "${tasks.count { it.statusEnum() == TaskStatus.PENDING }} pending • ${tasks.count { it.statusEnum() == TaskStatus.COMPLETED }} completed",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))

                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search tasks, categories…") },
                    leadingIcon = { Icon(Icons.Outlined.Search, null) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().testTag("task_search_input")
                )

                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TaskStatus.entries.forEach { st ->
                        val count = tasks.count { it.statusEnum() == st }
                        FilterChip(
                            selected = statusTab == st,
                            onClick = { statusTab = st },
                            label = { Text("${st.label} ($count)") }
                        )
                    }
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = priorityFilter == null,
                        onClick = { priorityFilter = null },
                        label = { Text("All Priorities") }
                    )
                    TaskPriority.entries.forEach { p ->
                        FilterChip(
                            selected = priorityFilter == p,
                            onClick = { priorityFilter = if (priorityFilter == p) null else p },
                            label = { Text(p.label) }
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        Icons.Outlined.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
                        modifier = Modifier.size(56.dp)
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = when (statusTab) {
                            TaskStatus.PENDING -> "You're all caught up!"
                            TaskStatus.COMPLETED -> "No completed tasks yet"
                            TaskStatus.TRASHED -> "Bin is clean"
                        },
                        style = MaterialTheme.typography.titleMedium
                    )
                    if (statusTab == TaskStatus.PENDING) {
                        Spacer(Modifier.height(12.dp))
                        Button(onClick = { editingTask = null; showDialog = true }) {
                            Icon(Icons.Outlined.Add, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Add Task")
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filtered, key = { it.id }) { task ->
                        TaskRowCard(
                            task = task,
                            onCompleteToggle = {
                                val next = if (task.statusEnum() == TaskStatus.COMPLETED) TaskStatus.PENDING else TaskStatus.COMPLETED
                                onSetStatus(task.id, next)
                            },
                            onEdit = { editingTask = task; showDialog = true },
                            onMoveToTrash = { onSetStatus(task.id, TaskStatus.TRASHED) },
                            onRestore = { onSetStatus(task.id, TaskStatus.PENDING) },
                            onDeleteForever = { onDeleteForever(task.id) }
                        )
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { editingTask = null; showDialog = true },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(18.dp)
                .testTag("add_task_fab")
        ) {
            Icon(Icons.Outlined.Add, contentDescription = "Add task")
        }
    }

    if (showDialog) {
        TaskEditorDialog(
            existing = editingTask,
            onDismiss = { showDialog = false },
            onSave = { task ->
                onSaveTask(editingTask?.id, task)
                showDialog = false
            }
        )
    }
}

@Composable
private fun TaskRowCard(
    task: StudyTask,
    onCompleteToggle: () -> Unit,
    onEdit: () -> Unit,
    onMoveToTrash: () -> Unit,
    onRestore: () -> Unit,
    onDeleteForever: () -> Unit
) {
    val status = task.statusEnum()
    val priority = task.priorityEnum()
    val pColor = parseHexColor(priority.colorHex)
    val checkBg by animateColorAsState(
        targetValue = if (status == TaskStatus.COMPLETED) SuccessGreen else Color.Transparent,
        label = "task_check"
    )
    val dateFmt = remember { SimpleDateFormat("MMM d", Locale.getDefault()) }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { if (status != TaskStatus.TRASHED) onEdit() }
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (status != TaskStatus.TRASHED) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(checkBg)
                        .clickable { onCompleteToggle() }
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color.Transparent,
                        border = BorderStroke(2.dp, if (status == TaskStatus.COMPLETED) SuccessGreen else pColor),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        if (status == TaskStatus.COMPLETED) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Outlined.Check, contentDescription = "Completed", tint = Color.White, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
                Spacer(Modifier.width(12.dp))
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        textDecoration = if (status == TaskStatus.COMPLETED) TextDecoration.LineThrough else TextDecoration.None
                    ),
                    color = if (status == TaskStatus.COMPLETED) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (task.description.isNotBlank()) {
                    Text(
                        text = task.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.height(6.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(shape = RoundedCornerShape(8.dp), color = pColor.copy(alpha = 0.16f)) {
                        Text(
                            text = priority.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = pColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                    if (task.category.isNotBlank()) {
                        Text(task.category, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (task.dueDateMillis > 0L) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.CalendarToday, null, Modifier.size(12.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.width(3.dp))
                            Text(dateFmt.format(Date(task.dueDateMillis)), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            when (status) {
                TaskStatus.PENDING -> {
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Outlined.Edit, contentDescription = "Edit task")
                    }
                    IconButton(onClick = onMoveToTrash) {
                        Icon(Icons.Outlined.Delete, contentDescription = "Move to bin")
                    }
                }
                TaskStatus.COMPLETED -> {
                    IconButton(onClick = onCompleteToggle) {
                        Icon(Icons.Outlined.Replay, contentDescription = "Reopen task")
                    }
                    IconButton(onClick = onMoveToTrash) {
                        Icon(Icons.Outlined.Delete, contentDescription = "Move completed task to bin")
                    }
                }
                TaskStatus.TRASHED -> {
                    IconButton(onClick = onRestore) {
                        Icon(Icons.Outlined.RestoreFromTrash, contentDescription = "Restore task")
                    }
                    IconButton(onClick = onDeleteForever) {
                        Icon(Icons.Outlined.DeleteForever, contentDescription = "Delete permanently", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TaskEditorDialog(
    existing: StudyTask?,
    onDismiss: () -> Unit,
    onSave: (StudyTask) -> Unit
) {
    var title by remember { mutableStateOf(existing?.title.orEmpty()) }
    var desc by remember { mutableStateOf(existing?.description.orEmpty()) }
    var category by remember { mutableStateOf(existing?.category ?: "Study") }
    var priority by remember { mutableStateOf(existing?.priorityEnum() ?: TaskPriority.MEDIUM) }
    var dueMillis by remember { mutableLongStateOf(existing?.dueDateMillis ?: 0L) }
    val dayMs = 86_400_000L

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "New Task" else "Edit Task") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { if (it.length <= 180) title = it },
                    label = { Text("Task Title") },
                    placeholder = { Text("e.g., Complete Python Assignment") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("task_dialog_title")
                )
                OutlinedTextField(
                    value = desc,
                    onValueChange = { if (it.length <= 1000) desc = it },
                    label = { Text("Details (optional)") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = category,
                    onValueChange = { if (it.length <= 60) category = it },
                    label = { Text("Category") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Priority", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TaskPriority.entries.forEach { p ->
                        FilterChip(selected = priority == p, onClick = { priority = p }, label = { Text(p.label) })
                    }
                }
                Text("Due Date", style = MaterialTheme.typography.labelLarge)
                val nowMs = remember { System.currentTimeMillis() }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = dueMillis == 0L, onClick = { dueMillis = 0L }, label = { Text("None") })
                    FilterChip(selected = dueMillis in 1..(nowMs + dayMs), onClick = { dueMillis = nowMs + dayMs / 2 }, label = { Text("Today") })
                    FilterChip(selected = dueMillis > nowMs + dayMs && dueMillis <= nowMs + dayMs * 2, onClick = { dueMillis = nowMs + dayMs + 3600000L }, label = { Text("Tomorrow") })
                    FilterChip(selected = dueMillis > nowMs + dayMs * 2, onClick = { dueMillis = nowMs + dayMs * 7 }, label = { Text("Next Week") })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        (existing ?: StudyTask()).copy(
                            title = title.trim(),
                            description = desc.trim(),
                            category = category.trim().ifBlank { "Study" },
                            priority = priority.name,
                            dueDateMillis = dueMillis,
                            status = existing?.status ?: TaskStatus.PENDING.name
                        )
                    )
                },
                enabled = title.isNotBlank(),
                modifier = Modifier.testTag("task_dialog_save")
            ) {
                Text(if (existing == null) "Add Task" else "Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
