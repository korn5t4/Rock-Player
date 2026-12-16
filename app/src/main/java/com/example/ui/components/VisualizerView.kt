package com.example.ui.components

import android.net.Uri
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.SurroundSound
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.example.data.model.VisualizerMode
import com.example.ui.theme.PlayerSkinTheme
import kotlinx.coroutines.flow.StateFlow
import kotlin.math.cos
import kotlin.math.sin

// Precomputed decibel reference lines for the spectrum bars canvas (0dB top, -6dB, -12dB, -18dB)
private val SPECTRUM_GRID_LINES = floatArrayOf(0.15f, 0.40f, 0.65f, 0.85f)

// Precomputed 16 spoke unit vectors (cos, sin) to eliminate all runtime trigonometry allocations/calculations
private val SPOKE_COS_SIN = Array(16) { k ->
    val angle = (k.toDouble() / 16.0) * 2.0 * Math.PI
    Pair(cos(angle).toFloat(), sin(angle).toFloat())
}

@Composable
fun RealTimeVisualizerView(
    bars: FloatArray,
    waveform: FloatArray,
    mode: VisualizerMode,
    skin: PlayerSkinTheme,
    isPlaying: Boolean,
    onModeChange: (VisualizerMode) -> Unit,
    albumArtUri: Uri? = null,
    peaks: FloatArray? = null,
    barsFlow: StateFlow<FloatArray>? = null,
    peaksFlow: StateFlow<FloatArray>? = null,
    waveformFlow: StateFlow<FloatArray>? = null,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(skin.surfaceColor)
            .border(1.dp, skin.cardBorderColor, RoundedCornerShape(16.dp))
            .padding(12.dp)
            .testTag("visualizer_container")
    ) {
        // Mode Selector Chips isolated into a separate composable to prevent 60 FPS recomposition of chips and labels
        VisualizerModeSelectorRow(
            mode = mode,
            isPlaying = isPlaying,
            skin = skin,
            onModeChange = onModeChange
        )

        Spacer(modifier = Modifier.height(10.dp))

        // Visualizer Canvas & Artwork Container — only subscribes to the active mode's flow!
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(110.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFF070709))
                .border(1.dp, Color(0x22FFFFFF), RoundedCornerShape(10.dp))
        ) {
            when (mode) {
                VisualizerMode.SPECTRUM_BARS -> {
                    if (barsFlow != null) {
                        val barsState = barsFlow.collectAsState()
                        val peaksState = peaksFlow?.collectAsState()
                        SpectrumBarsCanvas(
                            barsProvider = { barsState.value },
                            peaksProvider = { peaksState?.value ?: peaks },
                            skin = skin
                        )
                    } else {
                        SpectrumBarsCanvas(
                            barsProvider = { bars },
                            peaksProvider = { peaks },
                            skin = skin
                        )
                    }
                }
                VisualizerMode.WAVEFORM -> {
                    if (waveformFlow != null) {
                        val waveState = waveformFlow.collectAsState()
                        WaveformCanvas(
                            waveformProvider = { waveState.value },
                            skin = skin
                        )
                    } else {
                        WaveformCanvas(
                            waveformProvider = { waveform },
                            skin = skin
                        )
                    }
                }
                VisualizerMode.ROCK_PULSE -> {
                    val activeBars = if (barsFlow != null) barsFlow.collectAsState().value else bars
                    RockPulseCanvas(
                        bars = activeBars,
                        skin = skin,
                        isPlaying = isPlaying,
                        albumArtUri = albumArtUri
                    )
                }
            }
        }
    }
}

