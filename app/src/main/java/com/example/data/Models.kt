package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.annotation.Keep
import androidx.compose.ui.graphics.Color
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.io.ByteArrayOutputStream

enum class RoomThemePreset(
    val label: String,
    val wallHex: String,
    val floorStyle: FloorStyle,
    val wallTexture: WallTexture,
    val deskStyle: DeskStyle,
    val chairStyle: ChairStyle,
    val bookshelfStyle: BookshelfStyle,
    val curtainStyle: CurtainStyle,
    val lighting: LightingPreference,
    val ledHex: String,
    val pinboard: PinboardBackground,
    val poster: PosterStyle
) {
    MODERN("Modern", "#E8E2D7", FloorStyle.OAK_WOOD, WallTexture.SMOOTH, DeskStyle.OAK_MODERN, ChairStyle.ERGONOMIC_CREAM, BookshelfStyle.WALNUT_TALL, CurtainStyle.SHEER_LINEN, LightingPreference.GOLDEN_HOUR, "#F4B860", PinboardBackground.CORK, PosterStyle.MODERN),
    MINIMALIST("Minimalist", "#F3F1EC", FloorStyle.CONCRETE, WallTexture.PLASTER, DeskStyle.STANDING, ChairStyle.SCANDI_WOOD, BookshelfStyle.WHITE_GRID, CurtainStyle.BLINDS, LightingPreference.DAYLIGHT, "#FFFFFF", PinboardBackground.LINEN, PosterStyle.MODERN),
    ANIME("Anime", "#222036", FloorStyle.OAK_WOOD, WallTexture.SMOOTH, DeskStyle.OAK_MODERN, ChairStyle.ERGONOMIC_CREAM, BookshelfStyle.WHITE_GRID, CurtainStyle.SHEER_LINEN, LightingPreference.WARM, "#FF7EC3", PinboardBackground.GRID_WHITE, PosterStyle.ANIME),
    GAMING("Gaming", "#131724", FloorStyle.CONCRETE, WallTexture.CONCRETE, DeskStyle.GAMING, ChairStyle.GAMING_PRO, BookshelfStyle.INDUSTRIAL, CurtainStyle.BLACKOUT, LightingPreference.NEON, "#00E5FF", PinboardBackground.SLATE_DARK, PosterStyle.GAMING),
    NATURE("Nature", "#D5DEC9", FloorStyle.OAK_WOOD, WallTexture.WOOD_PANEL, DeskStyle.VINTAGE, ChairStyle.SCANDI_WOOD, BookshelfStyle.WALNUT_TALL, CurtainStyle.SAGE_VELVET, LightingPreference.DAYLIGHT, "#B9E3A6", PinboardBackground.SAGE_FELT, PosterStyle.NATURE),
    LUXURY("Luxury", "#2E2A26", FloorStyle.WALNUT, WallTexture.WOOD_PANEL, DeskStyle.VINTAGE, ChairStyle.LEATHER_EXEC, BookshelfStyle.WALNUT_TALL, CurtainStyle.BLACKOUT, LightingPreference.WARM, "#E6BE68", PinboardBackground.SLATE_DARK, PosterStyle.MODERN),
    DARK("Dark", "#1F2326", FloorStyle.WALNUT, WallTexture.BRICK, DeskStyle.GAMING, ChairStyle.LEATHER_EXEC, BookshelfStyle.INDUSTRIAL, CurtainStyle.BLACKOUT, LightingPreference.DIM, "#E07A5F", PinboardBackground.SLATE_DARK, PosterStyle.GAMING),
    CREATIVE("Creative", "#EFE0D0", FloorStyle.OAK_WOOD, WallTexture.BRICK, DeskStyle.DRAFTING, ChairStyle.SCANDI_WOOD, BookshelfStyle.FLOATING, CurtainStyle.SHEER_LINEN, LightingPreference.GOLDEN_HOUR, "#F7A072", PinboardBackground.CORK, PosterStyle.CREATIVE),
    CUSTOM("Custom", "#E8E2D7", FloorStyle.OAK_WOOD, WallTexture.SMOOTH, DeskStyle.OAK_MODERN, ChairStyle.ERGONOMIC_CREAM, BookshelfStyle.WALNUT_TALL, CurtainStyle.SHEER_LINEN, LightingPreference.WARM, "#F4B860", PinboardBackground.CORK, PosterStyle.CUSTOM)
}

