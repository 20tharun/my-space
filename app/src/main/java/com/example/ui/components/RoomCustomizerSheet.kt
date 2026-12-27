package com.example.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.BookshelfStyle
import com.example.data.ChairStyle
import com.example.data.CurtainStyle
import com.example.data.DeskStyle
import com.example.data.FloorStyle
import com.example.data.LightingPreference
import com.example.data.PinboardBackground
import com.example.data.PosterStyle
import com.example.data.RoomThemePreset
import com.example.data.UserProfile
import com.example.data.WallTexture
import com.example.data.compressImageToBase64
import com.example.data.parseHexColor
import com.example.ui.theme.FrauncesFontFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RoomCustomizerContent(
    profile: UserProfile,
    onApplyTheme: (RoomThemePreset) -> Unit,
    onUpdateFields: (Map<String, Any>) -> Unit,
    onOpenPreferences: () -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val posterPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val base64 = withContext(Dispatchers.IO) {
                    compressImageToBase64(context, uri, maxDim = 360, quality = 62)
                }
                if (base64 != null) {
                    onUpdateFields(
                        mapOf(
                            "customPosterData" to base64,
                            "posterStyle" to PosterStyle.CUSTOM.name
                        )
                    )
                }
            }
        }
    }

    val wallColors = listOf("#E8E2D7", "#F3F1EC", "#D5DEC9", "#D7DFEA", "#EFE0D0", "#2E2A26", "#1D2230", "#1F2326")
    val ledColors = listOf("#F4B860", "#FF9ECA", "#00E5FF", "#B9E3A6", "#E07A5F", "#E6BE68", "#A78BFA", "#FFFFFF")

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    "Customize Your Room",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontFamily = FrauncesFontFamily,
                        fontWeight = FontWeight.SemiBold
                    )
                )
                Text(
                    "Saved live to your account",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            OutlinedButton(onClick = onOpenPreferences) {
                Icon(Icons.Outlined.Tune, null, Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Quiz")
            }
        }

        SectionLabel("Room Themes")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            RoomThemePreset.entries.forEach { preset ->
                FilterChip(
                    selected = profile.roomTheme == preset.name,
                    onClick = { onApplyTheme(preset) },
                    label = { Text(preset.label) }
                )
            }
        }

        SectionLabel("Right Wall Loadout")
        val currentLoadout = profile.resolveGearWallMode()
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            com.example.data.GearWallMode.entries.forEach { mode ->
                FilterChip(
                    selected = currentLoadout == mode,
                    onClick = {
                        val updated = profile.decorations.toMutableList()
                        updated.remove(com.example.data.RoomDecorTags.GAMING_RACK)
                        updated.remove(com.example.data.RoomDecorTags.ANIME_DISPLAY)
                        updated.remove(com.example.data.RoomDecorTags.STUDIO_GEAR)
                        when (mode) {
                            com.example.data.GearWallMode.GAMING_RACK -> updated.add(0, com.example.data.RoomDecorTags.GAMING_RACK)
                            com.example.data.GearWallMode.ANIME_DISPLAY -> updated.add(0, com.example.data.RoomDecorTags.ANIME_DISPLAY)
                            com.example.data.GearWallMode.CREATIVE_STUDIO -> updated.add(0, com.example.data.RoomDecorTags.STUDIO_GEAR)
                            com.example.data.GearWallMode.BOOKSHELF -> {
                                if (!updated.contains(com.example.data.RoomDecorTags.BOOKSHELF)) {
                                    updated.add(0, com.example.data.RoomDecorTags.BOOKSHELF)
                                }
                            }
                        }
                        onUpdateFields(mapOf("decorations" to updated.distinct().take(10)))
                    },
                    label = { Text(mode.label) }
                )
            }
        }

        SectionLabel("Desk & Ambiance Props")
        val toggleProps = listOf(
            com.example.data.RoomDecorTags.DUAL_MONITORS,
            com.example.data.RoomDecorTags.PC_TOWER,
            com.example.data.RoomDecorTags.HEX_LEDS,
            com.example.data.RoomDecorTags.RAIN_WINDOW,
            com.example.data.RoomDecorTags.LED_STRIP
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            toggleProps.forEach { tag ->
                val active = profile.decorations.contains(tag)
                FilterChip(
                    selected = active,
                    onClick = {
                        val updated = profile.decorations.toMutableList()
                        if (active) updated.remove(tag)
                        else if (updated.size < 10) updated.add(tag)
                        onUpdateFields(mapOf("decorations" to updated.distinct().take(10)))
                    },
                    label = { Text(tag) }
                )
            }
        }

        HorizontalDivider()

        SectionLabel("Wall Colour & Texture")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            wallColors.forEach { hex ->
                val selected = profile.wallColorHex.equals(hex, ignoreCase = true)
                Surface(
                    shape = CircleShape,
                    border = BorderStroke(if (selected) 3.dp else 1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(34.dp)
                        .clickable { onUpdateFields(mapOf("wallColorHex" to hex, "roomTheme" to RoomThemePreset.CUSTOM.name)) }
                ) {
                    Box(Modifier.background(parseHexColor(hex)))
                }
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            WallTexture.entries.forEach { tex ->
                FilterChip(
                    selected = profile.wallTexture == tex.name,
                    onClick = { onUpdateFields(mapOf("wallTexture" to tex.name)) },
                    label = { Text(tex.label) }
                )
            }
        }

        SectionLabel("Floor Design")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FloorStyle.entries.forEach { floor ->
                FilterChip(
                    selected = profile.floorStyle == floor.name,
                    onClick = { onUpdateFields(mapOf("floorStyle" to floor.name)) },
                    label = { Text(floor.label) }
                )
            }
        }

        HorizontalDivider()

        SectionLabel("Lighting & LED Strip")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LightingPreference.entries.forEach { light ->
                FilterChip(
                    selected = profile.lightingPreference == light.name,
                    onClick = { onUpdateFields(mapOf("lightingPreference" to light.name)) },
                    label = { Text(light.label) }
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Ceiling Light", style = MaterialTheme.typography.bodyMedium)
            Switch(
                checked = profile.ceilingLightEnabled,
                onCheckedChange = { onUpdateFields(mapOf("ceilingLightEnabled" to it)) }
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("LED Wall Strip", style = MaterialTheme.typography.bodyMedium)
            Switch(
                checked = profile.ledEnabled,
                onCheckedChange = { onUpdateFields(mapOf("ledEnabled" to it)) }
            )
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            ledColors.forEach { hex ->
                val selected = profile.ledColorHex.equals(hex, ignoreCase = true)
                Surface(
                    shape = CircleShape,
                    border = BorderStroke(if (selected) 3.dp else 1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(32.dp)
                        .clickable { onUpdateFields(mapOf("ledColorHex" to hex, "ledEnabled" to true)) }
                ) {
                    Box(Modifier.background(parseHexColor(hex)))
                }
            }
        }

        HorizontalDivider()

        SectionLabel("Furniture Styles")
        Text("Desk", style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DeskStyle.entries.forEach { s ->
                FilterChip(selected = profile.deskStyle == s.name, onClick = { onUpdateFields(mapOf("deskStyle" to s.name)) }, label = { Text(s.label) })
            }
        }
        Text("Chair", style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ChairStyle.entries.forEach { s ->
                FilterChip(selected = profile.chairStyle == s.name, onClick = { onUpdateFields(mapOf("chairStyle" to s.name)) }, label = { Text(s.label) })
            }
        }
        Text("Bookshelf", style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BookshelfStyle.entries.forEach { s ->
                FilterChip(selected = profile.bookshelfStyle == s.name, onClick = { onUpdateFields(mapOf("bookshelfStyle" to s.name)) }, label = { Text(s.label) })
            }
        }
        Text("Curtains", style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CurtainStyle.entries.forEach { s ->
                FilterChip(selected = profile.curtainStyle == s.name, onClick = { onUpdateFields(mapOf("curtainStyle" to s.name)) }, label = { Text(s.label) })
            }
        }

        HorizontalDivider()

        SectionLabel("Object Sizes")
        var deskScaleSlider by remember(profile.deskScale) {
            mutableFloatStateOf(profile.deskScale.toFloat().coerceIn(0.85f, 1.2f))
        }
        var bookshelfScaleSlider by remember(profile.bookshelfScale) {
            mutableFloatStateOf(profile.bookshelfScale.toFloat().coerceIn(0.75f, 1.25f))
        }
        var plantScaleSlider by remember(profile.plantScale) {
            mutableFloatStateOf(profile.plantScale.toFloat().coerceIn(0.75f, 1.30f))
        }

        Text("Desk Size (${(deskScaleSlider * 100).toInt()}%)", style = MaterialTheme.typography.labelMedium)
        Slider(
            value = deskScaleSlider,
            onValueChange = { deskScaleSlider = it },
            onValueChangeFinished = { onUpdateFields(mapOf("deskScale" to deskScaleSlider.toDouble())) },
            valueRange = 0.85f..1.2f
        )
        Text("Bookshelf Height (${(bookshelfScaleSlider * 100).toInt()}%)", style = MaterialTheme.typography.labelMedium)
        Slider(
            value = bookshelfScaleSlider,
            onValueChange = { bookshelfScaleSlider = it },
            onValueChangeFinished = { onUpdateFields(mapOf("bookshelfScale" to bookshelfScaleSlider.toDouble())) },
            valueRange = 0.75f..1.25f
        )
        Text("Plant Size (${(plantScaleSlider * 100).toInt()}%)", style = MaterialTheme.typography.labelMedium)
        Slider(
            value = plantScaleSlider,
            onValueChange = { plantScaleSlider = it },
            onValueChangeFinished = { onUpdateFields(mapOf("plantScale" to plantScaleSlider.toDouble())) },
            valueRange = 0.75f..1.30f
        )

        HorizontalDivider()

        SectionLabel("Pinboard Surface")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PinboardBackground.entries.forEach { bg ->
                FilterChip(selected = profile.pinboardBackground == bg.name, onClick = { onUpdateFields(mapOf("pinboardBackground" to bg.name)) }, label = { Text(bg.label) })
            }
        }

        SectionLabel("Wall Poster & Custom Photo")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PosterStyle.entries.forEach { p ->
                FilterChip(selected = profile.posterStyle == p.name, onClick = { onUpdateFields(mapOf("posterStyle" to p.name)) }, label = { Text(p.label) })
            }
        }
        OutlinedButton(
            onClick = { posterPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Outlined.AddPhotoAlternate, null, Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Upload Own Wall Poster")
        }

        Spacer(Modifier.height(6.dp))
        Button(
            onClick = onClose,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth().height(50.dp)
        ) {
            Text("Done Customizing")
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary
    )
}
