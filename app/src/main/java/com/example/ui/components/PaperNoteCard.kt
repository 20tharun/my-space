package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.NoteFontStyle
import com.example.data.PaperNote
import com.example.data.PaperSizeMode
import com.example.data.PaperType
import com.example.data.PinStyle
import com.example.data.TornEdgeStyle
import com.example.data.decodeBase64Bitmap
import com.example.data.parseHexColor
import com.example.ui.theme.CaveatFontFamily
import com.example.ui.theme.FrauncesFontFamily
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.PlusJakartaSansFontFamily

@Composable
fun TornPaperNoteCard(
    note: PaperNote,
    showPin: Boolean = false,
    maxLines: Int = 12,
    rotationDeg: Float = 0f,
    modifier: Modifier = Modifier
) {
    val paperType = note.paperTypeEnum()
    val tornStyle = note.tornEdgeEnum()
    val fontFamily: FontFamily = when (note.fontStyleEnum()) {
        NoteFontStyle.HANDWRITTEN -> CaveatFontFamily
        NoteFontStyle.SANS -> PlusJakartaSansFontFamily
        NoteFontStyle.SERIF -> FrauncesFontFamily
        NoteFontStyle.MONO -> JetBrainsMonoFontFamily
    }
    val baseColor = parseHexColor(note.paperColorHex, parseHexColor(paperType.defaultColorHex))
    val pinColor = parseHexColor(note.pinColorHex, Color(0xFFC25E3E))
    val textColor = Color(0xFF1F2220)
    val fontSize = note.fontSizeSp.toFloat().coerceIn(12f, 22f)

    // Auto-compute compact vs large sizing hint
    val effectiveLines = note.body.count { it == '\n' } + (note.body.length / 44)
    val padV = when (note.paperSizeEnum()) {
        PaperSizeMode.SMALL -> 10.dp
        PaperSizeMode.MEDIUM -> 14.dp
        PaperSizeMode.LARGE -> 18.dp
        PaperSizeMode.AUTO -> when {
            effectiveLines <= 2 -> 12.dp
            effectiveLines <= 6 -> 16.dp
            else -> 20.dp
        }
    }

    val decodedImages = remember(note.imagesBase64) {
        note.imagesBase64.mapNotNull { decodeBase64Bitmap(it) }
    }

    val highlightedBody: AnnotatedString = remember(note.body, note.highlights) {
        buildAnnotatedString {
            append(note.body)
            note.highlights.filter { it.isNotBlank() }.forEach { term ->
                var startIdx = note.body.indexOf(term, ignoreCase = true)
                while (startIdx >= 0) {
                    addStyle(
                        SpanStyle(
                            background = Color(0xAAFFE566),
                            fontWeight = FontWeight.SemiBold
                        ),
                        start = startIdx,
                        end = (startIdx + term.length).coerceAtMost(note.body.length)
                    )
                    startIdx = note.body.indexOf(term, startIdx + term.length, ignoreCase = true)
                }
            }
        }
    }

    Box(
        modifier = modifier
            .rotate(rotationDeg)
    ) {
        // Paper body with realistic torn edge, texture, folded corner, and drop shadow
        Box(
            modifier = Modifier
                .padding(top = if (showPin) 8.dp else 0.dp)
                .shadow(elevation = 6.dp, shape = RoundedCornerShape(4.dp), clip = false)
        ) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val w = size.width
                val h = size.height
                val foldSize = if (note.foldedCorner) minOf(28f, w * 0.14f) else 0f
                val paperPath = createTornPaperPath(w, h, tornStyle, foldSize)
                drawPath(paperPath, baseColor)

                // Ruled or Grid paper background markings
                when (paperType) {
                    PaperType.WHITE_RULED, PaperType.BLUE_RULED, PaperType.TORN_NOTEBOOK -> {
                        val lineColor = if (paperType == PaperType.BLUE_RULED) Color(0xFF9AC0E8).copy(alpha = 0.55f)
                        else Color(0xFF94A8BD).copy(alpha = 0.42f)
                        val step = 28f
                        var y = 38f
                        while (y < h - 12f) {
                            drawLine(lineColor, Offset(12f, y), Offset(w - 12f, y), strokeWidth = 1.2f)
                            y += step
                        }
                        if (paperType != PaperType.BLUE_RULED) {
                            // Subtle pink notebook margin line
                            drawLine(
                                Color(0xFFD98A8A).copy(alpha = 0.42f),
                                Offset(34f, 12f),
                                Offset(34f, h - 12f),
                                strokeWidth = 1.4f
                            )
                        }
                    }
                    PaperType.GRID -> {
                        val gridColor = Color(0xFF8AA8BE).copy(alpha = 0.28f)
                        val step = 24f
                        var x = step
                        while (x < w - 6f) {
                            drawLine(gridColor, Offset(x, 8f), Offset(x, h - 8f), strokeWidth = 1f)
                            x += step
                        }
                        var y = step
                        while (y < h - 6f) {
                            drawLine(gridColor, Offset(8f, y), Offset(w - 8f, y), strokeWidth = 1f)
                            y += step
                        }
                    }
                    else -> Unit
                }

                // Subtle outline
                drawPath(paperPath, Color.Black.copy(alpha = 0.12f), style = Stroke(1.3f))

                // Folded bottom-right corner curl effect
                if (note.foldedCorner && foldSize > 4f) {
                    val flap = Path().apply {
                        moveTo(w - foldSize, h)
                        lineTo(w - foldSize, h - foldSize)
                        lineTo(w, h - foldSize)
                        close()
                    }
                    drawPath(flap, lerp(baseColor, Color.Black, 0.16f))
                    drawPath(flap, Color.Black.copy(alpha = 0.18f), style = Stroke(1f))
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = padV)
            ) {
                if (note.title.isNotBlank()) {
                    Text(
                        text = note.title,
                        style = TextStyle(
                            fontFamily = if (note.fontStyleEnum() == NoteFontStyle.HANDWRITTEN) CaveatFontFamily else FrauncesFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = (fontSize + 4f).sp,
                            color = textColor
                        ),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(6.dp))
                }
                if (note.body.isNotBlank()) {
                    Text(
                        text = highlightedBody,
                        style = TextStyle(
                            fontFamily = fontFamily,
                            fontSize = fontSize.sp,
                            lineHeight = (fontSize * 1.42f).sp,
                            color = textColor.copy(alpha = 0.9f)
                        ),
                        maxLines = maxLines,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (decodedImages.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    val imgFrac = note.imageScale.toFloat().coerceIn(0.5f, 1f)
                    if (decodedImages.size == 1) {
                        Image(
                            bitmap = decodedImages[0].asImageBitmap(),
                            contentDescription = "Note reference image",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth(imgFrac)
                                .aspectRatio(16f / 10f)
                                .clip(RoundedCornerShape(6.dp))
                        )
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(imgFrac),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            decodedImages.take(3).forEach { bmp ->
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = "Attached reference image",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .clip(RoundedCornerShape(6.dp))
                                )
                            }
                        }
                    }
                }
            }
        }

        // Physical pin / tape / clip at the top
        if (showPin) {
            Box(
                modifier = Modifier.align(Alignment.TopCenter)
            ) {
                when (note.pinStyleEnum()) {
                    PinStyle.TAPE -> {
                        Box(
                            modifier = Modifier
                                .width(52.dp)
                                .height(16.dp)
                                .rotate(-4f)
                                .background(pinColor.copy(alpha = 0.65f), RoundedCornerShape(2.dp))
                        )
                    }
                    PinStyle.CLIP -> {
                        Box(
                            modifier = Modifier
                                .width(22.dp)
                                .height(16.dp)
                                .background(Color(0xFF2B2E30), RoundedCornerShape(4.dp))
                        )
                    }
                    PinStyle.TACK, PinStyle.PUSHPIN -> {
                        Canvas(modifier = Modifier.size(20.dp)) {
                            val center = Offset(size.width * 0.5f, size.height * 0.5f)
                            drawCircle(Color.Black.copy(alpha = 0.25f), radius = 7.5f, center = Offset(center.x + 1.5f, center.y + 2.5f))
                            drawCircle(pinColor, radius = 8f, center = center)
                            drawCircle(Color.White.copy(alpha = 0.45f), radius = 2.6f, center = Offset(center.x - 2.4f, center.y - 2.4f))
                        }
                    }
                }
            }
        }
    }
}

