package com.br.salesly.salete.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import com.br.salesly.tasks.data.TaskRepository
import java.io.ByteArrayOutputStream

internal fun readSaleteAttachment(context: Context, uri: Uri): TaskRepository.MultipartFile {
    val resolver = context.contentResolver
    val originalType = resolver.getType(uri)?.lowercase() ?: error("Tipo de anexo não identificado")
    val originalName = resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) cursor.getString(0) else null
    } ?: "arquivo"
    val isHeic = originalType in setOf("image/heic", "image/heif") ||
        originalName.endsWith(".heic", true) || originalName.endsWith(".heif", true)
    val allowed = originalType in setOf("image/jpeg", "image/png", "image/webp", "image/gif", "application/pdf")
    if (!allowed && !isHeic) error("Escolha uma imagem ou um PDF.")
    val limit = if (isHeic) 20_000_000 else if (originalType == "application/pdf") 10_000_000 else 3_500_000
    val raw = resolver.openInputStream(uri)?.use { input ->
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        while (true) {
            val count = input.read(buffer)
            if (count < 0) break
            if (output.size() + count > limit) error("Arquivo grande demais para enviar.")
            output.write(buffer, 0, count)
        }
        output.toByteArray()
    } ?: error("Não foi possível abrir o anexo.")
    if (raw.isEmpty()) error("O anexo está vazio.")
    if (isHeic) {
        if (Build.VERSION.SDK_INT < 28) error("Não foi possível converter esta imagem HEIC.")
        val bitmap = ImageDecoder.decodeBitmap(ImageDecoder.createSource(resolver, uri)) { decoder, _, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        }
        val output = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, 85, output)
        val bytes = output.toByteArray()
        if (bytes.size > 3_500_000) error("A imagem convertida excede 3,5 MB.")
        return TaskRepository.MultipartFile(originalName.substringBeforeLast('.') + ".jpg", "image/jpeg", bytes)
    }
    return TaskRepository.MultipartFile(originalName, originalType, raw)
}
