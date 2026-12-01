package com.onurbaykal.keystoremanager.ui

import androidx.compose.ui.res.stringResource
import com.onurbaykal.keystoremanager.R
import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.CheckCircle
import com.onurbaykal.keystoremanager.ui.theme.LocalAccentText
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Visibility
import com.onurbaykal.keystoremanager.core.KeystoreBackup
import com.onurbaykal.keystoremanager.core.PasswordGenerator
import com.onurbaykal.keystoremanager.core.SigningSnippets
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
fun DetailsScreen(
    details: KeystoreDetails,
    backup: BackupState,
    onCreateBackup: (details: KeystoreDetails, passphrase: String, includePasswords: Boolean) -> Unit,
    onPendingBackupHandled: (saved: Boolean) -> Unit,
    vault: VaultState,
    onKeepInApp: (KeystoreDetails) -> Unit,
    onKeystoreFileSaved: (KeystoreDetails) -> Unit,
    onDeleteStored: (id: String) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val keystore = details.keystore
    val info = keystore.info
    val dateFormat = remember { DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withZone(ZoneId.systemDefault()) }
    var showBackupDialog by rememberSaveable { mutableStateOf(false) }

    // Resolved here because the file-picker callbacks below aren't composable.
    val keystoreSavedMessage = stringResource(R.string.saved_keystore)
    val certificateSavedMessage = stringResource(R.string.saved_certificate)
    val backupSavedMessage = stringResource(R.string.saved_backup)
    val saveKeystore = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/octet-stream"),
    ) { uri ->
        if (uri != null && writeFile(context, uri, keystore.bytes, keystoreSavedMessage)) onKeystoreFileSaved(details)
    }
    val savePem = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/x-pem-file"),
    ) { uri -> uri?.let { writeFile(context, it, info.pem.toByteArray(), certificateSavedMessage) } }
    val saveBackup = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/octet-stream"),
    ) { uri ->
        val pending = backup.pending
        val saved = uri != null && pending != null && writeFile(context, uri, pending.bytes, backupSavedMessage)
        onPendingBackupHandled(saved)
    }

    // As soon as an encrypted backup is ready, ask where to save it.
    LaunchedEffect(backup.pending) {
        backup.pending?.let { saveBackup.launch(it.fileName) }
    }

    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    val storedId = details.storedId
    if (confirmDelete && storedId != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            icon = { Icon(Icons.Filled.Delete, contentDescription = null) },
            title = { Text(stringResource(R.string.delete_confirm_title, details.fileName)) },
            text = {
                Text(stringResource(R.string.delete_confirm_body))
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    onDeleteStored(storedId)
                }) {
                    Text(
                        stringResource(R.string.delete_named, details.fileName),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.action_cancel)) }
            },
        )
    }

    if (showBackupDialog) {
        BackupDialog(
            passwordsKnown = details.storePassword != null && details.keyPassword != null,
            onDismiss = { showBackupDialog = false },
            onConfirm = { passphrase, includePasswords ->
                showBackupDialog = false
                onCreateBackup(details, passphrase, includePasswords)
            },
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(contentPadding)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
            Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Icon(Icons.Filled.Info, contentDescription = null)
                Text(details.notice, style = MaterialTheme.typography.bodyMedium)
            }
        }

        SafetyStatus(details, dateFormat)

        // Backing up is what protects the key, so it's the one primary action.
        BusyButton(
            text = stringResource(R.string.details_create_backup),
            busy = backup.creating,
            enabled = backup.pending == null,
            onClick = { showBackupDialog = true },
            icon = Icons.Filled.Backup,
        )
        ErrorText(backup.error?.let { stringResource(R.string.details_backup_failed, it) })
        FilledTonalButton(onClick = { saveKeystore.launch(details.fileName) }, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Filled.Save, contentDescription = null)
            Spacer(Modifier.size(8.dp))
            Text(stringResource(R.string.details_save_file, details.fileName))
        }
        if (details.storedId == null) {
            OutlinedButton(
                onClick = { onKeepInApp(details) },
                enabled = !vault.saving,
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (vault.saving) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Filled.Key, contentDescription = null)
                }
                Spacer(Modifier.size(8.dp))
                Text(stringResource(R.string.details_keep_in_app))
            }
            ErrorText(vault.error?.let { stringResource(R.string.details_keep_failed, it) })
        }
        TextButton(
            onClick = { savePem.launch(KeystoreBackup.certificateFileName(details.fileName)) },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(Icons.Filled.Description, contentDescription = null)
            Spacer(Modifier.size(8.dp))
            Text(stringResource(R.string.details_export_certificate))
        }

        Section(stringResource(R.string.section_keystore)) {
            InfoRow(stringResource(R.string.label_format), keystore.format.displayName)
            InfoRow(stringResource(R.string.label_alias), keystore.alias)
            val storePasswordLabel = stringResource(R.string.label_store_password)
            val keyPasswordLabel = stringResource(R.string.label_key_password)
            val notKnown = stringResource(R.string.value_not_known)
            details.storePassword?.let { SecretRow(storePasswordLabel, it) } ?: InfoRow(storePasswordLabel, notKnown)
            details.keyPassword?.let { SecretRow(keyPasswordLabel, it) } ?: InfoRow(keyPasswordLabel, notKnown)
            details.backup?.let { record ->
                SecretRow(
                    stringResource(
                        R.string.label_backup_passphrase_of,
                        record.fileName,
                        dateFormat.format(record.createdAt),
                    ),
                    record.passphrase,
                )
            }
        }

        Section(stringResource(R.string.section_certificate)) {
            InfoRow(stringResource(R.string.label_owner), info.subject)
            InfoRow(stringResource(R.string.label_serial), info.serialNumberHex)
            InfoRow(stringResource(R.string.label_valid_from), dateFormat.format(info.notBefore))
            InfoRow(stringResource(R.string.label_valid_until), dateFormat.format(info.notAfter))
            InfoRow(stringResource(R.string.label_key), "${info.publicKeyAlgorithm} · ${info.signatureAlgorithm}")
        }

        Section(stringResource(R.string.section_fingerprints)) {
            Text(
                stringResource(R.string.fingerprints_intro),
                style = MaterialTheme.typography.bodySmall,
            )
            InfoRow("SHA-1", info.sha1, monospace = true, displayValue = groupFingerprint(info.sha1))
            InfoRow("SHA-256", info.sha256, monospace = true, displayValue = groupFingerprint(info.sha256))
            InfoRow("MD5", info.md5, monospace = true, displayValue = groupFingerprint(info.md5))
        }

        Section("keystore.properties") {
            Text(stringResource(R.string.properties_intro), style = MaterialTheme.typography.bodySmall)
            CodeBlock(
                label = "keystore.properties",
                code = SigningSnippets.keystoreProperties(
                    fileName = details.fileName,
                    alias = keystore.alias,
                    storePassword = details.storePassword ?: stringResource(R.string.placeholder_store_password),
                    keyPassword = details.keyPassword ?: stringResource(R.string.placeholder_key_password),
                ),
                sensitive = details.storePassword != null,
                maskedCode = if (details.storePassword != null) {
                    SigningSnippets.keystoreProperties(details.fileName, keystore.alias, MASK, MASK)
                } else {
                    null
                },
            )
        }

        Section("app/build.gradle.kts") {
            CodeBlock(
                stringResource(R.string.label_gradle_config),
                SigningSnippets.gradleKts(keystore.format),
                sensitive = false,
            )
            Text(
                stringResource(R.string.gradle_then_run),
                style = MaterialTheme.typography.bodySmall,
            )
        }

        Section(stringResource(R.string.section_manual_signing)) {
            CodeBlock(
                stringResource(R.string.label_jarsigner),
                SigningSnippets.jarsignerCommand(details.fileName, keystore.alias),
                sensitive = false,
            )
        }

        Section(stringResource(R.string.section_ci_secret)) {
            Text(
                stringResource(R.string.ci_secret_intro, details.fileName),
                style = MaterialTheme.typography.bodySmall,
            )
            val base64 = remember(keystore) { SigningSnippets.base64(keystore.bytes) }
            val base64Label = stringResource(R.string.label_base64)
            OutlinedButton(
                onClick = { copyToClipboard(context, base64Label, base64, sensitive = true) },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Filled.ContentCopy, contentDescription = null)
                Spacer(Modifier.size(8.dp))
                Text(stringResource(R.string.copy_base64, base64.length))
            }
        }

        if (storedId != null) {
            OutlinedButton(
                onClick = { confirmDelete = true },
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Filled.Delete, contentDescription = null)
                Spacer(Modifier.size(8.dp))
                Text(stringResource(R.string.details_delete))
            }
        }
    }
}

