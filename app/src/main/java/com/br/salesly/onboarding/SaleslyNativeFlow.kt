package com.br.salesly.onboarding

import com.br.salesly.signup.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier

import com.br.salesly.onboarding.components.*

@Composable
fun SaleslyNativeFlow(draft: SignupDraft, signup: Boolean, onWeb: () -> Unit, onStartSignup: () -> Unit, onExitSignup: () -> Unit, onLogin: () -> Unit, onSuccess: (TrialSession) -> Unit) {
    MaterialTheme(colorScheme = lightColorScheme(primary = Green, surface = Canvas, onSurface = Ink)) {
        Surface(Modifier.fillMaxSize(), color = Canvas) {
            if (signup) SignupScreen(draft, onExitSignup, onLogin, onSuccess) else OnboardingScreen(onWeb, onStartSignup)
        }
    }
}
