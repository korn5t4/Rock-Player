package com.example.data.model

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.example.ui.theme.PlayerSkinTheme
import org.json.JSONObject
import java.util.UUID
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Represents a user-created customizable theme built around a personal color palette.
 */
data class CustomThemeConfig(
    val id: String = "custom_theme_${UUID.randomUUID()}",
    val name: String,
    val primaryColorArgb: Long,     // Album frame, primary accents, active tabs
    val secondaryColorArgb: Long,   // Song title, cyan accents, visualizer base
    val highlightColorArgb: Long,   // Play button, peak meters, badges
    val backgroundColorArgb: Long,  // App backdrop (deep dark tint)
    val surfaceColorArgb: Long,     // Cards, bottom bar, dialogs
    val autoHarmonize: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
) {
    fun toPlayerSkinTheme(): PlayerSkinTheme {
        val primary = Color(primaryColorArgb.toInt())
        val secondary = Color(secondaryColorArgb.toInt())
        val highlight = Color(highlightColorArgb.toInt())
        val background = Color(backgroundColorArgb.toInt())
        val surface = Color(surfaceColorArgb.toInt())

        return PlayerSkinTheme(
            id = id,
            name = name,
            backgroundColor = background,
            surfaceColor = surface,
            albumFrameColor = primary,
            textCyanColor = secondary,
            textSecondaryColor = lerp(secondary, Color.White, 0.28f).copy(alpha = 0.85f),
            playButtonColor = highlight,
            controlIconsColor = lerp(Color(0xFFE6E6EC), primary, 0.22f),
            visualizerColor = secondary,
            cardBorderColor = primary.copy(alpha = 0.30f)
        )
    }

    fun toJson(): JSONObject {
        return JSONObject().apply {
            put("id", id)
            put("name", name)
            put("primaryColorArgb", primaryColorArgb)
            put("secondaryColorArgb", secondaryColorArgb)
            put("highlightColorArgb", highlightColorArgb)
            put("backgroundColorArgb", backgroundColorArgb)
            put("surfaceColorArgb", surfaceColorArgb)
            put("autoHarmonize", autoHarmonize)
            put("createdAt", createdAt)
        }
    }

    companion object {
        fun fromJson(json: JSONObject): CustomThemeConfig? {
            return try {
                val id = json.optString("id", "").ifBlank { "custom_theme_${UUID.randomUUID()}" }
                val name = json.optString("name", "Personal Theme").ifBlank { "Personal Theme" }
                val primary = json.optLong("primaryColorArgb", 0xFF00E5FFL)
                val secondary = json.optLong("secondaryColorArgb", 0xFF69F0AEL)
                val highlight = json.optLong("highlightColorArgb", 0xFFFF2A6DL)
                val bg = json.optLong("backgroundColorArgb", 0xFF07090DL)
                val surface = json.optLong("surfaceColorArgb", 0xFF10151EL)
                val autoHarmonize = json.optBoolean("autoHarmonize", true)
                val createdAt = json.optLong("createdAt", System.currentTimeMillis())

                CustomThemeConfig(
                    id = id,
                    name = name,
                    primaryColorArgb = primary,
                    secondaryColorArgb = secondary,
                    highlightColorArgb = highlight,
                    backgroundColorArgb = bg,
                    surfaceColorArgb = surface,
                    autoHarmonize = autoHarmonize,
                    createdAt = createdAt
                )
            } catch (e: Exception) {
                null
            }
        }
    }
}

/**
 * Pure Kotlin color math utilities for generating cohesive dark rock palettes
 * from any user-selected personal color.
 */
object ThemeColorHarmony {

    val PRESET_SWATCHES: List<Pair<String, Long>> = listOf(
        "Electric Cyan" to 0xFF00E5FFL,
        "Solar Yellow" to 0xFFFFF000L,
        "Crimson Red" to 0xFFFF2A42L,
        "Neon Magenta" to 0xFFFF2A85L,
        "Acid Lime" to 0xFF39FF14L,
        "Deep Violet" to 0xFFC77DFFL,
        "Sunset Orange" to 0xFFFF7B00L,
        "Cobalt Blue" to 0xFF3A86FFL,
        "Emerald Mint" to 0xFF00F5D4L,
        "Rose Gold" to 0xFFFF99ACL,
        "Amber Gold" to 0xFFFFC107L,
        "Ice White" to 0xFFE2E8F0L
    )