/** Whether this keystore exists anywhere outside the app: the thing that protects against losing it. */
@Composable
private fun SafetyStatus(details: KeystoreDetails, dateFormat: DateTimeFormatter) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val backup = details.backup
            StatusLine(
                done = backup != null,
                text = if (backup != null) {
                    stringResource(R.string.status_backed_up, dateFormat.format(backup.createdAt), backup.fileName)
                } else {
                    stringResource(R.string.status_not_backed_up)
                },
            )
            val fileSavedAt = details.fileSavedAt
            StatusLine(
                done = fileSavedAt != null,
                text = if (fileSavedAt != null) {
                    stringResource(R.string.status_file_saved, dateFormat.format(fileSavedAt))
                } else {
                    stringResource(R.string.status_file_not_saved)
                },
            )
        }
    }
}

@Composable
internal fun StatusLine(done: Boolean, text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.semantics(mergeDescendants = true) {},
    ) {
        Icon(
            if (done) Icons.Filled.CheckCircle else Icons.Filled.Warning,
            contentDescription = stringResource(if (done) R.string.status_done else R.string.status_warning),
            tint = if (done) LocalAccentText.current else MaterialTheme.colorScheme.error,
            modifier = Modifier.size(20.dp),
        )
        Text(text, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
internal fun BackupDialog(
    passwordsKnown: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (passphrase: String, includePasswords: Boolean) -> Unit,
) {
    var passphrase by rememberSaveable { mutableStateOf("") }
    var confirmation by rememberSaveable { mutableStateOf("") }
    var includePasswords by rememberSaveable { mutableStateOf(passwordsKnown) }

    val tooShort = passphrase.length < KeystoreBackup.MIN_PASSPHRASE_LENGTH
    val mismatch = confirmation.isNotEmpty() && confirmation != passphrase

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Filled.Backup, contentDescription = null) },
        title = { Text(stringResource(R.string.backup_dialog_title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    stringResource(R.string.backup_dialog_body),
                    style = MaterialTheme.typography.bodyMedium,
                )
                PasswordField(
                    label = stringResource(R.string.label_backup_passphrase),
                    value = passphrase,
                    error = null,
                    onValueChange = { passphrase = it },
                    onGenerate = { passphrase = String(PasswordGenerator.generate(32)) },
                    hint = stringResource(R.string.backup_passphrase_hint, KeystoreBackup.MIN_PASSPHRASE_LENGTH),
                )
                PasswordField(
                    label = stringResource(R.string.backup_repeat_passphrase),
                    value = confirmation,
                    error = if (mismatch) stringResource(R.string.backup_passphrase_mismatch) else null,
                    onValueChange = { confirmation = it },
                    onGenerate = null,
                    hint = "",
                    imeAction = ImeAction.Done,
                )
                if (passwordsKnown) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = includePasswords, onCheckedChange = { includePasswords = it })
                        Text(
                            stringResource(R.string.backup_include_passwords),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
                Text(
                    stringResource(R.string.backup_openssl, KeystoreBackup.OPENSSL_DECRYPT_COMMAND),
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(passphrase, includePasswords) },
                enabled = !tooShort && confirmation == passphrase,
            ) { Text(stringResource(R.string.backup_create)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                color = LocalAccentText.current,
                modifier = Modifier.semantics { heading() },
            )
            content()
        }
    }
}

