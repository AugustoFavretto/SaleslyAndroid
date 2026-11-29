package com.br.salesly.salete.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.br.salesly.tasks.presentation.components.SaleslyGreen

@Composable
internal fun SaleteComposer(draft: String, recordingSeconds: Int?, sending: Boolean,
                            onDraft: (String) -> Unit, onSend: () -> Unit,
                            onRecord: () -> Unit, onCancelRecording: () -> Unit) {
    Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 6.dp) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (recordingSeconds != null) {
                IconButton(onClick = onCancelRecording, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Outlined.Close, contentDescription = "Cancelar gravação")
                }
                Text("Gravando · %02d:%02d".format(recordingSeconds / 60, recordingSeconds % 60),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).padding(top = 12.dp),
                    color = MaterialTheme.colorScheme.error)
            } else OutlinedTextField(draft, onDraft, modifier = Modifier.weight(1f),
                placeholder = { Text("Pergunte à Salete…") }, shape = RoundedCornerShape(24.dp),
                maxLines = 4, enabled = !sending)
            val sendingText = recordingSeconds == null && draft.isNotBlank()
            IconButton(onClick = when {
                recordingSeconds != null -> onRecord
                sendingText -> onSend
                else -> onRecord
            }, enabled = !sending, modifier = Modifier.size(52.dp)) {
                Surface(shape = CircleShape, color = SaleslyGreen, modifier = Modifier.size(48.dp)) {
                    androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                        Icon(when { recordingSeconds != null -> Icons.Outlined.Stop
                            sendingText -> Icons.AutoMirrored.Outlined.Send
                            else -> Icons.Outlined.Mic },
                            contentDescription = when { recordingSeconds != null -> "Parar e enviar áudio"
                                sendingText -> "Enviar mensagem" else -> "Gravar áudio" },
                            tint = Color.White)
                    }
                }
            }
        }
    }
}
