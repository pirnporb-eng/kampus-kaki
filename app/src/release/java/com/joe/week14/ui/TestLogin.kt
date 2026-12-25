package com.joe.week14.ui

import androidx.compose.runtime.Composable
import com.google.android.gms.tasks.Task
import com.google.firebase.auth.AuthResult

/** The real app has no admin login. The one for testing is in "src/debug". */
@Composable
@Suppress("UNUSED_PARAMETER")
fun TestLogin(isSigningIn: Boolean, onSignIn: (() -> Task<AuthResult>) -> Unit) = Unit
