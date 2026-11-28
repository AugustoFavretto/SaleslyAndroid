package com.br.salesly.onboarding.scenes

import com.br.salesly.onboarding.*
import com.br.salesly.R
import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

@Composable
internal fun TaskScene() {
    val reduceMotion = Settings.Global.getFloat(LocalContext.current.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    var created by remember { mutableStateOf(reduceMotion) }
    LaunchedEffect(Unit) { if (!reduceMotion) { delay(1100); created = true } }
    Column(Modifier.fillMaxWidth().heightIn(min = 305.dp).padding(22.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        DemoTag()
        Row(verticalAlignment = Alignment.Bottom) {
            Text("Me chama amanhã sobre a proposta", color = Ink, modifier = Modifier.weight(1f).background(Color.White, RoundedCornerShape(17.dp)).padding(15.dp))
            Image(painterResource(if (created) R.drawable.salete_presenting else R.drawable.salete_phone), null, Modifier.size(width = 88.dp, height = 102.dp))
        }
        Text("↓", color = Color.White, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        if (reduceMotion) {
            Text("▣  NA AGENDA\n     Retomar proposta · Amanhã", color = Ink, fontWeight = FontWeight.SemiBold, modifier = Modifier.fillMaxWidth().background(Color.White, RoundedCornerShape(18.dp)).padding(15.dp))
        } else AnimatedVisibility(created, enter = fadeIn() + scaleIn(initialScale = .9f)) {
            Text("▣  NA AGENDA\n     Retomar proposta · Amanhã", color = Ink, fontWeight = FontWeight.SemiBold, modifier = Modifier.fillMaxWidth().background(Color.White, RoundedCornerShape(18.dp)).padding(15.dp))
        }
        if (!created) Text("A Salete encontrou um compromisso na conversa.", color = Color.White.copy(alpha = .78f))
    }
}