enum class WallTexture(val label: String) {
    SMOOTH("Smooth"), PLASTER("Plaster"), WOOD_PANEL("Wood Panel"), BRICK("Brick"), CONCRETE("Concrete")
}

enum class FloorStyle(val label: String) {
    OAK_WOOD("Oak Wood"), WALNUT("Walnut"), MARBLE("Marble"), CONCRETE("Concrete"), TATAMI("Tatami")
}

enum class DeskStyle(val label: String) {
    OAK_MODERN("Oak Modern"), STANDING("Standing"), GAMING("Gaming"), DRAFTING("Drafting"), VINTAGE("Vintage")
}

enum class ChairStyle(val label: String) {
    ERGONOMIC_CREAM("Ergonomic"), GAMING_PRO("Gaming Pro"), LEATHER_EXEC("Executive"), SCANDI_WOOD("Scandi Wood")
}

enum class BookshelfStyle(val label: String) {
    WALNUT_TALL("Walnut Tall"), FLOATING("Floating"), INDUSTRIAL("Industrial"), WHITE_GRID("White Grid")
}

enum class CurtainStyle(val label: String) {
    SHEER_LINEN("Sheer Linen"), SAGE_VELVET("Sage Velvet"), BLACKOUT("Blackout"), BLINDS("Blinds")
}

enum class LightingPreference(val label: String) {
    WARM("Warm Lamp"), DAYLIGHT("Daylight"), NEON("Neon Glow"), DIM("Cozy Dim"), GOLDEN_HOUR("Golden Hour")
}

enum class PinboardBackground(val label: String) {
    CORK("Cork"), LINEN("Linen"), GRID_WHITE("White Grid"), SLATE_DARK("Dark Slate"), SAGE_FELT("Sage Felt")
}

enum class PosterStyle(val label: String) {
    MODERN("Modern Art"), NATURE("Forest Print"), CREATIVE("Twilight City"), GAMING("Esports HUD"), ANIME("Anime Sky"), CUSTOM("My Photo")
}

enum class GearWallMode(val label: String) {
    GAMING_RACK("Gaming Gear Rack"),
    ANIME_DISPLAY("Anime & Manga Wall"),
    CREATIVE_STUDIO("Music & Art Wall"),
    BOOKSHELF("Study Bookshelf")
}

object RoomDecorTags {
    const val PLANTS = "Plants"
    const val WALL_ART = "Wall Art"
    const val LED_STRIP = "LED Strip"
    const val HEX_LEDS = "Hex LEDs"
    const val GAMING_RACK = "Gear Rack"
    const val DUAL_MONITORS = "Dual Monitors"
    const val PC_TOWER = "RGB PC"
    const val BOOKSHELF = "Bookshelf"
    const val DESK_LAMP = "Desk Lamp"
    const val RAIN_WINDOW = "Rain Window"
    const val ANIME_DISPLAY = "Anime Shelf"
    const val STUDIO_GEAR = "Music Wall"

    val ALL = listOf(
        GAMING_RACK,
        DUAL_MONITORS,
        PC_TOWER,
        HEX_LEDS,
        LED_STRIP,
        RAIN_WINDOW,
        PLANTS,
        WALL_ART,
        BOOKSHELF,
        DESK_LAMP
    )
}

enum class PaperType(val label: String, val defaultColorHex: String) {
    WHITE_RULED("White Ruled", "#FCFBF7"),
    GRID("Grid Paper", "#F8FAFB"),
    YELLOW_STICKY("Yellow Sticky", "#FFF3A8"),
    BLUE_RULED("Blue Ruled", "#EBF4FF"),
    PLAIN_WHITE("Plain White", "#FFFFFF"),
    TORN_NOTEBOOK("Torn Notebook", "#F7F1E3"),
    SMALL_STICKY("Small Sticky", "#FFD6C9"),
    LARGE_RECT("Large Sheet", "#F4F7F2"),
    CUSTOM("Custom", "#F5ECFF")
}

