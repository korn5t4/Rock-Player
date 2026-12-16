package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.audio.RockAudioEngine
import com.example.data.model.CustomEqualizerPreset
import com.example.data.preferences.PlayerPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PersonalPresetTest {

    @Test
    fun testPersonalPresetSaveAndRetrieve() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = PlayerPreferences(context)

        // Clear existing
        prefs.getCustomPresets().forEach { prefs.deleteCustomPreset(it.id) }
        assertTrue("Initially should have no custom presets", prefs.getCustomPresets().isEmpty())

        // Save a new personal preset
        val myPunchPreset = CustomEqualizerPreset(
            name = "My Heavy Punch",
            levels = listOf(2, 8, 11, 7, 1, 0, 4, 8, 6, 2)
        )
        val afterSave = prefs.saveCustomPreset(myPunchPreset)
        assertEquals(1, afterSave.size)
        assertEquals("My Heavy Punch", afterSave[0].name)
        assertEquals(listOf(2, 8, 11, 7, 1, 0, 4, 8, 6, 2), afterSave[0].levels)

        // Retrieve directly
        val retrieved = prefs.getCustomPresets()
        assertEquals(1, retrieved.size)
        assertEquals("My Heavy Punch", retrieved[0].name)
        assertEquals(10, retrieved[0].levels.size)

        // Update the preset with the same name
        val updatedPreset = myPunchPreset.copy(
            levels = listOf(3, 9, 12, 8, 2, 1, 5, 9, 7, 3)
        )
        val afterUpdate = prefs.saveCustomPreset(updatedPreset)
        assertEquals("Updating same preset should not create duplicate", 1, afterUpdate.size)
        assertEquals(12, afterUpdate[0].levels[2])

        // Add a second preset
        val carPreset = CustomEqualizerPreset(
            name = "Car Audio Rock",
            levels = listOf(4, 7, 9, 5, 0, 0, 3, 7, 8, 5)
        )
        prefs.saveCustomPreset(carPreset)
        assertEquals(2, prefs.getCustomPresets().size)

        // Delete the first preset
        val afterDelete = prefs.deleteCustomPreset(myPunchPreset.id)
        assertEquals(1, afterDelete.size)
        assertEquals("Car Audio Rock", afterDelete[0].name)
    }

    @Test
    fun testAudioEngineAppliesPersonalPreset() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val engine = RockAudioEngine.getInstance(context)
        val prefs = PlayerPreferences(context)

        val customLevels = listOf(5, 8, 10, 6, 1, 0, 4, 8, 9, 6)
        val preset = CustomEqualizerPreset(
            name = "Studio Monitor",
            levels = customLevels
        )
        prefs.saveCustomPreset(preset)

        // Apply personal preset directly
        engine.applyCustomPresetLevels(customLevels, "Studio Monitor")
        assertEquals("Studio Monitor", engine.currentPreset.value)

        val bands = engine.equalizerBands.value
        assertEquals(10, bands.size)
        assertEquals(5, bands[0].levelDb)
        assertEquals(8, bands[1].levelDb)
        assertEquals(10, bands[2].levelDb)
        assertEquals(6, bands[9].levelDb)

        // Apply by name through applyPreset
        engine.applyPreset("Studio Monitor")
        assertEquals("Studio Monitor", engine.currentPreset.value)
        assertEquals(10, engine.equalizerBands.value[2].levelDb)
    }
}
