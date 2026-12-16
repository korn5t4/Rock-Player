package com.example.data.preferences

import android.content.Context
import android.content.SharedPreferences
import com.example.data.model.CustomThemeConfig
import com.example.data.model.RepeatMode
import com.example.ui.theme.PlayerSkinTheme
import com.example.ui.theme.PlayerSkins

class PlayerPreferences(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("rock_player_prefs", Context.MODE_PRIVATE)

    var autoPlayOnStart: Boolean
        get() = prefs.getBoolean(KEY_AUTO_PLAY_ON_START, false)
        set(value) = prefs.edit().putBoolean(KEY_AUTO_PLAY_ON_START, value).apply()

    var selectedThemeId: String
        get() = prefs.getString(KEY_SELECTED_THEME_ID, "classic_sfondo") ?: "classic_sfondo"
        set(value) = prefs.edit().putString(KEY_SELECTED_THEME_ID, value).apply()

    var shuffleEnabled: Boolean
        get() = prefs.getBoolean(KEY_SHUFFLE, false)
        set(value) = prefs.edit().putBoolean(KEY_SHUFFLE, value).apply()

    var repeatMode: RepeatMode
        get() {
            val name = prefs.getString(KEY_REPEAT_MODE, RepeatMode.OFF.name)
            return try {
                RepeatMode.valueOf(name ?: RepeatMode.OFF.name)
            } catch (e: Exception) {
                RepeatMode.OFF
            }
        }
        set(value) = prefs.edit().putString(KEY_REPEAT_MODE, value.name).apply()

    var lastSongId: String?
        get() = prefs.getString(KEY_LAST_SONG_ID, null)
        set(value) = prefs.edit().putString(KEY_LAST_SONG_ID, value).apply()

    var lastPositionMs: Long
        get() = prefs.getLong(KEY_LAST_POSITION_MS, 0L)
        set(value) = prefs.edit().putLong(KEY_LAST_POSITION_MS, value).apply()

    var savedFolderUri: String?
        get() = prefs.getString(KEY_SAVED_FOLDER_URI, null)
        set(value) = prefs.edit().putString(KEY_SAVED_FOLDER_URI, value).apply()

    var savedFolderName: String?
        get() = prefs.getString(KEY_SAVED_FOLDER_NAME, null)
        set(value) = prefs.edit().putString(KEY_SAVED_FOLDER_NAME, value).apply()

    var savedFolderTrackCount: Int
        get() = prefs.getInt(KEY_SAVED_FOLDER_TRACK_COUNT, 0)
        set(value) = prefs.edit().putInt(KEY_SAVED_FOLDER_TRACK_COUNT, value).apply()

    var isFolderAuthorized: Boolean
        get() = prefs.getBoolean(KEY_IS_FOLDER_AUTHORIZED, false)
        set(value) = prefs.edit().putBoolean(KEY_IS_FOLDER_AUTHORIZED, value).apply()

    fun clearSavedFolder() {
        prefs.edit()
            .remove(KEY_SAVED_FOLDER_URI)
            .remove(KEY_SAVED_FOLDER_NAME)
            .remove(KEY_SAVED_FOLDER_TRACK_COUNT)
            .remove(KEY_IS_FOLDER_AUTHORIZED)
            .apply()
    }

    var equalizerPreset: String
        get() = prefs.getString(KEY_EQ_PRESET, "Rock") ?: "Rock"
        set(value) = prefs.edit().putString(KEY_EQ_PRESET, value).apply()

    fun saveBandLevels(levels: List<Int>) {
        val joined = levels.joinToString(",")
        prefs.edit().putString(KEY_EQ_BANDS, joined).apply()
    }

    fun getBandLevels(): List<Int> {
        val defaultSetup = listOf(0, 7, 10, 9, 0, 0, 5, 9, 5, 0) // Exact setup from user photo
        val raw = prefs.getString(KEY_EQ_BANDS, null) ?: return defaultSetup
        return try {
            val parsed = raw.split(",").map { it.trim().toInt() }
            if (parsed.size == 10) parsed else defaultSetup
        } catch (e: Exception) {
            defaultSetup
        }
    }

    var lockScreenPlayerEnabled: Boolean
        get() = prefs.getBoolean(KEY_LOCK_SCREEN_PLAYER_ENABLED, true)
        set(value) = prefs.edit().putBoolean(KEY_LOCK_SCREEN_PLAYER_ENABLED, value).apply()

    var wakeScreenOnTrackChange: Boolean
        get() = prefs.getBoolean(KEY_WAKE_SCREEN_ON_TRACK_CHANGE, false)
        set(value) = prefs.edit().putBoolean(KEY_WAKE_SCREEN_ON_TRACK_CHANGE, value).apply()

    var showSongQualityAndType: Boolean
        get() = prefs.getBoolean(KEY_SHOW_SONG_QUALITY_AND_TYPE, false)
        set(value) = prefs.edit().putBoolean(KEY_SHOW_SONG_QUALITY_AND_TYPE, value).apply()

    fun getCustomPresets(): List<com.example.data.model.CustomEqualizerPreset> {
        val raw = prefs.getString(KEY_CUSTOM_EQ_PRESETS, null) ?: return emptyList()
        return try {
            val jsonArray = org.json.JSONArray(raw)
            val list = mutableListOf<com.example.data.model.CustomEqualizerPreset>()
            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.getJSONObject(i)
                com.example.data.model.CustomEqualizerPreset.fromJson(obj)?.let { list.add(it) }
            }
            list
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun saveCustomPreset(preset: com.example.data.model.CustomEqualizerPreset): List<com.example.data.model.CustomEqualizerPreset> {
        val current = getCustomPresets().toMutableList()
        val existingIndex = current.indexOfFirst { it.id == preset.id || it.name.equals(preset.name, ignoreCase = true) }
        if (existingIndex >= 0) {
            current[existingIndex] = preset
        } else {
            current.add(preset)
        }
        val jsonArray = org.json.JSONArray()
        current.forEach { jsonArray.put(it.toJson()) }
        prefs.edit().putString(KEY_CUSTOM_EQ_PRESETS, jsonArray.toString()).apply()
        return current
    }

    fun deleteCustomPreset(id: String): List<com.example.data.model.CustomEqualizerPreset> {
        val current = getCustomPresets().filter { it.id != id }
        val jsonArray = org.json.JSONArray()
        current.forEach { jsonArray.put(it.toJson()) }
        prefs.edit().putString(KEY_CUSTOM_EQ_PRESETS, jsonArray.toString()).apply()
        return current
    }

    fun getCustomThemes(): List<CustomThemeConfig> {
        val raw = prefs.getString(KEY_CUSTOM_THEMES, null) ?: return emptyList()
        return try {
            val jsonArray = org.json.JSONArray(raw)
            val list = mutableListOf<CustomThemeConfig>()
            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.getJSONObject(i)
                CustomThemeConfig.fromJson(obj)?.let { list.add(it) }
            }
            list
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun saveCustomTheme(theme: CustomThemeConfig): List<CustomThemeConfig> {
        val current = getCustomThemes().toMutableList()
        val existingIndex = current.indexOfFirst { it.id == theme.id || it.name.equals(theme.name, ignoreCase = true) }
        if (existingIndex >= 0) {
            current[existingIndex] = theme
        } else {
            current.add(theme)
        }
        val jsonArray = org.json.JSONArray()
        current.forEach { jsonArray.put(it.toJson()) }
        prefs.edit().putString(KEY_CUSTOM_THEMES, jsonArray.toString()).apply()
        return current
    }

    fun deleteCustomTheme(id: String): List<CustomThemeConfig> {
        val current = getCustomThemes().filter { it.id != id }
        val jsonArray = org.json.JSONArray()
        current.forEach { jsonArray.put(it.toJson()) }
        prefs.edit().putString(KEY_CUSTOM_THEMES, jsonArray.toString()).apply()
        return current
    }

    fun getActiveSkin(): PlayerSkinTheme {
        val themeId = selectedThemeId
        val builtIn = PlayerSkins.allSkins.firstOrNull { it.id == themeId }
        if (builtIn != null) return builtIn
        val custom = getCustomThemes().firstOrNull { it.id == themeId }
        return custom?.toPlayerSkinTheme() ?: PlayerSkins.ClassicSfondo
    }

    companion object {
        private const val KEY_AUTO_PLAY_ON_START = "auto_play_on_start"
        private const val KEY_SELECTED_THEME_ID = "selected_theme_id"
        private const val KEY_SHUFFLE = "shuffle_enabled"
        private const val KEY_REPEAT_MODE = "repeat_mode"
        private const val KEY_LAST_SONG_ID = "last_song_id"
        private const val KEY_LAST_POSITION_MS = "last_position_ms"
        private const val KEY_SAVED_FOLDER_URI = "saved_folder_uri"
        private const val KEY_SAVED_FOLDER_NAME = "saved_folder_name"
        private const val KEY_SAVED_FOLDER_TRACK_COUNT = "saved_folder_track_count"
        private const val KEY_IS_FOLDER_AUTHORIZED = "is_folder_authorized"
        private const val KEY_EQ_PRESET = "eq_preset"
        private const val KEY_EQ_BANDS = "eq_bands"
        private const val KEY_CUSTOM_EQ_PRESETS = "custom_eq_presets"
        private const val KEY_CUSTOM_THEMES = "custom_themes"
        private const val KEY_LOCK_SCREEN_PLAYER_ENABLED = "lock_screen_player_enabled"
        private const val KEY_WAKE_SCREEN_ON_TRACK_CHANGE = "wake_screen_on_track_change"
        private const val KEY_SHOW_SONG_QUALITY_AND_TYPE = "show_song_quality_and_type"
    }
}

