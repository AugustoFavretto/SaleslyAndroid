package com.br.salesly.tasks.data

import com.br.salesly.HttpRequestLogger
import com.br.salesly.tasks.session.NativeTaskSession
import com.br.salesly.tasks.domain.TaskItem
import com.br.salesly.tasks.domain.TaskPage
import com.br.salesly.tasks.domain.TaskCounts
import com.br.salesly.tasks.domain.isDueOn
import com.br.salesly.tasks.domain.TaskCustomerOption
import com.br.salesly.tasks.domain.TaskScope
import com.br.salesly.tasks.domain.ConsultantSummary
import com.br.salesly.tasks.domain.TenantOption

import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

internal class TaskRepository(
    private val session: NativeTaskSession,
    private val onRefresh: (previousRefreshToken: String, updatedTokens: JSONObject) -> Unit = { _, _ -> },
    private val onSessionRejected: () -> Unit = {}
) {
    companion object { const val BASE = "https://saleslybackend-production.up.railway.app" }

    @Synchronized private fun refresh(expiredAccessToken: String, expectedUserId: String, expectedTenantId: String): Boolean {
        val (originalUser, tokens) = session.read() ?: return false
        if (originalUser.optString("id") != expectedUserId ||
            originalUser.optString("tenantId") != expectedTenantId) return false
        if (tokens.optString("accessToken") != expiredAccessToken) return true
        val body = JSONObject().put("refreshToken", tokens.optString("refreshToken"))
        return try {
            val result = requestRaw("POST", "/auth/refresh", body, null)
            val updated = result.getJSONObject("data").getJSONObject("tokens")
            val current = session.read() ?: return false
            if (current.first.optString("id") != originalUser.optString("id") ||
                current.first.optString("tenantId") != originalUser.optString("tenantId") ||
                current.second.optString("accessToken") != expiredAccessToken) return false
            session.save(current.first, updated)
            onRefresh(tokens.optString("refreshToken"), updated)
            true
        } catch (e: TaskHttpException) {
            if (e.status == 401 || e.status == 403) {
                session.clear()
                onSessionRejected()
            }
            false
        }
    }

    fun currentUser(): JSONObject {
        val before = session.read() ?: throw TaskHttpException(401, "Sessão indisponível")
        val user = call("GET", "/auth/me").getJSONObject("data")
        val current = session.read() ?: throw TaskHttpException(401, "Sessão indisponível")
        if (before.first.optString("id") != current.first.optString("id") ||
            before.first.optString("tenantId") != current.first.optString("tenantId"))
            throw TaskHttpException(409, "Sessão alterada")
        session.save(user, current.second)
        return user
    }

    fun list(filtro: String, followUp: String, completed: Boolean, page: Int, scope: TaskScope = TaskScope("consultor")): TaskPage {
        val query = "?page=$page&perPage=50&followUp=$followUp" + (if (completed) "&status=done" else "&filtro=$filtro") + scope.query
        val result = call("GET", "/tasks$query")
        val array = result.getJSONArray("data")
        return TaskPage((0 until array.length()).map { array.getJSONObject(it).toTaskItem() },
            result.optInt("page", page), result.optInt("totalPages", result.optInt("total_pages", 1)))
    }

    // The published /tasks contract has no date parameter. Read every page in API order
    // before applying the selected calendar day, so later pages are never omitted.
    fun listForDate(date: LocalDate, followUp: String, zone: ZoneId, scope: TaskScope = TaskScope("consultor")): TaskPage {
        val first = list("todas", followUp, false, 1, scope)
        val matching = first.items.filter { it.isDueOn(date, zone) }.toMutableList()
        for (page in 2..first.totalPages) {
            matching += list("todas", followUp, false, page, scope).items.filter { it.isDueOn(date, zone) }
        }
        return TaskPage(matching, 1, 1)
    }

    fun counts(followUp: String, scope: TaskScope = TaskScope("consultor")): TaskCounts {
        val data = call("GET", "/tasks/counts?followUp=$followUp${scope.query}").getJSONObject("data")
        return TaskCounts(data.optInt("hoje"), data.optInt("atrasadas"), data.optInt("todas"), data.optInt("concluidas"), data.optInt("semData"))
    }

    fun get(id: String) = call("GET", "/tasks/${enc(id)}").getJSONObject("data").toTaskItem()
    fun others(customerId: String, page: Int): TaskPage {
        val result = call("GET", "/tasks?customerId=${enc(customerId)}&page=$page&perPage=50")
        val array = result.getJSONArray("data")
        return TaskPage((0 until array.length()).map { array.getJSONObject(it).toTaskItem() }
            .filter { it.status in setOf("pending", "notified") }, page,
            result.optInt("totalPages", result.optInt("total_pages", 1)))
    }
    fun update(id: String, body: JSONObject) = call("PATCH", "/tasks/${enc(id)}", body).getJSONObject("data").toTaskItem()
    fun create(body: JSONObject) = call("POST", "/tasks", body).getJSONObject("data").toTaskItem()
    fun generate(id: String, body: JSONObject): String = call("POST", "/tasks/${enc(id)}/suggestion/generate", body)
        .getJSONObject("data").optString("content")
    fun send(id: String, text: String, suggestion: Boolean) {
        val result = call("POST", "/tasks/${enc(id)}/${if (suggestion) "suggestion/send" else "messages/send"}",
            if (suggestion) null else JSONObject().put("content", text))
        val data = result.getJSONObject("data")
        if (!data.optBoolean("sent")) throw IllegalStateException(data.optString("message", "Não foi possível enviar a mensagem"))
    }
    fun schedule(id: String, text: String, at: String) {
        call("POST", "/tasks/${enc(id)}/suggestion/schedule", JSONObject().put("content", text).put("scheduledSendAt", at))
    }
    fun calendar(id: String, body: JSONObject? = null) { call("POST", "/tasks/${enc(id)}/google-calendar", body) }
    fun endFollowUp(id: String, outcome: String) { call("POST", "/tasks/${enc(id)}/follow-up/end", JSONObject().put("outcome", outcome)) }
    fun removeFollowUp(customerId: String) { call("POST", "/follow-up-roster/remove", JSONObject().put("customerId", customerId)) }
    private fun scopedPath(path: String, scope: TaskScope) = if (scope.query.isEmpty()) path else "$path?${scope.query.removePrefix("&")}"
    fun timeline(scope: TaskScope = TaskScope("consultor")): JSONArray = call("GET", scopedPath("/timeline", scope)).getJSONArray("data")
    fun responseTime(scope: TaskScope = TaskScope("consultor")): JSONObject = call("GET", scopedPath("/response-time", scope)).getJSONObject("data")
    fun consultantSummaries(role: String): List<ConsultantSummary> {
        val path = "/company/consultant-summaries" + if (role == "empresa") "?scope=team" else ""
        val data = call("GET", path).getJSONArray("data")
        return (0 until data.length()).map { data.getJSONObject(it) }.map {
            ConsultantSummary(it.getString("id"), it.optString("name"), it.optInt("tasksOverdue"), it.optInt("activeCustomers"))
        }
    }
    fun companies(): List<TenantOption> {
        val data = call("GET", "/auth/companies").getJSONArray("data")
        return (0 until data.length()).map { data.getJSONObject(it) }.map { TenantOption(it.getString("tenantId"), it.optString("name")) }
    }
    fun switchTenant(tenantId: String): Pair<JSONObject, JSONObject> {
        val data = call("POST", "/auth/switch-tenant", JSONObject().put("tenantId", tenantId)).getJSONObject("data")
        return data.getJSONObject("user") to data.getJSONObject("tokens")
    }
    fun customer(id: String): JSONObject = call("GET", "/customers/${enc(id)}").getJSONObject("data")
    fun searchCustomers(search: String): List<TaskCustomerOption> {
        val query = if (search.isBlank()) "" else "&search=${enc(search.trim())}"
        val array = call("GET", "/customers?perPage=20$query").getJSONArray("data")
        return (0 until array.length()).map { array.getJSONObject(it) }.map { customer ->
            TaskCustomerOption(customer.getString("id"),
                customer.optString("name").takeIf { it.isNotBlank() && it != "null" }
                    ?: customer.optString("phone").takeIf { it.isNotBlank() && it != "null" } ?: "Cliente",
                customer.optString("phone").takeIf { it.isNotBlank() && it != "null" },
                customer.optString("company").takeIf { it.isNotBlank() && it != "null" })
        }
    }
    fun consultantName(id: String): String = call("GET", "/consultants/${enc(id)}").getJSONObject("data").getString("name")
    fun messages(id: String): JSONArray = call("GET", "/customers/${enc(id)}/messages?limit=10").getJSONArray("data")
    fun aiTracking(id: String, enabled: Boolean): Boolean =
        call("PATCH", "/customers/${enc(id)}/ai-tracking", JSONObject().put("aiEnabled", enabled))
            .getJSONObject("data").getBoolean("aiEnabled")

    internal fun authenticatedJson(method: String, path: String, body: JSONObject? = null): JSONObject = call(method, path, body)

    internal fun whatsAppStatus(): String =
        call("GET", "/integrations/whatsapp/status").getJSONObject("data").getString("status")

    internal fun authenticatedMultipart(path: String, fields: Map<String, String>, files: List<MultipartFile>): JSONObject {
        val original = session.read()
        val token = original?.second?.optString("accessToken")?.takeIf(String::isNotBlank)
            ?: throw TaskHttpException(401, "Sessão indisponível")
        try { return requestMultipart(path, fields, files, token) }
        catch (e: TaskHttpException) {
            val expiresAt = session.read()?.second?.optLong("expiresAt") ?: 0L
            val shouldRefresh = e.status == 401 || (e.status == 403 && expiresAt > 0L && expiresAt <= System.currentTimeMillis())
            if (!shouldRefresh || !refresh(token, original.first.optString("id"), original.first.optString("tenantId"))) throw e
            val current = session.read() ?: throw e
            if (current.first.optString("id") != original.first.optString("id") ||
                current.first.optString("tenantId") != original.first.optString("tenantId")) throw e
            try { return requestMultipart(path, fields, files, current.second.optString("accessToken")) }
            catch (retried: TaskHttpException) {
                if (retried.status == 401) {
                    session.clear()
                    onSessionRejected()
                }
                throw retried
            }
        }
    }

    internal data class MultipartFile(val name: String, val contentType: String, val bytes: ByteArray)

    private fun requestMultipart(path: String, fields: Map<String, String>, files: List<MultipartFile>, token: String): JSONObject {
        val startedAt = HttpRequestLogger.start("POST", path)
        var status: Int? = null
        var connection: HttpURLConnection? = null
        val boundary = "Salesly-${java.util.UUID.randomUUID()}"
        try {
            connection = URL(BASE + path).openConnection() as HttpURLConnection
            connection.requestMethod = "POST"
            connection.connectTimeout = 30000
            connection.readTimeout = 135000
            connection.setRequestProperty("Accept", "application/json")
            connection.setRequestProperty("Authorization", "Bearer $token")
            connection.setRequestProperty("Content-Type", "multipart/form-data; boundary=$boundary")
            connection.doOutput = true
            connection.outputStream.buffered().use { output ->
                fun part(name: String, filename: String?, type: String, bytes: ByteArray) {
                    output.write("--$boundary\r\n".toByteArray())
                    val disposition = if (filename == null) "form-data; name=\"$name\"" else
                        "form-data; name=\"$name\"; filename=\"${filename.replace(Regex("[\\r\\n\\\"]"), "_")}\""
                    output.write("Content-Disposition: $disposition\r\nContent-Type: $type\r\n\r\n".toByteArray())
                    output.write(bytes)
                    output.write("\r\n".toByteArray())
                }
                fields.forEach { (name, value) -> part(name, null, "text/plain; charset=UTF-8", value.toByteArray(Charsets.UTF_8)) }
                files.forEach { part("file", it.name, it.contentType, it.bytes) }
                output.write("--$boundary--\r\n".toByteArray())
            }
            status = connection.responseCode
            HttpRequestLogger.response("POST", path, status, startedAt)
            val content = (if (status in 200..299) connection.inputStream else connection.errorStream)
                ?.bufferedReader()?.use { it.readText() }.orEmpty()
            val json = runCatching { JSONObject(content) }.getOrElse { JSONObject() }
            if (status !in 200..299) throw TaskHttpException(status, json.optString("message", "Erro HTTP $status"))
            return json
        } catch (e: Exception) {
            if (status == null) HttpRequestLogger.failure("POST", path, startedAt, e)
            throw e
        } finally { connection?.disconnect() }
    }

    private fun call(method: String, path: String, body: JSONObject? = null): JSONObject {
        val original = session.read()
        val token = original?.second?.optString("accessToken")?.takeIf(String::isNotBlank)
            ?: throw TaskHttpException(401, "Sessão indisponível")
        try { return requestRaw(method, path, body, token) }
        catch (e: TaskHttpException) {
            val expiresAt = session.read()?.second?.optLong("expiresAt") ?: 0L
            val shouldRefresh = e.status == 401 || (e.status == 403 && expiresAt > 0L && expiresAt <= System.currentTimeMillis())
            if (!shouldRefresh || !refresh(token, original.first.optString("id"), original.first.optString("tenantId"))) throw e
            val current = session.read() ?: throw e
            if (current.first.optString("id") != original.first.optString("id") ||
                current.first.optString("tenantId") != original.first.optString("tenantId")) throw e
            val renewed = current.second.optString("accessToken")
            try { return requestRaw(method, path, body, renewed) }
            catch (retried: TaskHttpException) {
                if (retried.status == 401) {
                    session.clear()
                    onSessionRejected()
                }
                throw retried
            }
        }
    }

    private fun requestRaw(method: String, path: String, body: JSONObject?, token: String?): JSONObject {
        val startedAt = HttpRequestLogger.start(method, path)
        var status: Int? = null
        var connection: HttpURLConnection? = null
        try {
            connection = URL(BASE + path).openConnection() as HttpURLConnection
            connection.requestMethod = method
            connection.connectTimeout = 30000
            connection.readTimeout = if (path == "/salete/chat/messages") 135000 else 30000
            connection.setRequestProperty("Accept", "application/json")
            if (token != null) connection.setRequestProperty("Authorization", "Bearer $token")
            if (body != null || method == "POST" || method == "PATCH") {
                connection.setRequestProperty("Content-Type", "application/json")
                connection.doOutput = true
                connection.outputStream.use { it.write((body ?: JSONObject()).toString().toByteArray(Charsets.UTF_8)) }
            }
            status = connection.responseCode
            HttpRequestLogger.response(method, path, status, startedAt)
            val content = (if (status in 200..299) connection.inputStream else connection.errorStream)
                ?.bufferedReader()?.use { it.readText() }.orEmpty()
            val json = runCatching { JSONObject(content) }.getOrElse { JSONObject() }
            if (status !in 200..299) throw TaskHttpException(status, json.optString("message", "Erro HTTP $status"))
            return json
        } catch (e: Exception) {
            if (status == null) HttpRequestLogger.failure(method, path, startedAt, e)
            throw e
        } finally { connection?.disconnect() }
    }

    private fun enc(value: String) = URLEncoder.encode(value, "UTF-8")
}