@Composable
private fun VisualizerModeSelectorRow(
    mode: VisualizerMode,
    isPlaying: Boolean,
    skin: PlayerSkinTheme,
    onModeChange: (VisualizerMode) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(if (isPlaying) Color(0xFF00FF66) else Color(0xFFFF5252))
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = if (isPlaying) "REAL-TIME SPECTRUM" else "SPECTRUM PAUSED",
                color = skin.textCyanColor,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                fontFamily = FontFamily.Monospace
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            FilterChip(
                selected = mode == VisualizerMode.SPECTRUM_BARS,
                onClick = { onModeChange(VisualizerMode.SPECTRUM_BARS) },
                label = { Text("Bars", fontSize = 10.sp) },
                leadingIcon = { Icon(Icons.Default.GraphicEq, contentDescription = null, modifier = Modifier.size(12.dp)) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = skin.albumFrameColor.copy(alpha = 0.3f),
                    selectedLabelColor = skin.albumFrameColor,
                    selectedLeadingIconColor = skin.albumFrameColor,
                    containerColor = Color.Transparent,
                    labelColor = Color.Gray
                ),
                modifier = Modifier.testTag("visualizer_mode_bars")
            )

            FilterChip(
                selected = mode == VisualizerMode.WAVEFORM,
                onClick = { onModeChange(VisualizerMode.WAVEFORM) },
                label = { Text("Wave", fontSize = 10.sp) },
                leadingIcon = { Icon(Icons.AutoMirrored.Filled.ShowChart, contentDescription = null, modifier = Modifier.size(12.dp)) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = skin.textCyanColor.copy(alpha = 0.3f),
                    selectedLabelColor = skin.textCyanColor,
                    selectedLeadingIconColor = skin.textCyanColor,
                    containerColor = Color.Transparent,
                    labelColor = Color.Gray
                ),
                modifier = Modifier.testTag("visualizer_mode_wave")
            )

            FilterChip(
                selected = mode == VisualizerMode.ROCK_PULSE,
                onClick = { onModeChange(VisualizerMode.ROCK_PULSE) },
                label = { Text("Art Pulse", fontSize = 10.sp) },
                leadingIcon = { Icon(Icons.Default.SurroundSound, contentDescription = null, modifier = Modifier.size(12.dp)) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = skin.playButtonColor.copy(alpha = 0.3f),
                    selectedLabelColor = skin.playButtonColor,
                    selectedLeadingIconColor = skin.playButtonColor,
                    containerColor = Color.Transparent,
                    labelColor = Color.Gray
                ),
                modifier = Modifier.testTag("visualizer_mode_pulse")
            )
        }
    }
}

@Composable
private fun SpectrumBarsCanvas(
    barsProvider: () -> FloatArray,
    peaksProvider: () -> FloatArray?,
    skin: PlayerSkinTheme,
    modifier: Modifier = Modifier
) {
    val barColors = remember(skin.playButtonColor, skin.albumFrameColor, skin.visualizerColor) {
        listOf(
            skin.playButtonColor,  // Hot red peak
            skin.albumFrameColor,  // Rock yellow
            skin.visualizerColor   // Cyan base
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .drawWithCache {
                val spacing = 2.5.dp.toPx()
                val barBrush = Brush.verticalGradient(
                    colors = barColors,
                    startY = 0f,
                    endY = size.height
                )
                val barCornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                val peakCornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx())
                val peakHeight = 2.dp.toPx()
                val peakOffset = 1.5.dp.toPx()
                val gridYs = FloatArray(SPECTRUM_GRID_LINES.size) { i ->
                    size.height * SPECTRUM_GRID_LINES[i]
                }

                onDrawBehind {
                    val bars = barsProvider()
                    val peaks = peaksProvider()
                    val count = bars.size.coerceAtLeast(1)
                    val totalSpacing = spacing * (count - 1)
                    val barWidth = ((size.width - totalSpacing) / count).coerceAtLeast(2f)

                    for (i in gridYs.indices) {
                        val yPos = gridYs[i]
                        drawLine(
                            color = Color(0x15FFFFFF),
                            start = Offset(0f, yPos),
                            end = Offset(size.width, yPos),
                            strokeWidth = 1f
                        )
                    }

                    for (i in bars.indices) {
                        val magnitude = bars[i].coerceIn(0.04f, 1f)
                        val barHeight = size.height * magnitude
                        val x = i * (barWidth + spacing)
                        val y = size.height - barHeight

                        drawRoundRect(
                            brush = barBrush,
                            topLeft = Offset(x, y),
                            size = Size(barWidth, barHeight),
                            cornerRadius = barCornerRadius
                        )

                        val peakMagnitude = (peaks?.getOrNull(i) ?: magnitude).coerceIn(magnitude, 1f)
                        val peakY = (size.height - (size.height * peakMagnitude) - peakOffset).coerceAtLeast(0f)

                        drawRoundRect(
                            color = Color.White,
                            topLeft = Offset(x, peakY),
                            size = Size(barWidth, peakHeight),
                            cornerRadius = peakCornerRadius
                        )
                    }
                }
            }
    )
}

