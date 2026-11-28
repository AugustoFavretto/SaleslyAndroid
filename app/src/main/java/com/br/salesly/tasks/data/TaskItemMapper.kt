package com.br.salesly.tasks.data

import com.br.salesly.tasks.domain.TaskItem

import org.json.JSONObject

internal fun JSONObject.toTaskItem(): TaskItem {
    val customer = optJSONObject("customer")
    return TaskItem(getString("id"), optString("customerId").takeIf { it.isNotBlank() && it != "null" },
        customer?.optString("name")?.takeIf(String::isNotBlank) ?: "Tarefa pessoal",
        optString("consultantId"), optString("reason"), optString("dueAt"),
        optString("createdAt"), optBoolean("dateConfirmed"), optBoolean("timeConfirmed"),
        optString("status"), optString("priority"), customer?.optString("channel"),
        customer?.optString("phone"), customer?.optBoolean("inFollowUp") == true,
        optJSONObject("suggestedMessage")?.optString("content"), customer?.optString("status")?.takeIf(String::isNotBlank),
        customer?.optString("username")?.takeIf { it.isNotBlank() && it != "null" },
        customer?.optString("lastCustomerMsgAt")?.takeIf { it.isNotBlank() && it != "null" },
        optJSONObject("suggestedMessage")?.optBoolean("wasSent") == true)
}
