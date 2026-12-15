package com.br.salesly.salete.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.sp
import com.br.salesly.tasks.data.TaskRepository
import androidx.compose.ui.unit.dp

@Composable
internal fun SaleteComposer(draft: String, recordingSeconds: Int?, sending: Boolean,
                            attachments: List<TaskRepository.MultipartFile>,
                            onDraft: (String) -> Unit, onSend: () -> Unit,
                            onRecord: () -> Unit, onCancelRecording: () -> Unit,
                            onAttach: () -> Unit, onRemoveAttachment: (Int) -> Unit,
                            modifier: Modifier = Modifier) {
    Column(modifier) {
        if (attachments.isNotEmpty()) {
            LazyRow(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(attachments.size) { index ->
                    val file = attachments[index]
                    Surface(shape = CircleShape, color = SaletePalette.card(),
                        border = BorderStroke(1.dp, SaletePalette.border())) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(file.name.take(16), modifier = Modifier.padding(start = 10.dp),
                                color = SaletePalette.ink(), style = MaterialTheme.typography.labelSmall)
                            IconButton(onClick = { onRemoveAttachment(index) }, modifier = Modifier.size(30.dp)) {
                                Icon(Icons.Outlined.Close, contentDescription = "Remover ${file.name}",
                                    modifier = Modifier.size(16.dp), tint = SaletePalette.ink())
                            }
                        }
                    }
                }
            }
        }
        Surface(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
            shape = CircleShape, color = SaletePalette.card().copy(alpha = .84f),
            border = BorderStroke(1.dp, SaletePalette.border().copy(alpha = .8f)), shadowElevation = 5.dp) {
        Row(Modifier.padding(start = 16.dp, end = 6.dp, top = 6.dp, bottom = 6.dp).heightIn(min = 48.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (recordingSeconds == null) IconButton(onClick = onAttach,
                    enabled = !sending && attachments.size < 4, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.Outlined.Add, contentDescription = "Adicionar anexo", tint = SaletePalette.ink())
                }
            if (recordingSeconds != null) {
                IconButton(onClick = onCancelRecording, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.Outlined.Close, contentDescription = "Cancelar gravação", tint = SaletePalette.ink())
                }
                Text("Gravando · %02d:%02d".format(recordingSeconds / 60, recordingSeconds % 60),
                    modifier = Modifier.weight(1f),
                    color = MaterialTheme.colorScheme.error)
            } else BasicTextField(draft, onDraft, modifier = Modifier.weight(1f).padding(start = 5.dp),
                textStyle = TextStyle(color = SaletePalette.ink(), fontSize = 16.sp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { if (draft.isNotBlank()) onSend() }),
                maxLines = 4, enabled = !sending, decorationBox = { inner ->
                    Box(contentAlignment = Alignment.CenterStart) {
                        if (draft.isEmpty()) Text("Manda pra Salete...", color = SaletePalette.muted())
                        inner()
                    }
                })
                val sendingText = recordingSeconds == null && (draft.isNotBlank() || attachments.isNotEmpty())
            IconButton(onClick = when {
                recordingSeconds != null -> onRecord
                sendingText -> onSend
                else -> onRecord
            }, enabled = !sending, modifier = Modifier.size(52.dp)) {
                Surface(shape = CircleShape, color = SaletePalette.green, modifier = Modifier.size(48.dp)) {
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
}
