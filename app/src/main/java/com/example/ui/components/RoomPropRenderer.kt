package com.example.ui.components

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import com.example.data.BookshelfStyle
import com.example.data.GearWallMode
import com.example.data.UserProfile
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

internal data class Vec3(val x: Float, val y: Float, val z: Float)

internal class FirstPersonCamera(
    val yawDeg: Float,
    val pitchDeg: Float,
    val zoom: Float,
    val width: Float,
    val height: Float
) {
    // Seated inside the chair, looking toward -Z (desk + pinboard)
    private val eye = Vec3(0f, 1.56f, 2.10f)
    private val yawRad = (yawDeg * PI / 180.0).toFloat()
    private val pitchRad = (pitchDeg * PI / 180.0).toFloat()
    private val cosY = cos(yawRad)
    private val sinY = sin(yawRad)
    private val cosP = cos(pitchRad)
    private val sinP = sin(pitchRad)

    // Wide cinematic focal length scaled smoothly by user zoom (0.85x to 4.5x!)
    val focalPx: Float = max(width, height) * 0.56f * zoom
    val cx: Float = width * 0.5f
    val cy: Float = height * 0.50f
    private val nearZ = 0.25f

    /**
     * Converts world point to camera space where +Z is FORWARD into the screen,
     * +X is RIGHT, +Y is UP.
     */
    fun toCam(p: Vec3): Vec3 {
        val dx = p.x - eye.x
        val dy = p.y - eye.y
        val dz = -(p.z - eye.z) // negate so -Z world is +Z forward

        // Rotate by yaw (+yaw turns head RIGHT)
        val rx = dx * cosY - dz * sinY
        val rz = dx * sinY + dz * cosY

        // Rotate by pitch (+pitch looks UP)
        val ry = dy * cosP - rz * sinP
        val cz = dy * sinP + rz * cosP
        return Vec3(rx, ry, cz)
    }

    fun projectOrNull(p: Vec3): Offset? {
        val c = toCam(p)
        if (c.z <= nearZ) return null
        return Offset(
            cx + (c.x / c.z) * focalPx,
            cy - (c.y / c.z) * focalPx
        )
    }

    fun projectClamped(p: Vec3): Offset {
        val c = toCam(p)
        val safeZ = c.z.coerceAtLeast(nearZ)
        return Offset(
            cx + (c.x / safeZ) * focalPx,
            cy - (c.y / safeZ) * focalPx
        )
    }

    /**
     * Clips a 3D polygon against the near plane (z >= nearZ) and returns screen path + bounds.
     */
    fun buildClippedPath(pts: List<Vec3>): Pair<Path, Rect>? {
        val camPts = pts.map { toCam(it) }
        val clipped = mutableListOf<Vec3>()
        val n = camPts.size
        for (i in 0 until n) {
            val a = camPts[i]
            val b = camPts[(i + 1) % n]
            val aIn = a.z >= nearZ
            val bIn = b.z >= nearZ
            when {
                aIn && bIn -> clipped.add(b)
                aIn && !bIn -> {
                    val t = (nearZ - a.z) / (b.z - a.z)
                    clipped.add(Vec3(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t, nearZ))
                }
                !aIn && bIn -> {
                    val t = (nearZ - a.z) / (b.z - a.z)
                    clipped.add(Vec3(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t, nearZ))
                    clipped.add(b)
                }
            }
        }
        if (clipped.size < 3) return null
        val screenPts = clipped.map { c ->
            Offset(cx + (c.x / c.z) * focalPx, cy - (c.y / c.z) * focalPx)
        }
        val path = Path().apply {
            moveTo(screenPts[0].x, screenPts[0].y)
            for (i in 1 until screenPts.size) lineTo(screenPts[i].x, screenPts[i].y)
            close()
        }
        var minX = Float.MAX_VALUE
        var minY = Float.MAX_VALUE
        var maxX = -Float.MAX_VALUE
        var maxY = -Float.MAX_VALUE
        for (pt in screenPts) {
            if (pt.x < minX) minX = pt.x
            if (pt.y < minY) minY = pt.y
            if (pt.x > maxX) maxX = pt.x
            if (pt.y > maxY) maxY = pt.y
        }
        return path to Rect(minX, minY, maxX, maxY)
    }

    fun isVisible(rect: Rect): Boolean {
        return rect.right >= 0f && rect.left <= width && rect.bottom >= 0f && rect.top <= height
    }
}

