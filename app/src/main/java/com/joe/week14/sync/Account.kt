package com.joe.week14.sync

import android.app.Activity
import android.content.Context
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.gms.tasks.Task
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.coroutines.suspendCoroutine

/** Signs the student in with Google. The app never sees the password. */
class Account(private val context: Context) {

    /** False when the app was built without google-services.json. Everything except syncing still works. */
    val isAvailable: Boolean = FirebaseApp.getApps(context).isNotEmpty()

    val userId: String? get() = if (isAvailable) FirebaseAuth.getInstance().currentUser?.uid else null
    val name: String? get() = if (isAvailable) FirebaseAuth.getInstance().currentUser?.displayName else null
    val email: String? get() = if (isAvailable) FirebaseAuth.getInstance().currentUser?.email else null

    /** Shows Google's sign-in sheet. Returns null when it worked, otherwise a message for the student. */
    suspend fun signIn(activity: Activity): String? {
        // The google-services plugin makes this text from google-services.json
        val textId = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
        if (textId == 0) return "Google sign-in is not set up in this version of the app."

        return try {
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(GetSignInWithGoogleOption.Builder(context.getString(textId)).build())
                .build()
            val answer = CredentialManager.create(context).getCredential(activity, request)
            val google = GoogleIdTokenCredential.createFrom(answer.credential.data)
            waitFor(FirebaseAuth.getInstance().signInWithCredential(GoogleAuthProvider.getCredential(google.idToken, null)))
            null
        } catch (error: GetCredentialCancellationException) {
            "Sign-in was cancelled."
        } catch (error: NoCredentialException) {
            "Add a Google account in your phone's settings, then try again."
        } catch (error: GetCredentialException) {
            "Google sign-in did not work. Check your internet and try again."
        } catch (error: FirebaseNetworkException) {
            "No internet. Try again when you are online."
        } catch (error: Exception) {
            "Could not sign in. Please try again."
        }
    }

    suspend fun signOut() {
        FirebaseAuth.getInstance().signOut()
        try {
            // Lets the student choose another account next time
            CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
        } catch (error: Exception) {
            // Already signed out of the app, so this is not a problem
        }
    }

    private suspend fun <T> waitFor(task: Task<T>): T = suspendCoroutine { waiting ->
        task.addOnSuccessListener { waiting.resume(it) }.addOnFailureListener { waiting.resumeWithException(it) }
    }
}
