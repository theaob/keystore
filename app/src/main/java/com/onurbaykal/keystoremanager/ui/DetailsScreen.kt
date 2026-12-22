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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import javax.security.auth.x500.X500Principal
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
    tab: DetailsTab,
    onTabSelected: (DetailsTab) -> Unit,
    contentPadding: PaddingValues,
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

    ScreenColumn(contentPadding) {
        DetailsHeader(details, dateFormat)

        // Backing up is what protects the key, so it's the one primary action.
        BusyButton(
            text = stringResource(R.string.details_create_backup),
            busy = backup.creating,
            enabled = backup.pending == null,
            onClick = { showBackupDialog = true },
            icon = Icons.Filled.Backup,
        )
        ErrorText(backup.error?.let { stringResource(R.string.details_backup_failed, it) })
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            FilledTonalButton(
                onClick = { saveKeystore.launch(details.fileName) },
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp),
            ) {
                Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(8.dp))
                Text(stringResource(R.string.details_save_short, keystore.format.extension))
            }
            FilledTonalButton(
                onClick = { savePem.launch(KeystoreBackup.certificateFileName(details.fileName)) },
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp),
            ) {
                Icon(Icons.Filled.Description, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(8.dp))
                Text(stringResource(R.string.details_export_short))
            }
        }
        if (details.storedId == null) {
            OutlinedButton(
                onClick = { onKeepInApp(details) },
                enabled = !vault.saving,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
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

        PrimaryTabRow(selectedTabIndex = tab.ordinal, containerColor = MaterialTheme.colorScheme.surface) {
            DetailsTab.entries.forEach { entry ->
                val label = when (entry) {
                    DetailsTab.PASSWORDS -> R.string.tab_passwords
                    DetailsTab.CERTIFICATE -> R.string.tab_certificate
                    DetailsTab.SIGNING -> R.string.tab_signing
                }
                Tab(selected = tab == entry, onClick = { onTabSelected(entry) }, text = { Text(stringResource(label)) })
            }
        }

        when (tab) {
            DetailsTab.PASSWORDS -> PasswordsTab(details, dateFormat)
            DetailsTab.CERTIFICATE -> CertificateTab(details, dateFormat)
            DetailsTab.SIGNING -> SigningTab(details)
        }
    }
}