@Composable
private fun InfoRow(
    label: String,
    value: String,
    monospace: Boolean = false,
    sensitive: Boolean = false,
    /** Shown instead of [value]; the copy button still copies [value]. */
    displayValue: String = value,
) {
    val context = LocalContext.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        // Read label and value as one item with a screen reader.
        Column(Modifier.weight(1f).semantics(mergeDescendants = true) {}) {
            Text(label, style = MaterialTheme.typography.labelMedium)
            SelectionContainer {
                Text(
                    displayValue,
                    style = MaterialTheme.typography.bodyMedium,
                    fontFamily = if (monospace) FontFamily.Monospace else null,
                )
            }
        }
        IconButton(onClick = { copyToClipboard(context, label, value, sensitive) }) {
            Icon(Icons.Filled.ContentCopy, contentDescription = stringResource(R.string.copy_named, label))
        }
    }
}

/**
 * A secret such as a password: hidden until the user reveals it, so it can't be read over their
 * shoulder (FLAG_SECURE only stops screenshots). Copy always copies the real value.
 */
@Composable
private fun SecretRow(label: String, value: String) {
    val context = LocalContext.current
    var revealed by rememberSaveable(label) { mutableStateOf(false) }
    val hiddenDescription = stringResource(R.string.secret_hidden, label)
    Row(verticalAlignment = Alignment.CenterVertically) {
        // Read label and value as one item with a screen reader.
        Column(Modifier.weight(1f).semantics(mergeDescendants = true) {}) {
            Text(label, style = MaterialTheme.typography.labelMedium)
            if (revealed) {
                SelectionContainer { Text(value, style = MaterialTheme.typography.bodyMedium) }
            } else {
                Text(
                    MASK,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.semantics { contentDescription = hiddenDescription },
                )
            }
        }
        RevealButton(label, revealed) { revealed = !revealed }
        IconButton(onClick = { copyToClipboard(context, label, value, sensitive = true) }) {
            Icon(Icons.Filled.ContentCopy, contentDescription = stringResource(R.string.copy_named, label))
        }
    }
}

