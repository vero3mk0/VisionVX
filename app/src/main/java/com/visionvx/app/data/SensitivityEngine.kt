package com.visionvx.app.data

import androidx.annotation.StringRes
import com.visionvx.app.R
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID
import kotlin.math.roundToInt

/** Every slot the sensitivity screen covers. Keys are stable for saved profiles. */
enum class SensSlot(val key: String, @StringRes val labelRes: Int) {
    CAMERA("camera", R.string.sens_camera),
    ADS("ads", R.string.sens_ads),
    GYRO("gyro", R.string.sens_gyro),
    RED_DOT("red_dot", R.string.sens_red_dot),
    X2("x2", R.string.sens_2x),
    X3("x3", R.string.sens_3x),
    X4("x4", R.string.sens_4x),
    X6("x6", R.string.sens_6x),
    X8("x8", R.string.sens_8x),
}

enum class PlayStyle(val key: String, @StringRes val labelRes: Int, val factor: Double) {
    BALANCED("balanced", R.string.sens_style_balanced, 1.00),
    AGGRESSIVE("aggressive", R.string.sens_style_aggressive, 1.10),
    PRECISION("precision", R.string.sens_style_precision, 0.85);

    companion object {
        fun fromKey(key: String): PlayStyle = entries.firstOrNull { it.key == key } ?: BALANCED
    }
}

/**
 * Starting-point recommendations on a 0 to 100 scale. The adjustment uses screen size
 * only, because that is the device factor that changes how far a swipe travels.
 * Values are not guaranteed to match your game's slider range or your hands.
 */
object SensitivityEngine {

    const val REFERENCE_INCHES = 6.4

    private val BASE = mapOf(
        SensSlot.CAMERA to 50,
        SensSlot.ADS to 46,
        SensSlot.GYRO to 40,
        SensSlot.RED_DOT to 46,
        SensSlot.X2 to 44,
        SensSlot.X3 to 41,
        SensSlot.X4 to 38,
        SensSlot.X6 to 34,
        SensSlot.X8 to 30,
    )

    fun recommend(diagonalInches: Double?, style: PlayStyle): Map<String, Int> {
        // Larger screens mean more travel per swipe, so starting values go down slightly.
        val delta = ((diagonalInches ?: REFERENCE_INCHES) - REFERENCE_INCHES)
            .let { (it * -3.0).coerceIn(-6.0, 6.0) }
        return SensSlot.entries.associate { slot ->
            val raw = (BASE.getValue(slot) + delta) * style.factor
            slot.key to raw.roundToInt().coerceIn(1, 100)
        }
    }
}

/**
 * A saved set of values. [history] keeps up to [MAX_HISTORY] earlier versions so the
 * user can step back after a change.
 */
data class SensitivityProfile(
    val id: String,
    val name: String,
    val style: String,
    val values: Map<String, Int>,
    val history: List<Map<String, Int>> = emptyList(),
) {
    fun withNewValues(newValues: Map<String, Int>): SensitivityProfile = copy(
        values = newValues,
        history = (listOf(values) + history).take(MAX_HISTORY),
    )

    fun restorePrevious(): SensitivityProfile? {
        val previous = history.firstOrNull() ?: return null
        return copy(values = previous, history = history.drop(1))
    }

    companion object {
        const val MAX_HISTORY = 5

        fun create(name: String, style: PlayStyle, values: Map<String, Int>) = SensitivityProfile(
            id = UUID.randomUUID().toString(),
            name = name,
            style = style.key,
            values = values,
        )

        fun listToJson(list: List<SensitivityProfile>): String {
            val array = JSONArray()
            list.forEach { p ->
                array.put(
                    JSONObject()
                        .put("id", p.id)
                        .put("name", p.name)
                        .put("style", p.style)
                        .put("values", mapToJson(p.values))
                        .put("history", JSONArray(p.history.map { mapToJson(it) }))
                )
            }
            return array.toString()
        }

        fun listFromJson(text: String): List<SensitivityProfile> = try {
            val array = JSONArray(text)
            (0 until array.length()).map { i ->
                val o = array.getJSONObject(i)
                val history = o.optJSONArray("history") ?: JSONArray()
                SensitivityProfile(
                    id = o.getString("id"),
                    name = o.getString("name"),
                    style = o.optString("style", "balanced"),
                    values = mapFromJson(o.getJSONObject("values")),
                    history = (0 until history.length()).map { mapFromJson(history.getJSONObject(it)) },
                )
            }
        } catch (e: Exception) {
            emptyList()
        }

        private fun mapToJson(map: Map<String, Int>): JSONObject =
            JSONObject().also { o -> map.forEach { (k, v) -> o.put(k, v) } }

        private fun mapFromJson(o: JSONObject): Map<String, Int> =
            o.keys().asSequence().associateWith { o.getInt(it) }
    }
}
