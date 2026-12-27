package com.example.ui.components

import android.graphics.BitmapFactory
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.example.R
import com.example.data.ChairStyle
import com.example.data.CurtainStyle
import com.example.data.DeskStyle
import com.example.data.FloorStyle
import com.example.data.LightingPreference
import com.example.data.PaperNote
import com.example.data.PinboardBackground
import com.example.data.PosterStyle
import com.example.data.UserProfile
import com.example.data.WallTexture
import com.example.data.decodeBase64Bitmap
import com.example.data.parseHexColor
import kotlinx.coroutines.delay
import java.util.Calendar
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class RoomObject(val label: String) {
    DESK("Desk Setup"),
    PINBOARD("Pinboard"),
    GEAR_WALL("Gear Wall"),
    BOOKSHELF("Bookshelf"),
    DRAWER("Drawer"),
    TASK_BOARD("Task Board"),
    WALL_CLOCK("Wall Clock"),
    CALENDAR("Calendar"),
    TRASH_BIN("Trash Bin"),
    POSTER("Wall Art"),
    WINDOW("Window"),
    PLANT("Plant")
}

enum class RoomFocusTarget(
    val label: String,
    val yaw: Float,
    val pitch: Float,
    val zoom: Float
) {
    CHAIR("Chair View", 0f, -2f, 1.0f),
    DESK("Desk", 0f, -18f, 2.25f),
    PINBOARD("Board", -8f, 6f, 2.55f),
    GEAR_WALL("Gear Wall", 55f, 3f, 2.25f),
    POSTER("Poster", 28f, 6f, 2.65f),
    WINDOW("Window", -56f, 4f, 1.85f),
    CLOCK("Clock", -4f, 22f, 2.75f)
}