@Composable
private fun WaveformCanvas(
    waveformProvider: () -> FloatArray,
    skin: PlayerSkinTheme,
    modifier: Modifier = Modifier
) {
    val path = remember { Path() }
    val fillPath = remember { Path() }

    val fillColors = remember(skin.visualizerColor) {
        listOf(
            skin.visualizerColor.copy(alpha = 0.25f),
            Color.Transparent
        )
    }

    val waveColors = remember(skin.albumFrameColor, skin.visualizerColor, skin.playButtonColor) {
        listOf(
            skin.albumFrameColor,
            skin.visualizerColor,
            skin.playButtonColor
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 6.dp, vertical = 4.dp)
            .drawWithCache {
                val fillBrush = Brush.verticalGradient(colors = fillColors)
                val waveBrush = Brush.horizontalGradient(colors = waveColors)
                val waveStroke = Stroke(width = 2.5.dp.toPx())
                val zeroLineWidth = 1.dp.toPx()

                onDrawBehind {
                    val waveform = waveformProvider()
                    if (waveform.isEmpty()) return@onDrawBehind

                    val centerY = size.height / 2f
                    val stepX = size.width / (waveform.size - 1).coerceAtLeast(1)

                    path.reset()
                    fillPath.reset()
                    fillPath.moveTo(0f, centerY)

                    for (i in waveform.indices) {
                        val x = i * stepX
                        val amp = waveform[i].coerceIn(-1f, 1f)
                        val y = centerY + amp * (size.height / 2.2f)

                        if (i == 0) {
                            path.moveTo(x, y)
                        } else {
                            path.lineTo(x, y)
                        }
                        fillPath.lineTo(x, y)
                    }

                    fillPath.lineTo(size.width, centerY)
                    fillPath.close()

                    drawPath(
                        path = fillPath,
                        brush = fillBrush
                    )

                    drawPath(
                        path = path,
                        brush = waveBrush,
                        style = waveStroke
                    )

                    drawLine(
                        color = Color(0x33FFFFFF),
                        start = Offset(0f, centerY),
                        end = Offset(size.width, centerY),
                        strokeWidth = zeroLineWidth
                    )
                }
            }
    )
}

