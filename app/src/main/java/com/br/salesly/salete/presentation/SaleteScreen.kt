package com.br.salesly.salete.presentation

import android.Manifest
import android.content.pm.PackageManager
import android.os.SystemClock
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.br.salesly.salete.audio.SaleteAudioRecorder
import com.br.salesly.salete.presentation.components.SaleteComposer
import com.br.salesly.salete.presentation.components.SaleteMessageBubble
import com.br.salesly.tasks.presentation.components.SaleslyGreen
import com.br.salesly.R
import kotlinx.coroutines.delay

@Composable
internal fun SaleteScreen(viewModel: SaleteViewModel, onClose: () -> Unit) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current
    val avatarOffset = with(LocalDensity.current) { 10.dp.toPx() }
    val recorder = remember(context) { SaleteAudioRecorder(context) }
    var recording by remember { mutableStateOf(false) }
    var startedAt by remember { mutableLongStateOf(0L) }
    var recordingSeconds by remember { mutableIntStateOf(0) }
    var recordError by remember { mutableStateOf<String?>(null) }
    val listState = rememberLazyListState()

    fun startRecording() {
        runCatching { recorder.start() }.onSuccess {
            startedAt = SystemClock.elapsedRealtime()
            recordingSeconds = 0
            recording = true
            recordError = null
        }.onFailure { recordError = "Não foi possível iniciar a gravação." }
    }
    fun finishRecording() {
        recording = false
        runCatching { recorder.stop() }.onSuccess { (bytes, duration) ->
            if (duration >= 1000) viewModel.sendAudio(bytes, duration)
            else recordError = "Grave pelo menos um segundo de áudio."
        }.onFailure { recordError = "Não foi possível enviar esta gravação. Tente novamente." }
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) startRecording() else recordError = "Permita o uso do microfone para enviar áudio."
    }
    LaunchedEffect(Unit) { viewModel.open() }
    LaunchedEffect(recording) {
        while (recording) {
            delay(1000)
            recordingSeconds = ((SystemClock.elapsedRealtime() - startedAt) / 1000).toInt()
            if (recordingSeconds >= 60) finishRecording()
        }
    }
    LaunchedEffect(state.messages.size, state.waitingForReply) {
        if (state.messages.isNotEmpty())
            listState.animateScrollToItem(state.messages.size + if (state.nextCursor != null) 1 else 0)
    }
    DisposableEffect(recorder) { onDispose { recorder.cancel() } }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 1.dp) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                IconButton(onClick = onClose, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Voltar")
                }
                Surface(shape = CircleShape, color = SaleslyGreen.copy(alpha = .12f), modifier = Modifier.size(48.dp)) {
                    Image(painterResource(R.drawable.salete_front), contentDescription = null,
                        modifier = Modifier.fillMaxSize().graphicsLayer(scaleX = 1.5f, scaleY = 1.5f,
                            translationY = avatarOffset), contentScale = ContentScale.Crop)
                }
                Column {
                    Text("Salete", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text("Sua assistente de vendas", style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        LazyColumn(modifier = Modifier.weight(1f), state = listState,
            contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Column(Modifier.fillMaxWidth().padding(vertical = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Outlined.AutoAwesome, null, tint = SaleslyGreen, modifier = Modifier.size(36.dp))
                    Text("Converse com a Salete", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                    Text("Peça ajuda com clientes, tarefas e próximos passos. Envie uma mensagem ou grave sua voz.",
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (state.messages.isEmpty()) item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Quais tarefas devo priorizar hoje?", "Me ajude a retomar um cliente", "Resuma meus próximos passos").forEach { suggestion ->
                        OutlinedButton(onClick = { viewModel.setDraft(suggestion) }, modifier = Modifier.fillMaxWidth()) {
                            Text(suggestion)
                        }
                    }
                }
            }
            state.nextCursor?.let { item { TextButton(onClick = viewModel::loadOlder, enabled = !state.loadingOlder) {
                Text(if (state.loadingOlder) "Carregando…" else "Ver mensagens anteriores")
            } } }
            items(state.messages, key = { it.id }) { message -> SaleteMessageBubble(message) }
            if (state.waitingForReply) item { Text("Salete está preparando a resposta…",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            if (state.loading && state.messages.isEmpty()) item { Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(Modifier.size(28.dp))
            } }
            state.error?.let { error -> item { Column {
                Text(error, color = MaterialTheme.colorScheme.error)
                TextButton(onClick = viewModel::refresh) { Text("Tentar novamente") }
            } } }
            state.sendError?.let { error -> item { Column {
                Text(error, color = MaterialTheme.colorScheme.error)
                TextButton(onClick = viewModel::retry) { Text("Reenviar mensagem") }
            } } }
            recordError?.let { error -> item { Text(error, color = MaterialTheme.colorScheme.error) } }
        }
        SaleteComposer(state.draft, recordingSeconds.takeIf { recording }, state.sending,
            onDraft = viewModel::setDraft, onSend = viewModel::sendText,
            onRecord = {
                if (recording) finishRecording()
                else if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED)
                    startRecording()
                else permission.launch(Manifest.permission.RECORD_AUDIO)
            }, onCancelRecording = { recorder.cancel(); recording = false })
    }
}
