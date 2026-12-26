package com.br.salesly.onboarding

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.SystemClock
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.br.salesly.R
import com.br.salesly.onboarding.components.Wordmark
import com.br.salesly.tasks.data.TaskRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val SKIP_WAIT_MS = 4 * 60 * 1000L
private const val SKIP_PAIRING_REQUESTS = 2

@Composable
internal fun ConnectionsScreen(repository: TaskRepository, onFinish: () -> Unit) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    var pairingRequests by rememberSaveable { mutableIntStateOf(0) }
    val skipDeadline = rememberSaveable { SystemClock.elapsedRealtime() + SKIP_WAIT_MS }
    var skipWaitElapsed by remember { mutableStateOf(SystemClock.elapsedRealtime() >= skipDeadline) }
    val canSkip = pairingRequests >= SKIP_PAIRING_REQUESTS || skipWaitElapsed
    LaunchedEffect(skipDeadline) {
        delay((skipDeadline - SystemClock.elapsedRealtime()).coerceAtLeast(0L))
        skipWaitElapsed = true
    }
    var whatsappConnected by remember { mutableStateOf(false) }
    var googleConnected by remember { mutableStateOf(false) }
    var googleEmail by remember { mutableStateOf<String?>(null) }
    var pairingCode by remember { mutableStateOf<String?>(null) }
    var deadline by remember { mutableLongStateOf(0L) }
    var seconds by remember { mutableIntStateOf(0) }
    var busyWhatsApp by remember { mutableStateOf(false) }
    var busyGoogle by remember { mutableStateOf(false) }
    var authorizationOpened by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    fun refresh(report: Boolean = false) {
        scope.launch {
            try {
                whatsappConnected = withContext(Dispatchers.IO) { repository.whatsAppStatus() } == "connected"
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) { if (report) error = "Não foi possível verificar o WhatsApp: ${e.message}" }
            try {
                val status = withContext(Dispatchers.IO) { repository.authenticatedJson("GET", "/integrations/google-calendar/status").getJSONObject("data") }
                googleConnected = status.optString("status") == "connected"
                googleEmail = status.optString("email").takeIf { it.isNotBlank() && it != "null" }
                if (googleConnected) authorizationOpened = false
                else if (report && authorizationOpened) error = "O Google Agenda ainda não está conectado. Conclua a autorização no navegador e verifique novamente."
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) { if (report) error = "Não foi possível verificar o Google Agenda: ${e.message}" }
        }
    }
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                if (SystemClock.elapsedRealtime() >= skipDeadline) skipWaitElapsed = true
                refresh()
            }
        }
        lifecycle.lifecycle.addObserver(observer)
        onDispose { lifecycle.lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(deadline, whatsappConnected) {
        while (!whatsappConnected) {
            val remaining = deadline - SystemClock.elapsedRealtime()
            if (remaining <= 0L) break
            seconds = ((remaining + 999) / 1000).toInt()
            delay(minOf(1000L, remaining))
        }
        seconds = 0
    }
    fun copyCode() {
        pairingCode?.let { (context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("Código WhatsApp", it)) }
    }
    Column(Modifier.fillMaxSize().background(Canvas)) {
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp),
        ) {
            Spacer(Modifier.height(12.dp)); Wordmark(118)
            Row(Modifier.padding(top = 24.dp), verticalAlignment = Alignment.CenterVertically) {
                Image(painterResource(R.drawable.salete_front), "Salete", Modifier.size(42.dp).clip(CircleShape))
                Spacer(Modifier.width(10.dp)); Column { Text("Salete", color = Ink, fontWeight = FontWeight.Bold); Text("Assistente da Salesly", color = Muted, fontSize = 12.sp) }
            }
            Text("Sua conta está pronta!", color = Ink, fontSize = 32.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 24.dp))
            Text("Conecte seus serviços para a Salete começar a organizar seus próximos passos.", color = Muted, modifier = Modifier.padding(top = 8.dp, bottom = 20.dp))
            ConnectionCard("Conectar WhatsApp") {
                if (whatsappConnected) Text("WhatsApp conectado", color = Green)
                else {
                    Text("No WhatsApp, abra Configurações → Aparelhos conectados → Conectar aparelho → Conectar com número de telefone e digite o código abaixo.", color = Muted)
                    if (pairingCode != null && seconds > 0) {
                        Text(pairingCode!!, color = Ink, fontSize = 28.sp, fontWeight = FontWeight.Bold, modifier = Modifier.fillMaxWidth().background(Green.copy(alpha = .15f), RoundedCornerShape(12.dp)).padding(16.dp))
                        Text("Código válido por mais $seconds segundos", color = Muted, fontSize = 12.sp)
                        TextButton(onClick = {
                            copyCode()
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("whatsapp://app"))
                            try { context.startActivity(intent) } catch (e: Exception) { error = "Código copiado. Abra o WhatsApp neste aparelho e siga as instruções acima." }
                        }) { Text("Copiar código e abrir WhatsApp") }
                        TextButton(onClick = ::copyCode) { Text("Só copiar código") }
                    }
                    Button(onClick = {
                        if (busyWhatsApp) return@Button
                        pairingRequests++
                        busyWhatsApp = true; error = null
                        scope.launch {
                            try {
                                val data = withContext(Dispatchers.IO) { repository.authenticatedJson("POST", "/integrations/whatsapp/connect").getJSONObject("data") }
                                pairingCode = data.optString("pairingCode").takeIf { it.isNotBlank() && it != "null" }
                                if (pairingCode == null) { refresh(true); error = "O código ainda não está disponível. Tente novamente em instantes." }
                                else {
                                    seconds = 60
                                    deadline = SystemClock.elapsedRealtime() + 60_000L
                                }
                            } catch (e: CancellationException) {
                                throw e
                            } catch (e: Exception) {
                                error = "Não foi possível gerar o código: ${e.message}"
                            } finally {
                                busyWhatsApp = false
                            }
                        }
                    }, enabled = !busyWhatsApp && seconds == 0) { Text(if (pairingCode == null) "Gerar código de pareamento" else "Gerar outro código") }
                    TextButton(onClick = { refresh(true) }) { Text("Já conectei meu WhatsApp · Verificar conexão") }
                }
            }
            Spacer(Modifier.height(16.dp))
            ConnectionCard("Conectar Google Agenda") {
                if (googleConnected) Text("Google Agenda conectado${googleEmail?.let { " · $it" } ?: ""}", color = Green)
                else {
                    Text("Agende suas tarefas no Google Agenda.", color = Muted)
                    if (authorizationOpened) Text("Conclua a autorização no navegador e volte aqui.", color = Muted, fontSize = 12.sp)
                    Button(onClick = {
                        if (busyGoogle) return@Button
                        busyGoogle = true; error = null
                        scope.launch {
                            try {
                                val data = withContext(Dispatchers.IO) { repository.authenticatedJson("POST", "/integrations/google-calendar/connect").getJSONObject("data") }
                                val uri = Uri.parse(data.getString("authorizationUrl"))
                                if (uri.scheme != "https" || uri.host != "accounts.google.com") error = "URL de autorização do Google inválida."
                                else {
                                    try { context.startActivity(Intent(Intent.ACTION_VIEW, uri).addCategory(Intent.CATEGORY_BROWSABLE)); authorizationOpened = true }
                                    catch (e: Exception) { error = "Não foi possível abrir a autorização do Google: ${e.message}" }
                                }
                            } catch (e: CancellationException) {
                                throw e
                            } catch (e: Exception) {
                                error = "Não foi possível iniciar a conexão com o Google: ${e.message}"
                            } finally {
                                busyGoogle = false
                            }
                        }
                    }, enabled = !busyGoogle) { Text("Conectar Google Agenda") }
                    TextButton(onClick = { refresh(true) }) { Text("Já autorizei · Verificar conexão") }
                }
            }
            error?.let { Text(it, color = androidx.compose.ui.graphics.Color(0xFFFF8B8B), modifier = Modifier.padding(top = 16.dp)) }
            if (!whatsappConnected) Text("A Salete será liberada quando o WhatsApp estiver conectado.", color = Muted, fontSize = 12.sp, modifier = Modifier.padding(vertical = 16.dp))
            Text("Você pode conectar o Google Agenda mais tarde em Configurações.",
                color = Muted, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp, bottom = 16.dp))
        }
        if (whatsappConnected || canSkip) {
            Button(
                onClick = onFinish,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 12.dp)
                    .heightIn(min = 54.dp),
            ) {
                Text(if (whatsappConnected) "Iniciar Salete" else "Pular conexão por enquanto")
            }
        }
    }
}

@Composable
private fun ConnectionCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(androidx.compose.ui.graphics.Color.White.copy(alpha = .06f))
        .border(1.dp, Line, RoundedCornerShape(20.dp)).padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(title, color = Ink, fontWeight = FontWeight.Bold)
        content()
    }
}
