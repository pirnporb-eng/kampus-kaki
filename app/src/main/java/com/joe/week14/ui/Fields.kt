package com.joe.week14.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp

/** A text box with quick choices. Tapping one fills it in, so the spelling stays the same. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SuggestField(label: String, value: String, suggestions: List<String>, onChange: (String) -> Unit) {
    Column {
        OutlinedTextField(
            value = value,
            onValueChange = onChange,
            label = { Text(label) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        val matches = suggestions.filter { it != value && it.contains(value.trim(), ignoreCase = true) }
        FlowRow(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (match in matches) {
                SuggestionChip(onClick = { onChange(match) }, label = { Text(match) })
            }
        }
    }
}

/** A text box that opens the number keyboard. */
@Composable
fun NumberField(label: String, value: String, onChange: (String) -> Unit, modifier: Modifier = Modifier) {
    OutlinedTextField(
        value = value,
        onValueChange = { onChange(it.replace(',', '.')) },
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = modifier.fillMaxWidth(),
    )
}

/**
 * A dropdown for picking one thing from a list.
 * T can be any type, such as a DeadlineType or a Grade. [textOf] says how to show it.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> Dropdown(label: String, selected: T, options: List<T>, textOf: (T) -> String, onSelect: (T) -> Unit) {
    var isOpen by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = isOpen, onExpandedChange = { isOpen = it }) {
        OutlinedTextField(
            value = textOf(selected),
            onValueChange = {},
            readOnly = true, // the user picks from the list and cannot type here
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = isOpen) },
            modifier = Modifier.menuAnchor().fillMaxWidth(),
        )
        ExposedDropdownMenu(expanded = isOpen, onDismissRequest = { isOpen = false }) {
            for (option in options) {
                DropdownMenuItem(
                    text = { Text(textOf(option)) },
                    onClick = {
                        onSelect(option)
                        isOpen = false
                    },
                    contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding,
                )
            }
        }
    }
}
