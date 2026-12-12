package com.redeq.app

import android.content.Context

class EqStorage(context: Context) {
    private val prefs = context.getSharedPreferences("redeq_prefs", Context.MODE_PRIVATE)

    var enabled: Boolean
        get() = prefs.getBoolean("enabled", true)
        set(value) = prefs.edit().putBoolean("enabled", value).apply()

    var activePresetId: String
        get() = prefs.getString("active_preset", EqPresets.MUSIC.id) ?: EqPresets.MUSIC.id
        set(value) = prefs.edit().putString("active_preset", value).apply()

    var preampDb: Float
        get() = prefs.getFloat("preamp_db", EqPresets.MUSIC.preampDb)
        set(value) = prefs.edit().putFloat("preamp_db", value).apply()

    fun getBands(): FloatArray {
        val raw = prefs.getString("bands_db", null) ?: return EqPresets.MUSIC.bandsDb.copyOf()
        val parts = raw.split(",")
        if (parts.size != 10) return EqPresets.MUSIC.bandsDb.copyOf()
        return FloatArray(10) { idx -> parts[idx].toFloatOrNull() ?: 0f }
    }

    fun saveBands(bands: FloatArray) {
        val encoded = bands.joinToString(",") { it.toString() }
        prefs.edit().putString("bands_db", encoded).apply()
    }

    fun applyPreset(preset: EqPreset) {
        activePresetId = preset.id
        preampDb = preset.preampDb
        saveBands(preset.bandsDb)
    }
}
