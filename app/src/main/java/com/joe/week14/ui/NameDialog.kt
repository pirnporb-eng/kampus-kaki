package com.joe.week14.ui

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier

const val MAX_NAME_LENGTH = 30

/** Changes the name in "Welcome, ...". */
@Composable
fun NameDialog(name: String, onSave: (String) -> Unit, onClose: () -> Unit) {
    var text by rememberSaveable { mutableStateOf(name) }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("Your name") },
        text = { NameField(text, onChange = { text = it }) },
        confirmButton = { TextButton(onClick = { onSave(text); onClose() }) { Text("Save") } },
        dismissButton = { TextButton(onClick = onClose) { Text("Cancel") } },
    )
}

@Composable
fun NameField(name: String, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = name,
        onValueChange = { onChange(it.take(MAX_NAME_LENGTH)) },
        label = { Text("What should Kaki call you?") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
}