@Composable
private fun RevealButton(label: String, revealed: Boolean, onToggle: () -> Unit) {
    IconButton(onClick = onToggle) {
        Icon(
            if (revealed) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
            contentDescription = stringResource(if (revealed) R.string.hide_named else R.string.show_named, label),
        )
    }
}

/** A fixed-length mask, so the dots don't give away a secret's length. */
private const val MASK = "••••••••••••"

/** @param maskedCode shown instead of [code] until revealed; copy always copies [code]. */
@Composable
private fun CodeBlock(label: String, code: String, sensitive: Boolean, maskedCode: String? = null) {
    val context = LocalContext.current
    var revealed by rememberSaveable(label) { mutableStateOf(false) }
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
        Row {
            Text(
                if (maskedCode != null && !revealed) maskedCode else code,
                fontFamily = FontFamily.Monospace,
                style = MaterialTheme.typography.bodySmall,
                softWrap = false,
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState())
                    .padding(12.dp),
            )
            Column {
                IconButton(onClick = { copyToClipboard(context, label, code, sensitive) }) {
                    Icon(Icons.Filled.ContentCopy, contentDescription = stringResource(R.string.copy_named, label))
                }
                if (maskedCode != null) RevealButton(label, revealed) { revealed = !revealed }
            }
        }
    }
}

/** Breaks a colon-separated fingerprint into lines of 8 bytes so it never wraps mid-byte. */
private fun groupFingerprint(fingerprint: String): String =
    fingerprint.split(":").chunked(8).joinToString("\n") { it.joinToString(":") }

/** @return whether the file was written. */
private fun writeFile(context: Context, uri: Uri, bytes: ByteArray, message: String): Boolean {
    val result = runCatching {
        context.contentResolver.openOutputStream(uri, "wt")?.use { it.write(bytes) }
            ?: error(context.getString(R.string.could_not_open_file))
    }
    val text = result.fold({ message }, { context.getString(R.string.save_failed, it.message.orEmpty()) })
    Toast.makeText(context, text, Toast.LENGTH_LONG).show()
    return result.isSuccess
}
