package com.br.salesly.tasks.domain

import java.net.URLEncoder

internal enum class TaskChannel(val label: String) {
    WHATSAPP("WhatsApp"), INSTAGRAM("Instagram"), MESSENGER("Messenger");

    fun url(phone: String?, username: String?): String? = when (this) {
        WHATSAPP -> phone?.filter(Char::isDigit)?.takeIf(String::isNotBlank)?.let { "https://wa.me/$it" }
        INSTAGRAM -> username?.trim()?.removePrefix("@")?.takeIf(String::isNotBlank)
            ?.let { "https://ig.me/m/${URLEncoder.encode(it, "UTF-8").replace("+", "%20")}" }
            ?: "https://www.instagram.com/direct/inbox/"
        MESSENGER -> "https://business.facebook.com/latest/inbox"
    }

    companion object {
        fun from(value: String?): TaskChannel = when (value?.trim()?.lowercase()) {
            "instagram" -> INSTAGRAM
            "messenger" -> MESSENGER
            else -> WHATSAPP
        }
    }
}
