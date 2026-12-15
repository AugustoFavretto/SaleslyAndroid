package com.br.salesly.onboarding.components

import com.br.salesly.onboarding.*
import com.br.salesly.R
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp

@Composable
internal fun Wordmark(width: Int = 130) {
    Image(painterResource(R.drawable.salesly_logo), "Salesly", Modifier.width(width.dp).height((width * 101 / 460).dp), colorFilter = ColorFilter.tint(Ink))
}
