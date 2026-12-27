package com.joe.week14.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.joe.week14.logic.NewVersion
import com.joe.week14.logic.sizeText
import com.joe.week14.update.UpdateStep
import com.joe.week14.update.Updater

/** On the home screen, when there is a new version. */
@Composable
fun UpdateCard(updater: Updater) {
    val version = updater.newVersion ?: return
    Card(
        modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            UpdateDetails(updater, version, onLater = updater::hide)
        }
    }
}

/** In Settings: the version of the app, and a button to look for a newer one. */
@Composable
fun UpdateGroup(updater: Updater) {
    Text("Kampus Kaki ${updater.installedVersion}")
    val version = updater.newVersion
    if (version != null) {
        UpdateDetails(updater, version, onLater = null)
    } else {
        updater.message?.let { Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        OutlinedButton(onClick = updater::checkNow, enabled = !updater.isChecking, modifier = Modifier.fillMaxWidth()) {
            Text(if (updater.isChecking) "Checking..." else "Check for updates")
        }
    }
}

@Composable
private fun UpdateDetails(updater: Updater, version: NewVersion, onLater: (() -> Unit)?) {
    Text("Version ${version.name} is ready", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
    when (updater.step) {
        UpdateStep.WAITING -> {
            WhatsNew(version.whatsNew)
            if (updater.needsPermission()) {
                Text("The first time, Android asks you to allow installs from Kampus Kaki.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            updater.message?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = updater::update) { Text("Update (${sizeText(version.size)})") }
                if (onLater != null) TextButton(onClick = onLater) { Text("Later") }
            }
        }
        UpdateStep.DOWNLOADING -> {
            Text("Downloading, ${(updater.progress * 100).toInt()}%")
            LinearProgressIndicator(progress = { updater.progress }, modifier = Modifier.fillMaxWidth())
            TextButton(onClick = updater::cancel) { Text("Cancel") }
        }
        UpdateStep.INSTALLING -> {
            Text("Installing. The app closes when it is done. Open it again after that.")
            LinearProgressIndicator(Modifier.fillMaxWidth())
            TextButton(onClick = updater::cancel) { Text("Cancel") }
        }
    }
}

/** The changes of the new version, with a dot before each one. */
@Composable
private fun WhatsNew(changes: List<String>) {
    if (changes.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text("What's new", fontWeight = FontWeight.Bold)
        for (change in changes) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("•")
                Text(change)
            }
        }
    }
}
