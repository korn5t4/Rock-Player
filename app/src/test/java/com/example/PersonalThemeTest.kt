package com.example

import android.content.Context
import androidx.compose.ui.graphics.toArgb
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.CustomThemeConfig
import com.example.data.model.ThemeColorHarmony
import com.example.data.preferences.PlayerPreferences
import com.example.ui.theme.PlayerSkins
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PersonalThemeTest {

    @Test
    fun testColorHarmonyAndHexUtilities() {
        val personalColor = 0xFF00E5FFL
        val generated = ThemeColorHarmony.generateFromPersonalColor(
            personalColorArgb = personalColor,
            name = "Neon Sky"
        )

        assertEquals("Neon Sky", generated.name)
        assertEquals(personalColor, generated.primaryColorArgb)
        assertTrue(generated.autoHarmonize)

        // Ensure background and surface stay dark for white text legibility
        val (_, _, bgVal) = ThemeColorHarmony.argbToHsv(generated.backgroundColorArgb)
        val (_, _, surfVal) = ThemeColorHarmony.argbToHsv(generated.surfaceColorArgb)
        assertTrue("Background brightness should stay dark ($bgVal)", bgVal < 0.15f)
        assertTrue("Surface brightness should stay dark ($surfVal)", surfVal < 0.20f)

        // Convert to PlayerSkinTheme
        val skin = generated.toPlayerSkinTheme()
        assertEquals("Neon Sky", skin.name)
        assertEquals(personalColor.toInt(), skin.albumFrameColor.toArgb())

        // Hex parsing & formatting
        assertEquals("#00E5FF", ThemeColorHarmony.toHexString(personalColor))
        assertEquals(0xFFFF2A85L, ThemeColorHarmony.parseHexColor("#FF2A85"))
        assertEquals(0xFF39FF14L, ThemeColorHarmony.parseHexColor("39ff14"))
    }

    @Test
    fun testPersonalThemePersistenceAndActiveSkinResolution() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = PlayerPreferences(context)

        // Clean up any existing custom themes
        prefs.getCustomThemes().forEach { prefs.deleteCustomTheme(it.id) }
        assertTrue(prefs.getCustomThemes().isEmpty())

        // Create and save a personal theme
        val personalTheme = ThemeColorHarmony.generateFromPersonalColor(
            personalColorArgb = 0xFFFF2A85L,
            name = "My Magenta Rock"
        )
        val afterSave = prefs.saveCustomTheme(personalTheme)
        assertEquals(1, afterSave.size)
        assertEquals("My Magenta Rock", afterSave[0].name)

        // JSON serialization check
        val roundTrip = CustomThemeConfig.fromJson(personalTheme.toJson())
        assertNotNull(roundTrip)
        assertEquals(personalTheme.primaryColorArgb, roundTrip?.primaryColorArgb)
        assertEquals(personalTheme.secondaryColorArgb, roundTrip?.secondaryColorArgb)

        // Select custom theme and verify getActiveSkin resolves it
        prefs.selectedThemeId = personalTheme.id
        val activeSkin = prefs.getActiveSkin()
        assertEquals(personalTheme.id, activeSkin.id)
        assertEquals("My Magenta Rock", activeSkin.name)
        assertEquals(0xFFFF2A85.toInt(), activeSkin.albumFrameColor.toArgb())

        // Update existing theme by name/id
        val updated = personalTheme.copy(primaryColorArgb = 0xFF39FF14L)
        val afterUpdate = prefs.saveCustomTheme(updated)
        assertEquals("Updating should not duplicate", 1, afterUpdate.size)
        assertEquals(0xFF39FF14L, afterUpdate[0].primaryColorArgb)

        // Delete active custom theme and ensure safe fallback to ClassicSfondo
        val afterDelete = prefs.deleteCustomTheme(personalTheme.id)
        assertTrue(afterDelete.isEmpty())
        val fallback = prefs.getActiveSkin()
        assertEquals(PlayerSkins.ClassicSfondo.id, fallback.id)
    }
}
