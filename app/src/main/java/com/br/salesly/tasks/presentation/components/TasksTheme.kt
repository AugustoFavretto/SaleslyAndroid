package com.br.salesly.tasks.presentation.components

import androidx.compose.ui.graphics.Color
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

internal val SaleslyGreen: Color
    @Composable get() = MaterialTheme.colorScheme.primary

@Composable
internal fun SaleslyTasksTheme(darkTheme: Boolean = false, content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (darkTheme) darkColorScheme(
            primary = Color(0xFF63DBA1),
            onPrimary = Color(0xFF003920),
            primaryContainer = Color(0xFF173D2C),
            onPrimaryContainer = Color(0xFF9FF4C5),
            background = Color(0xFF101A22),
            surface = Color(0xFF1A2832),
            surfaceVariant = Color(0xFF263740),
            surfaceContainer = Color(0xFF1A2832),
            surfaceContainerHigh = Color(0xFF263740),
            onBackground = Color(0xFFEAF3EF),
            onSurface = Color(0xFFEAF3EF),
            onSurfaceVariant = Color(0xFFB3C4BE),
            error = Color(0xFFFFB4AB),
            errorContainer = Color(0xFF5C2525),
            onErrorContainer = Color(0xFFFFDAD6),
            outline = Color(0xFF81958C),
            outlineVariant = Color(0xFF354A42)
        ) else lightColorScheme(
            primary = Color(0xFF008F55),
            onPrimary = Color.White,
            primaryContainer = Color(0xFFE4F4EC),
            onPrimaryContainer = Color(0xFF087348),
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
