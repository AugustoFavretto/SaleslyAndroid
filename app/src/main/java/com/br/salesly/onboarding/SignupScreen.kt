package com.br.salesly.onboarding

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.br.salesly.R
import com.br.salesly.onboarding.components.*
import com.br.salesly.signup.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

@Composable
internal fun SignupScreen(draft: SignupDraft, onExit: () -> Unit, onLogin: () -> Unit, onSuccess: (TrialSession) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val scroll = rememberScrollState()
    val imeOpen = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    val compact = imeOpen || LocalConfiguration.current.screenHeightDp < 650
    val titles = listOf("Como posso te chamar?", "Prazer! Qual e-mail você quer usar?", "Qual é o seu telefone?", "Você vai usar só para você ou gerenciar um time?", "Crie uma senha para entrar")
    val reasons = listOf("Quero personalizar sua experiência por aqui.", "Você vai usar esse e-mail para entrar na Salesly.", "Vamos usar esse número no seu cadastro. Você conecta o WhatsApp depois.", "O teste é grátis. Esta escolha define o plano depois do trial.", "Ao continuar, você cria sua conta e inicia o teste grátis.")
    LaunchedEffect(draft.step, imeOpen) {
        snapshotFlow { scroll.maxValue }.collect { scroll.scrollTo(it) }
    }
    fun submit() {
        if (draft.busy) return
        draft.busy = true
        val request = TrialRequest(draft.name.trim(), draft.email.trim().lowercase(Locale.ROOT), PhoneMask.digits(draft.phone), draft.password, draft.profile)
        scope.launch {
            try {
                val session = withContext(Dispatchers.IO) {
                    if (draft.accountCreated) TrialApi.login(request.email, request.password)
                    else TrialApi.register(request) ?: run { draft.accountCreated = true; draft.save(); TrialApi.login(request.email, request.password) }
                }
                draft.clear()
                onSuccess(session)
            } catch (failure: TrialFailure) {
                draft.errorField = failure.field
                draft.errorMessage = failure.message
                if (failure.field == "email") draft.step = 1
                if (failure.field == "phone") draft.step = 2
                draft.save()
            } catch (_: Exception) {
                draft.errorMessage = if (draft.accountCreated) "Conta criada. Tente entrar novamente." else "Não foi possível conectar. Tente novamente."
            } finally { draft.busy = false }
        }
    }
    fun advance() {
        if (draft.busy) return
        draft.errorField = null; draft.errorMessage = null
        val error = when (draft.step) {
            0 -> if (draft.name.trim().length < 2) "Informe seu nome" else null
            1 -> if (!Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$").matches(draft.email.trim())) "Informe um e-mail válido" else null
            2 -> if (PhoneMask.digits(draft.phone).length !in 10..11) "Informe um telefone com DDD" else null
            4 -> if (draft.password.length < 8) "Use pelo menos 8 caracteres" else null
            else -> null
        }
        if (error != null) { draft.errorField = listOf("name", "email", "phone", "profile", "password")[draft.step]; draft.errorMessage = error; return }
        if (draft.step < 4 && !draft.accountCreated) { draft.step++; draft.save() } else submit()
    }
    Column(Modifier.fillMaxSize().background(Canvas).padding(horizontal = 22.dp)) {
        if (!imeOpen) { Spacer(Modifier.height(10.dp)); Wordmark(112) }
        Row(Modifier.fillMaxWidth().padding(top = if (compact) 2.dp else 22.dp, bottom = if (compact) 4.dp else 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(30.dp).clickable { if (draft.step == 0) onExit() else { draft.step--; draft.save() } }, contentAlignment = Alignment.Center) {
                Text("←", color = Ink, fontSize = 22.sp)
            }
            repeat(5) { index -> Box(Modifier.weight(1f).padding(horizontal = 2.dp).height(4.dp).clip(CircleShape).background(if (index <= draft.step) Green else Line)) }
            Text("Etapa ${draft.step + 1} de 5", color = Muted, fontSize = 11.sp)
        }
        if (!compact) Row(verticalAlignment = Alignment.CenterVertically) {
            Image(painterResource(R.drawable.salete_front), "Salete", Modifier.size(40.dp).clip(CircleShape))
            Spacer(Modifier.width(10.dp))
            Column { Text("Salete", color = Ink, fontWeight = FontWeight.Bold); Text("Assistente da Salesly", color = Muted, fontSize = 12.sp) }
        }
        HorizontalDivider(Modifier.padding(top = if (compact) 0.dp else 16.dp), color = Line)
        Column(Modifier.weight(1f).verticalScroll(scroll).padding(vertical = if (imeOpen) 0.dp else 20.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
            for (index in 0 until draft.step) {
                Text(titles[index], color = Ink, modifier = Modifier.clip(RoundedCornerShape(14.dp)).background(Line).padding(12.dp))
                val answer = when (index) { 0 -> draft.name; 1 -> draft.email; 2 -> draft.phone; else -> if (draft.profile == "empresa") "Para gerenciar um time" else "Só para mim" }
                Text(answer, color = Ink, modifier = Modifier.align(Alignment.End).clip(RoundedCornerShape(14.dp)).background(DeepGreen.copy(alpha = .35f)).padding(12.dp))
            }
            Row(verticalAlignment = Alignment.Top) {
                Image(painterResource(R.drawable.salete_front), "", Modifier.size(28.dp).clip(CircleShape))
                Spacer(Modifier.width(9.dp))
                Column {
                    Text(if (draft.step == 1) "Prazer, ${draft.name.substringBefore(' ')}! Qual e-mail você quer usar?" else titles[draft.step], color = Ink, modifier = Modifier.clip(RoundedCornerShape(14.dp)).background(Line).padding(12.dp))
                    Text(reasons[draft.step], color = Muted, fontSize = 14.sp, modifier = Modifier.padding(top = 7.dp))
                }
            }
            if (draft.step == 3) StepFields(3, draft)
        }
        HorizontalDivider(color = Line)
        Spacer(Modifier.height(12.dp))
        if (draft.step == 4 && !compact) Text(if (draft.profile == "empresa") "Após o teste grátis: Plano Empresa." else "Após o teste grátis: Plano Consultor.", color = Muted, fontSize = 12.sp)
        if (draft.step != 3) StepFields(draft.step, draft)
        draft.errorMessage?.let { Text(it, color = androidx.compose.ui.graphics.Color(0xFFFF8B8B), fontSize = 13.sp) }
        if (draft.step == 4 && !imeOpen) Row {
            listOf("Termos de uso" to "https://salesly.com.br/terms", "Privacidade" to "https://salesly.com.br/privacy").forEach { (label, url) ->
                TextButton(onClick = { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }) { Text(label, fontSize = 11.sp, maxLines = 1) }
            }
        }
        Spacer(Modifier.height(if (imeOpen) 4.dp else 12.dp))
        MainButton(if (draft.accountCreated) "Entrar na minha conta" else if (draft.step == 4) "Criar conta e iniciar teste" else "Enviar", draft.busy, ::advance)
        Spacer(Modifier.height(if (imeOpen) 2.dp else 12.dp))
    }
}
