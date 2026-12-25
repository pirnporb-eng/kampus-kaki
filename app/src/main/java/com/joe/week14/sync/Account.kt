package com.joe.week14.sync

import android.content.Context
import androidx.activity.ComponentActivity
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.GetCredentialResponse
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import androidx.lifecycle.Lifecycle
import com.google.android.gms.tasks.Task
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.AuthResult
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.selects.select
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

private const val TOO_SLOW = "Signing in took too long. Check your internet, then try again."

/**
 * Signs the student in. The app never sees the Google password.
 * [onLateSignIn] is called when a sign-in still succeeds after the app stopped waiting for it.
 */
class Account(private val context: Context, private val onLateSignIn: () -> Unit) {

    /** False when the app was built without google-services.json. Everything except syncing still works. */
    val isAvailable: Boolean = FirebaseApp.getApps(context).isNotEmpty()

    val userId: String? get() = if (isAvailable) FirebaseAuth.getInstance().currentUser?.uid else null
    val name: String? get() = if (isAvailable) FirebaseAuth.getInstance().currentUser?.displayName else null
    val email: String? get() = if (isAvailable) FirebaseAuth.getInstance().currentUser?.email else null

    /** Shows Google's sign-in sheet. Returns null when it worked, otherwise a message for the student. */
    suspend fun signInWithGoogle(activity: ComponentActivity): String? {
        // The google-services plugin makes this text from google-services.json
        val textId = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
        if (textId == 0) return "Google sign-in is not set up in this version of the app."

        return try {
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(GetSignInWithGoogleOption.Builder(context.getString(textId)).build())
                .build()
            val answer = askGoogle(activity, request) ?: return TOO_SLOW
            val google = GoogleIdTokenCredential.createFrom(answer.credential.data)
            finishSignIn { FirebaseAuth.getInstance().signInWithCredential(GoogleAuthProvider.getCredential(google.idToken, null)) }
        } catch (error: CancellationException) {
            throw error // the student pressed Cancel in the app
        } catch (error: GetCredentialCancellationException) {
            "Sign-in was cancelled. You can try again."
        } catch (error: NoCredentialException) {
            "Add a Google account in your phone's settings, then try again."
        } catch (error: GetCredentialException) {
            "Google sign-in did not work. Check your internet and try again."
        } catch (error: Exception) {
            "Could not sign in. Check your internet, then try again."
        }
    }

    /** The last step: Firebase checks the account. Returns null when it worked, otherwise a message. */
    suspend fun finishSignIn(start: () -> Task<AuthResult>): String? = try {
        if (withTimeoutOrNull(FIREBASE_WAIT_MS) { waitFor(start()) } == null) TOO_SLOW else null
    } catch (error: CancellationException) {
        throw error
    } catch (error: FirebaseNetworkException) {
        "The internet stopped working. Check it, then try again."
    } catch (error: FirebaseAuthException) {
        "This account was not accepted. Check it, then try again."
    } catch (error: Exception) {
        "Could not sign in. Check your internet, then try again."
    }

    suspend fun signOut() {
        FirebaseAuth.getInstance().signOut()
        try {
            // Lets the student choose another account next time
            CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            // Already signed out of the app, so this is not a problem
        }
    }

    /** Waits for the student to choose a Google account. Returns null when Google's sheet does not show up. */
    private suspend fun askGoogle(activity: ComponentActivity, request: GetCredentialRequest): GetCredentialResponse? =
        coroutineScope {
            val answer = async { CredentialManager.create(context).getCredential(activity, request) }
            val stuck = async { waitUntilStuck(activity) }
            // Whichever is first. Then stop the other one.
            val first = select<GetCredentialResponse?> {
                answer.onAwait { it }
                stuck.onAwait { null }
            }
            coroutineContext.cancelChildren()
            first
        }

    /**
     * The student may take as long as they like in Google's sheet. That sheet covers our app, so our app
     * is not "resumed" then. If it stays resumed, there is no sheet and we are waiting for nothing.
     */
    private suspend fun waitUntilStuck(activity: ComponentActivity) {
        var waited = 0L
        while (waited < SHEET_WAIT_MS) {
            delay(500)
            waited = if (activity.lifecycle.currentState == Lifecycle.State.RESUMED) waited + 500 else 0
        }
    }

    private suspend fun <T> waitFor(task: Task<T>): T = suspendCancellableCoroutine { waiting ->
        task.addOnSuccessListener { if (waiting.isActive) waiting.resume(it) else onLateSignIn() }
            .addOnFailureListener { if (waiting.isActive) waiting.resumeWithException(it) }
    }

    private companion object {
        const val SHEET_WAIT_MS = 10_000L
        const val FIREBASE_WAIT_MS = 15_000L
    }
}
