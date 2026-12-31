package com.br.salesly.tasks.presentation.components

import com.br.salesly.R
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
internal fun TasksBrandHeader(name: String, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
        Image(painterResource(R.drawable.salesly_logo), contentDescription = "Salesly",
            colorFilter = if (MaterialTheme.colorScheme.background.luminance() < 0.5f)
                ColorFilter.tint(MaterialTheme.colorScheme.onSurface) else null,
            modifier = Modifier.width(100.dp).height(30.dp))
        Spacer(Modifier.weight(1f))
        val initials = name.split(' ').filter { it.isNotBlank() }.take(2).joinToString("") { it.take(1).uppercase() }.ifEmpty { "S" }
        Box(Modifier.size(48.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer).semantics { contentDescription = "Perfil de $name" }, contentAlignment = Alignment.Center) {
            Text(initials, color = SaleslyGreen, fontWeight = FontWeight.SemiBold)
        }
    }
}
