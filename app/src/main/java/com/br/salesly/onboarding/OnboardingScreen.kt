package com.br.salesly.onboarding

import android.provider.Settings
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

import com.br.salesly.onboarding.scenes.*
import com.br.salesly.onboarding.components.*

@Composable
internal fun OnboardingScreen(onWeb: () -> Unit, onSignup: () -> Unit) {
    var page by remember { mutableIntStateOf(0) }
    val reduceMotion = Settings.Global.getFloat(LocalContext.current.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    val titles = listOf("Conheça a Salete", "O combinado vira ação", "Mais clareza para vender")
    val descriptions = listOf("Ela lembra quem precisa de retorno e ajuda você a agir na hora certa.", "A Salete identifica combinados nas conversas e organiza tarefas e compromissos.", "Veja clientes, tarefas e oportunidades em um só lugar.")
    Column(Modifier.fillMaxSize().padding(horizontal = 24.dp)) {
        Row(Modifier.fillMaxWidth().height(60.dp), verticalAlignment = Alignment.CenterVertically) {
            if (page == 0) Wordmark() else TextButton(onClick = { page-- }) { Text("‹  Voltar", color = Ink) }
            Spacer(Modifier.weight(1f))
            TextButton(onClick = onWeb) { Text("Pular", color = Muted) }
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(top = 28.dp, bottom = 16.dp)) {
            Text("SALETE · SUA ASSISTENTE DE VENDAS", color = Green, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
            Spacer(Modifier.height(10.dp))
            Text(titles[page], fontSize = 32.sp, lineHeight = 37.sp, fontWeight = FontWeight.Bold, color = Ink)
            Spacer(Modifier.height(10.dp))
            Text(descriptions[page], color = Muted, fontSize = 16.sp, lineHeight = 23.sp)
            Spacer(Modifier.height(24.dp))
            Box(Modifier.fillMaxWidth().heightIn(min = 305.dp).clip(RoundedCornerShape(30.dp)).background(Brush.linearGradient(listOf(Ink, DeepGreen)))) {
                if (reduceMotion) Scene(page) else AnimatedContent(targetState = page, label = "Cena", transitionSpec = { fadeIn() + scaleIn(initialScale = .97f) togetherWith fadeOut() + scaleOut(targetScale = .97f) }) { Scene(it) }
            }
        }
        Row(Modifier.fillMaxWidth().padding(bottom = 14.dp), horizontalArrangement = Arrangement.Center) {
            repeat(3) { index -> Box(Modifier.padding(horizontal = 3.dp).size(width = if (index == page) 23.dp else 7.dp, height = 7.dp).clip(CircleShape).background(if (index == page) Green else Line)) }
        }
        MainButton(if (page == 2) "Cadastre-se grátis" else "Continuar") { if (page == 2) onSignup() else page++ }
        TextButton(onClick = onWeb, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Já tenho conta", color = Ink, fontWeight = FontWeight.SemiBold) }
    }
}

@Composable
private fun Scene(page: Int) {
    when (page) {
        0 -> SaleteScene()
        1 -> TaskScene()
        else -> OverviewScene()
    }
}
