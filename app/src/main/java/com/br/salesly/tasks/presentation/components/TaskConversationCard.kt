package com.br.salesly.tasks.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.br.salesly.tasks.domain.TaskChannel

@Composable
internal fun TaskConversationCard(customerName: String, channel: TaskChannel, channelLink: String?,
                                  messages: List<Pair<String, String>>, loading: Boolean,
                                  error: String?, privateConversation: Boolean,
                                  windowNotice: String?, onExternal: (String) -> Unit,
                                  composer: @Composable () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val dark = colors.background.luminance() < 0.5f
    Column(Modifier.fillMaxWidth().border(1.dp, colors.outlineVariant, RoundedCornerShape(18.dp))
        .background(colors.surface, RoundedCornerShape(18.dp))) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(customerName.firstOrNull()?.uppercase() ?: "C", modifier = Modifier.size(38.dp)
                .background(MaterialTheme.colorScheme.primaryContainer, CircleShape).wrapContentSize(), color = SaleslyGreen,
                fontWeight = FontWeight.SemiBold)
            Column(Modifier.weight(1f)) {
                Text(customerName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TaskChannelIcon(channel, Modifier.size(14.dp))
                    Text(channel.label, style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
                }
            }
            if (channelLink != null) IconButton(onClick = { onExternal(channelLink) }, modifier = Modifier.size(48.dp)) {
                Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = "Abrir ${channel.label}", tint = SaleslyGreen)
            }
        }
        TaskChatWallpaper(dark, patterned = channel == TaskChannel.WHATSAPP) {
          Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 18.dp),
              verticalArrangement = Arrangement.spacedBy(9.dp)) {
            if (loading) CircularProgressIndicator(Modifier.align(Alignment.CenterHorizontally).size(28.dp), strokeWidth = 2.dp)
            if (error != null) Text(error, Modifier.fillMaxWidth().padding(vertical = 16.dp),
                style = MaterialTheme.typography.bodySmall, color = colors.error, textAlign = TextAlign.Center)
            if (!loading && error == null && messages.isEmpty()) Column(Modifier.fillMaxWidth().padding(vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Outlined.ChatBubbleOutline, null, tint = SaleslyGreen)
                Text(if (privateConversation) "Conversa indisponível" else "Nenhuma mensagem recente",
                    color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            }
            if (!privateConversation) messages.forEach { (direction, content) ->
                TaskMessageBubble(direction == "outbound", content)
            }
            if (windowNotice != null) Text(windowNotice, Modifier.fillMaxWidth().padding(8.dp),
                style = MaterialTheme.typography.bodySmall,
                color = if (windowNotice.startsWith("A janela")) colors.error else colors.onSurfaceVariant,
                textAlign = TextAlign.Center)
          }
        }
        if (!privateConversation && !loading) composer()
    }
}

@Composable
private fun TaskMessageBubble(outbound: Boolean, content: String) {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val bubble = when {
        dark && outbound -> Color(0xFF005C4B)
        dark -> Color(0xFF202C33)
        outbound -> Color(0xFFD9FDD3)
        else -> Color.White
    }
    val textColor = if (dark) Color(0xFFF1F8F3) else Color(0xFF182B22)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (outbound) Arrangement.End else Arrangement.Start) {
        Column(Modifier.widthIn(max = 320.dp).background(bubble,
            RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp, bottomStart = if (outbound) 14.dp else 4.dp,
                bottomEnd = if (outbound) 4.dp else 14.dp)).padding(horizontal = 12.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(content, style = MaterialTheme.typography.bodyMedium, color = textColor)
        }
    }
}
