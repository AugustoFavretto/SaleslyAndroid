package com.br.salesly.onboarding.scenes

import com.br.salesly.onboarding.*
import com.br.salesly.R
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
internal fun OverviewScene() {
    Column(Modifier.fillMaxWidth().heightIn(min = 305.dp).padding(22.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
        DemoTag()
        Text("Seu dia, em ordem", color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Bold)
        Row(verticalAlignment = Alignment.Bottom) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                listOf("Clientes para retornar", "Tarefas de hoje", "Oportunidades").forEach { Text(it, color = Ink, fontWeight = FontWeight.SemiBold, modifier = Modifier.fillMaxWidth().background(Color.White, RoundedCornerShape(13.dp)).padding(12.dp)) }
            }
            Image(painterResource(R.drawable.salete_presenting), null, Modifier.size(width = 92.dp, height = 160.dp))
        }
        Text("A Salete entra em ação após conectar seu WhatsApp.", color = Color.White.copy(alpha = .85f), fontSize = 13.sp)
    }
}
