package com.br.salesly.tasks.presentation.components

import androidx.compose.ui.graphics.Color
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

internal val SaleslyGreen = Color(0xFF008F55)

@Composable
internal fun SaleslyTasksTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = SaleslyGreen,
            background = Color(0xFFF7FAF9),
            surface = Color.White,
            onBackground = Color(0xFF11212B),
            onSurface = Color(0xFF11212B),
            onSurfaceVariant = Color(0xFF5D6470),
            error = Color(0xFFDC392C),
            outlineVariant = Color(0xFFDCE5E2)
        ),
        content = content
    )
}
