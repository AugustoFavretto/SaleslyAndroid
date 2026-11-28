package com.br.salesly.tasks.presentation.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import kotlin.math.ceil

private val LightWallpaper = Color(0xFFEFEAE2)
private val DarkWallpaper = Color(0xFF0B141A)

/** A subtle, locally drawn chat wallpaper; it needs no network or image asset. */
@Composable
internal fun TaskChatWallpaper(dark: Boolean, patterned: Boolean, modifier: Modifier = Modifier,
                               content: @Composable BoxScope.() -> Unit) {
    val ink = if (dark) Color(0xFF6B7B80).copy(alpha = 0.12f)
        else Color(0xFFB8AFA2).copy(alpha = 0.22f)
    val background = if (patterned) { if (dark) DarkWallpaper else LightWallpaper }
        else if (dark) Color(0xFF1E2930) else Color(0xFFF5F6F7)
    Box(modifier.fillMaxWidth().background(background)) {
        if (patterned) Canvas(Modifier.matchParentSize()) {
            val step = 88.dp.toPx()
            val columns = ceil(size.width / step).toInt()
            val rows = ceil(size.height / step).toInt()
            val stroke = 1.25.dp.toPx()
            for (row in 0..rows) for (column in 0..columns) {
                val x = column * step + if (row % 2 == 0) 18.dp.toPx() else 56.dp.toPx()
                val y = row * step + 18.dp.toPx()
                when ((row + column) % 3) {
                    0 -> {
                        drawRoundRect(ink, Offset(x, y), Size(19.dp.toPx(), 14.dp.toPx()),
                            CornerRadius(5.dp.toPx()), style = Stroke(stroke))
                        drawCircle(ink, 1.5.dp.toPx(), Offset(x + 6.dp.toPx(), y + 7.dp.toPx()))
                        drawCircle(ink, 1.5.dp.toPx(), Offset(x + 12.dp.toPx(), y + 7.dp.toPx()))
                    }
                    1 -> {
                        drawCircle(ink, 9.dp.toPx(), Offset(x + 9.dp.toPx(), y + 9.dp.toPx()), style = Stroke(stroke))
                        drawLine(ink, Offset(x + 9.dp.toPx(), y + 9.dp.toPx()),
                            Offset(x + 9.dp.toPx(), y + 4.dp.toPx()), stroke)
                        drawLine(ink, Offset(x + 9.dp.toPx(), y + 9.dp.toPx()),
                            Offset(x + 13.dp.toPx(), y + 11.dp.toPx()), stroke)
                    }
                    else -> {
                        drawCircle(ink, 2.dp.toPx(), Offset(x + 3.dp.toPx(), y + 9.dp.toPx()))
                        drawCircle(ink, 2.dp.toPx(), Offset(x + 10.dp.toPx(), y + 9.dp.toPx()))
                        drawCircle(ink, 2.dp.toPx(), Offset(x + 17.dp.toPx(), y + 9.dp.toPx()))
                    }
                }
            }
        }
        content()
    }
}
