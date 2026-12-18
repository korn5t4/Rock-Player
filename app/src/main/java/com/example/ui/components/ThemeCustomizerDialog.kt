package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.CustomThemeConfig
import com.example.data.model.ThemeColorHarmony

private enum class ThemeColorRole(val label: String) {
    PRIMARY("Main Accent"),
    SECONDARY("Track & Viz"),
    HIGHLIGHT("Play Button"),
    BACKGROUND("Backdrop"),
    SURFACE("Card Surface")
}

@Composable
fun ThemeCustomizerDialog(
    initialTheme: CustomThemeConfig?,
    existingCustomThemes: List<CustomThemeConfig>,
    onDismiss: () -> Unit,
    onSaveTheme: (CustomThemeConfig) -> Unit
) {
    val seedConfig = remember(initialTheme) {
        initialTheme ?: ThemeColorHarmony.generateFromPersonalColor(
            personalColorArgb = 0xFF00E5FFL,
            name = "Personal Rock ${existingCustomThemes.size + 1}"
        )
    }

    var themeName by remember { mutableStateOf(seedConfig.name) }
    var primaryArgb by remember { mutableStateOf(seedConfig.primaryColorArgb) }
    var secondaryArgb by remember { mutableStateOf(seedConfig.secondaryColorArgb) }
    var highlightArgb by remember { mutableStateOf(seedConfig.highlightColorArgb) }
    var backgroundArgb by remember { mutableStateOf(seedConfig.backgroundColorArgb) }
    var surfaceArgb by remember { mutableStateOf(seedConfig.surfaceColorArgb) }
    var autoHarmonize by remember { mutableStateOf(seedConfig.autoHarmonize) }

    var selectedRole by remember { mutableStateOf(ThemeColorRole.PRIMARY) }

    fun activeRoleArgb(): Long = when (selectedRole) {
        ThemeColorRole.PRIMARY -> primaryArgb
        ThemeColorRole.SECONDARY -> secondaryArgb
        ThemeColorRole.HIGHLIGHT -> highlightArgb
        ThemeColorRole.BACKGROUND -> backgroundArgb
        ThemeColorRole.SURFACE -> surfaceArgb
    }

    val initialHsv = remember(selectedRole) { ThemeColorHarmony.argbToHsv(activeRoleArgb()) }
    var hue by remember(selectedRole) { mutableFloatStateOf(initialHsv.first) }
    var saturation by remember(selectedRole) { mutableFloatStateOf(initialHsv.second) }
    var brightness by remember(selectedRole) { mutableFloatStateOf(initialHsv.third) }
    var hexInput by remember(selectedRole) { mutableStateOf(ThemeColorHarmony.toHexString(activeRoleArgb())) }

    val applyColorChange: (Long) -> Unit = { newArgb ->
        when (selectedRole) {
            ThemeColorRole.PRIMARY -> {
                if (autoHarmonize) {
                    val harmonized = ThemeColorHarmony.generateFromPersonalColor(
                        personalColorArgb = newArgb,
                        name = themeName,
                        id = seedConfig.id
                    )
                    primaryArgb = harmonized.primaryColorArgb
                    secondaryArgb = harmonized.secondaryColorArgb
                    highlightArgb = harmonized.highlightColorArgb
                    backgroundArgb = harmonized.backgroundColorArgb
                    surfaceArgb = harmonized.surfaceColorArgb
                } else {
                    primaryArgb = newArgb
                }
            }
            ThemeColorRole.SECONDARY -> secondaryArgb = newArgb
            ThemeColorRole.HIGHLIGHT -> highlightArgb = newArgb
            ThemeColorRole.BACKGROUND -> backgroundArgb = newArgb
            ThemeColorRole.SURFACE -> surfaceArgb = newArgb
        }
        val (h, s, v) = ThemeColorHarmony.argbToHsv(newArgb)
        hue = h
        saturation = s
        brightness = v
        hexInput = ThemeColorHarmony.toHexString(newArgb)
    }

    val syncFromHsv: (Float, Float, Float) -> Unit = { h, s, v ->
        hue = h
        saturation = s
        brightness = v
        val argb = ThemeColorHarmony.hsvToArgb(h, s, v)
        hexInput = ThemeColorHarmony.toHexString(argb)
        when (selectedRole) {
            ThemeColorRole.PRIMARY -> {
                if (autoHarmonize) {
                    val harmonized = ThemeColorHarmony.generateFromPersonalColor(
                        personalColorArgb = argb,
                        name = themeName,
                        id = seedConfig.id
                    )
                    primaryArgb = harmonized.primaryColorArgb
                    secondaryArgb = harmonized.secondaryColorArgb
                    highlightArgb = harmonized.highlightColorArgb
                    backgroundArgb = harmonized.backgroundColorArgb
                    surfaceArgb = harmonized.surfaceColorArgb
                } else {
                    primaryArgb = argb
                }
            }
            ThemeColorRole.SECONDARY -> secondaryArgb = argb
            ThemeColorRole.HIGHLIGHT -> highlightArgb = argb
            ThemeColorRole.BACKGROUND -> backgroundArgb = argb
            ThemeColorRole.SURFACE -> surfaceArgb = argb
        }
    }

    val previewConfig = CustomThemeConfig(
        id = seedConfig.id,
        name = themeName.trim().ifBlank { "Personal Theme" },
        primaryColorArgb = primaryArgb,
        secondaryColorArgb = secondaryArgb,
        highlightColorArgb = highlightArgb,
        backgroundColorArgb = backgroundArgb,
        surfaceColorArgb = surfaceArgb,
        autoHarmonize = autoHarmonize
    )
    val previewSkin = previewConfig.toPlayerSkinTheme()

    val isOverwrite = remember(themeName, existingCustomThemes, initialTheme) {
        val trimmed = themeName.trim()
        existingCustomThemes.any {
            it.name.equals(trimmed, ignoreCase = true) && it.id != initialTheme?.id
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(previewSkin.albumFrameColor.copy(alpha = 0.22f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.ColorLens,
                        contentDescription = null,
                        tint = previewSkin.albumFrameColor,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = if (initialTheme != null) "Edit Personal Theme" else "Personal Color Theme",
                        color = Color.White,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = FontFamily.Monospace
                    )
                    Text(
                        text = "Customize with your signature color",
                        color = Color.LightGray,
                        fontSize = 11.sp
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 1. Live Mini Player Preview Card
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(previewSkin.backgroundColor)
                        .border(1.5.dp, previewSkin.cardBorderColor, RoundedCornerShape(12.dp))
                        .padding(10.dp)
                        .testTag("theme_live_preview")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(previewSkin.surfaceColor)
                            .border(1.dp, previewSkin.cardBorderColor, RoundedCornerShape(10.dp))
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(previewSkin.albumFrameColor)
                                    .padding(3.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(Color(0xFF101014)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.ic_rock_medallion),
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "LIVE PREVIEW",
                                    color = previewSkin.albumFrameColor,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace
                                )
                                Text(
                                    text = themeName.ifBlank { "My Rock Theme" },
                                    color = previewSkin.textCyanColor,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Black,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "02:14 / 04:08 • FLAC",
                                    color = previewSkin.textSecondaryColor,
                                    fontSize = 10.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(previewSkin.playButtonColor)
                                .border(1.5.dp, Color.White.copy(alpha = 0.4f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.PlayArrow,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }

                // 2. Theme Name Input
                OutlinedTextField(
                    value = themeName,
                    onValueChange = { themeName = it },
                    label = { Text("Theme Name", color = previewSkin.albumFrameColor) },
                    placeholder = { Text("e.g. Electric Crimson, Midnight Neon") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = previewSkin.albumFrameColor,
                        unfocusedBorderColor = Color(0x55FFFFFF),
                        cursorColor = previewSkin.albumFrameColor
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_theme_name_input")
                )

                if (isOverwrite) {
                    Text(
                        text = "⚠️ Another personal theme with this name will be updated.",
                        color = Color(0xFFFFB74D),
                        fontSize = 11.sp
                    )
                }

                // 3. Auto-Harmonize Switch
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF14161C))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = previewSkin.albumFrameColor,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "Auto-Harmonize Palette",
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Build matching dark theme from Main Accent",
                                color = Color.Gray,
                                fontSize = 10.sp
                            )
                        }
                    }
                    Switch(
                        checked = autoHarmonize,
                        onCheckedChange = { enabled ->
                            autoHarmonize = enabled
                            if (enabled) {
                                val harmonized = ThemeColorHarmony.generateFromPersonalColor(
                                    personalColorArgb = primaryArgb,
                                    name = themeName,
                                    id = seedConfig.id
                                )
                                secondaryArgb = harmonized.secondaryColorArgb
                                highlightArgb = harmonized.highlightColorArgb
                                backgroundArgb = harmonized.backgroundColorArgb
                                surfaceArgb = harmonized.surfaceColorArgb
                                selectedRole = ThemeColorRole.PRIMARY
                            }
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = previewSkin.albumFrameColor,
                            checkedTrackColor = previewSkin.albumFrameColor.copy(alpha = 0.4f)
                        ),
                        modifier = Modifier.testTag("switch_auto_harmonize")
                    )
                }

                // 4. Color Role Selector Pills
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ThemeColorRole.entries.forEach { role ->
                        val roleArgb = when (role) {
                            ThemeColorRole.PRIMARY -> primaryArgb
                            ThemeColorRole.SECONDARY -> secondaryArgb
                            ThemeColorRole.HIGHLIGHT -> highlightArgb
                            ThemeColorRole.BACKGROUND -> backgroundArgb
                            ThemeColorRole.SURFACE -> surfaceArgb
                        }
                        val isSelected = selectedRole == role
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isSelected) Color(0xFF2B2F3A) else Color(0xFF14161C))
                                .border(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) Color(roleArgb.toInt()) else Color(0x33FFFFFF),
                                    shape = RoundedCornerShape(8.dp)
                                )
                                .clickable {
                                    selectedRole = role
                                    if (role != ThemeColorRole.PRIMARY) {
                                        autoHarmonize = false
                                    }
                                    val hsv = ThemeColorHarmony.argbToHsv(roleArgb)
                                    hue = hsv.first
                                    saturation = hsv.second
                                    brightness = hsv.third
                                    hexInput = ThemeColorHarmony.toHexString(roleArgb)
                                }
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                                .testTag("theme_role_${role.name}")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(Color(roleArgb.toInt()))
                                    .border(1.dp, Color.White.copy(alpha = 0.6f), CircleShape)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = role.label,
                                color = if (isSelected) Color.White else Color.LightGray,
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                }

                // 5. Quick Personal Color Swatches (for bright accents)
                if (selectedRole != ThemeColorRole.BACKGROUND && selectedRole != ThemeColorRole.SURFACE) {
                    Text(
                        text = "QUICK PERSONAL COLORS",
                        color = Color.LightGray,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ThemeColorHarmony.PRESET_SWATCHES.forEach { (label, swatchArgb) ->
                            val isMatch = (activeRoleArgb() and 0x00FFFFFFL) == (swatchArgb and 0x00FFFFFFL)
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(Color(swatchArgb.toInt()))
                                    .border(
                                        width = if (isMatch) 2.5.dp else 1.dp,
                                        color = if (isMatch) Color.White else Color.White.copy(alpha = 0.35f),
                                        shape = CircleShape
                                    )
                                    .clickable { applyColorChange(swatchArgb) }
                                    .testTag("swatch_${label.lowercase().replace(" ", "_")}"),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isMatch) {
                                    Icon(
                                        Icons.Default.Check,
                                        contentDescription = label,
                                        tint = Color.Black,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // 6. Custom HSV Sliders (Hue, Saturation, Brightness)
                val isDarkLayer = selectedRole == ThemeColorRole.BACKGROUND || selectedRole == ThemeColorRole.SURFACE
                val minVal = if (isDarkLayer) 0.02f else 0.35f
                val maxVal = if (isDarkLayer) 0.24f else 1.0f

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "HUE (${hue.toInt()}°)",
                        color = Color.LightGray,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace
                    )
                    GradientColorSlider(
                        fraction = (hue / 360f).coerceIn(0f, 1f),
                        colors = listOf(
                            Color.Red,
                            Color.Yellow,
                            Color.Green,
                            Color.Cyan,
                            Color.Blue,
                            Color.Magenta,
                            Color.Red
                        ),
                        onFractionChange = { f -> syncFromHsv(f * 360f, saturation, brightness.coerceIn(minVal, maxVal)) },
                        modifier = Modifier.testTag("slider_theme_hue")
                    )

                    Text(
                        text = "SATURATION (${(saturation * 100).toInt()}%)",
                        color = Color.LightGray,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace
                    )
                    GradientColorSlider(
                        fraction = saturation.coerceIn(0f, 1f),
                        colors = listOf(
                            Color(ThemeColorHarmony.hsvToArgb(hue, 0f, brightness.coerceIn(minVal, maxVal)).toInt()),
                            Color(ThemeColorHarmony.hsvToArgb(hue, 1f, brightness.coerceIn(minVal, maxVal)).toInt())
                        ),
                        onFractionChange = { f -> syncFromHsv(hue, f, brightness.coerceIn(minVal, maxVal)) },
                        modifier = Modifier.testTag("slider_theme_saturation")
                    )

                    Text(
                        text = if (isDarkLayer) "STUDIO DARKNESS (${(brightness * 100).toInt()}%)" else "BRIGHTNESS (${(brightness * 100).toInt()}%)",
                        color = Color.LightGray,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace
                    )
                    val valFraction = ((brightness.coerceIn(minVal, maxVal) - minVal) / (maxVal - minVal)).coerceIn(0f, 1f)
                    GradientColorSlider(
                        fraction = valFraction,
                        colors = listOf(
                            Color(ThemeColorHarmony.hsvToArgb(hue, saturation, minVal).toInt()),
                            Color(ThemeColorHarmony.hsvToArgb(hue, saturation, maxVal).toInt())
                        ),
                        onFractionChange = { f ->
                            val newV = minVal + f * (maxVal - minVal)
                            syncFromHsv(hue, saturation, newV)
                        },
                        modifier = Modifier.testTag("slider_theme_brightness")
                    )
                }

                // 7. Hex Color Code Input
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(activeRoleArgb().toInt()))
                            .border(1.5.dp, Color.White.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                    )
                    OutlinedTextField(
                        value = hexInput,
                        onValueChange = { raw ->
                            val filtered = raw.uppercase().take(7)
                            hexInput = filtered
                            ThemeColorHarmony.parseHexColor(filtered)?.let { parsed ->
                                applyColorChange(parsed)
                            }
                        },
                        label = { Text("Hex Color", color = Color.LightGray, fontSize = 11.sp) },
                        placeholder = { Text("#00E5FF") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = previewSkin.albumFrameColor,
                            unfocusedBorderColor = Color(0x44FFFFFF)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("theme_hex_input")
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val finalName = themeName.trim().ifBlank { "Personal Theme" }
                    onSaveTheme(previewConfig.copy(name = finalName))
                },
                enabled = themeName.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = previewSkin.albumFrameColor,
                    contentColor = Color.Black
                ),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.testTag("confirm_save_theme_button")
            ) {
                Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Save & Apply", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("cancel_save_theme_button")
            ) {
                Text("Cancel", color = Color.LightGray)
            }
        },
        containerColor = Color(0xFF1B1D24),
        shape = RoundedCornerShape(16.dp)
    )
}

