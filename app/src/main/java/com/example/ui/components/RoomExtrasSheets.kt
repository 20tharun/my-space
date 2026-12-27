package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material.icons.outlined.RestoreFromTrash
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.PaperNote
import com.example.data.StudyResource
import com.example.data.StudyResourceType
import com.example.data.StudyTask
import com.example.data.TaskStatus
import com.example.ui.theme.FrauncesFontFamily
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BookshelfSheetContent(
    resources: List<StudyResource>,
    onAddResource: (StudyResource) -> Unit,
    onDeleteResource: (String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var subject by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(StudyResourceType.BOOK) }
    var showForm by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    "Study Bookshelf",
                    style = MaterialTheme.typography.headlineMedium.copy(fontFamily = FrauncesFontFamily, fontWeight = FontWeight.SemiBold)
                )
                Text("Reference books, PDFs & cheat sheets", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Button(onClick = { showForm = !showForm }) {
                Icon(Icons.Outlined.Add, null, Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(if (showForm) "Hide" else "Add")
            }
        }

        if (showForm) {
            OutlinedTextField(value = title, onValueChange = { if (it.length <= 160) title = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = subject, onValueChange = { if (it.length <= 80) subject = it }, label = { Text("Subject") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = notes, onValueChange = { if (it.length <= 2000) notes = it }, label = { Text("Quick notes / link") }, maxLines = 4, modifier = Modifier.fillMaxWidth())
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                StudyResourceType.entries.forEach { t ->
                    FilterChip(selected = type == t, onClick = { type = t }, label = { Text(t.label) })
                }
            }
            Button(
                onClick = {
                    onAddResource(
                        StudyResource(
                            title = title.trim(),
                            subject = subject.trim().ifBlank { "General" },
                            notes = notes.trim(),
                            resourceType = type.name
                        )
                    )
                    title = ""; subject = ""; notes = ""; showForm = false
                },
                enabled = title.isNotBlank(),
                modifier = Modifier.fillMaxWidth()
            ) { Text("Save to Shelf") }
        }

        if (resources.isEmpty()) {
            Text(
                "No study resources on your shelf yet.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 20.dp)
            )
        } else {
            resources.forEach { r ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Book, null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(r.title, style = MaterialTheme.typography.titleSmall)
                            Text("${r.resourceTypeEnum().label} • ${r.subject}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (r.notes.isNotBlank()) Text(r.notes, style = MaterialTheme.typography.bodySmall)
                        }
                        IconButton(onClick = { onDeleteResource(r.id) }) {
                            Icon(Icons.Outlined.Delete, contentDescription = "Remove resource")
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
fun ClockFocusSheetContent() {
    var timeNow by remember { mutableStateOf("") }
    var remainingSec by remember { mutableIntStateOf(25 * 60) }
    var running by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        val fmt = SimpleDateFormat("hh:mm:ss a  •  EEE, MMM d", Locale.getDefault())
        while (true) {
            timeNow = fmt.format(Date())
            delay(1000L)
        }
    }

    LaunchedEffect(running) {
        while (running && remainingSec > 0) {
            delay(1000L)
            remainingSec -= 1
        }
        if (remainingSec == 0) running = false
    }

    val mins = remainingSec / 60
    val secs = remainingSec % 60

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Wall Clock & Focus Timer", style = MaterialTheme.typography.headlineMedium.copy(fontFamily = FrauncesFontFamily))
        Text(timeNow, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = String.format(Locale.getDefault(), "%02d:%02d", mins, secs),
                    style = MaterialTheme.typography.displayLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(onClick = { running = !running }) {
                        Icon(if (running) Icons.Outlined.Pause else Icons.Outlined.PlayArrow, null)
                        Spacer(Modifier.width(6.dp))
                        Text(if (running) "Pause" else "Start Focus")
                    }
                    OutlinedButton(onClick = { running = false; remainingSec = 25 * 60 }) {
                        Icon(Icons.Outlined.Replay, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Reset")
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = remainingSec == 15 * 60, onClick = { running = false; remainingSec = 15 * 60 }, label = { Text("15m") })
            FilterChip(selected = remainingSec == 25 * 60, onClick = { running = false; remainingSec = 25 * 60 }, label = { Text("25m") })
            FilterChip(selected = remainingSec == 50 * 60, onClick = { running = false; remainingSec = 50 * 60 }, label = { Text("50m") })
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
fun DeskQuickSheetContent(
    onCreateNote: () -> Unit,
    onOpenPinboard: () -> Unit,
    onOpenBookshelf: () -> Unit,
    onOpenFocusClock: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("Study Desk Shortcuts", style = MaterialTheme.typography.headlineMedium.copy(fontFamily = FrauncesFontFamily))
        Button(onClick = onCreateNote, modifier = Modifier.fillMaxWidth().height(50.dp), shape = RoundedCornerShape(14.dp)) {
            Icon(Icons.Outlined.Description, null)
            Spacer(Modifier.width(8.dp))
            Text("Create New Paper Note")
        }
        OutlinedButton(onClick = onOpenPinboard, modifier = Modifier.fillMaxWidth().height(48.dp), shape = RoundedCornerShape(14.dp)) {
            Icon(Icons.Outlined.PushPin, null)
            Spacer(Modifier.width(8.dp))
            Text("Arrange Notes on Pinboard")
        }
        OutlinedButton(onClick = onOpenBookshelf, modifier = Modifier.fillMaxWidth().height(48.dp), shape = RoundedCornerShape(14.dp)) {
            Icon(Icons.Outlined.Book, null)
            Spacer(Modifier.width(8.dp))
            Text("Open Study Bookshelf")
        }
        OutlinedButton(onClick = onOpenFocusClock, modifier = Modifier.fillMaxWidth().height(48.dp), shape = RoundedCornerShape(14.dp)) {
            Icon(Icons.Outlined.CalendarToday, null)
            Spacer(Modifier.width(8.dp))
            Text("Start Focus Timer")
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
fun TrashBinSheetContent(
    trashedNotes: List<PaperNote>,
    trashedTasks: List<StudyTask>,
    onRestoreNote: (String) -> Unit,
    onDeleteNoteForever: (String) -> Unit,
    onRestoreTask: (String) -> Unit,
    onDeleteTaskForever: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Trash Bin", style = MaterialTheme.typography.headlineMedium.copy(fontFamily = FrauncesFontFamily))
        if (trashedNotes.isEmpty() && trashedTasks.isEmpty()) {
            Text(
                "Your bin is empty. Deleted notes and completed tasks moved here can be restored anytime.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 18.dp)
            )
        } else {
            if (trashedNotes.isNotEmpty()) {
                Text("Notes (${trashedNotes.size})", style = MaterialTheme.typography.titleSmall)
                trashedNotes.forEach { n ->
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Text(n.title.ifBlank { "Untitled Note" }, modifier = Modifier.weight(1f))
                        IconButton(onClick = { onRestoreNote(n.id) }) { Icon(Icons.Outlined.RestoreFromTrash, "Restore") }
                        IconButton(onClick = { onDeleteNoteForever(n.id) }) { Icon(Icons.Outlined.DeleteForever, "Delete forever", tint = MaterialTheme.colorScheme.error) }
                    }
                }
            }
            if (trashedTasks.isNotEmpty()) {
                HorizontalDivider()
                Text("Tasks (${trashedTasks.size})", style = MaterialTheme.typography.titleSmall)
                trashedTasks.forEach { t ->
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Text(t.title, modifier = Modifier.weight(1f))
                        IconButton(onClick = { onRestoreTask(t.id) }) { Icon(Icons.Outlined.RestoreFromTrash, "Restore") }
                        IconButton(onClick = { onDeleteTaskForever(t.id) }) { Icon(Icons.Outlined.DeleteForever, "Delete forever", tint = MaterialTheme.colorScheme.error) }
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
fun CalendarScheduleSheetContent(tasks: List<StudyTask>) {
    val upcoming = tasks.filter { it.statusEnum() == TaskStatus.PENDING && it.dueDateMillis > 0L }.sortedBy { it.dueDateMillis }
    val fmt = remember { SimpleDateFormat("EEE, MMM d", Locale.getDefault()) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Study Calendar", style = MaterialTheme.typography.headlineMedium.copy(fontFamily = FrauncesFontFamily))
        if (upcoming.isEmpty()) {
            Text(
                "No deadlines scheduled yet. Add due dates to your tasks to see them here.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 18.dp)
            )
        } else {
            upcoming.forEach { t ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.CalendarToday, null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(t.title, style = MaterialTheme.typography.titleSmall)
                            Text(t.category, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(fmt.format(Date(t.dueDateMillis)), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GearWallInspectSheetContent(
    currentMode: com.example.data.GearWallMode,
    onSelectMode: (com.example.data.GearWallMode) -> Unit,
    onZoomClose: () -> Unit,
    onOpenBookshelf: () -> Unit,
    onOpenCustomizer: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = currentMode.label,
            style = MaterialTheme.typography.headlineMedium.copy(
                fontFamily = FrauncesFontFamily,
                fontWeight = FontWeight.SemiBold
            )
        )
        Text(
            text = when (currentMode) {
                com.example.data.GearWallMode.GAMING_RACK ->
                    "Illuminated tactical pegboard displaying your stylized sci-fi FPS blaster props, headset, controller, and trophy."
                com.example.data.GearWallMode.ANIME_DISPLAY ->
                    "Display rack featuring your collector katana stand, glowing lantern, and manga volumes."
                com.example.data.GearWallMode.CREATIVE_STUDIO ->
                    "Creative wall rack with acoustic guitar hanger and framed vinyl sleeves."
                com.example.data.GearWallMode.BOOKSHELF ->
                    "Architectural study bookshelf synced with your saved reference books."
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            com.example.data.GearWallMode.entries.forEach { mode ->
                FilterChip(
                    selected = currentMode == mode,
                    onClick = { onSelectMode(mode) },
                    label = { Text(mode.label) }
                )
            }
        }
        Button(
            onClick = onZoomClose,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().height(50.dp)
        ) {
            Text("Inspect Close-Up (3.8× Zoom)")
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = onOpenBookshelf,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f).height(48.dp)
            ) {
                Text("Saved Books")
            }
            OutlinedButton(
                onClick = onOpenCustomizer,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f).height(48.dp)
            ) {
                Text("Full Ambiance")
            }
        }
        Spacer(Modifier.height(14.dp))
    }
}
