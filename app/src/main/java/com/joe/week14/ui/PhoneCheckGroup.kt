package com.joe.week14.ui

import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import com.joe.week14.reminders.FixPage
import com.joe.week14.reminders.PhoneProblem

/** The "Will reminders ring?" part of Settings: each problem has a button to the right phone page. */
@Composable
fun PhoneCheckGroup(problems: List<PhoneProblem>, lastRing: String?, onFix: (FixPage) -> Unit) {
    val colors = MaterialTheme.colorScheme
    if (problems.isEmpty()) {
        Text("Yes. Nothing on this phone is blocking them.", fontWeight = FontWeight.Bold)
    }
    for (problem in problems) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(problem.text, Modifier.weight(1f))
            TextButton(onClick = { onFix(problem.fixPage) }) { Text("Fix") }
        }
    }
    if (lastRing != null) Text(lastRing, color = colors.onSurfaceVariant)
    Text(
        "Watch: reminders come through the watch's own phone app, such as Huawei Health. Turn on Kampus Kaki in " +
            "its Notifications list.",
        color = colors.onSurfaceVariant,
    )
}
