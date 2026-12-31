package de.mm20.launcher2.ui.component.preferences

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import de.mm20.launcher2.ui.R
import de.mm20.launcher2.ui.component.BottomDialog
import de.mm20.launcher2.ui.component.Button

@Composable
fun TextPreference(
    title: String,
    value: String,
    summary: String? = value,
    enabled: Boolean = true,
    onValueChanged: (String) -> Unit,
    placeholder: String? = null
) {
    var showDialog by remember { mutableStateOf(false) }
    Preference(
        title = title,
        summary = summary,
        enabled = enabled,
        onClick = { showDialog = true }
    )

    if (showDialog) {
        var textFieldValue by remember { mutableStateOf(value) }
        BottomDialog(
            title = title,
            onDismissRequest = { showDialog = false },
        ) {
            val focusRequester = remember { FocusRequester() }
            LaunchedEffect(Unit) { focusRequester.requestFocus() }
            OutlinedTextField(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .focusRequester(focusRequester),
                value = textFieldValue,
                textStyle = MaterialTheme.typography.bodyLarge,
                shape = MaterialTheme.shapes.small,
                onValueChange = { textFieldValue = it },
                placeholder = placeholder?.let { { Text(text = it) } },
            )
            Row(
                modifier = Modifier
                    .align(Alignment.End)
                    .padding(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TextButton(onClick = { showDialog = false }) {
                    Text(text = stringResource(android.R.string.cancel))
                }
                Button(onClick = {
                    onValueChanged(textFieldValue)
                    showDialog = false
                }) {
                    Text(text = stringResource(R.string.save))
                }
            }
        }
    }
}
