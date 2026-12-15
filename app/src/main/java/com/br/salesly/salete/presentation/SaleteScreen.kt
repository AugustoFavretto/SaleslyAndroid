package com.br.salesly.salete.presentation

import android.Manifest
import android.content.pm.PackageManager
import android.os.SystemClock
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.FormatListBulleted
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.automirrored.outlined.Subject
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.br.salesly.salete.audio.SaleteAudioRecorder
import com.br.salesly.salete.data.readSaleteAttachment
import com.br.salesly.salete.presentation.components.SaleteComposer
import com.br.salesly.salete.presentation.components.SaleteMessageBubble
import com.br.salesly.salete.presentation.components.SaletePalette
import com.br.salesly.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.runtime.rememberCoroutineScope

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
    val scope = rememberCoroutineScope()
    val attachmentsPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) scope.launch {
            runCatching { withContext(Dispatchers.IO) {
                if (uris.size + state.attachments.size > 4) error("Escolha no máximo quatro anexos.")
                uris.map { readSaleteAttachment(context, it) }.also { files ->
                    if ((state.attachments + files).filter { it.contentType.startsWith("image/") || it.contentType == "application/pdf" }
                            .sumOf { it.bytes.size.toLong() } > 15_000_000) error("Imagens e PDFs somados excedem 15 MB.")
                }
            } }.onSuccess { viewModel.addAttachments(it); recordError = null }
                .onFailure { recordError = it.message ?: "Não foi possível adicionar o anexo." }
        }
    }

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
            listState.animateScrollToItem(state.messages.size - 1)
    }
    DisposableEffect(recorder) { onDispose { recorder.cancel() } }

    Column(Modifier.fillMaxSize().background(SaletePalette.background())) {
        Box(Modifier.fillMaxWidth().height(118.dp)) {
            Surface(onClick = onClose, modifier = Modifier.align(Alignment.TopStart).padding(start = 18.dp, top = 24.dp).size(42.dp),
                shape = CircleShape, color = SaletePalette.card(), border = BorderStroke(1.dp, SaletePalette.border())) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Voltar", tint = SaletePalette.ink())
                }
            }
            Column(Modifier.align(Alignment.TopCenter).padding(top = 18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Surface(shape = CircleShape, color = SaletePalette.card(), modifier = Modifier.size(58.dp),
                    border = BorderStroke(2.dp, SaletePalette.card())) {
                    Image(painterResource(R.drawable.salete_front), contentDescription = null,
                        modifier = Modifier.fillMaxSize().graphicsLayer(scaleX = 1.5f, scaleY = 1.5f,
                            translationY = avatarOffset), contentScale = ContentScale.Crop)
                }
                Surface(shape = CircleShape, color = SaletePalette.card(),
                    border = BorderStroke(1.dp, SaletePalette.border()), modifier = Modifier.offset(y = (-5).dp)) {
                    Row(Modifier.padding(horizontal = 12.dp, vertical = 3.dp), verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(Modifier.size(8.dp).background(SaletePalette.green, CircleShape))
                        Text("Salete", color = SaletePalette.ink(), style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        if (state.messages.isEmpty()) {
            Column(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 18.dp)) {
                Spacer(Modifier.weight(1f))
                Text("Oi.", style = MaterialTheme.typography.headlineLarge, color = SaletePalette.ink(),
                    fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(4.dp))
                Text("Fala ou escreve o que você precisa. Eu te ajudo a organizar o dia.",
                    style = MaterialTheme.typography.bodyLarge, color = SaletePalette.muted())
                Spacer(Modifier.height(26.dp))
                Surface(shape = RoundedCornerShape(22.dp), color = SaletePalette.card(),
                    border = BorderStroke(1.dp, SaletePalette.border())) {
                    Column {
                        listOf("O que eu tenho pra hoje?", "Quem eu preciso retomar?", "Me dá um resumo do dia").forEachIndexed { index, suggestion ->
                            if (index > 0) androidx.compose.material3.HorizontalDivider(color = SaletePalette.border())
                            Row(Modifier.fillMaxWidth().clickable { viewModel.setDraft(suggestion) }
                                .padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Surface(shape = RoundedCornerShape(13.dp), color = SaletePalette.iconBackground(),
                                    modifier = Modifier.size(42.dp)) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(listOf(Icons.AutoMirrored.Outlined.FormatListBulleted, Icons.Outlined.History,
                                            Icons.AutoMirrored.Outlined.Subject)[index], contentDescription = null,
                                            tint = SaletePalette.green, modifier = Modifier.size(22.dp))
                                    }
                                }
                                Text(suggestion, modifier = Modifier.weight(1f), color = SaletePalette.ink(),
                                    fontWeight = FontWeight.SemiBold)
                                Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, tint = SaletePalette.muted())
                            }
                        }
                    }
                }
                if (state.loading) CircularProgressIndicator(Modifier.align(Alignment.CenterHorizontally).padding(12.dp).size(28.dp))
                state.error?.let { error -> Column {
                    Text(error, color = MaterialTheme.colorScheme.error)
                    TextButton(onClick = viewModel::refresh) { Text("Tentar novamente") }
                } }
                state.sendError?.let { error -> Column {
                    Text(error, color = MaterialTheme.colorScheme.error)
                    TextButton(onClick = viewModel::retry) { Text("Reenviar mensagem") }
                } }
                recordError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                Spacer(Modifier.height(8.dp))
            }
        } else LazyColumn(modifier = Modifier.weight(1f), state = listState,
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(state.messages, key = { it.id }) { message ->
                SaleteMessageBubble(message, state.usedActions, viewModel::sendAction)
            }
            if (state.waitingForReply) item { Text("●  ●  ●",
                modifier = Modifier.semantics { contentDescription = "Salete está preparando a resposta" },
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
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
        SaleteComposer(state.draft, recordingSeconds.takeIf { recording }, state.sending || state.waitingForReply,
            state.attachments,
            onDraft = viewModel::setDraft, onSend = viewModel::sendText,
            onRecord = {
                if (recording) finishRecording()
                else if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED)
                    startRecording()
                else permission.launch(Manifest.permission.RECORD_AUDIO)
            }, onCancelRecording = { recorder.cancel(); recording = false },
            onAttach = { attachmentsPicker.launch(arrayOf("image/*", "application/pdf")) },
            onRemoveAttachment = viewModel::removeAttachment)
    }
}
