package com.br.salesly.salete.presentation.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

internal object SaletePalette {
    val green = Color(0xFF12A456)
    @Composable fun background(): Color = if (isDark()) Color(0xFF100D11) else Color(0xFFF8F7F4)
    @Composable fun card(): Color = if (isDark()) Color(0xFF251B25) else Color.White
    @Composable fun ink(): Color = if (isDark()) Color(0xFFF8F5F5) else Color(0xFF211921)
    @Composable fun muted(): Color = if (isDark()) Color(0xFFC2B7BD) else Color(0xFF776B65)
    @Composable fun border(): Color = if (isDark()) Color(0xFF3B303A) else Color(0xFFE9E5E0)
    @Composable fun outgoing(): Color = if (isDark()) Color(0xFF12683B) else Color(0xFF1D1420)
    @Composable fun quickReplyInk(): Color = if (isDark()) Color(0xFF70DBA0) else Color(0xFF176B3E)
    @Composable fun iconBackground(): Color = if (isDark()) Color(0xFF173D2A) else Color(0xFFEEFBF3)
    @Composable private fun isDark() = MaterialTheme.colorScheme.background.luminance() < .5f
}