private fun createTornPaperPath(
    w: Float,
    h: Float,
    style: TornEdgeStyle,
    foldSize: Float
): Path {
    val p = Path()
    val toothW = 14f
    val toothH = 6.5f

    // Top edge
    if (style == TornEdgeStyle.TOP || style == TornEdgeStyle.JAGGED) {
        p.moveTo(0f, toothH)
        var x = 0f
        var up = true
        while (x < w) {
            val nx = (x + toothW).coerceAtMost(w)
            p.lineTo(nx, if (up) 0f else toothH)
            up = !up
            x = nx
        }
    } else {
        p.moveTo(0f, 0f)
        p.lineTo(w, 0f)
    }

    // Right edge down to fold corner
    if (style == TornEdgeStyle.JAGGED || style == TornEdgeStyle.DECKLED) {
        var y = toothH
        var out = true
        val limit = h - foldSize
        while (y < limit) {
            val ny = (y + 18f).coerceAtMost(limit)
            p.lineTo(if (out) w else w - 4f, ny)
            out = !out
            y = ny
        }
    } else {
        p.lineTo(w, h - foldSize)
    }

    // Optional folded corner cut
    if (foldSize > 4f) {
        p.lineTo(w - foldSize, h)
    }

    // Bottom edge
    if (style == TornEdgeStyle.BOTTOM || style == TornEdgeStyle.JAGGED || style == TornEdgeStyle.DECKLED) {
        var x = w - foldSize
        var up = false
        val amp = if (style == TornEdgeStyle.DECKLED) 4.5f else toothH
        while (x > 0f) {
            val nx = (x - toothW).coerceAtLeast(0f)
            p.lineTo(nx, if (up) h else h - amp)
            up = !up
            x = nx
        }
    } else {
        p.lineTo(0f, h)
    }

    // Left edge
    p.close()
    return p
}
