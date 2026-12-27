package com.example.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.GearWallMode
import com.example.data.LightingPreference
import com.example.data.PosterStyle
import com.example.data.RoomDecorTags
import com.example.data.RoomThemePreset
import com.example.data.UserProfile
import com.example.data.compressImageToBase64
import com.example.data.decodeBase64Bitmap
import com.example.data.parseHexColor
import com.example.ui.theme.FrauncesFontFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    existingProfile: UserProfile?,
    initialName: String,
    initialEmail: String,
    isEditingExisting: Boolean = false,
    isSaving: Boolean = false,
    errorMessage: String? = null,
    onClearError: () -> Unit = {},
    onDismiss: (() -> Unit)? = null,
    onGenerateRoom: (UserProfile) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var step by remember { mutableIntStateOf(0) }
    val totalSteps = 4

    var displayName by remember { mutableStateOf(existingProfile?.displayName?.ifBlank { initialName } ?: initialName) }
    var favoriteHero by remember { mutableStateOf(existingProfile?.favoriteHero.orEmpty()) }
    var favoriteCharacter by remember { mutableStateOf(existingProfile?.favoriteCharacter.orEmpty()) }
    var favoriteColorHex by remember { mutableStateOf(existingProfile?.favoriteColorHex ?: "#00E5FF") }
    var favoriteMovie by remember { mutableStateOf(existingProfile?.favoriteMovieOrSeries.orEmpty()) }
    var hobbies by remember { mutableStateOf(existingProfile?.hobbies.orEmpty()) }
    var musicGenre by remember { mutableStateOf(existingProfile?.musicGenre.orEmpty()) }
    var studyEnvironment by remember { mutableStateOf(existingProfile?.studyEnvironment ?: "Rainy Night Cozy") }
    var roomTheme by remember { mutableStateOf(existingProfile?.themePresetEnum() ?: RoomThemePreset.GAMING) }
    var gearWallMode by remember { mutableStateOf(existingProfile?.resolveGearWallMode() ?: GearWallMode.GAMING_RACK) }
    var mainPurpose by remember { mutableStateOf(existingProfile?.mainPurpose ?: "Gaming & Projects") }
    var notePreference by remember { mutableStateOf(existingProfile?.notePreference ?: "Torn Paper") }
    val decorations = remember {
        mutableStateListOf<String>().apply {
            val initial = existingProfile?.decorations?.takeIf { it.isNotEmpty() }
                ?: listOf(
                    RoomDecorTags.GAMING_RACK,
                    RoomDecorTags.DUAL_MONITORS,
                    RoomDecorTags.PC_TOWER,
                    RoomDecorTags.HEX_LEDS,
                    RoomDecorTags.LED_STRIP
                )
            addAll(initial)
        }
    }
    var lightingPref by remember { mutableStateOf(existingProfile?.lightingEnum() ?: LightingPreference.NEON) }
    var customRefBase64 by remember { mutableStateOf(existingProfile?.customRefImageData.orEmpty()) }
    var refBitmap by remember(customRefBase64) { mutableStateOf<Bitmap?>(decodeBase64Bitmap(customRefBase64)) }
    var isProcessingPhoto by remember { mutableStateOf(false) }
    var localPhotoError by remember { mutableStateOf<String?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isProcessingPhoto = true
                localPhotoError = null
                val encoded = withContext(Dispatchers.IO) {
                    compressImageToBase64(context, uri, maxDim = 360, quality = 62, maxBase64Chars = 240_000)
                }
                isProcessingPhoto = false
                if (encoded != null) {
                    customRefBase64 = encoded
                } else {
                    localPhotoError = "Couldn't use that photo. Please try another image."
                }
            }
        }
    }

    if (onDismiss != null) {
        BackHandler { onDismiss() }
    } else if (step > 0) {
        BackHandler { step -= 1 }
    }

    val colorSwatches = listOf(
        "#00E5FF" to "Cyber Cyan",
        "#FF4D6D" to "Neon Red",
        "#A78BFA" to "Ultraviolet",
        "#FF9ECA" to "Anime Pink",
        "#39FF88" to "Matrix Green",
        "#F4B860" to "Warm Amber",
        "#C25E3E" to "Terracotta",
        "#4F6D5A" to "Sage"
    )

    val applyGearWallTag = { mode: GearWallMode ->
        gearWallMode = mode
        decorations.remove(RoomDecorTags.GAMING_RACK)
        decorations.remove(RoomDecorTags.ANIME_DISPLAY)
        decorations.remove(RoomDecorTags.STUDIO_GEAR)
        decorations.remove(RoomDecorTags.BOOKSHELF)
        when (mode) {
            GearWallMode.GAMING_RACK -> {
                if (decorations.size < 10) decorations.add(RoomDecorTags.GAMING_RACK)
                if (!decorations.contains(RoomDecorTags.DUAL_MONITORS) && decorations.size < 10) {
                    decorations.add(RoomDecorTags.DUAL_MONITORS)
                }
                if (!decorations.contains(RoomDecorTags.PC_TOWER) && decorations.size < 10) {
                    decorations.add(RoomDecorTags.PC_TOWER)
                }
            }
            GearWallMode.ANIME_DISPLAY -> if (decorations.size < 10) decorations.add(RoomDecorTags.ANIME_DISPLAY)
            GearWallMode.CREATIVE_STUDIO -> if (decorations.size < 10) decorations.add(RoomDecorTags.STUDIO_GEAR)
            GearWallMode.BOOKSHELF -> if (decorations.size < 10) decorations.add(RoomDecorTags.BOOKSHELF)
        }
    }

    val applyThemePresetDefaults = { preset: RoomThemePreset ->
        roomTheme = preset
        lightingPref = preset.lighting
        favoriteColorHex = preset.ledHex
        when (preset) {
            RoomThemePreset.GAMING -> applyGearWallTag(GearWallMode.GAMING_RACK)
            RoomThemePreset.ANIME -> applyGearWallTag(GearWallMode.ANIME_DISPLAY)
            RoomThemePreset.CREATIVE -> applyGearWallTag(GearWallMode.CREATIVE_STUDIO)
            RoomThemePreset.MODERN, RoomThemePreset.MINIMALIST, RoomThemePreset.NATURE, RoomThemePreset.LUXURY -> {
                applyGearWallTag(GearWallMode.BOOKSHELF)
            }
            else -> Unit
        }
    }

    val buildAndSave = {
        val basePreset = roomTheme
        val finalDecor = decorations.toMutableList()
        finalDecor.remove(RoomDecorTags.GAMING_RACK)
        finalDecor.remove(RoomDecorTags.ANIME_DISPLAY)
        finalDecor.remove(RoomDecorTags.STUDIO_GEAR)
        when (gearWallMode) {
            GearWallMode.GAMING_RACK -> finalDecor.add(0, RoomDecorTags.GAMING_RACK)
            GearWallMode.ANIME_DISPLAY -> finalDecor.add(0, RoomDecorTags.ANIME_DISPLAY)
            GearWallMode.CREATIVE_STUDIO -> finalDecor.add(0, RoomDecorTags.STUDIO_GEAR)
            GearWallMode.BOOKSHELF -> if (!finalDecor.contains(RoomDecorTags.BOOKSHELF)) finalDecor.add(0, RoomDecorTags.BOOKSHELF)
        }
        val chosenPoster = when {
            customRefBase64.isNotBlank() -> PosterStyle.CUSTOM.name
            gearWallMode == GearWallMode.GAMING_RACK -> PosterStyle.GAMING.name
            gearWallMode == GearWallMode.ANIME_DISPLAY -> PosterStyle.ANIME.name
            else -> basePreset.poster.name
        }
        val profile = (existingProfile ?: UserProfile()).copy(
            displayName = displayName.trim().ifBlank { initialName.ifBlank { "Player" } },
            email = existingProfile?.email?.ifBlank { initialEmail } ?: initialEmail,
            onboardingDone = true,
            favoriteHero = favoriteHero.trim(),
            favoriteCharacter = favoriteCharacter.trim(),
            favoriteColorHex = favoriteColorHex,
            favoriteMovieOrSeries = favoriteMovie.trim(),
            hobbies = hobbies.trim(),
            musicGenre = musicGenre.trim(),
            studyEnvironment = studyEnvironment.trim().ifBlank { "Rainy Night Cozy" },
            roomTheme = basePreset.name,
            mainPurpose = mainPurpose.trim().ifBlank { "Gaming & Projects" },
            notePreference = notePreference.trim().ifBlank { "Torn Paper" },
            decorations = finalDecor.distinct().take(10),
            lightingPreference = lightingPref.name,
            wallColorHex = if (roomTheme == RoomThemePreset.CUSTOM) blendTint(favoriteColorHex) else basePreset.wallHex,
            wallTexture = basePreset.wallTexture.name,
            floorStyle = basePreset.floorStyle.name,
            deskStyle = basePreset.deskStyle.name,
            chairStyle = basePreset.chairStyle.name,
            bookshelfStyle = basePreset.bookshelfStyle.name,
            curtainStyle = basePreset.curtainStyle.name,
            ledColorHex = favoriteColorHex,
            ledEnabled = finalDecor.contains(RoomDecorTags.LED_STRIP) || finalDecor.contains(RoomDecorTags.HEX_LEDS) || roomTheme == RoomThemePreset.GAMING,
            ceilingLightEnabled = lightingPref != LightingPreference.DIM,
            pinboardBackground = basePreset.pinboard.name,
            posterStyle = chosenPoster,
            customPosterData = customRefBase64.ifBlank { existingProfile?.customPosterData.orEmpty() },
            customRefImageData = customRefBase64,
            // Start inside the room, seated in the chair looking straight at the desk & pinboard
            cameraYaw = 0.0,
            cameraPitch = -2.0,
            cameraZoom = 1.0
        )
        onGenerateRoom(profile)
    }

    val displayError = errorMessage ?: localPhotoError

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .align(Alignment.Center)
        ) {
            // Top Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (step > 0) {
                    IconButton(
                        onClick = { if (!isSaving) step -= 1 },
                        enabled = !isSaving,
                        modifier = Modifier.testTag("onboarding_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Previous step")
                    }
                } else if (onDismiss != null) {
                    IconButton(onClick = onDismiss, enabled = !isSaving) {
                        Icon(Icons.Outlined.Close, contentDescription = "Close preferences")
                    }
                } else {
                    Spacer(Modifier.size(48.dp))
                }

                Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (isEditingExisting) "Redesign Your Room" else "Build Your Single Room",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Signed in • Step ${step + 1} of $totalSteps",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                TextButton(
                    onClick = { buildAndSave() },
                    enabled = !isSaving && !isProcessingPhoto,
                    modifier = Modifier.testTag("onboarding_skip_button")
                ) {
                    Text("Skip")
                }
            }

            LinearProgressIndicator(
                progress = { (step + 1).toFloat() / totalSteps.toFloat() },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .height(6.dp)
                    .clip(RoundedCornerShape(50))
            )

            AnimatedContent(
                targetState = step,
                label = "onboarding_step",
                modifier = Modifier.weight(1f)
            ) { current ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 24.dp, vertical = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    when (current) {
                        0 -> {
                            StepTitle(
                                title = "Choose your room identity",
                                subtitle = "One seated room — built around your desk, board, ambiance, and wall gear."
                            )
                            OutlinedTextField(
                                value = displayName,
                                onValueChange = { if (it.length <= 80) displayName = it },
                                label = { Text("Room owner / gamertag") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("onboarding_name_input")
                            )

                            Text("1. Base room vibe", style = MaterialTheme.typography.titleSmall)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                RoomThemePreset.entries.forEach { preset ->
                                    val selected = roomTheme == preset
                                    FilterChip(
                                        selected = selected,
                                        onClick = { applyThemePresetDefaults(preset) },
                                        label = { Text(preset.label) },
                                        leadingIcon = if (selected) {
                                            { Icon(Icons.Outlined.Check, null, Modifier.size(16.dp)) }
                                        } else null
                                    )
                                }
                            }

                            Text("2. Right wall loadout (turn right & zoom in!)", style = MaterialTheme.typography.titleSmall)
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                LoadoutOptionCard(
                                    icon = Icons.Outlined.SportsEsports,
                                    title = "Gaming Gear & Blaster Rack",
                                    subtitle = "Illuminated pegboard with stylized sci-fi FPS blaster props, headset, controller & trophy",
                                    selected = gearWallMode == GearWallMode.GAMING_RACK,
                                    onClick = { applyGearWallTag(GearWallMode.GAMING_RACK) }
                                )
                                LoadoutOptionCard(
                                    icon = Icons.Outlined.AutoAwesome,
                                    title = "Anime & Manga Display",
                                    subtitle = "Collector shelf, stylized katana display, glowing lanterns & manga volumes",
                                    selected = gearWallMode == GearWallMode.ANIME_DISPLAY,
                                    onClick = { applyGearWallTag(GearWallMode.ANIME_DISPLAY) }
                                )
                                LoadoutOptionCard(
                                    icon = Icons.Outlined.MusicNote,
                                    title = "Music & Creative Wall",
                                    subtitle = "Acoustic guitar, vinyl sleeves, studio shelves & art prints",
                                    selected = gearWallMode == GearWallMode.CREATIVE_STUDIO,
                                    onClick = { applyGearWallTag(GearWallMode.CREATIVE_STUDIO) }
                                )
                                LoadoutOptionCard(
                                    icon = Icons.Outlined.MenuBook,
                                    title = "Classic Study Bookshelf",
                                    subtitle = "Floor-to-ceiling reference library synced with your saved books",
                                    selected = gearWallMode == GearWallMode.BOOKSHELF,
                                    onClick = { applyGearWallTag(GearWallMode.BOOKSHELF) }
                                )
                            }
                        }

                        1 -> {
                            StepTitle(
                                title = "Your worlds & inspiration",
                                subtitle = "Tell us what you play, watch, or love — we tune your room around it."
                            )
                            QuestionField(
                                label = "3. Favourite hero or game agent",
                                value = favoriteHero,
                                onValueChange = { favoriteHero = it },
                                placeholder = "e.g., Ghost, Jett, Iron Man, Spider-Man…",
                                suggestions = listOf("Ghost", "Master Chief", "Iron Man", "Spider-Man", "Batman"),
                                maxLength = 100
                            )
                            QuestionField(
                                label = "4. Favourite fictional character",
                                value = favoriteCharacter,
                                onValueChange = { favoriteCharacter = it },
                                placeholder = "e.g., Naruto, Geralt, Sherlock, Totoro…",
                                suggestions = listOf("Naruto", "Geralt", "Sherlock Holmes", "Gojo", "Luke Skywalker"),
                                maxLength = 100
                            )
                            QuestionField(
                                label = "5. Favourite game, movie or series",
                                value = favoriteMovie,
                                onValueChange = { favoriteMovie = it },
                                placeholder = "e.g., Valorant, Call of Duty, Interstellar…",
                                suggestions = listOf("Valorant", "Call of Duty", "Cyberpunk", "Interstellar", "Attack on Titan"),
                                maxLength = 120
                            )
                            QuestionField(
                                label = "6. Your hobbies",
                                value = hobbies,
                                onValueChange = { hobbies = it },
                                placeholder = "FPS Gaming, Coding, Music, Sketching…",
                                suggestions = listOf("FPS Gaming", "Esports", "Coding", "Anime", "Music", "Sketching"),
                                maxLength = 240
                            )
                        }

                        2 -> {
                            StepTitle(
                                title = "Tune your room ambiance",
                                subtitle = "Pick your LED glow, window sky, and mood while sitting in your chair."
                            )
                            Text("7. Accent & LED glow colour", style = MaterialTheme.typography.titleSmall)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                colorSwatches.forEach { (hex, label) ->
                                    val selected = favoriteColorHex.equals(hex, ignoreCase = true)
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                        border = if (selected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clickable { favoriteColorHex = hex }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(20.dp)
                                                    .clip(CircleShape)
                                                    .background(parseHexColor(hex))
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Text(label, style = MaterialTheme.typography.labelMedium)
                                        }
                                    }
                                }
                            }

                            Text("8. Window sky & lighting mood", style = MaterialTheme.typography.titleSmall)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                LightingPreference.entries.forEach { pref ->
                                    FilterChip(
                                        selected = lightingPref == pref,
                                        onClick = { lightingPref = pref },
                                        label = { Text(pref.label) }
                                    )
                                }
                            }

                            QuestionField(
                                label = "9. Atmosphere outside & inside",
                                value = studyEnvironment,
                                onValueChange = { studyEnvironment = it },
                                placeholder = "Rainy Night Cozy, RGB Battlestation…",
                                suggestions = listOf("Rainy Night Cozy", "RGB Battlestation", "Golden Hour Loft", "Quiet & Sunlit", "Cyber Lo-Fi"),
                                maxLength = 80
                            )

                            QuestionField(
                                label = "10. Soundtrack vibe",
                                value = musicGenre,
                                onValueChange = { musicGenre = it },
                                placeholder = "Synthwave, Phonk, Lo-Fi, Classical…",
                                suggestions = listOf("Synthwave", "Phonk", "Lo-Fi Beats", "Classical", "Rock"),
                                maxLength = 80
                            )
                        }

                        else -> {
                            StepTitle(
                                title = "Desk gear & wall poster",
                                subtitle = "Toggle props on your table and walls, or upload your own poster."
                            )
                            QuestionField(
                                label = "11. Main purpose for MySpace",
                                value = mainPurpose,
                                onValueChange = { mainPurpose = it },
                                placeholder = "Gaming & Projects, Exam Prep, Coding…",
                                suggestions = listOf("Gaming & Projects", "Coding", "Exam Prep", "Content Creation", "Daily Planning"),
                                maxLength = 120
                            )
                            QuestionField(
                                label = "12. Preferred pinboard note style",
                                value = notePreference,
                                onValueChange = { notePreference = it },
                                placeholder = "Torn Paper, Sticky Memos, Grid Diagrams…",
                                suggestions = listOf("Torn Paper", "Sticky Memos", "Grid Diagrams", "Ruled Summaries"),
                                maxLength = 120
                            )

                            Text("Desk & room equipment", style = MaterialTheme.typography.titleSmall)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                RoomDecorTags.ALL.forEach { item ->
                                    val selected = decorations.contains(item)
                                    FilterChip(
                                        selected = selected,
                                        onClick = {
                                            if (selected) decorations.remove(item)
                                            else if (decorations.size < 10) decorations.add(item)
                                        },
                                        label = { Text(item) }
                                    )
                                }
                            }

                            Text("Optional: Upload a custom wall poster", style = MaterialTheme.typography.titleSmall)
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        photoPicker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val bmp = refBitmap
                                    if (bmp != null) {
                                        Image(
                                            bitmap = bmp.asImageBitmap(),
                                            contentDescription = "Uploaded reference image",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(64.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                        )
                                    } else {
                                        Surface(
                                            color = MaterialTheme.colorScheme.primaryContainer,
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.size(64.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    Icons.Outlined.AddPhotoAlternate,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                                                )
                                            }
                                        }
                                    }
                                    Spacer(Modifier.width(14.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = when {
                                                isProcessingPhoto -> "Preparing photo…"
                                                refBitmap != null -> "Photo ready for your room wall"
                                                else -> "Choose from device photos"
                                            },
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                        Text(
                                            text = "Otherwise your room gets matching Gaming/Anime/Studio art.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (refBitmap != null) {
                                        IconButton(onClick = { customRefBase64 = "" }) {
                                            Icon(Icons.Outlined.Close, contentDescription = "Remove photo")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (displayError != null) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 4.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = displayError,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = {
                                localPhotoError = null
                                onClearError()
                            }
                        ) {
                            Icon(
                                Icons.Outlined.Close,
                                contentDescription = "Dismiss error",
                                tint = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }
            }

            // Bottom Controls
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (step > 0) {
                    OutlinedButton(
                        onClick = { step -= 1 },
                        enabled = !isSaving,
                        modifier = Modifier.height(52.dp).weight(1f),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text("Back")
                    }
                }
                Button(
                    onClick = {
                        if (step < totalSteps - 1) step += 1
                        else buildAndSave()
                    },
                    enabled = !isSaving && !isProcessingPhoto,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .height(52.dp)
                        .weight(if (step > 0) 2f else 1f)
                        .testTag("onboarding_next_button")
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.5.dp
                        )
                        Spacer(Modifier.width(10.dp))
                        Text("Building your room…", style = MaterialTheme.typography.titleMedium)
                    } else {
                        Text(
                            text = if (step < totalSteps - 1) "Continue" else "Enter My Room",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(Modifier.width(8.dp))
                        Icon(
                            if (step < totalSteps - 1) Icons.AutoMirrored.Filled.ArrowForward else Icons.Outlined.Check,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LoadoutOptionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
        border = if (selected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.size(42.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (selected) {
                Icon(
                    imageVector = Icons.Outlined.Check,
                    contentDescription = "Selected",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun StepTitle(title: String, subtitle: String) {
    Column {
        Text(
            text = title,
            style = MaterialTheme.typography.displayMedium.copy(
                fontFamily = FrauncesFontFamily,
                fontWeight = FontWeight.SemiBold
            ),
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QuestionField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    suggestions: List<String>,
    maxLength: Int = 120
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(label, style = MaterialTheme.typography.titleSmall)
        OutlinedTextField(
            value = value,
            onValueChange = { if (it.length <= maxLength) onValueChange(it) },
            placeholder = { Text(placeholder) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            suggestions.forEach { chip ->
                val selected = value.equals(chip, ignoreCase = true)
                FilterChip(
                    selected = selected,
                    onClick = { onValueChange(chip) },
                    label = { Text(chip, style = MaterialTheme.typography.labelMedium) }
                )
            }
        }
    }
}

private fun blendTint(accentHex: String): String {
    val accent = parseHexColor(accentHex)
    val r = ((accent.red * 0.16f + 0.92f * 0.84f) * 255).toInt().coerceIn(0, 255)
    val g = ((accent.green * 0.16f + 0.90f * 0.84f) * 255).toInt().coerceIn(0, 255)
    val b = ((accent.blue * 0.16f + 0.86f * 0.84f) * 255).toInt().coerceIn(0, 255)
    return String.format("#%02X%02X%02X", r, g, b)
}