@Composable
fun StudyRoom3DCanvas(
    profile: UserProfile,
    pinnedNotes: List<PaperNote>,
    pendingTaskCount: Int,
    cameraYaw: Float,
    cameraPitch: Float,
    cameraZoom: Float,
    isMoveMode: Boolean,
    selectedMoveObject: RoomObject?,
    onCameraChange: (yaw: Float, pitch: Float, zoom: Float) -> Unit,
    onMoveObjectDelta: (obj: RoomObject, dx: Float, dz: Float) -> Unit,
    onObjectTapped: (RoomObject) -> Unit,
    onDoubleTapZoom: (RoomObject?) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    var currentHour by remember { mutableFloatStateOf(0f) }
    var currentMinute by remember { mutableFloatStateOf(0f) }
    var animPhase by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(Unit) {
        while (true) {
            val cal = Calendar.getInstance()
            currentMinute = cal.get(Calendar.MINUTE).toFloat()
            currentHour = (cal.get(Calendar.HOUR) % 12) + currentMinute / 60f
            animPhase = (animPhase + 0.08f) % 100f
            delay(120L)
        }
    }

    val animYaw by animateFloatAsState(
        targetValue = cameraYaw,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = Spring.DampingRatioNoBouncy),
        label = "fp_yaw"
    )
    val animPitch by animateFloatAsState(
        targetValue = cameraPitch,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = Spring.DampingRatioNoBouncy),
        label = "fp_pitch"
    )
    val animZoom by animateFloatAsState(
        targetValue = cameraZoom,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = Spring.DampingRatioNoBouncy),
        label = "fp_zoom"
    )

    val posterStyle = profile.posterEnum()
    val posterBitmap = remember(posterStyle, profile.customPosterData) {
        when (posterStyle) {
            PosterStyle.CUSTOM -> decodeBase64Bitmap(profile.customPosterData)
                ?: BitmapFactory.decodeResource(context.resources, R.drawable.img_poster_gaming_1798346306782)
            PosterStyle.GAMING -> BitmapFactory.decodeResource(context.resources, R.drawable.img_poster_gaming_1798346306782)
            PosterStyle.ANIME -> BitmapFactory.decodeResource(context.resources, R.drawable.img_poster_anime_1798346307328)
            PosterStyle.MODERN -> BitmapFactory.decodeResource(context.resources, R.drawable.img_poster_modern_1798305495463)
            PosterStyle.NATURE -> BitmapFactory.decodeResource(context.resources, R.drawable.img_poster_nature_1798305497211)
            PosterStyle.CREATIVE -> BitmapFactory.decodeResource(context.resources, R.drawable.img_poster_creative_1798305495909)
        }
    }
    val posterImageBitmap = remember(posterBitmap) { posterBitmap?.asImageBitmap() }

    val hitBoxes = remember { mutableMapOf<RoomObject, Rect>() }
    val currentYaw by rememberUpdatedState(cameraYaw)
    val currentPitch by rememberUpdatedState(cameraPitch)
    val currentZoom by rememberUpdatedState(cameraZoom)
    val currentOnCameraChange by rememberUpdatedState(onCameraChange)
    val currentOnMoveObjectDelta by rememberUpdatedState(onMoveObjectDelta)
    val currentOnObjectTapped by rememberUpdatedState(onObjectTapped)
    val currentOnDoubleTapZoom by rememberUpdatedState(onDoubleTapZoom)

    val wallBase = parseHexColor(profile.wallColorHex, Color(0xFF131724))
    val ledColor = parseHexColor(profile.ledColorHex, Color(0xFF00E5FF))
    val lighting = profile.lightingEnum()
    val floorStyle = profile.floorStyleEnum()
    val deskStyle = profile.deskStyleEnum()
    val chairStyle = profile.chairStyleEnum()
    val curtainStyle = profile.curtainStyleEnum()
    val pinboardBg = profile.pinboardEnum()
    val isGaming = profile.isGamingInterest()
    val hasDualMonitors = profile.hasDualMonitors()
    val hasPcTower = profile.hasPcTower()
    val hasHexLeds = profile.hasHexLeds()
    val hasRain = profile.hasRainWindow()

    val priorityOrder = remember {
        listOf(
            RoomObject.WALL_CLOCK,
            RoomObject.CALENDAR,
            RoomObject.TASK_BOARD,
            RoomObject.POSTER,
            RoomObject.PINBOARD,
            RoomObject.GEAR_WALL,
            RoomObject.BOOKSHELF,
            RoomObject.WINDOW,
            RoomObject.PLANT,
            RoomObject.DRAWER,
            RoomObject.TRASH_BIN,
            RoomObject.DESK
        )
    }

    val roomBgTop = when (lighting) {
        LightingPreference.DAYLIGHT -> Color(0xFFCADAE6)
        LightingPreference.GOLDEN_HOUR -> Color(0xFFE0C8AE)
        LightingPreference.WARM -> Color(0xFF1C1714)
        LightingPreference.NEON -> Color(0xFF090C16)
        LightingPreference.DIM -> Color(0xFF0E1014)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(roomBgTop)
            .pointerInput(isMoveMode, selectedMoveObject) {
                detectTransformGestures { _, pan, zoomChange, _ ->
                    if (isMoveMode && selectedMoveObject != null) {
                        val dx = pan.x / 220f
                        val dz = pan.y / 220f
                        currentOnMoveObjectDelta(selectedMoveObject, dx, dz)
                    } else {
                        val sensitivity = (1f / currentZoom.coerceAtLeast(1f)).coerceIn(0.28f, 1.0f)
                        val nextYaw = (currentYaw - pan.x * 0.14f * sensitivity).coerceIn(-68f, 68f)
                        val nextPitch = (currentPitch + pan.y * 0.11f * sensitivity).coerceIn(-26f, 30f)
                        val nextZoom = (currentZoom * zoomChange).coerceIn(0.85f, 4.5f)
                        currentOnCameraChange(nextYaw, nextPitch, nextZoom)
                    }
                }
            }
            .pointerInput(Unit) {
                detectTapGestures(
                    onDoubleTap = { tapOffset ->
                        val matched = priorityOrder.firstOrNull { hitBoxes[it]?.contains(tapOffset) == true }
                        currentOnDoubleTapZoom(matched)
                    },
                    onTap = { tapOffset ->
                        val matched = priorityOrder.firstOrNull { hitBoxes[it]?.contains(tapOffset) == true }
                        if (matched != null) currentOnObjectTapped(matched)
                    }
                )
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cam = FirstPersonCamera(animYaw, animPitch, animZoom, size.width, size.height)
            hitBoxes.clear()
            fun recordHit(obj: RoomObject, rect: Rect?) {
                if (rect != null) hitBoxes[obj] = unionBounds(hitBoxes[obj], rect) ?: rect
            }

            // Room dimensions (spacious first-person studio viewed from your chair at z = +2.10)
            val halfW = 3.25f
            val backZ = -2.40f
            val frontZ = 2.60f
            val ceilY = 3.45f

            val ambientShade = when (lighting) {
                LightingPreference.DIM -> 0.34f
                LightingPreference.NEON -> 0.24f
                LightingPreference.WARM -> 0.18f
                else -> 0.0f
            }
            fun lit(c: Color): Color = if (ambientShade > 0f) lerp(c, Color(0xFF0A0D18), ambientShade) else c

            val wallBack = lit(wallBase)
            val wallLeft = lit(lerp(wallBase, Color.Black, 0.10f))
            val wallRight = lit(lerp(wallBase, Color.Black, 0.08f))
            val ceilingCol = lit(lerp(wallBase, Color(0xFF0F1117), 0.25f))
            val floorCol = lit(
                when (floorStyle) {
                    FloorStyle.OAK_WOOD -> Color(0xFF9F7A52)
                    FloorStyle.WALNUT -> Color(0xFF4F3828)
                    FloorStyle.MARBLE -> Color(0xFFD5D2CC)
                    FloorStyle.CONCRETE -> Color(0xFF343942)
                    FloorStyle.TATAMI -> Color(0xFFB5AC82)
                }
            )

            // 1. CEILING
            drawQuad(
                cam,
                Vec3(-halfW, ceilY, backZ),
                Vec3(halfW, ceilY, backZ),
                Vec3(halfW, ceilY, frontZ),
                Vec3(-halfW, ceilY, frontZ),
                ceilingCol
            )

            // 2. FLOOR + PLANKS
            drawQuad(
                cam,
                Vec3(-halfW, 0f, backZ),
                Vec3(halfW, 0f, backZ),
                Vec3(halfW, 0f, frontZ),
                Vec3(-halfW, 0f, frontZ),
                floorCol
            )
            val plankCol = lerp(floorCol, Color.Black, 0.22f).copy(alpha = 0.45f)
            for (i in 1..11) {
                val x = -halfW + (i / 12f) * (halfW * 2f)
                drawLine3D(cam, Vec3(x, 0.004f, backZ), Vec3(x, 0.004f, frontZ), plankCol, 1.4f)
            }
            if (floorStyle == FloorStyle.MARBLE || floorStyle == FloorStyle.TATAMI || floorStyle == FloorStyle.CONCRETE) {
                for (i in 1..5) {
                    val z = backZ + (i / 6f) * (frontZ - backZ)
                    drawLine3D(cam, Vec3(-halfW, 0.004f, z), Vec3(halfW, 0.004f, z), plankCol, 1.2f)
                }
            }

            // Area rug under desk
            drawQuad(
                cam,
                Vec3(-1.85f, 0.01f, -2.05f),
                Vec3(1.85f, 0.01f, -2.05f),
                Vec3(1.85f, 0.01f, 0.85f),
                Vec3(-1.85f, 0.01f, 0.85f),
                fill = lit(if (isGaming) Color(0xFF1D2230) else Color(0xFFCBBBA4)),
                stroke = if (profile.ledEnabled && isGaming) ledColor.copy(alpha = 0.35f) else Color.Black.copy(alpha = 0.14f),
                strokeWidth = 2f
            )

            // 3. BACK WALL (-Z)
            drawQuad(cam, Vec3(-halfW, 0f, backZ), Vec3(halfW, 0f, backZ), Vec3(halfW, ceilY, backZ), Vec3(-halfW, ceilY, backZ), wallBack)
            drawBackWallTexture(cam, profile.wallTextureEnum(), -halfW, halfW, ceilY, backZ)
            // Baseboard trim
            drawQuad(cam, Vec3(-halfW, 0f, backZ + 0.01f), Vec3(halfW, 0f, backZ + 0.01f), Vec3(halfW, 0.15f, backZ + 0.01f), Vec3(-halfW, 0.15f, backZ + 0.01f), lit(Color(0xFF2B2F36)))

            // 4. LEFT WALL (-X) + PANORAMA WINDOW (User-defined sky/ambiance!)
            drawQuad(cam, Vec3(-halfW, 0f, frontZ), Vec3(-halfW, 0f, backZ), Vec3(-halfW, ceilY, backZ), Vec3(-halfW, ceilY, frontZ), wallLeft)
            drawLeftWindow(cam, -halfW, lighting, curtainStyle, ledColor, hasRain, animPhase, ::recordHit)

            // 5. RIGHT WALL (+X) + THEME-REACTIVE GEAR WALL (Gaming Blaster Rack / Anime / Studio / Bookshelf!)
            drawQuad(cam, Vec3(halfW, 0f, backZ), Vec3(halfW, 0f, frontZ), Vec3(halfW, ceilY, frontZ), Vec3(halfW, ceilY, backZ), wallRight)
            drawRightWallLoadout(cam, profile, halfW, ledColor, ::lit, ::recordHit)

            // 6. AMBIENT LED COVE STRIPS (all 3 ceiling corners!)
            if (profile.ledEnabled) {
                val glowW = (18f * animZoom.coerceAtMost(2.0f))
                drawLine3D(cam, Vec3(-halfW + 0.05f, ceilY - 0.08f, backZ + 0.04f), Vec3(halfW - 0.05f, ceilY - 0.08f, backZ + 0.04f), ledColor.copy(alpha = 0.28f), glowW * 1.8f)
                drawLine3D(cam, Vec3(-halfW + 0.05f, ceilY - 0.08f, backZ + 0.04f), Vec3(halfW - 0.05f, ceilY - 0.08f, backZ + 0.04f), ledColor.copy(alpha = 0.85f), 4.5f)
                drawLine3D(cam, Vec3(-halfW + 0.04f, ceilY - 0.08f, frontZ), Vec3(-halfW + 0.04f, ceilY - 0.08f, backZ + 0.04f), ledColor.copy(alpha = 0.55f), 3.8f)
                drawLine3D(cam, Vec3(halfW - 0.04f, ceilY - 0.08f, backZ + 0.04f), Vec3(halfW - 0.04f, ceilY - 0.08f, frontZ), ledColor.copy(alpha = 0.55f), 3.8f)
            }

            // Ceiling ambient light pool
            if (profile.ceilingLightEnabled) {
                cam.projectOrNull(Vec3(0f, ceilY - 0.05f, -0.4f))?.let { lc ->
                    val r = (size.minDimension * 0.55f).coerceAtLeast(100f)
                    val tint = if (lighting == LightingPreference.NEON) ledColor.copy(alpha = 0.20f) else Color(0x40FFECC2)
                    drawCircle(
                        brush = Brush.radialGradient(listOf(tint, Color.Transparent), lc, r),
                        center = lc,
                        radius = r
                    )
                }
            }

            // 7. HEXAGONAL RGB WALL PANELS (on upper left of back wall)
            if (hasHexLeds) {
                val hexPositions = listOf(
                    Vec3(-2.35f, 2.38f, backZ + 0.03f),
                    Vec3(-2.05f, 2.58f, backZ + 0.03f),
                    Vec3(-2.05f, 2.18f, backZ + 0.03f),
                    Vec3(-1.75f, 2.38f, backZ + 0.03f),
                    Vec3(-2.35f, 1.98f, backZ + 0.03f)
                )
                val pulse = 0.72f + 0.22f * sin(animPhase * 1.6f)
                hexPositions.forEachIndexed { idx, hp ->
                    val pc = cam.projectOrNull(hp) ?: return@forEachIndexed
                    val r = (cam.focalPx * 0.058f).coerceIn(8f, 95f)
                    val hueShift = if (idx % 2 == 0) ledColor else lerp(ledColor, Color(0xFFFF4D9D), 0.35f)
                    drawCircle(hueShift.copy(alpha = 0.22f * pulse), r * 1.75f, pc)
                    drawHexagon(pc, r, hueShift.copy(alpha = 0.85f * pulse))
                }
            }

            // 8. PINBOARD (Center-left of back wall right above desk!)
            val pbZ = backZ + 0.04f
            val pbX0 = -1.35f; val pbX1 = 0.92f; val pbY0 = 1.48f; val pbY1 = 2.66f
            val boardColor = when (pinboardBg) {
                PinboardBackground.CORK -> Color(0xFFC49260)
                PinboardBackground.LINEN -> Color(0xFFE5DFD3)
                PinboardBackground.GRID_WHITE -> Color(0xFFF6F7F8)
                PinboardBackground.SLATE_DARK -> Color(0xFF232934)
                PinboardBackground.SAGE_FELT -> Color(0xFF6B8574)
            }
            drawQuad(cam, Vec3(pbX0 - 0.06f, pbY0 - 0.06f, pbZ - 0.01f), Vec3(pbX1 + 0.06f, pbY0 - 0.06f, pbZ - 0.01f), Vec3(pbX1 + 0.06f, pbY1 + 0.06f, pbZ - 0.01f), Vec3(pbX0 - 0.06f, pbY1 + 0.06f, pbZ - 0.01f), lit(Color(0xFF3E352D)))
            val pbBounds = drawQuad(cam, Vec3(pbX0, pbY0, pbZ), Vec3(pbX1, pbY0, pbZ), Vec3(pbX1, pbY1, pbZ), Vec3(pbX0, pbY1, pbZ), lit(boardColor), stroke = if (isGaming) ledColor.copy(alpha = 0.45f) else null, strokeWidth = 2f)
            recordHit(RoomObject.PINBOARD, pbBounds)

            // Real pinned paper notes rendered directly on the wall pinboard!
            pinnedNotes.take(8).forEach { note ->
                val nx = pbX0 + 0.12f + (note.pinX.toFloat().coerceIn(0f, 1f) * (pbX1 - pbX0 - 0.46f))
                val ny = pbY1 - 0.10f - (note.pinY.toFloat().coerceIn(0f, 1f) * (pbY1 - pbY0 - 0.44f))
                val nw = (0.32f * note.pinScale.toFloat()).coerceIn(0.22f, 0.46f)
                val nh = (0.38f * note.pinScale.toFloat()).coerceIn(0.24f, 0.50f)
                val nColor = parseHexColor(note.paperColorHex, Color(0xFFFFF3A8))
                val noteRect = drawQuad(
                    cam,
                    Vec3(nx, ny - nh, pbZ + 0.02f),
                    Vec3(nx + nw, ny - nh, pbZ + 0.02f),
                    Vec3(nx + nw, ny, pbZ + 0.02f),
                    Vec3(nx, ny, pbZ + 0.02f),
                    fill = nColor,
                    stroke = Color.Black.copy(alpha = 0.2f),
                    strokeWidth = 1f
                )
                if (noteRect != null) {
                    // Fake miniature ruled text lines so notes look ultra tactile up close!
                    val lineCol = Color.Black.copy(alpha = 0.26f)
                    for (ln in 0..2) {
                        val ly = ny - 0.12f - ln * 0.08f
                        if (ly > ny - nh + 0.05f) {
                            drawLine3D(cam, Vec3(nx + 0.04f, ly, pbZ + 0.025f), Vec3(nx + nw - 0.05f, ly, pbZ + 0.025f), lineCol, (1.4f * animZoom).coerceIn(1f, 3.5f))
                        }
                    }
                    cam.projectOrNull(Vec3(nx + nw * 0.5f, ny - 0.03f, pbZ + 0.03f))?.let { pin ->
                        drawCircle(parseHexColor(note.pinColorHex, Color(0xFFC25E3E)), (4f * animZoom).coerceIn(3f, 11f), pin)
                    }
                }
            }

            // 9. FRAMED WALL POSTER (Right side of back wall: Gaming HUD / Anime Sky / Custom photo!)
            val px0 = 1.24f; val px1 = 2.48f; val py0 = 1.38f; val py1 = 2.86f
            drawQuad(cam, Vec3(px0 - 0.06f, py0 - 0.06f, pbZ - 0.01f), Vec3(px1 + 0.06f, py0 - 0.06f, pbZ - 0.01f), Vec3(px1 + 0.06f, py1 + 0.06f, pbZ - 0.01f), Vec3(px0 - 0.06f, py1 + 0.06f, pbZ - 0.01f), lit(Color(0xFF1A1E26)), stroke = if (isGaming) ledColor.copy(alpha = 0.65f) else Color.Black.copy(alpha = 0.3f), strokeWidth = 2.2f)
            val pTL = cam.projectOrNull(Vec3(px0, py1, pbZ + 0.01f))
            val pBR = cam.projectOrNull(Vec3(px1, py0, pbZ + 0.01f))
            if (pTL != null && pBR != null && posterImageBitmap != null) {
                val pRect = Rect(minOf(pTL.x, pBR.x), minOf(pTL.y, pBR.y), maxOf(pTL.x, pBR.x), maxOf(pTL.y, pBR.y))
                if (pRect.width > 8f && pRect.height > 8f && cam.isVisible(pRect)) {
                    drawImage(
                        image = posterImageBitmap,
                        dstOffset = IntOffset(pRect.left.toInt(), pRect.top.toInt()),
                        dstSize = IntSize(pRect.width.toInt().coerceAtLeast(1), pRect.height.toInt().coerceAtLeast(1))
                    )
                    recordHit(RoomObject.POSTER, pRect)
                }
            }

            // 10. LIVE ANALOG WALL CLOCK (Above Pinboard)
            val clockPos = cam.projectOrNull(Vec3(-0.22f, 3.04f, pbZ + 0.02f))
            if (clockPos != null) {
                val clockR = (cam.focalPx * 0.068f).coerceIn(14f, 110f)
                drawCircle(if (isGaming) ledColor.copy(alpha = 0.45f) else Color(0xFF3E362E), radius = clockR + 3.5f, center = clockPos)
                drawCircle(if (isGaming) Color(0xFF141824) else Color(0xFFFCF9F3), radius = clockR, center = clockPos)
                val tickCol = if (isGaming) ledColor.copy(alpha = 0.75f) else Color(0xFF3E362E)
                for (h in 0 until 12) {
                    val a = (h * 30.0 - 90.0) * PI / 180.0
                    drawLine(
                        tickCol,
                        Offset(clockPos.x + cos(a).toFloat() * clockR * 0.76f, clockPos.y + sin(a).toFloat() * clockR * 0.76f),
                        Offset(clockPos.x + cos(a).toFloat() * clockR * 0.92f, clockPos.y + sin(a).toFloat() * clockR * 0.92f),
                        strokeWidth = if (h % 3 == 0) 2.8f else 1.3f
                    )
                }
                val hrA = ((currentHour * 30f) - 90f) * PI / 180.0
                val minA = ((currentMinute * 6f) - 90f) * PI / 180.0
                drawLine(if (isGaming) Color.White else Color(0xFF232624), clockPos, Offset(clockPos.x + cos(hrA).toFloat() * clockR * 0.50f, clockPos.y + sin(hrA).toFloat() * clockR * 0.50f), 3.2f, StrokeCap.Round)
                drawLine(if (isGaming) ledColor else Color(0xFFC25E3E), clockPos, Offset(clockPos.x + cos(minA).toFloat() * clockR * 0.74f, clockPos.y + sin(minA).toFloat() * clockR * 0.74f), 2.2f, StrokeCap.Round)
                recordHit(RoomObject.WALL_CLOCK, Rect(clockPos.x - clockR - 14f, clockPos.y - clockR - 14f, clockPos.x + clockR + 14f, clockPos.y + clockR + 14f))
            }

            // 11. MINI TASK HUD BOARD (Lower left under Hex LEDs)
            val tbBounds = drawQuad(cam, Vec3(-2.60f, 1.05f, pbZ), Vec3(-1.58f, 1.05f, pbZ), Vec3(-1.58f, 1.72f, pbZ), Vec3(-2.60f, 1.72f, pbZ), fill = if (isGaming) Color(0xFF101925) else lit(Color(0xFF2B3A33)), stroke = if (isGaming) ledColor.copy(alpha = 0.7f) else Color(0xFF7B634B), strokeWidth = 2.6f)
            recordHit(RoomObject.TASK_BOARD, tbBounds)
            val rows = pendingTaskCount.coerceIn(1, 4)
            for (r in 0 until rows) {
                val ty = 1.56f - r * 0.13f
                drawLine3D(cam, Vec3(-2.48f, ty, pbZ + 0.01f), Vec3(-1.74f, ty, pbZ + 0.01f), if (isGaming) ledColor.copy(alpha = 0.85f) else Color(0xFFE9F2EC), (3f * animZoom.coerceAtMost(2.2f)))
            }

            // 12. CALENDAR (Under poster)
            val calBounds = drawQuad(cam, Vec3(1.52f, 0.90f, pbZ), Vec3(2.18f, 0.90f, pbZ), Vec3(2.18f, 1.30f, pbZ), Vec3(1.52f, 1.30f, pbZ), fill = Color(0xFFFCFBF8))
            drawQuad(cam, Vec3(1.52f, 1.16f, pbZ + 0.01f), Vec3(2.18f, 1.16f, pbZ + 0.01f), Vec3(2.18f, 1.30f, pbZ + 0.01f), Vec3(1.52f, 1.30f, pbZ + 0.01f), fill = if (isGaming) ledColor else Color(0xFFC25E3E))
            recordHit(RoomObject.CALENDAR, calBounds)

            // 13. POTTED PLANT (Left corner beside window)
            val plScale = profile.plantScale.toFloat().coerceIn(0.75f, 1.30f)
            val plX = -2.55f + profile.plantOffsetX.toFloat().coerceIn(-0.6f, 0.9f)
            val plZ = -0.30f + profile.plantOffsetZ.toFloat().coerceIn(-0.8f, 1.0f)
            val potB = drawQuad(cam, Vec3(plX - 0.22f * plScale, 0f, plZ), Vec3(plX + 0.22f * plScale, 0f, plZ), Vec3(plX + 0.26f * plScale, 0.44f * plScale, plZ), Vec3(plX - 0.26f * plScale, 0.44f * plScale, plZ), fill = lit(Color(0xFFBC6F50)))
            val leafB = drawQuad(cam, Vec3(plX - 0.36f * plScale, 0.44f * plScale, plZ), Vec3(plX + 0.36f * plScale, 0.44f * plScale, plZ), Vec3(plX + 0.20f * plScale, 1.18f * plScale, plZ), Vec3(plX - 0.20f * plScale, 1.18f * plScale, plZ), fill = lit(Color(0xFF3E6F49)))
            recordHit(RoomObject.PLANT, unionBounds(potB, leafB))

            // 14. MAIN STUDY / GAMING DESK RIGHT IN FRONT OF YOUR CHAIR!
            val dOffX = profile.deskOffsetX.toFloat().coerceIn(-0.8f, 0.8f)
            val dOffZ = profile.deskOffsetZ.toFloat().coerceIn(-0.5f, 0.5f)
            val dScale = profile.deskScale.toFloat().coerceIn(0.85f, 1.2f)
            val dTopY = if (deskStyle == DeskStyle.STANDING) 0.96f else 0.84f
            val dx0 = (-1.62f * dScale) + dOffX
            val dx1 = (1.62f * dScale) + dOffX
            val dzBack = -1.60f + dOffZ
            val dzFront = 0.05f + dOffZ
            val deskColor = when (deskStyle) {
                DeskStyle.OAK_MODERN -> Color(0xFFB3865A)
                DeskStyle.STANDING -> Color(0xFF333840)
                DeskStyle.GAMING -> Color(0xFF191D26)
                DeskStyle.DRAFTING -> Color(0xFFCBB08C)
                DeskStyle.VINTAGE -> Color(0xFF6B442D)
            }

            // Desk legs & modesty panel
            drawQuad(cam, Vec3(dx0 + 0.08f, 0f, dzFront - 0.12f), Vec3(dx0 + 0.22f, 0f, dzFront - 0.12f), Vec3(dx0 + 0.22f, dTopY - 0.08f, dzFront - 0.12f), Vec3(dx0 + 0.08f, dTopY - 0.08f, dzFront - 0.12f), lit(Color(0xFF1F2329)))
            drawQuad(cam, Vec3(dx1 - 0.22f, 0f, dzFront - 0.12f), Vec3(dx1 - 0.08f, 0f, dzFront - 0.12f), Vec3(dx1 - 0.08f, dTopY - 0.08f, dzFront - 0.12f), Vec3(dx1 - 0.22f, dTopY - 0.08f, dzFront - 0.12f), lit(Color(0xFF1F2329)))
            // Under-desk RGB neon glow bar
            if (profile.ledEnabled && isGaming) {
                drawLine3D(cam, Vec3(dx0 + 0.12f, dTopY - 0.12f, dzFront), Vec3(dx1 - 0.12f, dTopY - 0.12f, dzFront), ledColor.copy(alpha = 0.35f), 20f * animZoom.coerceAtMost(2f))
                drawLine3D(cam, Vec3(dx0 + 0.12f, dTopY - 0.12f, dzFront), Vec3(dx1 - 0.12f, dTopY - 0.12f, dzFront), ledColor, 4f)
            }
            // Tabletop surface
            val deskTop = drawQuad(cam, Vec3(dx0, dTopY, dzBack), Vec3(dx1, dTopY, dzBack), Vec3(dx1, dTopY, dzFront), Vec3(dx0, dTopY, dzFront), fill = lit(deskColor), stroke = Color.Black.copy(alpha = 0.28f), strokeWidth = 2f)
            val deskEdge = drawQuad(cam, Vec3(dx0, dTopY - 0.08f, dzFront), Vec3(dx1, dTopY - 0.08f, dzFront), Vec3(dx1, dTopY, dzFront), Vec3(dx0, dTopY, dzFront), fill = lit(lerp(deskColor, Color.Black, 0.25f)))
            recordHit(RoomObject.DESK, unionBounds(deskTop, deskEdge))

            // XL Desk Mat
            drawQuad(
                cam,
                Vec3(dOffX - 0.88f, dTopY + 0.005f, dzBack + 0.56f),
                Vec3(dOffX + 0.88f, dTopY + 0.005f, dzBack + 0.56f),
                Vec3(dOffX + 0.88f, dTopY + 0.005f, dzFront - 0.16f),
                Vec3(dOffX - 0.88f, dTopY + 0.005f, dzFront - 0.16f),
                fill = Color(0xFF14171F),
                stroke = if (isGaming && profile.ledEnabled) ledColor.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.12f),
                strokeWidth = 2f
            )

            // Monitors / Laptop on the desk
            val monZ = dzBack + 0.28f
            if (hasDualMonitors) {
                // Main Center Gaming Monitor
                drawMonitor(cam, dOffX - 0.62f, dOffX + 0.28f, dTopY + 0.14f, dTopY + 0.68f, monZ, ledColor, isGaming = isGaming, isSecondary = false)
                // Side Vertical/Tilted Companion Monitor
                drawMonitor(cam, dOffX + 0.34f, dOffX + 0.88f, dTopY + 0.14f, dTopY + 0.64f, monZ + 0.06f, ledColor, isGaming = isGaming, isSecondary = true)
            } else {
                // Studio Widescreen Monitor / Laptop
                drawMonitor(cam, dOffX - 0.52f, dOffX + 0.52f, dTopY + 0.12f, dTopY + 0.64f, monZ, ledColor, isGaming = false, isSecondary = false)
            }

            // Mechanical RGB Keyboard + Gaming Mouse
            val kbZ0 = dzBack + 0.72f
            val kbZ1 = dzBack + 1.04f
            drawQuad(cam, Vec3(dOffX - 0.44f, dTopY + 0.015f, kbZ0), Vec3(dOffX + 0.22f, dTopY + 0.015f, kbZ0), Vec3(dOffX + 0.22f, dTopY + 0.015f, kbZ1), Vec3(dOffX - 0.44f, dTopY + 0.015f, kbZ1), fill = Color(0xFF1F2430), stroke = if (isGaming) ledColor else Color.White.copy(alpha = 0.25f), strokeWidth = 1.8f)
            // Tiny keycap rows
            for (r in 0..3) {
                val kz = kbZ0 + 0.06f + r * 0.06f
                drawLine3D(cam, Vec3(dOffX - 0.38f, dTopY + 0.02f, kz), Vec3(dOffX + 0.16f, dTopY + 0.02f, kz), if (isGaming) lerp(ledColor, Color.White, 0.35f).copy(alpha = 0.75f) else Color.White.copy(alpha = 0.5f), (2f * animZoom).coerceIn(1.5f, 5f))
            }
            // Mouse
            cam.projectOrNull(Vec3(dOffX + 0.48f, dTopY + 0.02f, dzBack + 0.88f))?.let { mp ->
                val mr = (cam.focalPx * 0.024f).coerceIn(4f, 34f)
                drawRoundRect(Color(0xFF212633), Offset(mp.x - mr * 0.75f, mp.y - mr), Size(mr * 1.5f, mr * 2f), CornerRadius(mr * 0.6f))
                if (isGaming) drawCircle(ledColor, mr * 0.24f, Offset(mp.x, mp.y + mr * 0.2f))
            }

            // Torn Notebook sitting on left side of desk
            drawQuad(cam, Vec3(dx0 + 0.18f, dTopY + 0.01f, dzBack + 0.72f), Vec3(dx0 + 0.60f, dTopY + 0.01f, dzBack + 0.72f), Vec3(dx0 + 0.62f, dTopY + 0.01f, dzFront - 0.20f), Vec3(dx0 + 0.20f, dTopY + 0.01f, dzFront - 0.20f), fill = Color(0xFFFFF3C4), stroke = Color.Black.copy(alpha = 0.22f))

            // Glowing RGB PC Tower on right side of desk!
            if (hasPcTower) {
                val pcX0 = dx1 - 0.44f; val pcX1 = dx1 - 0.06f
                drawQuad(cam, Vec3(pcX0, dTopY, dzBack + 0.18f), Vec3(pcX1, dTopY, dzBack + 0.18f), Vec3(pcX1, dTopY + 0.66f, dzBack + 0.18f), Vec3(pcX0, dTopY + 0.66f, dzBack + 0.18f), fill = Color(0xFF141822), stroke = ledColor.copy(alpha = 0.85f), strokeWidth = 2f)
                drawQuad(cam, Vec3(pcX0, dTopY, dzBack + 0.18f), Vec3(pcX0, dTopY, dzBack + 0.78f), Vec3(pcX0, dTopY + 0.66f, dzBack + 0.78f), Vec3(pcX0, dTopY + 0.66f, dzBack + 0.18f), fill = Color(0xFF191F2E), stroke = ledColor.copy(alpha = 0.55f), strokeWidth = 1.6f)
                // Spinning glowing RGB fans visible through tempered glass!
                for (fi in 0..2) {
                    cam.projectOrNull(Vec3(pcX0 + 0.18f, dTopY + 0.14f + fi * 0.19f, dzBack + 0.18f))?.let { fc ->
                        val fr = (cam.focalPx * 0.022f).coerceIn(4f, 36f)
                        drawCircle(ledColor.copy(alpha = 0.25f), fr * 1.45f, fc)
                        drawCircle(ledColor, fr, fc, style = Stroke(width = 2.4f))
                        drawCircle(Color.White.copy(alpha = 0.7f), fr * 0.28f, fc)
                    }
                }
            }

            // Desk lamp on left corner (when not crowded)
            cam.projectOrNull(Vec3(dx0 + 0.34f, dTopY + 0.52f, dzBack + 0.26f))?.let { lTop ->
                val lr = (cam.focalPx * 0.12f).coerceIn(22f, 180f)
                drawCircle(Brush.radialGradient(listOf((if (isGaming) ledColor else Color(0xFFFFD98A)).copy(alpha = 0.34f), Color.Transparent), lTop, lr), lr, lTop)
                drawLine3D(cam, Vec3(dx0 + 0.24f, dTopY, dzBack + 0.24f), Vec3(dx0 + 0.34f, dTopY + 0.52f, dzBack + 0.26f), Color(0xFF3E3833), 5f)
                drawCircle(if (isGaming) ledColor else Color(0xFFFFD275), (lr * 0.16f).coerceIn(5f, 22f), lTop)
            }

            // 15. SIDE DRAWER CABINET (Tucked to the right under desk)
            val drB = drawQuad(cam, Vec3(dx1 + 0.08f, 0f, -1.25f), Vec3(dx1 + 0.72f, 0f, -1.25f), Vec3(dx1 + 0.72f, 0.70f, -1.25f), Vec3(dx1 + 0.08f, 0.70f, -1.25f), fill = lit(lerp(deskColor, Color(0xFF282D36), 0.35f)), stroke = Color.Black.copy(alpha = 0.22f))
            drawLine3D(cam, Vec3(dx1 + 0.24f, 0.50f, -1.23f), Vec3(dx1 + 0.56f, 0.50f, -1.23f), ledColor.copy(alpha = 0.5f), 3f)
            drawLine3D(cam, Vec3(dx1 + 0.24f, 0.26f, -1.23f), Vec3(dx1 + 0.56f, 0.26f, -1.23f), ledColor.copy(alpha = 0.5f), 3f)
            recordHit(RoomObject.DRAWER, drB)

            // 16. TRASH BIN (Right foreground corner)
            val trB = drawQuad(cam, Vec3(2.28f, 0f, -0.35f), Vec3(2.74f, 0f, -0.35f), Vec3(2.70f, 0.46f, -0.35f), Vec3(2.32f, 0.46f, -0.35f), fill = lit(Color(0xFF474E52)))
            recordHit(RoomObject.TRASH_BIN, trB)

            // 17. SUBTLE SEATED-IN-CHAIR ARMREST OVERLAY (Makes it feel like you're sitting in the chair!)
            val chairColor = when (chairStyle) {
                ChairStyle.ERGONOMIC_CREAM -> Color(0xFF3A3632)
                ChairStyle.GAMING_PRO -> Color(0xFF141822)
                ChairStyle.LEATHER_EXEC -> Color(0xFF3B281E)
                ChairStyle.SCANDI_WOOD -> Color(0xFF6B533E)
            }
            drawSeatedChairOverlay(chairColor = chairColor, ledColor = ledColor, isGaming = isGaming, zoom = animZoom)

            // Move-mode highlight outline
            if (isMoveMode && selectedMoveObject != null) {
                hitBoxes[selectedMoveObject]?.let { rect ->
                    drawRect(color = ledColor, topLeft = rect.topLeft, size = rect.size, style = Stroke(width = 4f))
                }
            }
        }
    }
}