enum class TornEdgeStyle(val label: String) {
    NONE("Clean"), TOP("Top Torn"), BOTTOM("Bottom Torn"), JAGGED("Jagged All"), DECKLED("Deckled")
}

enum class NoteFontStyle(val label: String) {
    HANDWRITTEN("Handwritten"), SANS("Clean Sans"), SERIF("Editorial"), MONO("Typewriter")
}

enum class PaperSizeMode(val label: String) {
    AUTO("Auto Fit"), SMALL("Small"), MEDIUM("Medium"), LARGE("Large")
}

enum class PinStyle(val label: String) {
    PUSHPIN("Pushpin"), TACK("Brass Tack"), TAPE("Washi Tape"), CLIP("Binder Clip")
}

enum class TaskPriority(val label: String, val colorHex: String) {
    LOW("Low", "#5B7A67"),
    MEDIUM("Medium", "#D49B35"),
    HIGH("High", "#D96B43"),
    URGENT("Urgent", "#BA2D2D")
}

enum class TaskStatus(val label: String) {
    PENDING("Pending"),
    COMPLETED("Completed"),
    TRASHED("Trash")
}

enum class StudyResourceType(val label: String) {
    BOOK("Book"), PDF_REF("PDF Ref"), LINK("Web Link"), CHEAT_SHEET("Cheat Sheet"), VIDEO("Video")
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Scholar",
    val email: String = "",
    val onboardingDone: Boolean = false,
    val favoriteHero: String = "",
    val favoriteCharacter: String = "",
    val favoriteColorHex: String = "#C25E3E",
    val favoriteMovieOrSeries: String = "",
    val hobbies: String = "",
    val musicGenre: String = "",
    val studyEnvironment: String = "Quiet & Sunlit",
    val roomTheme: String = RoomThemePreset.MODERN.name,
    val mainPurpose: String = "Learning & Projects",
    val notePreference: String = "Torn Paper",
    val decorations: List<String> = listOf("Plants", "Wall Art", "LED Strip"),
    val lightingPreference: String = LightingPreference.GOLDEN_HOUR.name,
    val wallColorHex: String = "#E8E2D7",
    val wallTexture: String = WallTexture.SMOOTH.name,
    val floorStyle: String = FloorStyle.OAK_WOOD.name,
    val deskStyle: String = DeskStyle.OAK_MODERN.name,
    val chairStyle: String = ChairStyle.ERGONOMIC_CREAM.name,
    val bookshelfStyle: String = BookshelfStyle.WALNUT_TALL.name,
    val curtainStyle: String = CurtainStyle.SHEER_LINEN.name,
    val ledColorHex: String = "#F4B860",
    val ledEnabled: Boolean = true,
    val ceilingLightEnabled: Boolean = true,
    val pinboardBackground: String = PinboardBackground.CORK.name,
    val posterStyle: String = PosterStyle.MODERN.name,
    val customPosterData: String = "",
    val customRefImageData: String = "",
    val deskOffsetX: Double = 0.0,
    val deskOffsetZ: Double = 0.0,
    val chairOffsetX: Double = 0.0,
    val plantOffsetX: Double = 0.0,
    val plantOffsetZ: Double = 0.0,
    val bookshelfScale: Double = 1.0,
    val plantScale: Double = 1.0,
    val deskScale: Double = 1.0,
    val cameraYaw: Double = 0.0,
    val cameraPitch: Double = -2.0,
    val cameraZoom: Double = 1.0,
    val studyStreakDays: Long = 1L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun themePresetEnum(): RoomThemePreset = safeEnum(roomTheme, RoomThemePreset.MODERN)
    fun wallTextureEnum(): WallTexture = safeEnum(wallTexture, WallTexture.SMOOTH)
    fun floorStyleEnum(): FloorStyle = safeEnum(floorStyle, FloorStyle.OAK_WOOD)
    fun deskStyleEnum(): DeskStyle = safeEnum(deskStyle, DeskStyle.OAK_MODERN)
    fun chairStyleEnum(): ChairStyle = safeEnum(chairStyle, ChairStyle.ERGONOMIC_CREAM)
    fun bookshelfStyleEnum(): BookshelfStyle = safeEnum(bookshelfStyle, BookshelfStyle.WALNUT_TALL)
    fun curtainStyleEnum(): CurtainStyle = safeEnum(curtainStyle, CurtainStyle.SHEER_LINEN)
    fun lightingEnum(): LightingPreference = safeEnum(lightingPreference, LightingPreference.GOLDEN_HOUR)
    fun pinboardEnum(): PinboardBackground = safeEnum(pinboardBackground, PinboardBackground.CORK)
    fun posterEnum(): PosterStyle = safeEnum(posterStyle, PosterStyle.MODERN)

