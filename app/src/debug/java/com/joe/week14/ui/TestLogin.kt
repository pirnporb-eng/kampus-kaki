package com.joe.week14.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.google.firebase.auth.FirebaseAuth

/**
 * The admin login for testing. This file is in "src/debug", so it is only in the test app.
 * The real app uses the empty one in "src/release". The password is never saved in the code.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TestLogin(onResult: (String?) -> Unit) {
    var email by remember { mutableStateOf("admin@example.com") }
    var password by remember { mutableStateOf("") }
    var isWaiting by remember { mutableStateOf(false) }
    val canSignIn = email.isNotBlank() && password.isNotEmpty() && !isWaiting

    fun signIn() {
        if (!canSignIn) return
        isWaiting = true
        FirebaseAuth.getInstance().signInWithEmailAndPassword(email.trim(), password)
            .addOnSuccessListener { isWaiting = false; onResult(null) }
            .addOnFailureListener { isWaiting = false; onResult("Admin sign-in did not work. Check the email, password and internet.") }
    }

    // While typing, scroll both boxes and the button above the keyboard
    val wholeForm = remember { BringIntoViewRequester() }
    var isTyping by remember { mutableStateOf(false) }
    val keyboardHeight = WindowInsets.ime.getBottom(LocalDensity.current)
    LaunchedEffect(isTyping, keyboardHeight) {
        if (isTyping) wholeForm.bringIntoView()
    }

    Column(
        modifier = Modifier.bringIntoViewRequester(wholeForm).onFocusChanged { isTyping = it.hasFocus },
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        OutlinedTextField(
            value = email,
            onValueChange = { email = it },
            label = { Text("Admin email") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("Admin password") },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { signIn() }),
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedButton(onClick = ::signIn, enabled = canSignIn, modifier = Modifier.fillMaxWidth()) {
            Text(if (isWaiting) "Signing in..." else "Sign in as admin")
        }
    }
}