private fun DrawScope.drawMonitor(
    cam: FirstPersonCamera,
    x0: Float,
    x1: Float,
    y0: Float,
    y1: Float,
    z: Float,
    accent: Color,
    isGaming: Boolean,
    isSecondary: Boolean
) {
    // Monitor stand
    val midX = (x0 + x1) * 0.5f
    drawLine3D(cam, Vec3(midX, y0 - 0.14f, z - 0.02f), Vec3(midX, y0, z - 0.02f), Color(0xFF232730), 6f)
    // Screen bezel
    val screenBg = if (isGaming) Color(0xFF0A1220) else Color(0xFF1B2430)
    val rect = drawQuad(cam, Vec3(x0, y0, z), Vec3(x1, y0, z), Vec3(x1, y1, z), Vec3(x0, y1, z), fill = screenBg, stroke = if (isGaming) accent.copy(alpha = 0.85f) else Color(0xFF454C56), strokeWidth = 3f) ?: return
    val center = rect.center
    if (isGaming && !isSecondary) {
        // Crosshair HUD & radar glow
        val r = (rect.height * 0.22f).coerceAtLeast(6f)
        drawCircle(accent.copy(alpha = 0.22f), r * 1.4f, center)
        drawCircle(accent, r, center, style = Stroke(2f))
        drawLine(accent, Offset(center.x - r * 1.4f, center.y), Offset(center.x + r * 1.4f, center.y), 1.6f)
        drawLine(accent, Offset(center.x, center.y - r * 1.4f), Offset(center.x, center.y + r * 1.4f), 1.6f)
        // Health / ammo bars
        drawLine(Color(0xFF39FF88), Offset(rect.left + rect.width * 0.08f, rect.bottom - rect.height * 0.15f), Offset(rect.left + rect.width * 0.36f, rect.bottom - rect.height * 0.15f), 3.5f)
        drawLine(accent, Offset(rect.right - rect.width * 0.30f, rect.bottom - rect.height * 0.15f), Offset(rect.right - rect.width * 0.08f, rect.bottom - rect.height * 0.15f), 3.5f)
    } else if (isSecondary) {
        // Live mini-map / Discord / chat lines
        for (i in 0..4) {
            val ly = rect.top + rect.height * (0.20f + i * 0.15f)
            drawLine(accent.copy(alpha = 0.6f), Offset(rect.left + rect.width * 0.14f, ly), Offset(rect.right - rect.width * (if (i % 2 == 0) 0.18f else 0.34f), ly), 2.5f)
        }
    } else {
        // Clean study / creative screen lines
        drawLine(Color(0xFF7DD3FC), Offset(rect.left + rect.width * 0.1f, rect.top + rect.height * 0.28f), Offset(rect.right - rect.width * 0.25f, rect.top + rect.height * 0.28f), 3f)
        drawLine(Color(0xFFCBD5E1), Offset(rect.left + rect.width * 0.1f, rect.top + rect.height * 0.46f), Offset(rect.right - rect.width * 0.18f, rect.top + rect.height * 0.46f), 2.2f)
        drawLine(Color(0xFFCBD5E1), Offset(rect.left + rect.width * 0.1f, rect.top + rect.height * 0.62f), Offset(rect.right - rect.width * 0.35f, rect.top + rect.height * 0.62f), 2.2f)
    }
}