    fun isGamingInterest(): Boolean {
        val text = "$roomTheme $hobbies $favoriteHero $favoriteCharacter $favoriteMovieOrSeries $mainPurpose $studyEnvironment ${decorations.joinToString(" ")}".lowercase()
        val keywords = listOf("gaming", "game", "fps", "gun", "shooter", "valorant", "csgo", "cs2", "cod", "warzone", "pubg", "bgmi", "esports", "apex", "halo", "tactical", "gear rack", "dual monitors", "rgb pc", "blaster", "action")
        return themePresetEnum() == RoomThemePreset.GAMING ||
            decorations.contains(RoomDecorTags.GAMING_RACK) ||
            keywords.any { text.contains(it) }
    }

    fun resolveGearWallMode(): GearWallMode {
        if (decorations.contains(RoomDecorTags.GAMING_RACK)) return GearWallMode.GAMING_RACK
        if (decorations.contains(RoomDecorTags.ANIME_DISPLAY)) return GearWallMode.ANIME_DISPLAY
        if (decorations.contains(RoomDecorTags.STUDIO_GEAR)) return GearWallMode.CREATIVE_STUDIO
        val text = "$hobbies $favoriteMovieOrSeries $favoriteCharacter".lowercase()
        return when {
            isGamingInterest() -> GearWallMode.GAMING_RACK
            themePresetEnum() == RoomThemePreset.ANIME || text.contains("anime") || text.contains("manga") || text.contains("naruto") -> GearWallMode.ANIME_DISPLAY
            themePresetEnum() == RoomThemePreset.CREATIVE || text.contains("music") || text.contains("guitar") || text.contains("sketch") || text.contains("art") -> GearWallMode.CREATIVE_STUDIO
            else -> GearWallMode.BOOKSHELF
        }
    }

    fun hasDualMonitors(): Boolean =
        decorations.contains(RoomDecorTags.DUAL_MONITORS) || isGamingInterest() || hobbies.contains("cod", ignoreCase = true)

    fun hasPcTower(): Boolean =
        decorations.contains(RoomDecorTags.PC_TOWER) || isGamingInterest()

    fun hasHexLeds(): Boolean =
        decorations.contains(RoomDecorTags.HEX_LEDS) || (ledEnabled && (themePresetEnum() == RoomThemePreset.GAMING || themePresetEnum() == RoomThemePreset.DARK || isGamingInterest()))

    fun hasRainWindow(): Boolean =
        decorations.contains(RoomDecorTags.RAIN_WINDOW) || studyEnvironment.contains("rain", ignoreCase = true)
}

