package com.br.salesly.tasks.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.br.salesly.tasks.domain.TaskItem

@Composable
internal fun FollowUpBadge(task: TaskItem, modifier: Modifier = Modifier) {
    if (!task.isFollowUpTask) return
    val step = task.followUpStepNumber
    Surface(modifier = modifier.semantics {
        contentDescription = if (step == null) "Follow-up" else "Follow-up, etapa $step"
    }, shape = RoundedCornerShape(7.dp), color = MaterialTheme.colorScheme.primaryContainer) {
        Row(Modifier.padding(start = 8.dp, end = if (step == null) 8.dp else 3.dp, top = 3.dp, bottom = 3.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("FOLLOW-UP", color = MaterialTheme.colorScheme.onPrimaryContainer, fontSize = 10.sp,
                fontWeight = FontWeight.Bold, letterSpacing = 0.3.sp, maxLines = 1)
            if (step != null) Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primary) {
                Box(Modifier.size(20.dp), contentAlignment = Alignment.Center) {
                    Text(step.toString(), color = MaterialTheme.colorScheme.onPrimary, fontSize = 10.sp,
                        fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }
        }
    }
}