/** The keystore at a glance, and whether a copy of it exists anywhere outside the app. */
@Composable
private fun DetailsHeader(details: KeystoreDetails, dateFormat: DateTimeFormatter) {
    val keystore = details.keystore
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                IconBadge(
                    Icons.Filled.Key,
                    container = MaterialTheme.colorScheme.primary,
                    content = MaterialTheme.colorScheme.onPrimary,
                    size = 52.dp,
                )
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(details.fileName, style = MaterialTheme.typography.titleLarge)
                    Text(
                        listOf(keystore.alias, keystore.format.displayName, keystore.info.publicKeyAlgorithm).joinToString(" · "),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        stringResource(R.string.valid_until, dateFormat.format(keystore.info.notAfter)),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.15f))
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
            Text(details.notice, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun PasswordsTab(details: KeystoreDetails, dateFormat: DateTimeFormatter) {
    val keystore = details.keystore
    SectionCard(stringResource(R.string.section_keystore)) {
        InfoRow(stringResource(R.string.label_alias), keystore.alias)
        val storePasswordLabel = stringResource(R.string.label_store_password)
        val keyPasswordLabel = stringResource(R.string.label_key_password)
        val notKnown = stringResource(R.string.value_not_known)
        details.storePassword?.let { SecretRow(storePasswordLabel, it) } ?: InfoRow(storePasswordLabel, notKnown, copyable = false)
        details.keyPassword?.let { SecretRow(keyPasswordLabel, it) } ?: InfoRow(keyPasswordLabel, notKnown, copyable = false)
    }
    details.backup?.let { record ->
        SectionCard(
            stringResource(R.string.section_backup),
            subtitle = stringResource(R.string.backup_record, record.fileName, dateFormat.format(record.createdAt)),
        ) {
            SecretRow(stringResource(R.string.label_backup_passphrase), record.passphrase)
        }
    }
}

@Composable
private fun CertificateTab(details: KeystoreDetails, dateFormat: DateTimeFormatter) {
    val info = details.keystore.info
    SectionCard(stringResource(R.string.section_certificate)) {
        InfoRow(stringResource(R.string.label_owner), ownerText(info.subject), copyValue = info.subject)
        InfoRow(stringResource(R.string.label_valid_from), dateFormat.format(info.notBefore), copyable = false)
        InfoRow(stringResource(R.string.label_valid_until), dateFormat.format(info.notAfter), copyable = false)
        InfoRow(stringResource(R.string.label_key), "${info.publicKeyAlgorithm} · ${info.signatureAlgorithm}", copyable = false)
        InfoRow(stringResource(R.string.label_serial), info.serialNumberHex, monospace = true)
    }
    SectionCard(stringResource(R.string.section_fingerprints), subtitle = stringResource(R.string.fingerprints_intro)) {
        InfoRow("SHA-256", groupFingerprint(info.sha256), monospace = true, copyValue = info.sha256)
        InfoRow("SHA-1", groupFingerprint(info.sha1), monospace = true, copyValue = info.sha1)
        InfoRow("MD5", groupFingerprint(info.md5), monospace = true, copyValue = info.md5)
    }
}

@Composable
private fun SigningTab(details: KeystoreDetails) {
    val context = LocalContext.current
    val keystore = details.keystore
    SectionCard("keystore.properties", subtitle = stringResource(R.string.properties_intro)) {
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
    SectionCard("app/build.gradle.kts", subtitle = stringResource(R.string.gradle_then_run)) {
        CodeBlock(stringResource(R.string.label_gradle_config), SigningSnippets.gradleKts(keystore.format), sensitive = false)
    }
    SectionCard(stringResource(R.string.section_manual_signing)) {
        CodeBlock(
            stringResource(R.string.label_jarsigner),
            SigningSnippets.jarsignerCommand(details.fileName, keystore.alias),
            sensitive = false,
        )
    }
    SectionCard(stringResource(R.string.section_ci_secret), subtitle = stringResource(R.string.ci_secret_intro, details.fileName)) {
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
}

/** The certificate owner as readable lines ("Jane Doe", "Example Apps", "Istanbul, TR") instead of raw X.500. */
private fun ownerText(subject: String): String = runCatching {
    val parts = X500Principal(subject).getName(X500Principal.RFC1779)
        .split(Regex(",\\s*(?=[A-Z]+=)"))
        .associate { part -> part.substringBefore("=").trim() to part.substringAfter("=").trim('"', ' ') }
    listOfNotNull(
        parts["CN"],
        listOfNotNull(parts["O"], parts["OU"]).joinToString(" · ").ifBlank { null },
        listOfNotNull(parts["L"], parts["ST"], parts["C"]).joinToString(", ").ifBlank { null },
    ).joinToString("\n").ifBlank { subject }
}.getOrDefault(subject)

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
private fun InfoRow(
    label: String,
    value: String,
    monospace: Boolean = false,
    /** What the copy button copies, when it differs from the shown [value]. */
    copyValue: String = value,
    copyable: Boolean = true,
) {
    val context = LocalContext.current
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.heightIn(min = 48.dp)) {
        // Read label and value as one item with a screen reader.
        Column(Modifier.weight(1f).semantics(mergeDescendants = true) {}) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            SelectionContainer {
                Text(
                    value,
                    style = MaterialTheme.typography.bodyLarge,
                    fontFamily = if (monospace) FontFamily.Monospace else null,
                )
            }
        }
        if (copyable) {
            IconButton(onClick = { copyToClipboard(context, label, copyValue, sensitive = false) }) {
                Icon(Icons.Filled.ContentCopy, contentDescription = stringResource(R.string.copy_named, label))
            }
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
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (revealed) {
                SelectionContainer { Text(value, style = MaterialTheme.typography.bodyLarge) }
            } else {
                Text(
                    MASK,
                    style = MaterialTheme.typography.bodyLarge,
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
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHighest),
        shape = MaterialTheme.shapes.small,
    ) {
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
