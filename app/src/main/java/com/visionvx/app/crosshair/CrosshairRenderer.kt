package com.visionvx.app.crosshair

import android.graphics.Canvas
import android.graphics.Paint
import kotlin.math.max

enum class CrosshairStyle(val key: String) {
    DOT("dot"),
    CIRCLE("circle"),
    PLUS("plus"),
    X("x");

    companion object {
        fun fromKey(key: String): CrosshairStyle = entries.firstOrNull { it.key == key } ?: DOT
    }
}

/**
 * Draws a visual guide only. Used by the in-app preview and the optional on-screen
 * overlay. Nothing here reads the game, targets anything, or moves with the game.
 */
object CrosshairRenderer {

    fun draw(
        canvas: Canvas,
        kind: CrosshairStyle,
        centerX: Float,
        centerY: Float,
        sizePx: Float,
        argb: Int,
        alphaFraction: Float,
    ) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = argb
            alpha = (alphaFraction.coerceIn(0f, 1f) * 255).toInt()
            strokeWidth = max(2f, sizePx / 10f)
            strokeCap = Paint.Cap.ROUND
            style = Paint.Style.STROKE
        }
        val r = sizePx / 2f
        when (kind) {
            CrosshairStyle.DOT -> {
                paint.style = Paint.Style.FILL
                canvas.drawCircle(centerX, centerY, max(2f, sizePx / 8f), paint)
            }
            CrosshairStyle.CIRCLE -> canvas.drawCircle(centerX, centerY, r, paint)
            CrosshairStyle.PLUS -> {
                canvas.drawLine(centerX - r, centerY, centerX + r, centerY, paint)
                canvas.drawLine(centerX, centerY - r, centerX, centerY + r, paint)
            }
            CrosshairStyle.X -> {
                canvas.drawLine(centerX - r, centerY - r, centerX + r, centerY + r, paint)
                canvas.drawLine(centerX + r, centerY - r, centerX - r, centerY + r, paint)
            }
        }
    }
}
