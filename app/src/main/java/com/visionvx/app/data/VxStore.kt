package com.visionvx.app.data

import android.content.Context
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import org.json.JSONObject

/**
 * One place for every VISION VX preference. Values persist to SharedPreferences
 * and are mirrored in Compose state so screens update as soon as a setting changes.
 *
 * Each setting has a private state holder, a read-only getter, and a setX function.
 * The state holders are private so their generated JVM setters never clash with setX.
 */
class VxStore(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences("visionvx_prefs", Context.MODE_PRIVATE)

    // ---- Onboarding -----------------------------------------------------
    private val onboardingState: MutableState<Boolean> =
        mutableStateOf(prefs.getBoolean("onboarding_done", false))
    val onboardingDone: Boolean get() = onboardingState.value

    fun completeOnboarding() {
        onboardingState.value = true
        prefs.edit().putBoolean("onboarding_done", true).apply()
    }

    // ---- Theme -----------------------------------------------------------
    private val charcoalState = mutableStateOf(prefs.getBoolean("theme_charcoal", false))
    val charcoalTheme: Boolean get() = charcoalState.value

    fun setCharcoalTheme(value: Boolean) {
        charcoalState.value = value
        prefs.edit().putBoolean("theme_charcoal", value).apply()
    }

    // ---- Floating overlay ------------------------------------------------
    private val overlayEnabledState = mutableStateOf(prefs.getBoolean("overlay_enabled", false))
    val overlayEnabled: Boolean get() = overlayEnabledState.value

    fun setOverlayEnabled(value: Boolean) {
        overlayEnabledState.value = value
        prefs.edit().putBoolean("overlay_enabled", value).apply()
    }

    private val overlayButtonDpState = mutableStateOf(prefs.getInt("overlay_size", 44))
    val overlayButtonDp: Int get() = overlayButtonDpState.value

    fun setOverlayButtonDp(value: Int) {
        overlayButtonDpState.value = value
        prefs.edit().putInt("overlay_size", value).apply()
    }

    private val overlayAlphaState = mutableStateOf(prefs.getFloat("overlay_alpha", 0.9f))
    val overlayAlpha: Float get() = overlayAlphaState.value

    fun setOverlayAlpha(value: Float) {
        overlayAlphaState.value = value
        prefs.edit().putFloat("overlay_alpha", value).apply()
    }

    private val overlayOnLeftState = mutableStateOf(prefs.getBoolean("overlay_left", false))
    val overlayOnLeft: Boolean get() = overlayOnLeftState.value

    fun setOverlayOnLeft(value: Boolean) {
        overlayOnLeftState.value = value
        prefs.edit().putBoolean("overlay_left", value).apply()
    }

    private val overlayYState = mutableStateOf(prefs.getFloat("overlay_y", 0.35f))
    val overlayYFraction: Float get() = overlayYState.value

    fun setOverlayYFraction(value: Float) {
        overlayYState.value = value
        prefs.edit().putFloat("overlay_y", value).apply()
    }

    // ---- Crosshair -------------------------------------------------------
    private val xhStyleState = mutableStateOf(prefs.getString("xh_style", "dot") ?: "dot")
    val crosshairStyle: String get() = xhStyleState.value

    fun setCrosshairStyle(value: String) {
        xhStyleState.value = value
        prefs.edit().putString("xh_style", value).apply()
    }

    private val xhColorState = mutableStateOf(prefs.getInt("xh_color", 0xFF39FF14.toInt()))
    val crosshairColor: Int get() = xhColorState.value

    fun setCrosshairColor(value: Int) {
        xhColorState.value = value
        prefs.edit().putInt("xh_color", value).apply()
    }

    private val xhSizeState = mutableStateOf(prefs.getInt("xh_size", 24))
    val crosshairSizeDp: Int get() = xhSizeState.value

    fun setCrosshairSizeDp(value: Int) {
        xhSizeState.value = value
        prefs.edit().putInt("xh_size", value).apply()
    }

    private val xhAlphaState = mutableStateOf(prefs.getFloat("xh_alpha", 0.9f))
    val crosshairAlpha: Float get() = xhAlphaState.value

    fun setCrosshairAlpha(value: Float) {
        xhAlphaState.value = value
        prefs.edit().putFloat("xh_alpha", value).apply()
    }

    private val xhOverlayState = mutableStateOf(prefs.getBoolean("xh_overlay", false))
    val crosshairOverlay: Boolean get() = xhOverlayState.value

    fun setCrosshairOverlay(value: Boolean) {
        xhOverlayState.value = value
        prefs.edit().putBoolean("xh_overlay", value).apply()
    }

    // ---- Sound radar (training mode only) --------------------------------
    private val sndSilentState = mutableStateOf(prefs.getBoolean("snd_silent", false))
    val soundSilent: Boolean get() = sndSilentState.value

    fun setSoundSilent(value: Boolean) {
        sndSilentState.value = value
        prefs.edit().putBoolean("snd_silent", value).apply()
    }

    private val sndVolumeState = mutableStateOf(prefs.getFloat("snd_volume", 0.6f))
    val soundVolume: Float get() = sndVolumeState.value

    fun setSoundVolume(value: Float) {
        sndVolumeState.value = value
        prefs.edit().putFloat("snd_volume", value).apply()
    }

    private val sndVoiceState = mutableStateOf(prefs.getBoolean("snd_voice", true))
    val soundVoiceCues: Boolean get() = sndVoiceState.value

    fun setSoundVoiceCues(value: Boolean) {
        sndVoiceState.value = value
        prefs.edit().putBoolean("snd_voice", value).apply()
    }

    private val sndSharpState = mutableStateOf(prefs.getBoolean("snd_sharp", false))
    val soundSharpTone: Boolean get() = sndSharpState.value

    fun setSoundSharpTone(value: Boolean) {
        sndSharpState.value = value
        prefs.edit().putBoolean("snd_sharp", value).apply()
    }

    // ---- Voice and notifications -----------------------------------------
    private val dndState = mutableStateOf(prefs.getBoolean("dnd_gaming", false))
    val dndGaming: Boolean get() = dndState.value

    fun setDndGaming(value: Boolean) {
        dndState.value = value
        prefs.edit().putBoolean("dnd_gaming", value).apply()
    }

    private val voiceLangState = mutableStateOf(prefs.getString("voice_lang", "en") ?: "en")
    val voiceLanguage: String get() = voiceLangState.value

    fun setVoiceLanguage(value: String) {
        voiceLangState.value = value
        prefs.edit().putString("voice_lang", value).apply()
    }

    // ---- Sensitivity profiles --------------------------------------------
    private val profilesState = mutableStateOf(
        SensitivityProfile.listFromJson(prefs.getString("sens_profiles", "[]") ?: "[]")
    )
    val profiles: List<SensitivityProfile> get() = profilesState.value

    fun upsertProfile(profile: SensitivityProfile) {
        val updated = profiles.toMutableList()
        val index = updated.indexOfFirst { it.id == profile.id }
        if (index >= 0) updated[index] = profile else updated.add(profile)
        profilesState.value = updated
        persistProfiles()
    }

    fun deleteProfile(id: String) {
        profilesState.value = profiles.filterNot { it.id == id }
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
