package com.example.data.model

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * Represents a user-created personal equalizer preset with 10 custom frequency band levels.
 */
data class CustomEqualizerPreset(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val levels: List<Int>, // 10 bands: 31.25Hz to 16kHz (-12 dB to +12 dB)
    val createdAt: Long = System.currentTimeMillis()
) {
    fun toJson(): JSONObject {
        return JSONObject().apply {
            put("id", id)
            put("name", name)
            put("createdAt", createdAt)
            val arr = JSONArray()
            levels.forEach { arr.put(it) }
            put("levels", arr)
        }
    }

    val summaryString: String
        get() = levels.joinToString(" ") { if (it > 0) "+$it" else "$it" }

    companion object {
        fun fromJson(json: JSONObject): CustomEqualizerPreset? {
            return try {
                val id = json.optString("id", UUID.randomUUID().toString())
                val name = json.optString("name", "Personal Preset")
                val createdAt = json.optLong("createdAt", System.currentTimeMillis())
                val arr = json.optJSONArray("levels")
                val levels = mutableListOf<Int>()
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        levels.add(arr.getInt(i))
                    }
                }
                while (levels.size < 10) levels.add(0)
                CustomEqualizerPreset(
                    id = id,
                    name = name,
                    levels = levels.take(10),
                    createdAt = createdAt
                )
            } catch (e: Exception) {
                null
            }
        }
    }
}
