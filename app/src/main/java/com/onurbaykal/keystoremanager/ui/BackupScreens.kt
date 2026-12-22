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
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.automirrored.filled.InsertDriveFile
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedCard
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics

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

    ScreenColumn(contentPadding, spacing = 16.dp) {
        FlowHeader(Icons.Filled.CloudUpload, stringResource(R.string.import_heading), stringResource(R.string.import_intro))
        StepLabel(1, stringResource(R.string.import_step_file))
        FilePickerCard(state.fileName, stringResource(R.string.import_choose_file), stringResource(R.string.import_file_types)) {
            picker.launch(arrayOf("*/*"))
        }

        if (state.bytes != null) {
            StepLabel(2, stringResource(R.string.import_step_passwords))
            PasswordField(
                label = stringResource(R.string.label_store_password),
                value = state.storePassword,
                error = null,
                onValueChange = { value -> onChange { it.copy(storePassword = value) } },
                onGenerate = null,
                hint = stringResource(R.string.import_store_password_hint),
                imeAction = if (state.separateKeyPassword) ImeAction.Next else ImeAction.Done,
            )
            SwitchRow(
                text = stringResource(R.string.import_separate_key_password),
                checked = state.separateKeyPassword,
                onCheckedChange = { checked -> onChange { it.copy(separateKeyPassword = checked) } },
            )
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

    ScreenColumn(contentPadding, spacing = 16.dp) {
        FlowHeader(Icons.Filled.Restore, stringResource(R.string.restore_heading), stringResource(R.string.restore_intro))
        StepLabel(1, stringResource(R.string.restore_step_file))
        FilePickerCard(state.fileName, stringResource(R.string.restore_choose_file), stringResource(R.string.restore_file_types)) {
            picker.launch(arrayOf("*/*"))
        }

        if (state.bytes != null) {
            StepLabel(2, stringResource(R.string.restore_step_passphrase))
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
private fun FlowHeader(icon: ImageVector, title: String, body: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
        IconBadge(icon, size = 52.dp)
        Text(title, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.semantics { heading() })
    }
    Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun StepLabel(number: Int, text: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(26.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary),
            contentAlignment = Alignment.Center,
        ) {
            Text("$number", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onPrimary)
        }
        Text(text, style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FilePickerCard(fileName: String?, label: String, hint: String, onClick: () -> Unit) {
    OutlinedCard(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.outlinedCardColors(
            containerColor = if (fileName != null) {
                MaterialTheme.colorScheme.secondaryContainer
            } else {
                MaterialTheme.colorScheme.surface
            },
        ),
    ) {
        Row(
            Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                if (fileName != null) Icons.AutoMirrored.Filled.InsertDriveFile else Icons.Filled.FolderOpen,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
            Column(Modifier.weight(1f)) {
                Text(fileName ?: label, style = MaterialTheme.typography.titleSmall)
                Text(
                    if (fileName != null) stringResource(R.string.file_change) else hint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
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
    Button(
        onClick = onClick,
        enabled = enabled && !busy,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp),
    ) {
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
