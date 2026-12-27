package com.example.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.FormatListBulleted
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Title
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.NoteFontStyle
import com.example.data.PaperNote
import com.example.data.PaperSizeMode
import com.example.data.PaperType
import com.example.data.PinStyle
import com.example.data.TornEdgeStyle
import com.example.data.compressImageToBase64
import com.example.data.decodeBase64Bitmap
import com.example.data.parseHexColor
import com.example.ui.components.TornPaperNoteCard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NoteEditorScreen(
    existingNote: PaperNote?,
    defaultPinOnBoard: Boolean = false,
    isSaving: Boolean = false,
    errorMessage: String? = null,
    onClearError: () -> Unit = {},
    onClose: () -> Unit,
    onSaveNote: (existingId: String?, note: PaperNote) -> Unit
) {
    BackHandler { onClose() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var title by remember { mutableStateOf(existingNote?.title.orEmpty()) }
    var body by remember { mutableStateOf(existingNote?.body.orEmpty()) }
    var paperType by remember { mutableStateOf(existingNote?.paperTypeEnum() ?: PaperType.WHITE_RULED) }
    var paperColorHex by remember { mutableStateOf(existingNote?.paperColorHex ?: PaperType.WHITE_RULED.defaultColorHex) }
    var tornEdge by remember { mutableStateOf(existingNote?.tornEdgeEnum() ?: TornEdgeStyle.BOTTOM) }
    var foldedCorner by remember { mutableStateOf(existingNote?.foldedCorner ?: true) }
    var fontStyle by remember { mutableStateOf(existingNote?.fontStyleEnum() ?: NoteFontStyle.HANDWRITTEN) }
    var fontSizeSp by remember { mutableDoubleStateOf(existingNote?.fontSizeSp ?: 16.0) }
    var paperSize by remember { mutableStateOf(existingNote?.paperSizeEnum() ?: PaperSizeMode.AUTO) }
    var highlightsText by remember { mutableStateOf(existingNote?.highlights?.joinToString(", ").orEmpty()) }
    var pinned by remember { mutableStateOf(existingNote?.pinned ?: defaultPinOnBoard) }
    var pinStyle by remember { mutableStateOf(existingNote?.pinStyleEnum() ?: PinStyle.PUSHPIN) }
    var pinColorHex by remember { mutableStateOf(existingNote?.pinColorHex ?: "#C25E3E") }
    var imageScale by remember { mutableDoubleStateOf(existingNote?.imageScale ?: 0.9) }
    val images = remember {
        mutableStateListOf<String>().apply {
            addAll(existingNote?.imagesBase64.orEmpty())
        }
    }

    var photoError by remember { mutableStateOf<String?>(null) }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null && images.size < 3) {
            scope.launch {
                photoError = null
                val base64 = withContext(Dispatchers.IO) {
                    compressImageToBase64(context, uri, maxDim = 340, quality = 60, maxBase64Chars = 220_000)
                }
                if (base64 != null) {
                    images.add(base64)
                } else {
                    photoError = "Couldn't attach that photo. Please choose another image."
                }
            }
        }
    }

    val previewNote = PaperNote(
        title = title.ifBlank { "Untitled Note" },
        body = body.ifBlank { "Start typing with your keyboard to preview your physical torn-paper card…" },
        paperType = paperType.name,
        paperColorHex = paperColorHex,
        tornEdgeStyle = tornEdge.name,
        foldedCorner = foldedCorner,
        fontStyle = fontStyle.name,
        fontSizeSp = fontSizeSp,
        highlights = highlightsText.split(",").map { it.trim() }.filter { it.isNotBlank() }.take(10),
        paperSize = paperSize.name,
        pinned = pinned,
        pinStyle = pinStyle.name,
        pinColorHex = pinColorHex,
        imageScale = imageScale,
        imagesBase64 = images.toList()
    )

    val paperSwatches = listOf("#FCFBF7", "#FFF3A8", "#EBF4FF", "#FFD6C9", "#E5F3E6", "#F5ECFF", "#F7F1E3", "#FFFFFF")
    val pinColors = listOf("#C25E3E", "#4F6D5A", "#3E6B99", "#D49B35", "#2B2E30", "#C85A82")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onClose, modifier = Modifier.testTag("note_editor_back")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Text(
                text = if (existingNote == null) "Paper Studio" else "Edit Paper",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.weight(1f)
            )
            Button(
                onClick = {
                    val saved = previewNote.copy(
                        title = title.trim(),
                        body = body.trim(),
                        archived = false,
                        trashed = false,
                        pinX = existingNote?.pinX ?: (0.14 + Math.random() * 0.45),
                        pinY = existingNote?.pinY ?: (0.12 + Math.random() * 0.35),
                        pinRotation = existingNote?.pinRotation ?: (-6.0 + Math.random() * 12.0),
                        pinScale = existingNote?.pinScale ?: 1.0
                    )
                    onSaveNote(existingNote?.id, saved)
                },
                enabled = !isSaving && (title.isNotBlank() || body.isNotBlank() || images.isNotEmpty()),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.testTag("create_paper_button")
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Saving…")
                } else {
                    Text(if (existingNote == null) "Create Paper" else "Save Paper")
                }
            }
        }

        val displayError = errorMessage ?: photoError
        if (displayError != null) {
            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = displayError,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { photoError = null; onClearError() }) {
                        Icon(Icons.Outlined.Close, contentDescription = "Dismiss error", tint = MaterialTheme.colorScheme.onErrorContainer)
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Live physical paper preview
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f), RoundedCornerShape(20.dp))
                    .padding(16.dp)
            ) {
                TornPaperNoteCard(
                    note = previewNote,
                    showPin = pinned,
                    maxLines = 8,
                    rotationDeg = if (pinned) -1.2f else 0f,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Native device keyboard inputs
            OutlinedTextField(
                value = title,
                onValueChange = { if (it.length <= 160) title = it },
                label = { Text("Note Heading") },
                placeholder = { Text("e.g., Python Functions") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("note_title_input")
            )

            // Quick formatting helpers (uses real keyboard, just inserts markdown prefixes)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        body = if (body.isBlank() || body.endsWith("\n")) "$body• " else "$body\n• "
                    }
                ) {
                    Icon(Icons.AutoMirrored.Outlined.FormatListBulleted, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Bullet")
                }
                OutlinedButton(
                    onClick = {
                        body = if (body.isBlank() || body.endsWith("\n")) "$body# " else "$body\n# "
                    }
                ) {
                    Icon(Icons.Outlined.Title, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Heading")
                }
                OutlinedButton(
                    onClick = {
                        imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    enabled = images.size < 3
                ) {
                    Icon(Icons.Outlined.AddPhotoAlternate, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Photo (${images.size}/3)")
                }
            }

            OutlinedTextField(
                value = body,
                onValueChange = { if (it.length <= 6000) body = it },
                label = { Text("Write your note (uses device keyboard)") },
                placeholder = { Text("Type short reminders or detailed paragraphs…") },
                minLines = 4,
                maxLines = 10,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("note_body_input")
            )

            // Reference image attachments preview & resize
            if (images.isNotEmpty()) {
                Text("Attached Reference Images", style = MaterialTheme.typography.titleSmall)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    images.forEachIndexed { idx, b64 ->
                        val bmp: Bitmap? = remember(b64) { decodeBase64Bitmap(b64) }
                        if (bmp != null) {
                            Box(modifier = Modifier.size(78.dp)) {
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = "Attachment ${idx + 1}",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(10.dp))
                                )
                                IconButton(
                                    onClick = { images.removeAt(idx) },
                                    modifier = Modifier.align(Alignment.TopEnd)
                                ) {
                                    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)) {
                                        Icon(
                                            Icons.Outlined.Close,
                                            contentDescription = "Remove image",
                                            modifier = Modifier.padding(2.dp).size(14.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                Text("Image Width on Paper (${(imageScale * 100).toInt()}%)", style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = imageScale.toFloat(),
                    onValueChange = { imageScale = it.toDouble() },
                    valueRange = 0.5f..1.0f
                )
            }

            OutlinedTextField(
                value = highlightsText,
                onValueChange = { highlightsText = it },
                label = { Text("Highlight words (comma separated)") },
                placeholder = { Text("e.g., recursion, key formula") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            HorizontalDivider()

            Text("Paper Type", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                PaperType.entries.forEach { pt ->
                    FilterChip(
                        selected = paperType == pt,
                        onClick = {
                            paperType = pt
                            paperColorHex = pt.defaultColorHex
                            if (pt == PaperType.TORN_NOTEBOOK) tornEdge = TornEdgeStyle.JAGGED
                            if (pt == PaperType.SMALL_STICKY) paperSize = PaperSizeMode.SMALL
                            if (pt == PaperType.LARGE_RECT) paperSize = PaperSizeMode.LARGE
                        },
                        label = { Text(pt.label) }
                    )
                }
            }

            Text("Paper Colour", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                paperSwatches.forEach { hex ->
                    val selected = paperColorHex.equals(hex, ignoreCase = true)
                    Surface(
                        shape = CircleShape,
                        border = BorderStroke(if (selected) 3.dp else 1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(34.dp)
                            .clickable { paperColorHex = hex }
                    ) {
                        Box(Modifier.background(parseHexColor(hex)))
                    }
                }
            }

            Text("Torn Edge & Corner", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TornEdgeStyle.entries.forEach { edge ->
                    FilterChip(selected = tornEdge == edge, onClick = { tornEdge = edge }, label = { Text(edge.label) })
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Folded Corner Effect", style = MaterialTheme.typography.bodyMedium)
                Switch(checked = foldedCorner, onCheckedChange = { foldedCorner = it })
            }

            Text("Paper Size & Typography", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PaperSizeMode.entries.forEach { sz ->
                    FilterChip(selected = paperSize == sz, onClick = { paperSize = sz }, label = { Text(sz.label) })
                }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NoteFontStyle.entries.forEach { fs ->
                    FilterChip(selected = fontStyle == fs, onClick = { fontStyle = fs }, label = { Text(fs.label) })
                }
            }
            Text("Font Size (${fontSizeSp.toInt()} sp)", style = MaterialTheme.typography.labelMedium)
            Slider(
                value = fontSizeSp.toFloat(),
                onValueChange = { fontSizeSp = it.toDouble() },
                valueRange = 12f..22f
            )

            HorizontalDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.PushPin, null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Text("Pin to Study Room Board", style = MaterialTheme.typography.titleSmall)
                }
                Switch(checked = pinned, onCheckedChange = { pinned = it })
            }
            if (pinned) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PinStyle.entries.forEach { ps ->
                        FilterChip(selected = pinStyle == ps, onClick = { pinStyle = ps }, label = { Text(ps.label) })
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    pinColors.forEach { hex ->
                        val selected = pinColorHex.equals(hex, ignoreCase = true)
                        Surface(
                            shape = CircleShape,
                            border = BorderStroke(if (selected) 3.dp else 1.dp, if (selected) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.outline),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(30.dp)
                                .clickable { pinColorHex = hex }
                        ) {
                            Box(Modifier.background(parseHexColor(hex)))
                        }
                    }
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}
