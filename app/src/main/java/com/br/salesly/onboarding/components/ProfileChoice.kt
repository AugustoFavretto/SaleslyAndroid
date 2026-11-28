package com.br.salesly.onboarding.components

import com.br.salesly.onboarding.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
internal fun ProfileChoice(value: String, title: String, detail: String, draft: SignupDraft) {
    val selected = draft.profile == value
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color.White).border(if (selected) 2.dp else 1.dp, if (selected) Green else Line, RoundedCornerShape(18.dp)).clickable { draft.profile = value; draft.save() }.padding(15.dp).heightIn(min = 50.dp).semantics { contentDescription = "$title, $detail, ${if (selected) "selecionado" else "não selecionado"}" }, verticalAlignment = Alignment.CenterVertically) {
        Text(if (value == "consultor") "◉" else "◎", color = Green, fontSize = 26.sp)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) { Text(title, color = Ink, fontWeight = FontWeight.Bold); Text(detail, color = Muted, fontSize = 13.sp) }
        Text(if (selected) "●" else "○", color = if (selected) Green else Line, fontSize = 22.sp)
    }
}
