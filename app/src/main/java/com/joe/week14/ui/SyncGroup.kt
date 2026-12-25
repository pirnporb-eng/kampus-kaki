package com.joe.week14.ui

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import com.google.android.gms.tasks.Task
import com.google.firebase.auth.AuthResult
import com.joe.week14.sync.SyncStatus

/** The "Online sync" part of Settings. */
@Composable
fun SyncGroup(
    canSync: Boolean,
    hasAccountData: Boolean, // the data on this phone belongs to an account
    email: String?,
    status: SyncStatus,
    message: String?,
    isSigningIn: Boolean,
    onSignIn: () -> Unit,
    onCancelSignIn: () -> Unit,
    onTestSignIn: (() -> Task<AuthResult>) -> Unit,
    onSignOut: () -> Unit,
    onErase: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    var isAskingToErase by rememberSaveable { mutableStateOf(false) }
    if (!canSync) {
        Text("Online sync is not set up yet. Your data is saved on this phone.", color = colors.onSurfaceVariant)
        return
    }

    if (status == SyncStatus.SIGNED_OUT) {
        Text(
            if (hasAccountData) {
                "You are signed out. The data you see belongs to the account you used last. Another account starts with its own."
            } else {
                "Keep a private copy online and use it on your other phones. The data on this phone moves into the " +
                    "account you sign in with. The app still works without internet."
            },
            color = colors.onSurfaceVariant,
        )
        GoogleButton(isSigningIn, message, onSignIn, onCancelSignIn)
        TestLogin(isSigningIn, onTestSignIn) // empty in the real app
        return
    }

    Text(email ?: "Signed in", fontWeight = FontWeight.Bold)
    val isError = status == SyncStatus.FAILED || status == SyncStatus.APP_TOO_OLD
    Text(statusText(status), color = if (isError) colors.error else colors.onSurfaceVariant)
    OutlinedButton(onClick = onSignOut, modifier = Modifier.fillMaxWidth()) { Text("Sign out") }
    Text(
        "Signing out takes you to the welcome page and stops this account's reminders on this phone. Sign in again to get everything back.",
        color = colors.onSurfaceVariant,
    )

    // Only when everything is synced, so that nothing from another phone can come back after erasing
    TextButton(onClick = { isAskingToErase = true }, enabled = status == SyncStatus.SYNCED) {
        Text("Erase this account's data", color = if (status == SyncStatus.SYNCED) colors.error else colors.onSurfaceVariant)
    }
    if (isAskingToErase) {
        AlertDialog(
            onDismissRequest = { isAskingToErase = false },
            title = { Text("Erase everything in this account?") },
            text = {
                Text(
                    "All deadlines, classes, marks and settings of ${email ?: "this account"} will be erased, online and " +
                        "on every phone that uses it. This cannot be undone. Other accounts are not touched."
                )
            },
            confirmButton = { TextButton(onClick = { isAskingToErase = false; onErase() }) { Text("Erase") } },
            dismissButton = { TextButton(onClick = { isAskingToErase = false }) { Text("Keep it") } },
        )
    }
}

fun statusText(status: SyncStatus): String = when (status) {
    SyncStatus.SIGNED_OUT -> ""
    SyncStatus.SYNCING -> "Syncing..."
    SyncStatus.SYNCED -> "Everything is saved online."
    SyncStatus.NO_INTERNET -> "No internet. Your changes are safe on this phone and will sync later."
    SyncStatus.APP_TOO_OLD -> "Update Kampus Kaki on this phone to keep syncing. Your changes are safe on this phone."
    SyncStatus.FAILED -> "Could not sync. Your changes are safe on this phone. The app tries again when you open it."
}
