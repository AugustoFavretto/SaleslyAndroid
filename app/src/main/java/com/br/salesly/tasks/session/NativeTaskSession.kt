package com.br.salesly.tasks.session

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import org.json.JSONObject
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import android.util.Base64

/** Keeps the validated WebView session encrypted with a key held by Android Keystore. */
internal class NativeTaskSession(context: Context) {
    private val prefs = context.getSharedPreferences("native_task_session", Context.MODE_PRIVATE)
    private val alias = "salesly_native_tasks_v1"
    private fun key(): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (store.getKey(alias, null) as? SecretKey)?.let { return it }
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore").apply {
            init(KeyGenParameterSpec.Builder(alias, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256).build())
        }.generateKey()
    }

    @Synchronized fun save(user: JSONObject, tokens: JSONObject) {
        val payload = JSONObject().put("user", user).put("tokens", tokens).toString().toByteArray(Charsets.UTF_8)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding").apply { init(Cipher.ENCRYPT_MODE, key()) }
        prefs.edit().putString("iv", Base64.encodeToString(cipher.iv, Base64.NO_WRAP))
            .putString("data", Base64.encodeToString(cipher.doFinal(payload), Base64.NO_WRAP)).apply()
    }

    @Synchronized fun read(): Pair<JSONObject, JSONObject>? = try {
        val iv = Base64.decode(prefs.getString("iv", null) ?: return null, Base64.NO_WRAP)
        val data = Base64.decode(prefs.getString("data", null) ?: return null, Base64.NO_WRAP)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding").apply {
            init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, iv))
        }
        val payload = JSONObject(String(cipher.doFinal(data), Charsets.UTF_8))
        Pair(payload.getJSONObject("user"), payload.getJSONObject("tokens"))
    } catch (_: Exception) { clear(); null }

    @Synchronized fun clear() { prefs.edit().clear().apply() }

    fun eligible(): Boolean = read()?.let { (user, tokens) ->
        user.optString("role") in setOf("admin_global", "master", "owner", "empresa", "gestor", "consultor", "individual") &&
            user.optString("id").isNotBlank() &&
            tokens.optString("refreshToken").isNotBlank()
    } == true

    fun userId(): String? = read()?.first?.optString("id")
}
