package com.br.salesly.onboarding

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.br.salesly.R
import com.br.salesly.onboarding.components.MainButton
import com.br.salesly.onboarding.components.Wordmark

@Composable
internal fun OnboardingScreen(onWeb: () -> Unit, onSignup: () -> Unit) {
    Column(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Canvas, androidx.compose.ui.graphics.Color(0xFF0A0D1A)))).padding(horizontal = 24.dp)) {
        Spacer(Modifier.height(12.dp))
        Wordmark(132)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(top = 28.dp, bottom = 16.dp), verticalArrangement = Arrangement.Center) {
            Box(Modifier.fillMaxWidth().height(238.dp).clip(RoundedCornerShape(28.dp))
                .background(Brush.linearGradient(listOf(androidx.compose.ui.graphics.Color(0xFF153333), Canvas))), contentAlignment = Alignment.Center) {
                Image(painterResource(R.drawable.salete_front), "Salete", Modifier.size(156.dp).clip(CircleShape))
                Text("Oi, eu sou a Salete!", color = Ink, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 18.dp)
                    .clip(RoundedCornerShape(24.dp)).background(Canvas).padding(horizontal = 14.dp, vertical = 8.dp))
            }
            Spacer(Modifier.height(30.dp))
            Text("Saiba quem precisa de retorno hoje.", color = Ink, fontSize = 36.sp, lineHeight = 40.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(12.dp))
            Text("Eu te ajudo a transformar conversas do WhatsApp em tarefas e a decidir por onde começar.", color = Muted, fontSize = 16.sp, lineHeight = 23.sp)
        }
        MainButton("Começar meu teste grátis", action = onSignup)
        Spacer(Modifier.height(10.dp))
        OutlinedButton(onClick = onWeb, modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp), shape = RoundedCornerShape(15.dp)) {
            Text("Já tenho conta · Entrar", color = Ink)
        }
        Spacer(Modifier.height(14.dp))
    }
}
