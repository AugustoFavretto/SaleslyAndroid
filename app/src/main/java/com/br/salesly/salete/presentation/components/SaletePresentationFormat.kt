package com.br.salesly.salete.presentation.components

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import org.json.JSONObject
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val boldPattern = Regex("(?<!\\*)\\*\\*(.+?)\\*\\*(?!\\*)|(?<!\\*)\\*([^*\\n]+)\\*(?!\\*)", RegexOption.DOT_MATCHES_ALL)
private val portuguese = Locale.forLanguageTag("pt-BR")

internal fun saleteRichText(source: String): AnnotatedString = buildAnnotatedString {
    var offset = 0
    boldPattern.findAll(source).forEach { match ->
        append(source.substring(offset, match.range.first))
        withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
            append(match.groupValues[1].ifEmpty { match.groupValues[2] })
        }
        offset = match.range.last + 1
    }
    append(source.substring(offset))
}

internal fun saleteCardDate(date: String?, time: String?): String? {
    val day = date?.let {
        runCatching { LocalDate.parse(it).format(DateTimeFormatter.ofPattern("EEE, d MMM", portuguese))
            .replace(".", "").lowercase(portuguese) }.getOrNull()
    }
    return listOfNotNull(day, time?.takeIf(String::isNotBlank)).joinToString(" · ").ifBlank { null }
}

internal fun saleteCardStatus(card: JSONObject): String? {
    val status = (card.optString("status").takeIf(String::isNotBlank)
        ?: card.optString("event").takeIf(String::isNotBlank))?.lowercase() ?: return null
    return when (status) {
        "completed" -> "Concluída"
        "created" -> if (card.optString("type") == "task") "Lembrete criado" else "Criado"
        "cancelled", "canceled" -> "Cancelada"
        "updated" -> "Atualizada"
        "draft" -> "Rascunho"
        "sent" -> "Enviada"
        "reopened" -> "Reaberta"
        else -> status.replace('_', ' ').replaceFirstChar { it.titlecase(portuguese) }
    }
}

internal fun saletePrimaryAction(label: String, style: String?): Boolean {
    if (style.equals("secondary", true)) return false
    if (style.equals("primary", true)) return true
    return label.startsWith("Enviar", true) || label.startsWith("Confirmar", true) ||
        label.startsWith("Concluir", true)
}

internal fun saleteQuickReplies(reply: JSONObject): List<String> {
    val values = reply.optJSONArray("quick_replies") ?: return emptyList()
    return (0 until values.length()).mapNotNull { index ->
        when (val value = values.opt(index)) {
            is String -> value
            is JSONObject -> value.optString("label").takeIf(String::isNotBlank)
                ?: value.optString("text").takeIf(String::isNotBlank)
            else -> null
        }?.trim()?.takeIf(String::isNotEmpty)
    }.take(4)
}
