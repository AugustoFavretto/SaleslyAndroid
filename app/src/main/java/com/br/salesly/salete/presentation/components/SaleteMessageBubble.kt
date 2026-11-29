package com.br.salesly.salete.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.br.salesly.salete.domain.SaleteMessage
import com.br.salesly.tasks.presentation.components.SaleslyGreen
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
internal fun SaleteMessageBubble(message: SaleteMessage) {
    val outgoing = message.role == "user"
    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (outgoing) Arrangement.End else Arrangement.Start) {
        Surface(shape = RoundedCornerShape(18.dp),
            color = if (outgoing) SaleslyGreen else MaterialTheme.colorScheme.surface,
            shadowElevation = if (outgoing) 0.dp else 1.dp,
            modifier = Modifier.widthIn(max = 300.dp)) {
            Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                if (message.type == "audio") {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        androidx.compose.material3.Icon(Icons.Outlined.GraphicEq, contentDescription = null,
                            tint = if (outgoing) Color.White else SaleslyGreen)
                        Text("Mensagem de voz · ${((message.durationMs ?: 0L) / 1000)} s",
                            color = if (outgoing) Color.White else MaterialTheme.colorScheme.onSurface)
                    }
                } else Text(message.text.orEmpty(), color = if (outgoing) Color.White else MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.bodyLarge)
                val time = runCatching { Instant.parse(message.createdAt).atZone(ZoneId.systemDefault())
                    .format(DateTimeFormatter.ofPattern("HH:mm")) }.getOrDefault("")
                Text(listOf(time, when (message.status) { "sending" -> "Enviando"; "failed" -> "Falhou"; else -> "" })
                    .filter(String::isNotBlank).joinToString(" · "),
                    style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Medium,
                    color = if (outgoing) Color.White.copy(alpha = .8f) else MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
