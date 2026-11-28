package com.br.salesly.onboarding.components

import com.br.salesly.onboarding.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp

@Composable
internal fun StepFields(step: Int, draft: SignupDraft) {
    when (step) {
        0 -> SignupInput("Nome", "Seu nome", draft.name, { draft.name = it; draft.save() }, KeyboardType.Text, draft.errorField == "name")
        1 -> PhoneInput(draft)
        2 -> SignupInput("E-mail", "voce@exemplo.com", draft.email, { draft.email = it; draft.save() }, KeyboardType.Email, draft.errorField == "email")
        3 -> SignupInput("Senha", "Pelo menos 8 caracteres", draft.password, { draft.password = it }, KeyboardType.Password, draft.errorField == "password", true)
        else -> {
            ProfileChoice("consultor", "Só eu", "Minhas conversas e tarefas", draft)
            Spacer(Modifier.height(12.dp))
            ProfileChoice("empresa", "Minha equipe", "Vendedores e acompanhamento do time", draft)
        }
    }
}
