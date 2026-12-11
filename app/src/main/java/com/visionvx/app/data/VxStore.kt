package com.visionvx.app.data

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONObject

/**
 * One place for every VISION VX preference. Values persist to SharedPreferences
 * and are mirrored in Compose state so screens update as soon as a setting changes.
 */
class VxStore(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences("visionvx_prefs", Context.MODE_PRIVATE)

    var onboardingDone by mutableStateOf(prefs.getBoolean("onboarding_done", false))
        private set

    fun completeOnboarding() {
        onboardingDone = true
        prefs.edit().putBoolean("onboarding_done", true).apply()
    }

    // ---- Theme -----------------------------------------------------------
    var charcoalTheme by mutableStateOf(prefs.getBoolean("theme_charcoal", false))
        private set

    fun setCharcoalTheme(value: Boolean) {
        charcoalTheme = value
        prefs.edit().putBoolean("theme_charcoal", value).apply()
    }

    // ---- Floating overlay ------------------------------------------------
    var overlayEnabled by mutableStateOf(prefs.getBoolean("overlay_enabled", false))
        private set

    fun setOverlayEnabled(value: Boolean) {
        overlayEnabled = value
        prefs.edit().putBoolean("overlay_enabled", value).apply()
    }

    var overlayButtonDp by mutableStateOf(prefs.getInt("overlay_size", 44))
        private set

    fun setOverlayButtonDp(value: Int) {
        overlayButtonDp = value
        prefs.edit().putInt("overlay_size", value).apply()
    }

    var overlayAlpha by mutableStateOf(prefs.getFloat("overlay_alpha", 0.9f))
        private set

    fun setOverlayAlpha(value: Float) {
        overlayAlpha = value
        prefs.edit().putFloat("overlay_alpha", value).apply()
    }

    var overlayOnLeft by mutableStateOf(prefs.getBoolean("overlay_left", false))
        private set

    fun setOverlayOnLeft(value: Boolean) {
        overlayOnLeft = value
        prefs.edit().putBoolean("overlay_left", value).apply()
    }

    var overlayYFraction by mutableStateOf(prefs.getFloat("overlay_y", 0.35f))
        private set

    fun setOverlayYFraction(value: Float) {
        overlayYFraction = value
        prefs.edit().putFloat("overlay_y", value).apply()
    }

    // ---- Crosshair -------------------------------------------------------
    var crosshairStyle by mutableStateOf(prefs.getString("xh_style", "dot") ?: "dot")
        private set

    fun setCrosshairStyle(value: String) {
        crosshairStyle = value
        prefs.edit().putString("xh_style", value).apply()
    }

    var crosshairColor by mutableStateOf(prefs.getInt("xh_color", 0xFF39FF14.toInt()))
        private set

    fun setCrosshairColor(value: Int) {
        crosshairColor = value
        prefs.edit().putInt("xh_color", value).apply()
    }

    var crosshairSizeDp by mutableStateOf(prefs.getInt("xh_size", 24))
        private set

    fun setCrosshairSizeDp(value: Int) {
        crosshairSizeDp = value
        prefs.edit().putInt("xh_size", value).apply()
    }

    var crosshairAlpha by mutableStateOf(prefs.getFloat("xh_alpha", 0.9f))
        private set

    fun setCrosshairAlpha(value: Float) {
        crosshairAlpha = value
        prefs.edit().putFloat("xh_alpha", value).apply()
    }

    var crosshairOverlay by mutableStateOf(prefs.getBoolean("xh_overlay", false))
        private set

    fun setCrosshairOverlay(value: Boolean) {
        crosshairOverlay = value
        prefs.edit().putBoolean("xh_overlay", value).apply()
    }

    // ---- Sound radar (training mode only) --------------------------------
    var soundSilent by mutableStateOf(prefs.getBoolean("snd_silent", false))
        private set

    fun setSoundSilent(value: Boolean) {
        soundSilent = value
        prefs.edit().putBoolean("snd_silent", value).apply()
    }

    var soundVolume by mutableStateOf(prefs.getFloat("snd_volume", 0.6f))
        private set

    fun setSoundVolume(value: Float) {
        soundVolume = value
        prefs.edit().putFloat("snd_volume", value).apply()
    }

    var soundVoiceCues by mutableStateOf(prefs.getBoolean("snd_voice", true))
        private set

    fun setSoundVoiceCues(value: Boolean) {
        soundVoiceCues = value
        prefs.edit().putBoolean("snd_voice", value).apply()
    }

    var soundSharpTone by mutableStateOf(prefs.getBoolean("snd_sharp", false))
        private set

    fun setSoundSharpTone(value: Boolean) {
        soundSharpTone = value
        prefs.edit().putBoolean("snd_sharp", value).apply()
    }

    // ---- Voice and notifications -----------------------------------------
    var dndGaming by mutableStateOf(prefs.getBoolean("dnd_gaming", false))
        private set

    fun setDndGaming(value: Boolean) {
        dndGaming = value
        prefs.edit().putBoolean("dnd_gaming", value).apply()
    }

    var voiceLanguage by mutableStateOf(prefs.getString("voice_lang", "en") ?: "en")
        private set

    fun setVoiceLanguage(value: String) {
        voiceLanguage = value
        prefs.edit().putString("voice_lang", value).apply()
    }

    // ---- Sensitivity profiles --------------------------------------------
    var profiles by mutableStateOf(
        SensitivityProfile.listFromJson(prefs.getString("sens_profiles", "[]") ?: "[]")
    )
        private set

    fun upsertProfile(profile: SensitivityProfile) {
        val updated = profiles.toMutableList()
        val index = updated.indexOfFirst { it.id == profile.id }
        if (index >= 0) updated[index] = profile else updated.add(profile)
        profiles = updated
        persistProfiles()
    }

    fun deleteProfile(id: String) {
        profiles = profiles.filterNot { it.id == id }
        persistProfiles()
    }

    private fun persistProfiles() {
        prefs.edit().putString("sens_profiles", SensitivityProfile.listToJson(profiles)).apply()
    }

    // ---- Backup, restore and reset ---------------------------------------
    /** Serialises every VISION VX preference into a typed JSON document. */
    fun exportJson(): String {
        val data = JSONObject()
        for ((key, value) in prefs.all) {
            val entry = when (value) {
                is Boolean -> JSONObject().put("t", "b").put("v", value)
                is Int -> JSONObject().put("t", "i").put("v", value)
                is Float -> JSONObject().put("t", "f").put("v", value.toDouble())
                is String -> JSONObject().put("t", "s").put("v", value)
                else -> null
            }
            if (entry != null) data.put(key, entry)
        }
        return JSONObject()
            .put("app", "VISION VX")
            .put("format", 1)
            .put("prefs", data)
            .toString(2)
    }

    /** Replaces current preferences with a backup. Returns false if the text is not a valid backup. */
    fun importJson(text: String): Boolean = try {
        val data = JSONObject(text).getJSONObject("prefs")
        val editor = prefs.edit()
        editor.clear()
        data.keys().forEach { key ->
            val entry = data.getJSONObject(key)
            when (entry.getString("t")) {
                "b" -> editor.putBoolean(key, entry.getBoolean("v"))
                "i" -> editor.putInt(key, entry.getInt("v"))
                "f" -> editor.putFloat(key, entry.getDouble("v").toFloat())
                "s" -> editor.putString(key, entry.getString("v"))
            }
        }
        editor.commit()
    } catch (e: Exception) {
        false
    }

    /** Clears all VISION VX preferences on this device. */
    fun resetAll() {
        prefs.edit().clear().commit()
    }
}