internal fun DrawScope.drawQuad(
    cam: FirstPersonCamera,
    a: Vec3,
    b: Vec3,
    c: Vec3,
    d: Vec3,
    fill: Color,
    stroke: Color? = null,
    strokeWidth: Float = 1.5f
): Rect? {
    val pair = cam.buildClippedPath(listOf(a, b, c, d)) ?: return null
    val (path, bounds) = pair
    if (!cam.isVisible(bounds)) return null
    drawPath(path, fill)
    if (stroke != null) drawPath(path, stroke, style = Stroke(strokeWidth))
    return bounds
}

internal fun DrawScope.drawLine3D(
    cam: FirstPersonCamera,
    a: Vec3,
    b: Vec3,
    color: Color,
    strokeWidth: Float = 2f,
    cap: StrokeCap = StrokeCap.Round
) {
    val ca = cam.toCam(a)
    val cb = cam.toCam(b)
    val nearZ = 0.25f
    if (ca.z < nearZ && cb.z < nearZ) return
    val p0 = if (ca.z < nearZ) {
        val t = (nearZ - ca.z) / (cb.z - ca.z)
        Vec3(ca.x + (cb.x - ca.x) * t, ca.y + (cb.y - ca.y) * t, nearZ)
    } else ca
    val p1 = if (cb.z < nearZ) {
        val t = (nearZ - ca.z) / (cb.z - ca.z)
        Vec3(ca.x + (cb.x - ca.x) * t, ca.y + (cb.y - ca.y) * t, nearZ)
    } else cb
    val s0 = Offset(cam.cx + (p0.x / p0.z) * cam.focalPx, cam.cy - (p0.y / p0.z) * cam.focalPx)
    val s1 = Offset(cam.cx + (p1.x / p1.z) * cam.focalPx, cam.cy - (p1.y / p1.z) * cam.focalPx)
    drawLine(color, s0, s1, strokeWidth = strokeWidth, cap = cap)
}

internal fun unionBounds(prev: Rect?, next: Rect?): Rect? {
    if (next == null) return prev
    if (prev == null) return next
    return Rect(
        min(prev.left, next.left),
        min(prev.top, next.top),
        max(prev.right, next.right),
        max(prev.bottom, next.bottom)
    )
}

/**
 * Draws a right-wall showcase tailored to the user's vibe/hobbies:
 * - GAMING_RACK: Illuminated tactical pegboard with stylized sci-fi FPS blaster props, headset, controller & trophy
 * - ANIME_DISPLAY: Stylized katana rack, collector shelf, manga spines & glowing lantern
 * - CREATIVE_STUDIO: Acoustic guitar mount, vinyl record sleeves & art shelf
 * - BOOKSHELF: Architectural study bookshelf
 */