private fun DrawScope.drawLeftWindow(
    cam: FirstPersonCamera,
    wallX: Float,
    lighting: LightingPreference,
    curtainStyle: CurtainStyle,
    ledColor: Color,
    hasRain: Boolean,
    animPhase: Float,
    recordHit: (RoomObject, Rect?) -> Unit
) {
    val wx = wallX + 0.03f
    val z0 = -1.65f; val z1 = 0.72f; val y0 = 1.05f; val y1 = 2.82f
    val skyColor = when (lighting) {
        LightingPreference.DAYLIGHT -> Color(0xFF7EC2F2)
        LightingPreference.GOLDEN_HOUR -> Color(0xFFF29F67)
        LightingPreference.WARM -> Color(0xFF1E2944)
        LightingPreference.NEON -> Color(0xFF0E1630)
        LightingPreference.DIM -> Color(0xFF111827)
    }
    val winBounds = drawQuad(cam, Vec3(wx, y0, z1), Vec3(wx, y0, z0), Vec3(wx, y1, z0), Vec3(wx, y1, z1), fill = skyColor, stroke = Color(0xFF282E38), strokeWidth = 5f)
    recordHit(RoomObject.WINDOW, winBounds)

    if (winBounds != null) {
        // City skyline glow / stars at night
        if (lighting == LightingPreference.NEON || lighting == LightingPreference.WARM || lighting == LightingPreference.DIM) {
            for (s in 0..7) {
                val sz = z0 + 0.25f + s * 0.28f
                val sy = 1.95f + ((s * 37) % 10) * 0.07f
                cam.projectOrNull(Vec3(wx + 0.01f, sy, sz))?.let { sp ->
                    drawCircle(Color.White.copy(alpha = 0.55f), 2.5f, sp)
                }
            }
            // Distant glowing city skyline towers
            for (b in 0..5) {
                val bz0 = z0 + 0.08f + b * 0.38f
                val bh = 1.25f + ((b * 53) % 5) * 0.14f
                drawQuad(cam, Vec3(wx + 0.01f, y0 + 0.02f, bz0 + 0.30f), Vec3(wx + 0.01f, y0 + 0.02f, bz0), Vec3(wx + 0.01f, bh, bz0), Vec3(wx + 0.01f, bh, bz0 + 0.30f), fill = Color(0xFF0A0F1F))
                cam.projectOrNull(Vec3(wx + 0.02f, bh - 0.12f, bz0 + 0.15f))?.let { wp ->
                    drawCircle(if (lighting == LightingPreference.NEON) ledColor.copy(alpha = 0.7f) else Color(0xFFFFD885).copy(alpha = 0.7f), 3f, wp)
                }
            }
        }
        // Rain streaks if rainy ambiance chosen!
        if (hasRain) {
            for (r in 0..10) {
                val rz = z0 + 0.15f + r * 0.21f
                val ryStart = y1 - ((animPhase * 0.8f + r * 0.37f) % 1.45f)
                drawLine3D(cam, Vec3(wx + 0.02f, ryStart, rz), Vec3(wx + 0.02f, (ryStart - 0.28f).coerceAtLeast(y0), rz - 0.04f), Color(0x88B8E6FF), 1.8f)
            }
        }
    }

    // Mullions
    drawLine3D(cam, Vec3(wx + 0.02f, (y0 + y1) * 0.5f, z0), Vec3(wx + 0.02f, (y0 + y1) * 0.5f, z1), Color(0xFF282E38), 4.5f)
    drawLine3D(cam, Vec3(wx + 0.02f, y0, (z0 + z1) * 0.5f), Vec3(wx + 0.02f, y1, (z0 + z1) * 0.5f), Color(0xFF282E38), 4.5f)

    // Curtains
    val curtainCol = when (curtainStyle) {
        CurtainStyle.SHEER_LINEN -> Color(0xBBF4EFE6)
        CurtainStyle.SAGE_VELVET -> Color(0xEE597260)
        CurtainStyle.BLACKOUT -> Color(0xF51A1E26)
        CurtainStyle.BLINDS -> Color(0xCCCFCCC6)
    }
    drawQuad(cam, Vec3(wx + 0.06f, 0.35f, z0 + 0.32f), Vec3(wx + 0.06f, 0.35f, z0 - 0.22f), Vec3(wx + 0.06f, 2.95f, z0 - 0.22f), Vec3(wx + 0.06f, 2.95f, z0 + 0.32f), curtainCol)
    drawQuad(cam, Vec3(wx + 0.06f, 0.35f, z1 + 0.22f), Vec3(wx + 0.06f, 0.35f, z1 - 0.32f), Vec3(wx + 0.06f, 2.95f, z1 - 0.32f), Vec3(wx + 0.06f, 2.95f, z1 + 0.22f), curtainCol)
}

