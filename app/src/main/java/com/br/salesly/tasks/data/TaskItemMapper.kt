package com.br.salesly.tasks.data

import com.br.salesly.tasks.domain.TaskItem
import com.br.salesly.tasks.domain.FollowUpNextStage
import com.br.salesly.tasks.domain.FollowUpRoster
import com.br.salesly.tasks.domain.FollowUpStage

import org.json.JSONObject

internal fun JSONObject.toTaskItem(): TaskItem {
    val customer = optJSONObject("customer")
    val stage = optJSONObject("followUpStage")
    val roster = customer?.optJSONObject("followUp")
    val next = roster?.optJSONObject("nextStage")
    return TaskItem(getString("id"), optString("customerId").takeIf { it.isNotBlank() && it != "null" },
        customer?.optString("name")?.takeIf(String::isNotBlank) ?: "Tarefa pessoal",
        optString("consultantId"), optString("reason"), optString("dueAt"),
        optString("createdAt"), optBoolean("dateConfirmed"), optBoolean("timeConfirmed"),
        optString("status"), optString("priority"), customer?.optString("channel"),
        customer?.optString("phone"), customer?.optBoolean("inFollowUp") == true,
        optJSONObject("suggestedMessage")?.optString("content"), customer?.optString("status")?.takeIf(String::isNotBlank),
        customer?.optString("username")?.takeIf { it.isNotBlank() && it != "null" },
        customer?.optString("lastCustomerMsgAt")?.takeIf { it.isNotBlank() && it != "null" },
        optJSONObject("suggestedMessage")?.optBoolean("wasSent") == true,
        followUpStageId = optionalText("follow_up_stage_id"),
        followUpStage = stage?.let { FollowUpStage(it.validPosition("position"), it.optionalText("title")) },
        isFollowUpWorkflow = customer?.takeIf { it.has("isFollowUpWorkflow") && !it.isNull("isFollowUpWorkflow") }
            ?.optBoolean("isFollowUpWorkflow"),
        followUp = roster?.let { FollowUpRoster(it.optionalText("followUpStartedAt"), next?.let { nextStage ->
            FollowUpNextStage(nextStage.optionalText("stageId"), nextStage.optionalText("title"),
                nextStage.validPosition("day"), nextStage.optionalText("dueAt"),
                nextStage.optBoolean("autoSend"), nextStage.optionalText("sendTime"))
        }) },
        customerAiEnabled = customer?.takeIf { it.has("aiEnabled") && !it.isNull("aiEnabled") }
            ?.optBoolean("aiEnabled"),
        hasDueDate = if (has("hasDueDate") && !isNull("hasDueDate")) optBoolean("hasDueDate") else null)
}

private fun JSONObject.optionalText(key: String): String? = optString(key)
    .trim().takeIf { it.isNotEmpty() && it != "null" }

private fun JSONObject.validPosition(key: String): Int? {
    val number = opt(key) as? Number ?: return null
    val value = number.toDouble()
    return value.takeIf { it.isFinite() && it >= 0 && it <= Int.MAX_VALUE && it % 1.0 == 0.0 }
        ?.toInt()
}
