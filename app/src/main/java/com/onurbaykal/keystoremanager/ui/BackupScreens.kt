package com.onurbaykal.keystoremanager.ui

import androidx.compose.ui.res.stringResource
import com.onurbaykal.keystoremanager.R
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp

@Composable
fun ImportScreen(
    state: ImportState,
    onFileChosen: (Uri) -> Unit,
    onChange: ((ImportState) -> ImportState) -> Unit,
    onVerify: () -> Unit,
    contentPadding: PaddingValues,
) {
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let(onFileChosen)
    }

    FlowColumn(contentPadding) {
        Text(
            stringResource(R.string.import_intro),
            style = MaterialTheme.typography.bodyMedium,
        )
        FilePickerButton(state.fileName, stringResource(R.string.import_choose_file)) { picker.launch(arrayOf("*/*")) }

        if (state.bytes != null) {
            PasswordField(
                label = stringResource(R.string.label_store_password),
                value = state.storePassword,
                error = null,
                onValueChange = { value -> onChange { it.copy(storePassword = value) } },
                onGenerate = null,
                hint = stringResource(R.string.import_store_password_hint),
                imeAction = if (state.separateKeyPassword) ImeAction.Next else ImeAction.Done,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    checked = state.separateKeyPassword,
                    onCheckedChange = { checked -> onChange { it.copy(separateKeyPassword = checked) } },
                )
                Text(stringResource(R.string.import_separate_key_password))
            }
            if (state.separateKeyPassword) {
                PasswordField(
                    label = stringResource(R.string.label_key_password),
                    value = state.keyPassword,
                    error = null,
                    onValueChange = { value -> onChange { it.copy(keyPassword = value) } },
                    onGenerate = null,
                    hint = stringResource(R.string.import_key_password_hint),
                    imeAction = ImeAction.Done,
                )
            }
        }

        ErrorText(state.error)
        BusyButton(
            text = stringResource(R.string.import_verify),
            busy = state.busy,
            enabled = state.bytes != null && state.storePassword.isNotEmpty(),
            onClick = onVerify,
        )
    }
}

@Composable
fun RestoreScreen(
    state: RestoreState,
    onFileChosen: (Uri) -> Unit,
    onChange: ((RestoreState) -> RestoreState) -> Unit,
    onRestore: () -> Unit,
    contentPadding: PaddingValues,
) {
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let(onFileChosen)
    }

    FlowColumn(contentPadding) {
        Text(
            stringResource(R.string.restore_intro),
            style = MaterialTheme.typography.bodyMedium,
        )
        FilePickerButton(state.fileName, stringResource(R.string.restore_choose_file)) { picker.launch(arrayOf("*/*")) }

        if (state.bytes != null) {
            PasswordField(
                label = stringResource(R.string.label_backup_passphrase),
                value = state.passphrase,
                error = null,
                onValueChange = { value -> onChange { it.copy(passphrase = value) } },
                onGenerate = null,
                hint = stringResource(R.string.restore_passphrase_hint),
                imeAction = ImeAction.Done,
            )
        }

        ErrorText(state.error)
        BusyButton(
            text = stringResource(R.string.restore_action),
            busy = state.busy,
            enabled = state.bytes != null && state.passphrase.isNotEmpty(),
            onClick = onRestore,
        )
    }
}

@Composable
private fun FlowColumn(contentPadding: PaddingValues, content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            // contentPadding already includes the keyboard (Scaffold uses safeDrawing insets).
            .padding(contentPadding)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        content()
    }
}

@Composable
private fun FilePickerButton(fileName: String?, label: String, onClick: () -> Unit) {
    OutlinedButton(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Icon(Icons.Filled.FolderOpen, contentDescription = null)
        Spacer(Modifier.size(8.dp))
        Text(fileName ?: label)
    }
}

@Composable
internal fun ErrorText(error: String?) {
    if (error != null) {
        Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
internal fun BusyButton(
    text: String,
    busy: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    icon: ImageVector? = null,
) {
    Button(onClick = onClick, enabled = enabled && !busy, modifier = Modifier.fillMaxWidth()) {
        if (busy) {
            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
            Spacer(Modifier.size(8.dp))
        } else if (icon != null) {
            Icon(icon, contentDescription = null)
            Spacer(Modifier.size(8.dp))
        }
        Text(text)
    }
}