private fun DrawScope.drawHexagon(center: Offset, radius: Float, color: Color) {
    val path = androidx.compose.ui.graphics.Path()
    for (i in 0..5) {
        val a = (i * 60.0 - 30.0) * PI / 180.0
        val pt = Offset(center.x + cos(a).toFloat() * radius, center.y + sin(a).toFloat() * radius)
        if (i == 0) path.moveTo(pt.x, pt.y) else path.lineTo(pt.x, pt.y)
    }
    path.close()
    drawPath(path, color.copy(alpha = 0.25f))
    drawPath(path, color, style = Stroke(width = 3.2f))
}

private fun DrawScope.drawBackWallTexture(
    cam: FirstPersonCamera,
    texture: WallTexture,
    x0: Float,
    x1: Float,
    h: Float,
    z: Float
) {
    when (texture) {
        WallTexture.WOOD_PANEL -> {
            val c = Color.White.copy(alpha = 0.05f)
            var x = x0 + 0.45f
            while (x < x1) {
                drawLine3D(cam, Vec3(x, 0.15f, z + 0.01f), Vec3(x, h, z + 0.01f), c, 1.5f)
                x += 0.45f
            }
        }
        WallTexture.BRICK -> {
            val c = Color.White.copy(alpha = 0.05f)
            var y = 0.45f
            while (y < h) {
                drawLine3D(cam, Vec3(x0, y, z + 0.01f), Vec3(x1, y, z + 0.01f), c, 1.2f)
                y += 0.36f
            }
        }
        WallTexture.CONCRETE -> {
            val c = Color.White.copy(alpha = 0.05f)
            drawLine3D(cam, Vec3(x0, h * 0.5f, z + 0.01f), Vec3(x1, h * 0.5f, z + 0.01f), c, 1.4f)
            drawLine3D(cam, Vec3(0f, 0.15f, z + 0.01f), Vec3(0f, h, z + 0.01f), c, 1.4f)
        }
        else -> Unit
    }
}
