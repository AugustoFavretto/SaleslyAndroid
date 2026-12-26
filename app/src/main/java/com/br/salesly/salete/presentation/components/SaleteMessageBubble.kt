package com.br.salesly.salete.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.br.salesly.salete.domain.SaleteMessage
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
internal fun SaleteMessageBubble(message: SaleteMessage, actionLabel: String?, usedActions: Set<String>, usedQuickReplies: Set<String>,
                                 canSend: Boolean, onAction: (String, String, String?) -> Unit,
                                 onQuickReply: (String, String) -> Unit) {
    val outgoing = message.role == "user"
    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (outgoing) Arrangement.End else Arrangement.Start) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = if (outgoing) Alignment.End else Alignment.Start,
            verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Surface(shape = RoundedCornerShape(20.dp, 20.dp, if (outgoing) 6.dp else 20.dp, if (outgoing) 20.dp else 6.dp),
                color = if (outgoing) SaletePalette.outgoing() else SaletePalette.card(),
                border = if (outgoing) null else BorderStroke(1.dp, SaletePalette.border()),
                modifier = Modifier.widthIn(max = 310.dp)) {
                Column(Modifier.padding(horizontal = 15.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    if (message.type == "audio") {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Outlined.GraphicEq, contentDescription = null,
                                tint = if (outgoing) Color.White else SaletePalette.green)
                            Text("Mensagem de voz", color = if (outgoing) Color.White else SaletePalette.ink())
                        }
                    }
                    message.text?.takeIf { message.actionId == null && it.isNotBlank() }?.let { text ->
                        Text(saleteRichText(text), color = if (outgoing) Color.White else SaletePalette.ink(),
                            style = MaterialTheme.typography.bodyLarge)
                    }
                    if (outgoing && message.actionId != null) {
                        Text(actionLabel ?: "Ação selecionada", color = Color.White, style = MaterialTheme.typography.bodyLarge)
                    }
                    message.attachments.forEach { attachment ->
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            Icon(Icons.Outlined.AttachFile, null, Modifier.widthIn(max = 18.dp),
                                tint = if (outgoing) Color.White else SaletePalette.green)
                            Text(attachment.name, color = if (outgoing) Color.White else SaletePalette.ink(),
                                style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
            val time = runCatching { Instant.parse(message.createdAt).atZone(ZoneId.systemDefault())
                .format(DateTimeFormatter.ofPattern("HH:mm")) }.getOrDefault("")
            val metadata = listOf(time, when (message.status) { "sending" -> "Enviando"; "processing" -> "Processando"; "failed" -> "Falhou"; else -> "" })
                .filter(String::isNotBlank).joinToString(" · ")
            if (metadata.isNotEmpty()) Text(metadata, style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Medium, color = SaletePalette.muted())
            if (!outgoing) message.reply?.let { reply ->
                val cards = reply.optJSONArray("cards") ?: reply.optJSONArray("items")
                if (cards != null) (0 until cards.length()).forEach { index ->
                    cards.optJSONObject(index)?.let { card -> SaleteReplyCard(card, message.id, usedActions, onAction) }
                }
                val actions = reply.optJSONArray("buttons") ?: reply.optJSONArray("actions")
                if (actions != null) (0 until actions.length()).forEach { index ->
                    actions.optJSONObject(index)?.let { action -> SaleteActionButton(action, message.id, usedActions, onAction) }
                }
                val quickReplies = saleteQuickReplies(reply)
                if (message.id !in usedQuickReplies && quickReplies.isNotEmpty()) {
                    FlowRow(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        quickReplies.forEach { answer ->
                            OutlinedButton(onClick = { onQuickReply(message.id, answer) }, enabled = canSend,
                                shape = RoundedCornerShape(24.dp),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = SaletePalette.card(), contentColor = SaletePalette.quickReplyInk()),
                                border = BorderStroke(1.dp, SaletePalette.green.copy(alpha = .25f)),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)) {
                                Text(answer, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SaleteReplyCard(card: JSONObject, messageId: String, usedActions: Set<String>, onAction: (String, String, String?) -> Unit) {
    Surface(shape = RoundedCornerShape(18.dp), color = SaletePalette.card(),
        border = BorderStroke(1.dp, SaletePalette.border()), modifier = Modifier.widthIn(max = 310.dp)) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            saleteCardStatus(card)?.let { Text(it, color = SaletePalette.green,
                style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold) }
            card.string("title")?.let { Text(saleteRichText(it), color = SaletePalette.ink(),
                style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold) }
            (card.string("description") ?: card.string("message") ?: card.string("content")
                ?: card.string("text") ?: card.string("body"))?.let {
                Text(saleteRichText(it), color = SaletePalette.muted(), style = MaterialTheme.typography.bodyMedium)
            }
            card.string("customer")?.let { Text(it, color = SaletePalette.muted(), style = MaterialTheme.typography.bodySmall) }
            saleteCardDate(card.string("date"), card.string("time"))?.let {
                Text(it, color = SaletePalette.muted(), style = MaterialTheme.typography.bodySmall)
            }
            card.optJSONArray("items")?.let { items -> (0 until items.length()).forEach { index ->
                val item = items.opt(index)
                val label = if (item is JSONObject) item.string("text") ?: item.string("title") else item?.toString()
                label?.let { Text(saleteRichText("• $it"), color = SaletePalette.ink(), style = MaterialTheme.typography.bodyMedium) }
            } }
            val buttons = card.optJSONArray("buttons") ?: card.optJSONArray("actions")
            buttons?.let { (0 until it.length()).forEach { index ->
                it.optJSONObject(index)?.let { action -> SaleteActionButton(action, messageId, usedActions, onAction,
                    card.string("message") ?: card.string("content") ?: card.string("text")) }
            } }
        }
    }
}

@Composable
private fun SaleteActionButton(action: JSONObject, messageId: String, usedActions: Set<String>,
                               onAction: (String, String, String?) -> Unit, initialText: String? = null) {
    val label = action.string("label") ?: action.string("title") ?: action.string("text") ?: return
    val id = action.string("action_id") ?: action.string("actionId") ?: action.string("id")
    val enabled = id != null && "$messageId:$id" !in usedActions && !action.optBoolean("disabled")
    var editing by remember(messageId, id) { mutableStateOf(false) }
    var editedText by remember(messageId, id) { mutableStateOf(initialText.orEmpty()) }
    val click = {
        if (label.equals("Editar", true)) editing = true
        else id?.let { onAction(messageId, it, null) }
        Unit
    }
    if (!saletePrimaryAction(label, action.string("style"))) {
        OutlinedButton(onClick = click, enabled = enabled, shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.outlinedButtonColors(containerColor = SaletePalette.card(), contentColor = SaletePalette.ink()),
            border = BorderStroke(1.dp, SaletePalette.border()),
            modifier = Modifier.widthIn(max = 310.dp).fillMaxWidth()) { Text(label) }
    } else {
        Button(onClick = click, enabled = enabled,
            colors = ButtonDefaults.buttonColors(containerColor = SaletePalette.green),
            shape = RoundedCornerShape(12.dp), modifier = Modifier.widthIn(max = 310.dp).fillMaxWidth()) {
            Text(label)
        }
    }
    if (editing) AlertDialog(onDismissRequest = { editing = false }, title = { Text("Editar mensagem") },
        text = { OutlinedTextField(editedText, { editedText = it.take(4000) }, label = { Text("Mensagem") }, maxLines = 8) },
        confirmButton = { TextButton(onClick = {
            id?.let { onAction(messageId, it, editedText.trim()) }
            editing = false
        }, enabled = editedText.isNotBlank()) { Text("Enviar") } },
        dismissButton = { TextButton(onClick = { editing = false }) { Text("Cancelar") } })
}

private fun JSONObject.string(key: String): String? = optString(key).takeUnless { it.isBlank() || it == "null" }
