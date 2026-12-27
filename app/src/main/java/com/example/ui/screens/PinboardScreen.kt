package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.data.PaperNote
import com.example.data.PinStyle
import com.example.data.PinboardBackground
import com.example.data.parseHexColor
import com.example.ui.components.TornPaperNoteCard
import com.example.ui.theme.FrauncesFontFamily
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PinboardScreen(
    notes: List<PaperNote>,
    boardBackground: PinboardBackground,
    onChangeBoardBackground: (PinboardBackground) -> Unit,
    onMoveNote: (noteId: String, pinX: Double, pinY: Double, rotation: Double, scale: Double) -> Unit,
    onChangePinStyle: (noteId: String, pinStyle: String, pinColorHex: String) -> Unit,
    onTogglePin: (PaperNote, Boolean) -> Unit,
    onEditNote: (PaperNote) -> Unit,
    onCreateNoteOnBoard: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeNotes = notes.filter { !it.trashed && !it.archived }
    val pinnedNotes = activeNotes.filter { it.pinned }
    val unpinnedNotes = activeNotes.filter { !it.pinned }
    var selectedNoteId by remember { mutableStateOf<String?>(null) }
    val selectedNote = pinnedNotes.firstOrNull { it.id == selectedNoteId }

    val boardColor = when (boardBackground) {
        PinboardBackground.CORK -> Color(0xFFC49260)
        PinboardBackground.LINEN -> Color(0xFFE7E0D3)
        PinboardBackground.GRID_WHITE -> Color(0xFFF6F7F8)
        PinboardBackground.SLATE_DARK -> Color(0xFF282F35)
        PinboardBackground.SAGE_FELT -> Color(0xFF6B8574)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Header + board style selector
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    "Interactive Pinboard",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontFamily = FrauncesFontFamily,
                        fontWeight = FontWeight.SemiBold
                    )
                )
                Text(
                    "Drag papers freely anywhere • tap to tilt or resize",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Button(
                onClick = onCreateNoteOnBoard,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.testTag("pinboard_create_note_button")
            ) {
                Icon(Icons.Outlined.Add, null, Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Note")
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PinboardBackground.entries.forEach { bg ->
                FilterChip(
                    selected = boardBackground == bg,
                    onClick = { onChangeBoardBackground(bg) },
                    label = { Text(bg.label) }
                )
            }
        }

        // Physical Board Surface
        Surface(
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(8.dp, Color(0xFF6D5037)),
            shadowElevation = 6.dp,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 8.dp)
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .background(boardColor)
            ) {
                val boardW = constraints.maxWidth.toFloat().coerceAtLeast(1f)
                val boardH = constraints.maxHeight.toFloat().coerceAtLeast(1f)
                val density = LocalDensity.current

                // Cork grain / grid pattern
                Canvas(modifier = Modifier.fillMaxSize()) {
                    when (boardBackground) {
                        PinboardBackground.GRID_WHITE -> {
                            val step = 34f
                            val lineC = Color(0xFF8AA8BE).copy(alpha = 0.25f)
                            var x = step
                            while (x < size.width) {
                                drawLine(lineC, Offset(x, 0f), Offset(x, size.height), 1f)
                                x += step
                            }
                            var y = step
                            while (y < size.height) {
                                drawLine(lineC, Offset(0f, y), Offset(size.width, y), 1f)
                                y += step
                            }
                        }
                        PinboardBackground.CORK -> {
                            val speckle = Color(0xFF8C5D34).copy(alpha = 0.16f)
                            var i = 0
                            while (i < 90) {
                                val sx = ((i * 73) % 100) / 100f * size.width
                                val sy = ((i * 41) % 100) / 100f * size.height
                                drawCircle(speckle, radius = (i % 3 + 1.5f), center = Offset(sx, sy))
                                i++
                            }
                        }
                        else -> Unit
                    }
                }

                if (pinnedNotes.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            Icons.Outlined.PushPin,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.8f),
                            modifier = Modifier.size(44.dp)
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Your pinboard is clear",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White
                        )
                        Text(
                            "Create a torn-paper note or tap one below to pin it freely.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                    }
                }

                pinnedNotes.forEach { note ->
                    var dragX by remember(note.id, note.pinX) { mutableFloatStateOf((note.pinX.toFloat().coerceIn(0f, 0.78f)) * boardW) }
                    var dragY by remember(note.id, note.pinY) { mutableFloatStateOf((note.pinY.toFloat().coerceIn(0f, 0.78f)) * boardH) }
                    val isSelected = selectedNoteId == note.id
                    val widthDp = (162f * note.pinScale.toFloat().coerceIn(0.65f, 1.55f)).dp

                    Box(
                        modifier = Modifier
                            .offset { IntOffset(dragX.roundToInt(), dragY.roundToInt()) }
                            .zIndex(if (isSelected) 10f else 1f)
                            .width(widthDp)
                            .pointerInput(note.id, note.pinRotation, note.pinScale, boardW, boardH) {
                                detectDragGestures(
                                    onDragStart = { selectedNoteId = note.id },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        val notePxW = with(density) { widthDp.toPx() }
                                        dragX = (dragX + dragAmount.x).coerceIn(0f, (boardW - notePxW * 0.45f).coerceAtLeast(10f))
                                        dragY = (dragY + dragAmount.y).coerceIn(0f, (boardH - 80f).coerceAtLeast(10f))
                                    },
                                    onDragEnd = {
                                        onMoveNote(
                                            note.id,
                                            (dragX / boardW).toDouble().coerceIn(0.0, 0.95),
                                            (dragY / boardH).toDouble().coerceIn(0.0, 0.95),
                                            note.pinRotation,
                                            note.pinScale
                                        )
                                    }
                                )
                            }
                            .clickable { selectedNoteId = if (isSelected) null else note.id }
                    ) {
                        TornPaperNoteCard(
                            note = note,
                            showPin = true,
                            maxLines = 6,
                            rotationDeg = note.pinRotation.toFloat()
                        )
                    }
                }
            }
        }

        // Selected note adjustment bar (Rotate, Resize, Pin Style, Edit, Unpin)
        if (selectedNote != null) {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 4.dp,
                shadowElevation = 6.dp,
                shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = selectedNote.title.ifBlank { "Selected Paper" },
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { onEditNote(selectedNote) }) {
                            Icon(Icons.Outlined.Edit, contentDescription = "Edit paper")
                        }
                        OutlinedButton(onClick = {
                            onTogglePin(selectedNote, false)
                            selectedNoteId = null
                        }) {
                            Text("Unpin")
                        }
                        IconButton(onClick = { selectedNoteId = null }) {
                            Icon(Icons.Outlined.Close, contentDescription = "Close controls")
                        }
                    }

                    var tiltSlider by remember(selectedNote.id, selectedNote.pinRotation) {
                        mutableFloatStateOf(selectedNote.pinRotation.toFloat().coerceIn(-18f, 18f))
                    }
                    var scaleSlider by remember(selectedNote.id, selectedNote.pinScale) {
                        mutableFloatStateOf(selectedNote.pinScale.toFloat().coerceIn(0.65f, 1.55f))
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Tilt (${tiltSlider.toInt()}°)", style = MaterialTheme.typography.labelSmall)
                            Slider(
                                value = tiltSlider,
                                onValueChange = { tiltSlider = it },
                                onValueChangeFinished = {
                                    onMoveNote(
                                        selectedNote.id,
                                        selectedNote.pinX,
                                        selectedNote.pinY,
                                        tiltSlider.toDouble(),
                                        scaleSlider.toDouble()
                                    )
                                },
                                valueRange = -18f..18f
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Size (${(scaleSlider * 100).toInt()}%)", style = MaterialTheme.typography.labelSmall)
                            Slider(
                                value = scaleSlider,
                                onValueChange = { scaleSlider = it },
                                onValueChangeFinished = {
                                    onMoveNote(
                                        selectedNote.id,
                                        selectedNote.pinX,
                                        selectedNote.pinY,
                                        tiltSlider.toDouble(),
                                        scaleSlider.toDouble()
                                    )
                                },
                                valueRange = 0.65f..1.55f
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PinStyle.entries.forEach { ps ->
                            FilterChip(
                                selected = selectedNote.pinStyle == ps.name,
                                onClick = { onChangePinStyle(selectedNote.id, ps.name, selectedNote.pinColorHex) },
                                label = { Text(ps.label) }
                            )
                        }
                        listOf("#C25E3E", "#4F6D5A", "#3E6B99", "#D49B35", "#2B2E30").forEach { hex ->
                            Surface(
                                shape = CircleShape,
                                border = BorderStroke(if (selectedNote.pinColorHex.equals(hex, true)) 2.dp else 1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(26.dp)
                                    .clickable { onChangePinStyle(selectedNote.id, selectedNote.pinStyle, hex) }
                            ) {
                                Box(Modifier.background(parseHexColor(hex)))
                            }
                        }
                    }
                }
            }
        } else if (unpinnedNotes.isNotEmpty()) {
            // Tray of unpinned notes ready to pin manually
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(vertical = 8.dp)
            ) {
                Text(
                    "Tap a note to pin onto the board",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    unpinnedNotes.forEach { note ->
                        AssistChip(
                            onClick = { onTogglePin(note, true) },
                            label = { Text(note.title.ifBlank { note.body.take(18) }) },
                            leadingIcon = { Icon(Icons.Outlined.PushPin, null, Modifier.size(16.dp)) }
                        )
                    }
                }
            }
        }
    }
}