@Composable
private fun RockPulseCanvas(
    bars: FloatArray,
    skin: PlayerSkinTheme,
    isPlaying: Boolean,
    albumArtUri: Uri? = null,
    modifier: Modifier = Modifier
) {
    // Zero-allocation bass energy calculation (first 4 bars)
    val bassEnergy = if (bars.size >= 4) {
        ((bars[0] + bars[1] + bars[2] + bars[3]) / 4f).coerceIn(0.1f, 1f)
    } else if (bars.isNotEmpty()) {
        var sum = 0f
        for (i in bars.indices) sum += bars[i]
        (sum / bars.size).coerceIn(0.1f, 1f)
    } else 0.2f

    val animatedRadius by animateFloatAsState(
        targetValue = if (isPlaying) bassEnergy else 0.15f,
        animationSpec = tween(durationMillis = 80),
        label = "pulse_anim"
    )

    // Continuous vinyl spinning animation only when music is actively playing (0 GPU/frame ticks while paused)
    val spinAnim = remember { Animatable(0f) }
    LaunchedEffect(isPlaying) {
        if (isPlaying) {
            val start = spinAnim.value % 360f
            spinAnim.snapTo(start)
            spinAnim.animateTo(
                targetValue = start + 360f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 8000, easing = LinearEasing),
                    repeatMode = androidx.compose.animation.core.RepeatMode.Restart
                )
            )
        } else {
            spinAnim.stop()
        }
    }
    val currentRotation = spinAnim.value % 360f

    val context = LocalContext.current

    val fallbackCoreColors = remember(skin.albumFrameColor, skin.playButtonColor) {
        listOf(skin.albumFrameColor, skin.playButtonColor)
    }

    val pulseArtRequest = remember(albumArtUri) {
        albumArtUri?.let {
            ImageRequest.Builder(context)
                .data(it)
                .crossfade(true)
                .diskCachePolicy(CachePolicy.ENABLED)
                .memoryCachePolicy(CachePolicy.ENABLED)
                .build()
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val centerX = size.width / 2f
            val centerY = size.height / 2f
            val maxR = size.height / 2.1f

            // Outer pulsing rings
            val ring1 = (animatedRadius * maxR).coerceAtLeast(10f)
            val ring2 = (animatedRadius * maxR * 0.7f).coerceAtLeast(8f)
            val ring3 = (animatedRadius * maxR * 0.4f).coerceAtLeast(6f)

            drawCircle(
                color = skin.playButtonColor.copy(alpha = 0.15f),
                radius = ring1,
                center = Offset(centerX, centerY)
            )
            drawCircle(
                color = skin.albumFrameColor.copy(alpha = 0.25f),
                radius = ring2,
                center = Offset(centerX, centerY)
            )
            drawCircle(
                color = skin.visualizerColor.copy(alpha = 0.4f),
                radius = ring3,
                center = Offset(centerX, centerY)
            )

            // Fallback central core if no album art URI is present
            if (albumArtUri == null) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = fallbackCoreColors,
                        center = Offset(centerX, centerY),
                        radius = 16.dp.toPx()
                    ),
                    radius = 14.dp.toPx(),
                    center = Offset(centerX, centerY)
                )
            }

            // Sound radiating spokes using precomputed SPOKE_COS_SIN unit vectors (0 trig calls per frame)
            val innerSpokeRadius = if (albumArtUri != null) 28.dp.toPx() else ring3
            val spokeLenBase = ring2
            val spokeColor = skin.visualizerColor.copy(alpha = 0.8f)
            val spokeStrokeWidth = 2.dp.toPx()
            val extraSpokeLength = 22.dp.toPx()

            for (k in 0 until 16) {
                val cosSin = SPOKE_COS_SIN[k]
                val mag = bars.getOrElse(k % bars.size) { 0.3f }
                val spokeLen = spokeLenBase + (mag * extraSpokeLength)

                val startX = centerX + (innerSpokeRadius * cosSin.first)
                val startY = centerY + (innerSpokeRadius * cosSin.second)
                val endX = centerX + (spokeLen * cosSin.first)
                val endY = centerY + (spokeLen * cosSin.second)

                drawLine(
                    color = spokeColor,
                    start = Offset(startX, startY),
                    end = Offset(endX, endY),
                    strokeWidth = spokeStrokeWidth
                )
            }
        }

        // Center Album Art Vinyl Badge for all picture extensions
        if (pulseArtRequest != null) {
            val pulsingSize = (44.dp + (animatedRadius * 14).dp).coerceIn(42.dp, 58.dp)

            Box(
                modifier = Modifier
                    .size(pulsingSize)
                    .graphicsLayer(rotationZ = currentRotation)
                    .clip(CircleShape)
                    .background(Color(0xFF0F0F12))
                    .border(2.dp, skin.albumFrameColor, CircleShape)
                    .shadow(elevation = 6.dp, shape = CircleShape),
                contentAlignment = Alignment.Center
            ) {
                AsyncImage(
                    model = pulseArtRequest,
                    contentDescription = "Album Art Visualizer",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                )

                // Vinyl Center Hole & Ring Accent
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF141418))
                        .border(1.5.dp, skin.albumFrameColor, CircleShape)
                )
            }
        }
    }
}