internal fun DrawScope.drawRightWallLoadout(
    cam: FirstPersonCamera,
    profile: UserProfile,
    wallX: Float,
    ledColor: Color,
    lit: (Color) -> Color,
    recordHit: (RoomObject, Rect?) -> Unit
) {
    val wx = wallX - 0.03f
    val zStart = -1.75f
    val zEnd = 0.85f
    val mode = profile.resolveGearWallMode()

    // Back wall glow halo behind the gear rack / shelf
    if (profile.ledEnabled || mode == GearWallMode.GAMING_RACK) {
        val gCenter = cam.projectOrNull(Vec3(wx - 0.01f, 1.85f, -0.45f))
        if (gCenter != null) {
            val rad = (cam.focalPx * 0.65f).coerceIn(60f, 900f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(ledColor.copy(alpha = 0.28f), Color.Transparent),
                    center = gCenter,
                    radius = rad
                ),
                center = gCenter,
                radius = rad
            )
        }
    }

    when (mode) {
        GearWallMode.GAMING_RACK -> {
            // Illuminated tactical pegboard backing
            val bBounds = drawQuad(
                cam,
                Vec3(wx, 0.88f, zStart),
                Vec3(wx, 0.88f, zEnd),
                Vec3(wx, 2.75f, zEnd),
                Vec3(wx, 2.75f, zStart),
                fill = Color(0xFF141822),
                stroke = ledColor.copy(alpha = 0.72f),
                strokeWidth = 3f
            )
            recordHit(RoomObject.GEAR_WALL, bBounds)

            // Subtle pegboard holes grid
            val dotColor = Color.White.copy(alpha = 0.14f)
            var z = zStart + 0.16f
            while (z < zEnd - 0.08f) {
                var y = 1.04f
                while (y < 2.65f) {
                    cam.projectOrNull(Vec3(wx - 0.01f, y, z))?.let { p ->
                        if (p.x in -20f..size.width + 20f && p.y in -20f..size.height + 20f) {
                            drawCircle(dotColor, radius = (cam.zoom * 1.4f).coerceIn(1.2f, 4.5f), center = p)
                        }
                    }
                    y += 0.22f
                }
                z += 0.22f
            }

            // Neon edge rails top & bottom of pegboard
            drawLine3D(cam, Vec3(wx - 0.02f, 2.75f, zStart), Vec3(wx - 0.02f, 2.75f, zEnd), ledColor.copy(alpha = 0.85f), 4.5f * cam.zoom.coerceAtMost(2.2f))
            drawLine3D(cam, Vec3(wx - 0.02f, 0.88f, zStart), Vec3(wx - 0.02f, 0.88f, zEnd), ledColor.copy(alpha = 0.65f), 3.5f * cam.zoom.coerceAtMost(2.2f))

            // 1. PRIMARY STYLIZED SCI-FI FPS BLASTER (Upper pegboard rail)
            drawStylizedBlasterRifle(cam, wx - 0.05f, yMid = 2.28f, zStart = -1.52f, zEnd = 0.18f, accent = ledColor)

            // 2. SECONDARY TACTICAL SIDEARM BLASTER (Middle left)
            drawStylizedSidearm(cam, wx - 0.05f, yMid = 1.62f, zStart = -1.42f, zEnd = -0.82f, accent = ledColor)

            // 3. PRO GAMING HEADSET on peg hook (Middle center)
            drawWallHeadset(cam, wx - 0.05f, yTop = 1.80f, zCenter = -0.22f, accent = ledColor)

            // 4. ESPORTS CONTROLLER on peg hook (Middle right)
            drawWallController(cam, wx - 0.05f, yCenter = 1.56f, zCenter = 0.42f, accent = ledColor)

            // 5. Lower display shelf with trophy & tactical supply crate
            drawQuad(
                cam,
                Vec3(wx - 0.02f, 1.02f, zStart + 0.08f),
                Vec3(wx - 0.02f, 1.02f, zEnd - 0.08f),
                Vec3(wx - 0.28f, 1.02f, zEnd - 0.08f),
                Vec3(wx - 0.28f, 1.02f, zStart + 0.08f),
                fill = Color(0xFF222836),
                stroke = ledColor.copy(alpha = 0.35f)
            )
            // Collectible armored gear crate
            drawQuad(
                cam,
                Vec3(wx - 0.18f, 1.03f, -1.48f),
                Vec3(wx - 0.18f, 1.03f, -0.78f),
                Vec3(wx - 0.18f, 1.32f, -0.78f),
                Vec3(wx - 0.18f, 1.32f, -1.48f),
                fill = Color(0xFF2B3544),
                stroke = ledColor.copy(alpha = 0.6f),
                strokeWidth = 2f
            )
            drawLine3D(cam, Vec3(wx - 0.19f, 1.18f, -1.42f), Vec3(wx - 0.19f, 1.18f, -0.84f), ledColor, 2.5f)
            // Championship gold cup silhouette
            val trophyBase = cam.projectOrNull(Vec3(wx - 0.16f, 1.08f, 0.38f))
            val trophyTop = cam.projectOrNull(Vec3(wx - 0.16f, 1.34f, 0.38f))
            if (trophyBase != null && trophyTop != null) {
                val h = (trophyBase.y - trophyTop.y).coerceAtLeast(10f)
                drawLine(Color(0xFFE6BE68), trophyBase, Offset(trophyBase.x, trophyBase.y - h * 0.45f), strokeWidth = h * 0.18f, cap = StrokeCap.Round)
                drawCircle(Color(0xFFF5D47C), radius = h * 0.30f, center = Offset(trophyTop.x, trophyTop.y + h * 0.25f))
                drawCircle(Color(0xFFFFF4C2), radius = h * 0.12f, center = Offset(trophyTop.x - h * 0.08f, trophyTop.y + h * 0.16f))
            }
        }

        GearWallMode.ANIME_DISPLAY -> {
            // Back feature board
            val bBounds = drawQuad(
                cam,
                Vec3(wx, 0.85f, zStart),
                Vec3(wx, 0.85f, zEnd),
                Vec3(wx, 2.75f, zEnd),
                Vec3(wx, 2.75f, zStart),
                fill = lit(Color(0xFF252038)),
                stroke = ledColor.copy(alpha = 0.55f),
                strokeWidth = 2.5f
            )
            recordHit(RoomObject.GEAR_WALL, bBounds)

            // Stylized Katana wall display (horizontal decorative blade + hilt + scabbard)
            drawLine3D(cam, Vec3(wx - 0.06f, 2.28f, -1.48f), Vec3(wx - 0.06f, 2.22f, 0.42f), Color(0xFF181920), 10f * cam.zoom.coerceAtMost(2.0f))
            drawLine3D(cam, Vec3(wx - 0.07f, 2.28f, -1.48f), Vec3(wx - 0.07f, 2.23f, -0.05f), Color(0xFFE4ECF7), 3.5f * cam.zoom.coerceAtMost(2.0f))
            drawLine3D(cam, Vec3(wx - 0.07f, 2.23f, -0.05f), Vec3(wx - 0.07f, 2.22f, 0.42f), ledColor, 5f * cam.zoom.coerceAtMost(2.0f))
            // Guard (tsuba)
            drawLine3D(cam, Vec3(wx - 0.08f, 2.34f, -0.06f), Vec3(wx - 0.08f, 2.12f, -0.06f), Color(0xFFE6BE68), 4.5f)

            // Manga shelves
            val mangaColors = listOf(Color(0xFFFF7EC3), Color(0xFF7DD3FC), Color(0xFFFDE047), Color(0xFFA78BFA), Color(0xFFFB7185), Color(0xFF5EEAD4))
            for (tier in 0..1) {
                val ty = 1.05f + tier * 0.55f
                drawQuad(cam, Vec3(wx - 0.02f, ty, zStart + 0.08f), Vec3(wx - 0.02f, ty, zEnd - 0.08f), Vec3(wx - 0.25f, ty, zEnd - 0.08f), Vec3(wx - 0.25f, ty, zStart + 0.08f), fill = Color(0xFFF3EFE8))
                for (b in 0..8) {
                    val bz = zStart + 0.16f + b * 0.24f
                    drawQuad(
                        cam,
                        Vec3(wx - 0.18f, ty + 0.01f, bz),
                        Vec3(wx - 0.18f, ty + 0.01f, bz + 0.17f),
                        Vec3(wx - 0.18f, ty + 0.36f + (b % 2) * 0.05f, bz + 0.17f),
                        Vec3(wx - 0.18f, ty + 0.36f + (b % 2) * 0.05f, bz),
                        fill = mangaColors[(b + tier * 2) % mangaColors.size]
                    )
                }
            }
            // Glowing paper lantern accent
            cam.projectOrNull(Vec3(wx - 0.14f, 2.55f, 0.56f))?.let { lp ->
                val r = (cam.focalPx * 0.055f).coerceIn(10f, 55f)
                drawCircle(ledColor.copy(alpha = 0.35f), r * 1.9f, lp)
                drawCircle(Color(0xFFFFE0EC), r, lp)
            }
        }

        GearWallMode.CREATIVE_STUDIO -> {
            val bBounds = drawQuad(
                cam,
                Vec3(wx, 0.85f, zStart),
                Vec3(wx, 0.85f, zEnd),
                Vec3(wx, 2.75f, zEnd),
                Vec3(wx, 2.75f, zStart),
                fill = lit(Color(0xFF3E332B)),
                stroke = Color(0xFF9C7B5C),
                strokeWidth = 2.5f
            )
            recordHit(RoomObject.GEAR_WALL, bBounds)

            // Hanging acoustic guitar silhouette
            cam.projectOrNull(Vec3(wx - 0.08f, 1.56f, -0.95f))?.let { body ->
                val r = (cam.focalPx * 0.09f).coerceIn(14f, 95f)
                drawCircle(Color(0xFFD99A5B), r * 1.05f, body)
                drawCircle(Color(0xFFC68344), r * 0.78f, Offset(body.x, body.y - r * 0.82f))
                drawCircle(Color(0xFF2F2118), r * 0.28f, Offset(body.x, body.y - r * 0.32f))
                drawLine3D(cam, Vec3(wx - 0.08f, 1.82f, -0.95f), Vec3(wx - 0.08f, 2.48f, -0.95f), Color(0xFF473123), (r * 0.16f).coerceIn(3f, 14f))
            }
            // Vinyl sleeves grid
            val sleeveColors = listOf(Color(0xFFE07A5F), Color(0xFF3D5A80), Color(0xFFF2CC8F), Color(0xFF81B29A))
            for (i in 0..3) {
                val rz = -0.18f + (i % 2) * 0.48f
                val ry = if (i < 2) 1.98f else 1.42f
                drawQuad(
                    cam,
                    Vec3(wx - 0.04f, ry, rz),
                    Vec3(wx - 0.04f, ry, rz + 0.38f),
                    Vec3(wx - 0.04f, ry + 0.40f, rz + 0.38f),
                    Vec3(wx - 0.04f, ry + 0.40f, rz),
                    fill = sleeveColors[i]
                )
            }
        }

        GearWallMode.BOOKSHELF -> {
            val shelfColor = when (profile.bookshelfStyleEnum()) {
                BookshelfStyle.WALNUT_TALL -> Color(0xFF6B4C38)
                BookshelfStyle.FLOATING -> Color(0xFFBDA07E)
                BookshelfStyle.INDUSTRIAL -> Color(0xFF3A3F42)
                BookshelfStyle.WHITE_GRID -> Color(0xFFEDEAE2)
            }
            val bsScale = profile.bookshelfScale.toFloat().coerceIn(0.75f, 1.30f)
            val topY = (2.45f * bsScale).coerceIn(1.9f, 3.0f)
            val bBounds = drawQuad(
                cam,
                Vec3(wx, 0.38f, zStart + 0.05f),
                Vec3(wx, 0.38f, zEnd - 0.05f),
                Vec3(wx, topY, zEnd - 0.05f),
                Vec3(wx, topY, zStart + 0.05f),
                fill = lit(shelfColor),
                stroke = Color.Black.copy(alpha = 0.25f),
                strokeWidth = 2.5f
            )
            recordHit(RoomObject.BOOKSHELF, bBounds)

            val bookPalette = listOf(Color(0xFFC25E3E), Color(0xFF4F6D5A), Color(0xFFD49B35), Color(0xFF4C6A88), Color(0xFFE6D5B8), Color(0xFF8C5368))
            for (tier in 0..2) {
                val ty = 0.62f + tier * ((topY - 0.65f) / 3f)
                drawLine3D(cam, Vec3(wx - 0.05f, ty, zStart + 0.1f), Vec3(wx - 0.05f, ty, zEnd - 0.1f), lit(lerp(shelfColor, Color.Black, 0.28f)), 5f)
                for (b in 0..7) {
                    val bz = zStart + 0.16f + b * 0.28f
                    drawQuad(
                        cam,
                        Vec3(wx - 0.08f, ty + 0.02f, bz),
                        Vec3(wx - 0.08f, ty + 0.02f, bz + 0.20f),
                        Vec3(wx - 0.08f, ty + 0.36f + (b % 2) * 0.06f, bz + 0.20f),
                        Vec3(wx - 0.08f, ty + 0.36f + (b % 2) * 0.06f, bz),
                        fill = lit(bookPalette[(b + tier) % bookPalette.size])
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawStylizedBlasterRifle(
    cam: FirstPersonCamera,
    x: Float,
    yMid: Float,
    zStart: Float,
    zEnd: Float,
    accent: Color
) {
    // Sleek futuristic FPS rifle silhouette mounted horizontally on pegboard hooks
    val zLen = zEnd - zStart
    val pts = listOf(
        Vec3(x, yMid - 0.08f, zStart + zLen * 0.00f), // Stock bottom
        Vec3(x, yMid + 0.10f, zStart + zLen * 0.00f), // Stock top
        Vec3(x, yMid + 0.12f, zStart + zLen * 0.24f), // Receiver top
        Vec3(x, yMid + 0.12f, zStart + zLen * 0.68f), // Rail end
        Vec3(x, yMid + 0.06f, zStart + zLen * 0.72f), // Barrel top
        Vec3(x, yMid + 0.06f, zStart + zLen * 1.00f), // Muzzle top
        Vec3(x, yMid - 0.02f, zStart + zLen * 1.00f), // Muzzle bottom
        Vec3(x, yMid - 0.02f, zStart + zLen * 0.72f), // Underbarrel
        Vec3(x, yMid - 0.06f, zStart + zLen * 0.66f), // Handguard bottom
        Vec3(x, yMid - 0.24f, zStart + zLen * 0.56f), // Sci-fi angled mag bottom
        Vec3(x, yMid - 0.24f, zStart + zLen * 0.48f), // Mag front
        Vec3(x, yMid - 0.07f, zStart + zLen * 0.46f), // Magwell
        Vec3(x, yMid - 0.07f, zStart + zLen * 0.34f), // Trigger guard
        Vec3(x, yMid - 0.25f, zStart + zLen * 0.27f), // Grip bottom
        Vec3(x, yMid - 0.25f, zStart + zLen * 0.19f), // Grip back
        Vec3(x, yMid - 0.06f, zStart + zLen * 0.23f)  // Receiver underside
    )
    val pair = cam.buildClippedPath(pts) ?: return
    val (path, bounds) = pair
    if (!cam.isVisible(bounds)) return

    // Body + neon tactical outline
    drawPath(path, Color(0xFF283042))
    drawPath(path, Color(0xFF56637D), style = Stroke(2.2f))

    // Sci-fi holographic optic scope on top rail
    drawQuad(
        cam,
        Vec3(x - 0.01f, yMid + 0.13f, zStart + zLen * 0.34f),
        Vec3(x - 0.01f, yMid + 0.13f, zStart + zLen * 0.52f),
        Vec3(x - 0.01f, yMid + 0.22f, zStart + zLen * 0.52f),
        Vec3(x - 0.01f, yMid + 0.22f, zStart + zLen * 0.34f),
        fill = Color(0xFF1A202D),
        stroke = accent,
        strokeWidth = 2f
    )
    // Glowing LED energy rail strips (clearly sci-fi/esports game prop!)
    drawLine3D(cam, Vec3(x - 0.02f, yMid + 0.05f, zStart + zLen * 0.28f), Vec3(x - 0.02f, yMid + 0.05f, zStart + zLen * 0.67f), accent, 4f * cam.zoom.coerceAtMost(2.2f))
    drawLine3D(cam, Vec3(x - 0.02f, yMid + 0.02f, zStart + zLen * 0.80f), Vec3(x - 0.02f, yMid + 0.02f, zStart + zLen * 0.96f), accent.copy(alpha = 0.8f), 2.8f)
    // Peg mounting hooks
    drawLine3D(cam, Vec3(x + 0.02f, yMid - 0.10f, zStart + zLen * 0.18f), Vec3(x - 0.04f, yMid - 0.10f, zStart + zLen * 0.18f), Color(0xFF8A95A8), 4f)
    drawLine3D(cam, Vec3(x + 0.02f, yMid - 0.10f, zStart + zLen * 0.62f), Vec3(x - 0.04f, yMid - 0.10f, zStart + zLen * 0.62f), Color(0xFF8A95A8), 4f)
}

private fun DrawScope.drawStylizedSidearm(
    cam: FirstPersonCamera,
    x: Float,
    yMid: Float,
    zStart: Float,
    zEnd: Float,
    accent: Color
) {
    val zLen = zEnd - zStart
    val pts = listOf(
        Vec3(x, yMid + 0.08f, zStart),
        Vec3(x, yMid + 0.08f, zEnd),
        Vec3(x, yMid - 0.02f, zEnd),
        Vec3(x, yMid - 0.02f, zStart + zLen * 0.34f),
        Vec3(x, yMid - 0.22f, zStart + zLen * 0.22f),
        Vec3(x, yMid - 0.22f, zStart + zLen * 0.04f),
        Vec3(x, yMid - 0.02f, zStart + zLen * 0.06f)
    )
    val pair = cam.buildClippedPath(pts) ?: return
    val (path, bounds) = pair
    if (!cam.isVisible(bounds)) return
    drawPath(path, Color(0xFF283042))
    drawPath(path, Color(0xFF56637D), style = Stroke(2f))
    drawLine3D(cam, Vec3(x - 0.02f, yMid + 0.04f, zStart + zLen * 0.14f), Vec3(x - 0.02f, yMid + 0.04f, zEnd - 0.05f), accent, 3f * cam.zoom.coerceAtMost(2.2f))
}

private fun DrawScope.drawWallHeadset(
    cam: FirstPersonCamera,
    x: Float,
    yTop: Float,
    zCenter: Float,
    accent: Color
) {
    val c = cam.projectOrNull(Vec3(x, yTop - 0.12f, zCenter)) ?: return
    val r = (cam.focalPx * 0.052f).coerceIn(10f, 65f)
    drawArc(
        color = Color(0xFF2C3446),
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = false,
        topLeft = Offset(c.x - r, c.y - r),
        size = Size(r * 2f, r * 1.9f),
        style = Stroke(width = (r * 0.28f).coerceAtLeast(3f), cap = StrokeCap.Round)
    )
    drawRoundRect(
        color = Color(0xFF1E2430),
        topLeft = Offset(c.x - r * 1.15f, c.y - r * 0.22f),
        size = Size(r * 0.56f, r * 0.9f),
        cornerRadius = CornerRadius(r * 0.22f, r * 0.22f)
    )
    drawRoundRect(
        color = Color(0xFF1E2430),
        topLeft = Offset(c.x + r * 0.59f, c.y - r * 0.22f),
        size = Size(r * 0.56f, r * 0.9f),
        cornerRadius = CornerRadius(r * 0.22f, r * 0.22f)
    )
    drawCircle(accent, radius = (r * 0.14f).coerceAtLeast(2f), center = Offset(c.x - r * 0.87f, c.y + r * 0.22f))
    drawCircle(accent, radius = (r * 0.14f).coerceAtLeast(2f), center = Offset(c.x + r * 0.87f, c.y + r * 0.22f))
}

private fun DrawScope.drawWallController(
    cam: FirstPersonCamera,
    x: Float,
    yCenter: Float,
    zCenter: Float,
    accent: Color
) {
    val c = cam.projectOrNull(Vec3(x, yCenter, zCenter)) ?: return
    val w = (cam.focalPx * 0.09f).coerceIn(18f, 110f)
    val h = w * 0.56f
    drawRoundRect(
        color = Color(0xFF283040),
        topLeft = Offset(c.x - w * 0.5f, c.y - h * 0.5f),
        size = Size(w, h),
        cornerRadius = CornerRadius(h * 0.42f, h * 0.42f)
    )
    drawRoundRect(
        color = accent.copy(alpha = 0.65f),
        topLeft = Offset(c.x - w * 0.5f, c.y - h * 0.5f),
        size = Size(w, h),
        cornerRadius = CornerRadius(h * 0.42f, h * 0.42f),
        style = Stroke(width = 1.6f)
    )
    // Analog sticks & buttons
    drawCircle(Color(0xFF101319), radius = h * 0.16f, center = Offset(c.x - w * 0.22f, c.y + h * 0.04f))
    drawCircle(accent, radius = h * 0.10f, center = Offset(c.x + w * 0.24f, c.y - h * 0.08f))
    drawCircle(Color(0xFFFF6B8A), radius = h * 0.09f, center = Offset(c.x + w * 0.14f, c.y + h * 0.10f))
}

/**
 * Draws the subtle seated-in-chair foreground armrests at the bottom edges of the screen.
 * Fades out smoothly as the user zooms in close (>1.9x) to inspect objects!
 */
internal fun DrawScope.drawSeatedChairOverlay(
    chairColor: Color,
    ledColor: Color,
    isGaming: Boolean,
    zoom: Float
) {
    val alpha = ((2.15f - zoom) / 1.15f).coerceIn(0f, 1f) * 0.88f
    if (alpha <= 0.02f) return
    val w = size.width
    val h = size.height
    val armH = h * 0.14f
    val armW = w * 0.21f

    // Left armrest
    val leftPath = Path().apply {
        moveTo(0f, h)
        lineTo(0f, h - armH * 1.15f)
        quadraticTo(armW * 0.65f, h - armH * 1.25f, armW, h - armH * 0.25f)
        lineTo(armW * 1.05f, h)
        close()
    }
    drawPath(leftPath, chairColor.copy(alpha = alpha))
    if (isGaming) {
        drawLine(
            ledColor.copy(alpha = alpha * 0.7f),
            Offset(0f, h - armH * 1.08f),
            Offset(armW * 0.86f, h - armH * 0.45f),
            strokeWidth = 3f
        )
    }

    // Right armrest
    val rightPath = Path().apply {
        moveTo(w, h)
        lineTo(w, h - armH * 1.15f)
        quadraticTo(w - armW * 0.65f, h - armH * 1.25f, w - armW, h - armH * 0.25f)
        lineTo(w - armW * 1.05f, h)
        close()
    }
    drawPath(rightPath, chairColor.copy(alpha = alpha))
    if (isGaming) {
        drawLine(
            ledColor.copy(alpha = alpha * 0.7f),
            Offset(w, h - armH * 1.08f),
            Offset(w - armW * 0.86f, h - armH * 0.45f),
            strokeWidth = 3f
        )
    }
}
