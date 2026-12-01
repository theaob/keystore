package com.onurbaykal.keystoremanager.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.material3.Surface
import androidx.compose.material3.OutlinedCard
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import com.onurbaykal.keystoremanager.ui.theme.LocalAccentText
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.heading
import com.onurbaykal.keystoremanager.core.KeystoreBackup
import com.onurbaykal.keystoremanager.core.VaultEntrySummary
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import javax.security.auth.x500.X500Principal

@Composable
fun HomeScreen(
    vault: VaultState,
    onOpen: (Screen) -> Unit,
    onOpenStored: (id: String) -> Unit,
    contentPadding: PaddingValues,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ErrorText(vault.error)
        if (vault.entries.isEmpty()) {
            // First run: the three ways in, explained.
            HomeCard(
                icon = Icons.Filled.Add,
                title = "Create a new keystore",
                description = "Generate a JKS or PKCS12 upload key for signing your app bundle.",
                onClick = { onOpen(Screen.Generate) },
            )
            HomeCard(
                icon = Icons.Filled.Backup,
                title = "Back up an existing keystore",
                description = "Check a .jks or .p12 file's passwords, then back it up or keep it in the app.",
                onClick = { onOpen(Screen.Import) },
            )
            HomeCard(
                icon = Icons.Filled.Restore,
                title = "Restore from a backup",
                description = "Open a .${KeystoreBackup.EXTENSION} file to get the keystore and its passwords back.",
                onClick = { onOpen(Screen.Restore) },
            )
            SectionHeading("Saved in this app", Modifier.padding(top = 8.dp))
            Text(
                "Keystores you create are kept here, encrypted and unlocked with your fingerprint or screen lock.",
                style = MaterialTheme.typography.bodyMedium,
            )
        } else {
            // Returning users mostly open a saved keystore, so the list comes first.
            SectionHeading("Saved in this app")
            vault.entries.forEach { entry ->
                SavedKeystoreCard(
                    entry = entry,
                    busy = vault.busyId == entry.id,
                    onOpen = { onOpenStored(entry.id) },
                )
            }
            Text(
                "Stored only on this phone. Uninstalling the app or losing the phone deletes them, so keep " +
                    "backups elsewhere too.",
                style = MaterialTheme.typography.bodySmall,
            )
            SectionHeading("Add a keystore", Modifier.padding(top = 8.dp))
            CompactAction(Icons.Filled.Add, "Create a new keystore") { onOpen(Screen.Generate) }
            CompactAction(Icons.Filled.Backup, "Back up an existing keystore") { onOpen(Screen.Import) }
            CompactAction(Icons.Filled.Restore, "Restore from a backup") { onOpen(Screen.Restore) }
        }
    }
}

@Composable
private fun SectionHeading(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        style = MaterialTheme.typography.titleMedium,
        color = LocalAccentText.current,
        modifier = modifier.semantics { heading() },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CompactAction(icon: ImageVector, title: String, onClick: () -> Unit) {
    OutlinedCard(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(
            Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text(title, style = MaterialTheme.typography.titleSmall)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeCard(icon: ImageVector, title: String, description: String, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(description, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun SavedKeystoreCard(entry: VaultEntrySummary, busy: Boolean, onOpen: () -> Unit) {
    val dateFormat = remember { DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withZone(ZoneId.systemDefault()) }
    Card(
        onClick = onOpen,
        enabled = !busy,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (busy) {
                CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
            } else {
                Icon(Icons.Filled.Key, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(entry.fileName, style = MaterialTheme.typography.titleSmall)
                Text(
                    listOfNotNull(entry.alias, commonName(entry.subject), entry.format.displayName).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                )
                Text(
                    "Valid until ${dateFormat.format(entry.notAfter)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    val backedUp = entry.lastBackupAt
                    if (backedUp != null) {
                        StatusChip("Backed up ${dateFormat.format(backedUp)}", warning = false)
                    } else {
                        StatusChip("Not backed up", warning = true)
                    }
                    if (!entry.hasPasswords) StatusChip("No passwords", warning = false)
                }
            }
        }
    }
}

@Composable
private fun StatusChip(text: String, warning: Boolean) {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = if (warning) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.secondaryContainer,
        contentColor = if (warning) {
            MaterialTheme.colorScheme.onErrorContainer
        } else {
            MaterialTheme.colorScheme.onSecondaryContainer
        },
    ) {
        Text(
            text,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
        )
    }
}

/** The CN of an RFC 2253 name, if there is one. */
private fun commonName(subject: String): String? = runCatching {
    X500Principal(subject).getName(X500Principal.RFC1779)
        .split(Regex(",\\s*"))
        .firstOrNull { it.startsWith("CN=") }
        ?.removePrefix("CN=")
        ?.trim('"')
}.getOrNull()
