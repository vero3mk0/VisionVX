package com.visionvx.app.ui

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.unit.dp

private const val MATRIX_GLYPHS = "01ABCDEF<>+=*#%&"
private const val TRAIL = 9

/**
 * Light green "digital rain" drawn behind the app. It is decoration only: it does not read
 * or react to anything on the device, and it is drawn at low opacity so text stays readable.
 */
@Composable
fun MatrixRain(modifier: Modifier = Modifier) {
    var frameNanos by remember { mutableStateOf(0L) }
    LaunchedEffect(Unit) {
        while (true) {
            withFrameNanos { frameNanos = it }
        }
    }
    val paint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.MONOSPACE
            color = android.graphics.Color.rgb(0x39, 0xFF, 0x14)
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val t = frameNanos / 1_000_000_000.0
        val cell = 18.dp.toPx()
        paint.textSize = 14.dp.toPx()
        val native = drawContext.canvas.nativeCanvas
        val columns = (size.width / cell).toInt() + 1
        val rows = (size.height / cell).toInt() + TRAIL + 4
        for (c in 0 until columns) {
            val speed = 0.5 + (c * 37 % 90) / 100.0
            val head = (t * speed + c * 3.7) % rows
            for (i in 0 until TRAIL) {
                val row = head - i
                if (row < 0) continue
                val fade = 1f - i.toFloat() / TRAIL
                paint.alpha = (fade * 0.28f * 255).toInt()
                val index = Math.floorMod(c * 13 + row.toInt() * 7 + (t * 5).toInt(), MATRIX_GLYPHS.length)
                native.drawText(
                    MATRIX_GLYPHS[index].toString(),
                    c * cell,
                    (row.toFloat() + 1f) * cell,
                    paint,
                )
            }
        }
    }
}
