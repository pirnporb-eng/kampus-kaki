package com.joe.week14.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.google.android.gms.tasks.Task
import com.google.firebase.auth.AuthResult
import com.joe.week14.logic.Mood
import com.joe.week14.sync.SyncStatus
import kotlinx.coroutines.delay

/** The first page of the app, and the page after signing out. */
@Composable
fun WelcomePage(
    message: String?, // what went wrong with signing in
    isSigningIn: Boolean,
    onSignIn: () -> Unit,
    onCancelSignIn: () -> Unit,
    onTestSignIn: (() -> Task<AuthResult>) -> Unit,
    onUseWithoutAccount: () -> Unit,
) = CenteredPage {
    KakiCircle(200.dp)
    Text(
        "Welcome to\nKampus Kaki",
        style = MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center,
    )
    Text(
        "Deadlines, classes, buses and marks in one place. Each account has its own data, saved online and on this phone.",
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
    )
    GoogleButton(isSigningIn, message, onSignIn, onCancelSignIn)
    TextButton(onClick = onUseWithoutAccount) { Text("Use without an account") }
    TestLogin(isSigningIn, onTestSignIn) // empty in the real app
}

/** The sign-in button. While signing in, it changes into a moving bar with a Cancel button. */
@Composable
fun GoogleButton(isSigningIn: Boolean, message: String?, onSignIn: () -> Unit, onCancel: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (isSigningIn) {
            Text("Signing in...", fontWeight = FontWeight.Bold)
            LinearProgressIndicator(Modifier.fillMaxWidth())
            OutlinedButton(onClick = onCancel, modifier = Modifier.fillMaxWidth()) { Text("Cancel") }
        } else {
            if (message != null) {
                Text(
                    message,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center,
                )
            }
            Button(onClick = onSignIn, modifier = Modifier.fillMaxWidth()) { Text("Sign in with Google") }
        }
    }
}

/** Shows after signing in, while the account's data comes from the internet. */
@Composable
fun LoadingPage(
    email: String?,
    status: SyncStatus,
    hasPhoneData: Boolean, // the account was used on this phone before
    onTryAgain: () -> Unit,
    onUsePhoneData: () -> Unit,
    onBackToWelcome: () -> Unit,
) = CenteredPage {
    // Starts counting again when the status changes, for example after "Try again"
    var isSlow by remember(status) { mutableStateOf(false) }
    LaunchedEffect(status) {
        delay(SLOW_AFTER_MS)
        isSlow = true
    }

    val isProblem = status.isProblem
    KakiCircle(200.dp, mood = if (isProblem) Mood.PANIC else Mood.PARTY)
    Text(
        when {
            status == SyncStatus.NO_INTERNET -> "No internet"
            status == SyncStatus.APP_TOO_OLD -> "Update Kampus Kaki"
            isProblem -> "Could not load your data"
            else -> "Loading your data..."
        },
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }, // read aloud when it changes
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center,
    )
    if (!isProblem) LinearProgressIndicator(Modifier.width(200.dp))
    Text(
        when {
            status == SyncStatus.NO_INTERNET ->
                "Nothing is lost. The app continues by itself when the internet is back."
            status == SyncStatus.APP_TOO_OLD ->
                "This account was used with a newer version of the app. Update the app on this phone to load it."
            isProblem -> "Nothing is lost. Please try again."
            isSlow -> "This is taking longer than usual. Your internet may be slow."
            else -> email.orEmpty()
        },
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
    )

    SmoothAppear(visible = isProblem || isSlow) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { isSlow = false; onTryAgain() }, modifier = Modifier.fillMaxWidth()) { Text("Try again") }
            if (hasPhoneData) {
                OutlinedButton(onClick = onUsePhoneData, modifier = Modifier.fillMaxWidth()) {
                    Text("Use the data on this phone")
                }
            }
            TextButton(onClick = onBackToWelcome) { Text("Back to the welcome page") }
        }
    }
}

/** After this long, the loading page offers a way out. */
private const val SLOW_AFTER_MS = 6_000L

@Composable
private fun CenteredPage(content: @Composable () -> Unit) {
    Scaffold { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding() // makes room for the keyboard
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterVertically),
        ) { content() }
    }
}
