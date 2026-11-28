package com.br.salesly.onboarding.components

import com.br.salesly.onboarding.*
import com.br.salesly.signup.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
internal fun PhoneInput(draft: SignupDraft) {
    var field by remember { mutableStateOf(TextFieldValue(draft.phone, TextRange(draft.phone.length))) }
    LaunchedEffect(draft.phone) { if (field.text != draft.phone) field = TextFieldValue(draft.phone, TextRange(draft.phone.length)) }
    Column {
        Text("Celular (WhatsApp)", color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(value = field, onValueChange = { proposed ->
            var digits = PhoneMask.digits(proposed.text)
            var cursorDigits = PhoneMask.digits(proposed.text.take(proposed.selection.start)).length
            if (proposed.text.length < field.text.length && digits == PhoneMask.digits(field.text) && cursorDigits > 0) {
                digits = digits.removeRange(cursorDigits - 1, cursorDigits)
                cursorDigits--
            }
            val masked = PhoneMask.format(digits)
            val cursor = if (cursorDigits == 0) 0 else masked.indices.filter { masked[it].isDigit() }.getOrNull(cursorDigits - 1)?.plus(1) ?: masked.length
            field = TextFieldValue(masked, TextRange(cursor))
            draft.phone = masked; draft.save()
        }, placeholder = { Text("(11) 99999-9999") }, isError = draft.errorField == "phone", singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = Color.White, unfocusedContainerColor = Color.White))
    }
}
