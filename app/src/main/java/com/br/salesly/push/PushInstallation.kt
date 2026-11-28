package com.br.salesly.push

import android.content.Context
import android.os.Handler
import android.os.Looper

internal object PushInstallation {
    private const val PREFS = "push_registration"
    private const val KEY_ID = "installation_id"
    private val mainHandler = Handler(Looper.getMainLooper())
    var listener: ((String) -> Unit)? = null

    fun current(context: Context): String? =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_ID, null)

    fun update(context: Context, installationId: String) {
        if (installationId.isBlank()) return
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_ID, installationId).apply()
        mainHandler.post { listener?.invoke(installationId) }
    }
}
