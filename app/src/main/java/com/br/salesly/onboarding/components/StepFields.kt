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
        1 -> SignupInput("Seu e-mail", "voce@exemplo.com", draft.email, { draft.email = it; draft.save() }, KeyboardType.Email, draft.errorField == "email")
        2 -> PhoneInput(draft)
        3 -> {
            ProfileChoice("consultor", "Só para mim", "Meus próprios clientes e tarefas · Plano Consultor", draft)
            Spacer(Modifier.height(12.dp))
            ProfileChoice("empresa", "Para gerenciar um time", "Vendedores e tarefas da equipe · Plano Empresa", draft)
        }
        else -> SignupInput("Sua senha", "Senha", draft.password, { draft.password = it }, KeyboardType.Password, draft.errorField == "password", true)
    }
}
