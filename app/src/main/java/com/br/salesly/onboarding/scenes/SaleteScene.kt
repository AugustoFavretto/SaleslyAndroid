package com.br.salesly.onboarding.scenes

import com.br.salesly.onboarding.*
import com.br.salesly.R
import android.provider.Settings
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

@Composable
internal fun SaleteScene() {
    val reduceMotion = Settings.Global.getFloat(LocalContext.current.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    var tip by remember { mutableIntStateOf(0) }
    LaunchedEffect(reduceMotion) { if (!reduceMotion) while (true) { delay(4000); tip = (tip + 1) % 2 } }
    val tips = listOf("Eu lembro quem precisa de um retorno.", "Você conversa. Eu organizo o próximo passo.")
    Box(Modifier.fillMaxWidth().height(305.dp).semantics { contentDescription = "Salete, assistente de vendas da Salesly. ${tips[tip]}" }) {
        Box(Modifier.size(220.dp).align(Alignment.Center).background(Green.copy(alpha = .13f), CircleShape))
        Box(Modifier.align(Alignment.Center)) {
            if (reduceMotion) Image(painterResource(R.drawable.salete_front), null, Modifier.height(265.dp))
            else AnimatedContent(targetState = tip, label = "Pose da Salete", transitionSpec = { fadeIn() togetherWith fadeOut() }) { pose ->
                Image(painterResource(if (pose == 0) R.drawable.salete_front else R.drawable.salete_presenting), null, Modifier.height(265.dp))
            }
        }
        Text("OI, EU SOU A SALETE", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.sp, modifier = Modifier.align(Alignment.TopStart).padding(20.dp).background(Green, CircleShape).padding(horizontal = 12.dp, vertical = 8.dp))
        Text("✦  ${tips[tip]}", color = Ink, fontWeight = FontWeight.SemiBold, modifier = Modifier.align(Alignment.BottomCenter).padding(20.dp).fillMaxWidth().background(Color.White, RoundedCornerShape(17.dp)).padding(15.dp))
    }
}
