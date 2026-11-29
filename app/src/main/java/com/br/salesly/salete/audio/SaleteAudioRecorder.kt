package com.br.salesly.salete.audio

import android.content.Context
import android.media.MediaRecorder
import android.os.SystemClock
import java.io.File

internal class SaleteAudioRecorder(private val context: Context) {
    private var recorder: MediaRecorder? = null
    private var file: File? = null
    private var startedAt = 0L

    fun start() {
        check(recorder == null)
        val target = File.createTempFile("salete-voice-", ".m4a", context.cacheDir)
        try {
            @Suppress("DEPRECATION")
            val active = MediaRecorder()
            recorder = active
            active.setAudioSource(MediaRecorder.AudioSource.MIC)
            active.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            active.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            active.setAudioEncodingBitRate(64000)
            active.setAudioSamplingRate(44100)
            active.setOutputFile(target.absolutePath)
            active.prepare()
            active.start()
            file = target
            startedAt = SystemClock.elapsedRealtime()
        } catch (failure: Exception) {
            recorder?.release()
            recorder = null
            target.delete()
            throw failure
        }
    }

    fun stop(): Pair<ByteArray, Long> {
        val active = recorder ?: error("Nenhuma gravação em andamento")
        val duration = SystemClock.elapsedRealtime() - startedAt
        val target = file ?: error("Áudio indisponível")
        recorder = null
        file = null
        try {
            active.stop()
            return target.readBytes() to duration
        } finally {
            active.release()
            target.delete()
        }
    }

    fun cancel() {
        val active = recorder
        recorder = null
        runCatching { active?.stop() }
        active?.release()
        file?.delete()
        file = null
    }
}
