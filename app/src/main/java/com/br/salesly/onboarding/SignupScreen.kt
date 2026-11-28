package com.br.salesly.onboarding

import com.br.salesly.signup.*
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

import com.br.salesly.onboarding.components.*

@Composable
internal fun SignupScreen(draft: SignupDraft, onExit: () -> Unit, onLogin: () -> Unit, onSuccess: (TrialSession) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val reduceMotion = Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    val titles = listOf("Como você se chama?", "Qual é seu WhatsApp?", "Qual é seu e-mail?", "Crie sua senha", "Como vai usar a Salesly?")
    val reasons = listOf("Pra eu saber como te chamar.", "Informe o WhatsApp que você usa para vender. Você vai conectá-lo depois de criar a conta.", "Você vai usar este e-mail para entrar na Salesly.", "Crie uma senha para proteger sua conta.", "Escolha como você vai usar a Salesly.")
    fun submit() {
        if (draft.busy) return
        draft.busy = true
        val request = TrialRequest(draft.name.trim(), draft.email.trim().lowercase(Locale.ROOT), PhoneMask.digits(draft.phone), draft.password, draft.profile)
        scope.launch {
            try {
                val session = withContext(Dispatchers.IO) {
                    if (draft.accountCreated) TrialApi.login(request.email, request.password)
                    else TrialApi.register(request) ?: run {
                        draft.accountCreated = true
                        draft.save()
                        TrialApi.login(request.email, request.password)
                    }
                }
                draft.clear()
                onSuccess(session)
            } catch (failure: TrialFailure) {
                draft.errorField = failure.field
                draft.errorMessage = failure.message
                if (failure.field == "phone") draft.step = 1
                if (failure.field == "email") draft.step = 2
                draft.save()
            } catch (_: Exception) {
                draft.errorField = null
                draft.errorMessage = if (draft.accountCreated) "Conta criada. Tente entrar novamente." else "Não foi possível conectar. Tente novamente."
            } finally { draft.busy = false }
        }
    }
    fun advance() {
        draft.errorField = null; draft.errorMessage = null
        val error = when (draft.step) {
            0 -> if (draft.name.trim().length < 2) "Informe seu nome" else null
            1 -> if (PhoneMask.digits(draft.phone).length !in 10..11) "Informe um telefone com DDD" else null
            2 -> if (!Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$").matches(draft.email.trim())) "Informe um e-mail válido" else null
            3 -> if (draft.password.length < 8) "Use pelo menos 8 caracteres" else null
            else -> null
        }
        if (error != null) { draft.errorField = listOf("name", "phone", "email", "password", "profile")[draft.step]; draft.errorMessage = error; return }
        if (draft.accountCreated && draft.password.length < 8) { draft.step = 3; draft.errorField = "password"; draft.errorMessage = "Digite sua senha para entrar"; return }
        if (draft.step < 4 && !draft.accountCreated) { draft.step++; draft.save() } else submit()
    }
    Column(Modifier.fillMaxSize().padding(horizontal = 24.dp)) {
        Row(Modifier.fillMaxWidth().height(60.dp), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = { if (draft.step == 0) { draft.password = ""; onExit() } else { draft.step--; draft.save() } }) { Text("‹  Voltar", color = Ink) }
            Spacer(Modifier.weight(1f)); Wordmark(104)
        }
        Row(Modifier.fillMaxWidth().padding(top = 20.dp), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            repeat(5) { index -> Box(Modifier.weight(1f).height(4.dp).clip(CircleShape).background(if (index <= draft.step) Green else Line)) }
        }
        Text("Etapa ${draft.step + 1} de 5", color = Muted, fontSize = 11.sp, modifier = Modifier.semantics { contentDescription = "Etapa ${draft.step + 1} de 5" })
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(top = 28.dp)) {
            Text("SEU TESTE GRÁTIS", color = Green, fontWeight = FontWeight.Bold, fontSize = 11.sp, letterSpacing = 1.4.sp)
            Spacer(Modifier.height(10.dp))
            Text(titles[draft.step], color = Ink, fontWeight = FontWeight.Bold, fontSize = 32.sp, lineHeight = 37.sp)
            Spacer(Modifier.height(10.dp))
            Text(reasons[draft.step], color = Muted, fontSize = 16.sp, lineHeight = 23.sp)
            Spacer(Modifier.height(30.dp))
            if (reduceMotion) StepFields(draft.step, draft)
            else AnimatedContent(targetState = draft.step, label = "Pergunta", transitionSpec = { fadeIn() togetherWith fadeOut() }) { step -> StepFields(step, draft) }
            draft.errorMessage?.let { Text(it, color = Color(0xFFB91C1C), fontSize = 14.sp, modifier = Modifier.padding(top = 10.dp).semantics { contentDescription = "Erro: $it" }) }
            if (draft.step == 4) {
                Spacer(Modifier.height(24.dp))
                Text("Ao ativar, você aceita os documentos da Salesly:", color = Muted, fontSize = 13.sp)
                Row {
                    listOf("Termos de uso" to "https://salesly.com.br/terms", "Privacidade" to "https://salesly.com.br/privacy").forEach { (label, url) ->
                        TextButton(onClick = { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }) { Text(label, color = DeepGreen, fontSize = 13.sp) }
                    }
                }
            }
        }
        MainButton(if (draft.accountCreated) "Entrar na minha conta" else if (draft.step == 4) "Ativar meu teste grátis" else "Continuar", draft.busy, ::advance)
        TextButton(onClick = onLogin, enabled = !draft.busy,
            modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp)
                .semantics { contentDescription = "Já tem conta? Entrar" }) {
            Text("Já tem conta?", color = Muted, fontSize = 14.sp)
            Spacer(Modifier.width(4.dp))
            Text("Entrar", color = DeepGreen, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        }
        Text("✓  14 dias grátis · sem cartão · sem cobrança automática", color = Muted, fontSize = 11.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp))
    }
}
