package com.br.salesly.signup

import com.br.salesly.HttpRequestLogger
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object TrialApi {
    private const val ORIGIN = "https://saleslybackend-production.up.railway.app"

    fun register(request: TrialRequest): TrialSession? = send("/auth/trial", JSONObject().apply {
        put("name", request.name)
        put("email", request.email)
        put("phone", request.phone)
        put("password", request.password)
        put("profile", request.profile)
    })

    fun login(email: String, password: String): TrialSession =
        send("/auth/login", JSONObject().put("email", email).put("password", password))
            ?: throw TrialFailure(null, "A autenticação não retornou uma sessão. Tente novamente.")

    private fun send(path: String, body: JSONObject): TrialSession? {
        val startedAt = HttpRequestLogger.start("POST", path)
        var status: Int? = null
        var connection: HttpURLConnection? = null
        try {
            connection = URL(ORIGIN + path).openConnection() as HttpURLConnection
            connection.requestMethod = "POST"
            connection.connectTimeout = 30000
            connection.readTimeout = 30000
            connection.setRequestProperty("Content-Type", "application/json")
            connection.doOutput = true
            connection.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            status = connection.responseCode
            HttpRequestLogger.response("POST", path, status, startedAt)
            val content = (if (status in 200..299) connection.inputStream else connection.errorStream)
                ?.bufferedReader()?.use { it.readText() }.orEmpty()
            val json = runCatching { JSONObject(content) }.getOrNull()
            if (status in 200..299) {
                val data = json?.optJSONObject("data") ?: return null
                val user = data.optJSONObject("user") ?: return null
                val tokens = data.optJSONObject("tokens") ?: return null
                if (tokens.optString("accessToken").isBlank() || tokens.optString("refreshToken").isBlank()) return null
                return TrialSession(user, tokens)
            }
            val message = json?.optString("message")?.takeIf { it.isNotBlank() }
                ?: "Não foi possível ativar seu teste. Tente novamente."
            val code = json?.optString("code").orEmpty()
            val validation = if (status == 422) json?.optJSONObject("data") else null
            val field = when {
                status == 409 && (code == "PHONE_EXISTS" || message.contains("telefone", true) || message.contains("phone", true)) -> "phone"
                status == 409 && (code == "ACCOUNT_EXISTS" || code == "EMAIL_EXISTS" || message.contains("e-mail", true) || message.contains("email", true)) -> "email"
                status == 422 -> validation?.keys()?.asSequence()?.firstOrNull { it in setOf("name", "phone", "email", "password", "profile") }
                else -> null
            }
            val fieldMessage = field?.let { validation?.optString(it)?.takeIf(String::isNotBlank) }
            throw TrialFailure(field, if (status == 503) "O cadastro está temporariamente indisponível. Tente novamente em alguns minutos." else fieldMessage ?: message)
        } catch (e: Exception) {
            if (status == null) HttpRequestLogger.failure("POST", path, startedAt, e)
            throw e
        } finally {
            connection?.disconnect()
        }
    }
}
