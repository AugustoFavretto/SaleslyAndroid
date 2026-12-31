package com.br.salesly.tasks.presentation.components

import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.painterResource
import com.br.salesly.R
import com.br.salesly.tasks.domain.TaskChannel

@Composable
internal fun TaskChannelIcon(channel: TaskChannel, modifier: Modifier = Modifier,
                             contentDescription: String? = null) {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val resource = when (channel) {
        TaskChannel.WHATSAPP -> R.drawable.ic_whatsapp
        TaskChannel.INSTAGRAM -> R.drawable.ic_instagram
        TaskChannel.MESSENGER -> R.drawable.ic_messenger
    }
    val tint = when (channel) {
        TaskChannel.WHATSAPP -> SaleslyGreen
        TaskChannel.INSTAGRAM -> Color.Unspecified
        TaskChannel.MESSENGER -> if (dark) Color(0xFF69B8FF) else Color(0xFF006FE6)
    }
    Icon(painterResource(resource), contentDescription, modifier, tint = tint)
}