    fun generateFromPersonalColor(
        personalColorArgb: Long,
        name: String = "My Rock Theme",
        id: String = "custom_theme_${UUID.randomUUID()}"
    ): CustomThemeConfig {
        val primaryOpaque = (personalColorArgb and 0x00FFFFFFL) or 0xFF000000L
        val (h, s, v) = argbToHsv(primaryOpaque)

        // Ensure secondary accent has vibrant separation & high legibility on dark surfaces
        val secondaryHue = (h + 150f) % 360f
        val secondarySat = if (s < 0.12f) 0.55f else s.coerceIn(0.65f, 0.92f)
        val secondaryVal = 0.96f
        val secondaryArgb = hsvToArgb(secondaryHue, secondarySat, secondaryVal)

        // Energetic triadic highlight for play button & hot peaks
        val highlightHue = (h + 225f) % 360f
        val highlightSat = if (s < 0.12f) 0.85f else max(s, 0.80f).coerceIn(0.75f, 1.0f)
        val highlightVal = 0.96f
        val highlightArgb = hsvToArgb(highlightHue, highlightSat, highlightVal)

        // Deep dark tinted studio background & card surface keeping white text crisp
        val bgSat = (s * 0.45f).coerceIn(0.12f, 0.45f)
        val bgArgb = hsvToArgb(h, bgSat, 0.055f)

        val surfaceSat = (s * 0.42f).coerceIn(0.12f, 0.42f)
        val surfaceArgb = hsvToArgb(h, surfaceSat, 0.115f)

        return CustomThemeConfig(
            id = id,
            name = name,
            primaryColorArgb = primaryOpaque,
            secondaryColorArgb = secondaryArgb,
            highlightColorArgb = highlightArgb,
            backgroundColorArgb = bgArgb,
            surfaceColorArgb = surfaceArgb,
            autoHarmonize = true
        )
    }

    fun argbToHsv(argb: Long): Triple<Float, Float, Float> {
        val r = ((argb shr 16) and 0xFF) / 255f
        val g = ((argb shr 8) and 0xFF) / 255f
        val b = (argb and 0xFF) / 255f

        val maxC = max(r, max(g, b))
        val minC = min(r, min(g, b))
        val delta = maxC - minC

        val h = when {
            delta < 0.0001f -> 0f
            maxC == r -> 60f * (((g - b) / delta) % 6f)
            maxC == g -> 60f * (((b - r) / delta) + 2f)
            else -> 60f * (((r - g) / delta) + 4f)
        }.let { if (it < 0f) it + 360f else it }

        val s = if (maxC < 0.0001f) 0f else delta / maxC
        return Triple(h, s, maxC)
    }

    fun hsvToArgb(hue: Float, saturation: Float, value: Float): Long {
        val h = ((hue % 360f) + 360f) % 360f
        val s = saturation.coerceIn(0f, 1f)
        val v = value.coerceIn(0f, 1f)

        val c = v * s
        val x = c * (1f - abs(((h / 60f) % 2f) - 1f))
        val m = v - c

        val (r1, g1, b1) = when {
            h < 60f -> Triple(c, x, 0f)
            h < 120f -> Triple(x, c, 0f)
            h < 180f -> Triple(0f, c, x)
            h < 240f -> Triple(0f, x, c)
            h < 300f -> Triple(x, 0f, c)
            else -> Triple(c, 0f, x)
        }

        val r = ((r1 + m) * 255f).roundToInt().coerceIn(0, 255)
        val g = ((g1 + m) * 255f).roundToInt().coerceIn(0, 255)
        val b = ((b1 + m) * 255f).roundToInt().coerceIn(0, 255)

        return (0xFFL shl 24) or (r.toLong() shl 16) or (g.toLong() shl 8) or b.toLong()
    }

    fun toHexString(argb: Long): String {
        val rgb = argb and 0x00FFFFFFL
        return "#%06X".format(rgb)
    }

    fun parseHexColor(input: String): Long? {
        val cleaned = input.trim().removePrefix("#")
        if (cleaned.length != 6) return null
        return try {
            val rgb = cleaned.toLong(16)
            0xFF000000L or rgb
        } catch (e: NumberFormatException) {
            null
        }
    }
}