@Keep
@IgnoreExtraProperties
data class PaperNote(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val body: String = "",
    val paperType: String = PaperType.WHITE_RULED.name,
    val paperColorHex: String = "#FCFBF7",
    val tornEdgeStyle: String = TornEdgeStyle.BOTTOM.name,
    val foldedCorner: Boolean = true,
    val fontStyle: String = NoteFontStyle.HANDWRITTEN.name,
    val fontSizeSp: Double = 16.0,
    val highlights: List<String> = emptyList(),
    val paperSize: String = PaperSizeMode.AUTO.name,
    val pinned: Boolean = false,
    val archived: Boolean = false,
    val trashed: Boolean = false,
    val pinX: Double = 0.25,
    val pinY: Double = 0.25,
    val pinScale: Double = 1.0,
    val pinRotation: Double = 0.0,
    val pinStyle: String = PinStyle.PUSHPIN.name,
    val pinColorHex: String = "#C25E3E",
    val imageScale: Double = 0.9,
    val imagesBase64: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun paperTypeEnum(): PaperType = safeEnum(paperType, PaperType.WHITE_RULED)
    fun tornEdgeEnum(): TornEdgeStyle = safeEnum(tornEdgeStyle, TornEdgeStyle.BOTTOM)
    fun fontStyleEnum(): NoteFontStyle = safeEnum(fontStyle, NoteFontStyle.HANDWRITTEN)
    fun paperSizeEnum(): PaperSizeMode = safeEnum(paperSize, PaperSizeMode.AUTO)
    fun pinStyleEnum(): PinStyle = safeEnum(pinStyle, PinStyle.PUSHPIN)
}

@Keep
@IgnoreExtraProperties
data class StudyTask(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val description: String = "",
    val dueDateMillis: Long = 0L,
    val priority: String = TaskPriority.MEDIUM.name,
    val category: String = "Study",
    val status: String = TaskStatus.PENDING.name,
    val completedAtMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun priorityEnum(): TaskPriority = safeEnum(priority, TaskPriority.MEDIUM)
    fun statusEnum(): TaskStatus = safeEnum(status, TaskStatus.PENDING)
}

@Keep
@IgnoreExtraProperties
data class StudyResource(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val subject: String = "General",
    val notes: String = "",
    val resourceType: String = StudyResourceType.BOOK.name,
    val url: String = "",
    val colorHex: String = "#4F6D5A",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resourceTypeEnum(): StudyResourceType = safeEnum(resourceType, StudyResourceType.BOOK)
}

inline fun <reified T : Enum<T>> safeEnum(raw: String, default: T): T =
    enumValues<T>().firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: default

fun parseHexColor(hex: String, fallback: Color = Color(0xFFC25E3E)): Color {
    return try {
        val cleaned = hex.trim().removePrefix("#")
        val parsed = when (cleaned.length) {
            6 -> android.graphics.Color.parseColor("#$cleaned")
            8 -> android.graphics.Color.parseColor("#$cleaned")
            else -> return fallback
        }
        Color(parsed)
    } catch (_: Exception) {
        fallback
    }
}

fun compressImageToBase64(
    context: Context,
    uri: Uri,
    maxDim: Int = 380,
    quality: Int = 62,
    maxBase64Chars: Int = 240_000
): String? {
    return try {
        val resolver = context.contentResolver
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, boundsOpts) }
        val srcW = boundsOpts.outWidth
        val srcH = boundsOpts.outHeight
        if (srcW <= 0 || srcH <= 0) return null

        var sample = 1
        while (srcW / sample > maxDim * 2 || srcH / sample > maxDim * 2) {
            sample *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
        val original = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, decodeOpts) }
            ?: return null

        var currentMaxDim = maxDim
        var currentQuality = quality
        var encoded: String? = null

        repeat(4) {
            val ratio = minOf(currentMaxDim.toFloat() / original.width, currentMaxDim.toFloat() / original.height, 1f)
            val scaled = if (ratio < 1f) {
                Bitmap.createScaledBitmap(
                    original,
                    (original.width * ratio).toInt().coerceAtLeast(1),
                    (original.height * ratio).toInt().coerceAtLeast(1),
                    true
                )
            } else {
                original
            }
            val out = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, currentQuality, out)
            if (scaled != original) scaled.recycle()

            val candidate = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
            if (candidate.length <= maxBase64Chars) {
                encoded = candidate
                return@repeat
            }
            currentQuality = (currentQuality - 15).coerceAtLeast(30)
            currentMaxDim = (currentMaxDim * 0.78f).toInt().coerceAtLeast(160)
        }

        original.recycle()
        encoded
    } catch (_: Exception) {
        null
    }
}

fun decodeBase64Bitmap(base64: String): Bitmap? {
    if (base64.isBlank()) return null
    return try {
        val bytes = Base64.decode(base64, Base64.NO_WRAP)
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    } catch (_: Exception) {
        null
    }
}
