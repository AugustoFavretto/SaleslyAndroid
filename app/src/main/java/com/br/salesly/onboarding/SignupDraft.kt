package com.br.salesly.onboarding

import android.content.Context
import androidx.compose.runtime.*

class SignupDraft(context: Context) {
    private val prefs = context.getSharedPreferences("native_flow", Context.MODE_PRIVATE)
    var step by mutableIntStateOf(prefs.getInt("signup_step", 0).coerceIn(0, 4))
    var name by mutableStateOf(prefs.getString("name", "").orEmpty())
    var phone by mutableStateOf(prefs.getString("phone", "").orEmpty())
    var email by mutableStateOf(prefs.getString("email", "").orEmpty())
    var password by mutableStateOf("")
    var profile by mutableStateOf(prefs.getString("profile", "consultor").orEmpty())
    var accountCreated by mutableStateOf(prefs.getBoolean("account_created", false))
    var busy by mutableStateOf(false)
    var errorField by mutableStateOf<String?>(null)
    var errorMessage by mutableStateOf<String?>(null)

    fun save() {
        prefs.edit().putInt("signup_step", step).putString("name", name)
            .putString("phone", phone).putString("email", email).putString("profile", profile)
            .putBoolean("account_created", accountCreated).apply()
    }

    fun clear() {
        password = ""
        step = 0
        name = ""
        phone = ""
        email = ""
        profile = "consultor"
        accountCreated = false
        errorField = null
        errorMessage = null
        prefs.edit().remove("signup_step").remove("name").remove("phone")
            .remove("email").remove("profile").remove("account_created").apply()
    }
}
