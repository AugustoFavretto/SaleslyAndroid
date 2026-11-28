package com.br.salesly.tasks.domain


import java.time.Instant

internal data class TaskItem(
    val id: String, val customerId: String?, val customerName: String, val consultantId: String,
    val reason: String, val dueAt: String, val createdAt: String, val dateConfirmed: Boolean,
    val timeConfirmed: Boolean, val status: String, val priority: String, val channel: String?,
    val customerPhone: String?, val inFollowUp: Boolean, val suggestion: String?, val customerStatus: String?,
    val customerUsername: String?, val lastCustomerMsgAt: String?, val suggestionWasSent: Boolean
) {
    val done get() = status == "done"
    val overdue get() = status in setOf("pending", "notified") && runCatching {
        Instant.parse(if (dateConfirmed) dueAt else createdAt).plusSeconds(86400).isBefore(Instant.now())
    }.getOrDefault(false)
    val channelWindowEnd: Instant? get() = if (channel == "instagram" || channel == "messenger")
        lastCustomerMsgAt?.let { runCatching { Instant.parse(it).plusSeconds(86400) }.getOrNull() }
    else null
    val channelWindowClosed get() = channelWindowEnd?.isBefore(Instant.now()) == true
    val whatsAppUrl: String? get() = if (channel == "whatsapp")
        customerPhone?.filter(Char::isDigit)?.takeIf(String::isNotBlank)?.let { "https://wa.me/$it" }
    else null
}
