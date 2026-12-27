package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.RestoreFromTrash
import androidx.compose.material.icons.outlined.Unarchive
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.PaperNote
import com.example.ui.components.TornPaperNoteCard
import com.example.ui.theme.FrauncesFontFamily

enum class NotesTab(val label: String) {
    ALL("All Papers"),
    PINNED("Pinned"),
    DRAWER("Drawer"),
    BIN("Bin")
}

@Composable
fun NotesCollectionScreen(
    notes: List<PaperNote>,
    initialTab: NotesTab = NotesTab.ALL,
    onCreateNote: () -> Unit,
    onEditNote: (PaperNote) -> Unit,
    onTogglePin: (PaperNote, Boolean) -> Unit,
    onArchive: (String, Boolean) -> Unit,
    onTrash: (String, Boolean) -> Unit,
    onDeleteForever: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var tab by remember(initialTab) { mutableStateOf(initialTab) }

    val filtered = when (tab) {
        NotesTab.ALL -> notes.filter { !it.archived && !it.trashed }
        NotesTab.PINNED -> notes.filter { it.pinned && !it.archived && !it.trashed }
        NotesTab.DRAWER -> notes.filter { it.archived && !it.trashed }
        NotesTab.BIN -> notes.filter { it.trashed }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                Text(
                    text = "Paper Notes",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontFamily = FrauncesFontFamily,
                        fontWeight = FontWeight.SemiBold
                    )
                )
                Text(
                    text = "${notes.count { !it.trashed }} saved papers • ${notes.count { it.pinned && !it.trashed }} on pinboard",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NotesTab.entries.forEach { t ->
                        FilterChip(
                            selected = tab == t,
                            onClick = { tab = t },
                            label = { Text(t.label) }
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
                        Icons.Outlined.Description,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
                        modifier = Modifier.size(56.dp)
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = when (tab) {
                            NotesTab.ALL -> "No paper notes yet"
                            NotesTab.PINNED -> "No notes pinned to your board"
                            NotesTab.DRAWER -> "Your desk drawer is empty"
                            NotesTab.BIN -> "Bin is empty"
                        },
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Craft realistic ruled, grid, or torn-paper notes with reference images.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (tab == NotesTab.ALL) {
                        Spacer(Modifier.height(16.dp))
                        Button(onClick = onCreateNote, shape = RoundedCornerShape(14.dp)) {
                            Icon(Icons.Outlined.Add, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Create Paper Note")
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    items(filtered, key = { it.id }) { note ->
                        Column {
                            TornPaperNoteCard(
                                note = note,
                                showPin = note.pinned,
                                maxLines = 6,
                                rotationDeg = if (note.pinned) -0.8f else 0f,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { if (!note.trashed) onEditNote(note) }
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (!note.trashed) {
                                    IconButton(onClick = { onEditNote(note) }) {
                                        Icon(Icons.Outlined.Edit, contentDescription = "Edit note")
                                    }
                                    IconButton(onClick = { onTogglePin(note, !note.pinned) }) {
                                        Icon(
                                            Icons.Outlined.PushPin,
                                            contentDescription = if (note.pinned) "Unpin note" else "Pin note",
                                            tint = if (note.pinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(onClick = { onArchive(note.id, !note.archived) }) {
                                        Icon(
                                            if (note.archived) Icons.Outlined.Unarchive else Icons.Outlined.Archive,
                                            contentDescription = if (note.archived) "Restore from drawer" else "Archive to drawer"
                                        )
                                    }
                                    IconButton(onClick = { onTrash(note.id, true) }) {
                                        Icon(Icons.Outlined.Delete, contentDescription = "Move to bin")
                                    }
                                } else {
                                    IconButton(onClick = { onTrash(note.id, false) }) {
                                        Icon(Icons.Outlined.RestoreFromTrash, contentDescription = "Restore note")
                                    }
                                    IconButton(onClick = { onDeleteForever(note.id) }) {
                                        Icon(
                                            Icons.Outlined.DeleteForever,
                                            contentDescription = "Delete forever",
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = onCreateNote,
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(18.dp)
                .testTag("create_note_fab")
        ) {
            Icon(Icons.Outlined.Add, contentDescription = "Create paper note")
        }
    }
}