@Composable
private fun GradientColorSlider(
    fraction: Float,
    colors: List<Color>,
    onFractionChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val latestOnFractionChange by rememberUpdatedState(onFractionChange)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(26.dp)
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val f = (offset.x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
                    latestOnFractionChange(f)
                }
            }
            .pointerInput(Unit) {
                detectDragGestures { change, _ ->
                    change.consume()
                    val f = (change.position.x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
                    latestOnFractionChange(f)
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val trackHeight = 14.dp.toPx()
            val top = (size.height - trackHeight) / 2f
            drawRoundRect(
                brush = Brush.horizontalGradient(colors = colors),
                topLeft = Offset(0f, top),
                size = Size(size.width, trackHeight),
                cornerRadius = CornerRadius(trackHeight / 2f, trackHeight / 2f)
            )
            drawRoundRect(
                color = Color(0x55FFFFFF),
                topLeft = Offset(0f, top),
                size = Size(size.width, trackHeight),
                cornerRadius = CornerRadius(trackHeight / 2f, trackHeight / 2f),
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.dp.toPx())
            )

            val thumbX = (fraction.coerceIn(0f, 1f) * size.width)
                .coerceIn(8.dp.toPx(), (size.width - 8.dp.toPx()).coerceAtLeast(8.dp.toPx()))
            val centerY = size.height / 2f
            drawCircle(
                color = Color.Black.copy(alpha = 0.6f),
                radius = 10.dp.toPx(),
                center = Offset(thumbX, centerY)
            )
            drawCircle(
                color = Color.White,
                radius = 8.dp.toPx(),
                center = Offset(thumbX, centerY)
            )
        }
    }
}
