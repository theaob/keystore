package com.onurbaykal.keystoremanager.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.onurbaykal.keystoremanager.R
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
    ScreenColumn(contentPadding, bottomSpace = FabClearance) {
        ErrorText(vault.error)
        if (vault.entries.isEmpty()) {
            WelcomeCard()
            SectionHeading(stringResource(R.string.home_get_started))
            ActionCard(
                icon = Icons.Filled.Add,
                title = stringResource(R.string.home_create_title),
                description = stringResource(R.string.home_create_description),
                onClick = { onOpen(Screen.Generate) },
            )
            ActionCard(
                icon = Icons.Filled.CloudUpload,
                title = stringResource(R.string.home_import_title),
                description = stringResource(R.string.home_import_description),
                onClick = { onOpen(Screen.Import) },
            )
            ActionCard(
                icon = Icons.Filled.Restore,
                title = stringResource(R.string.home_restore_title),
                description = stringResource(R.string.home_restore_description),
                onClick = { onOpen(Screen.Restore) },
            )
        } else {
            SummaryCard(vault.entries)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                QuickAction(
                    icon = Icons.Filled.CloudUpload,
                    title = stringResource(R.string.home_import_short),
                    onClick = { onOpen(Screen.Import) },
                    modifier = Modifier.weight(1f),
                )
                QuickAction(
                    icon = Icons.Filled.Restore,
                    title = stringResource(R.string.home_restore_short),
                    onClick = { onOpen(Screen.Restore) },
                    modifier = Modifier.weight(1f),
                )
            }
            SectionHeading(stringResource(R.string.home_saved_heading))
            vault.entries.forEach { entry ->
                SavedKeystoreCard(
                    entry = entry,
                    busy = vault.busyId == entry.id,
                    onOpen = { onOpenStored(entry.id) },
                )
            }
            Text(
                stringResource(R.string.home_saved_footnote),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }
    }
}

/** First run: what the app is for and how it keeps keys safe. */
@Composable
private fun WelcomeCard() {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            IconBadge(
                Icons.Filled.Key,
                container = MaterialTheme.colorScheme.primary,
                content = MaterialTheme.colorScheme.onPrimary,
                size = 52.dp,
            )
            Text(
                stringResource(R.string.home_welcome_title),
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.semantics { heading() },
            )
            Text(stringResource(R.string.home_saved_empty), style = MaterialTheme.typography.bodyMedium)
        }
    }
}

/** How many keystores there are, and whether any still needs a backup. */
@Composable
private fun SummaryCard(entries: List<VaultEntrySummary>) {
    val notBackedUp = entries.count { it.lastBackupAt == null }
    val warning = notBackedUp > 0
    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (warning) {
                MaterialTheme.colorScheme.tertiaryContainer
            } else {
                MaterialTheme.colorScheme.primaryContainer
            },
            contentColor = if (warning) {
                MaterialTheme.colorScheme.onTertiaryContainer
            } else {
                MaterialTheme.colorScheme.onPrimaryContainer
            },
        ),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            Modifier
                .padding(20.dp)
                .semantics(mergeDescendants = true) {},
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconBadge(
                if (warning) Icons.Filled.Warning else Icons.Filled.Shield,
                container = if (warning) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
                content = if (warning) MaterialTheme.colorScheme.onTertiary else MaterialTheme.colorScheme.onPrimary,
                size = 52.dp,
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    pluralStringResource(R.plurals.home_keystore_count, entries.size, entries.size),
                    style = MaterialTheme.typography.titleLarge,
                )
                Text(
                    if (warning) {
                        pluralStringResource(R.plurals.home_need_backup, notBackedUp, notBackedUp)
                    } else {
                        stringResource(R.string.home_all_backed_up)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QuickAction(icon: ImageVector, title: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    OutlinedCard(onClick = onClick, modifier = modifier.height(96.dp)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text(title, style = MaterialTheme.typography.titleSmall)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ActionCard(icon: ImageVector, title: String, description: String, onClick: () -> Unit) {
    OutlinedCard(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(
            Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconBadge(icon, size = 40.dp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(
                    description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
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
                CircularProgressIndicator(modifier = Modifier.size(44.dp).padding(10.dp), strokeWidth = 2.dp)
            } else {
                IconBadge(Icons.Filled.Key)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    entry.fileName,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    listOfNotNull(entry.alias, commonName(entry.subject), entry.format.displayName).joinToString(" · "),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    stringResource(R.string.valid_until, dateFormat.format(entry.notAfter)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(top = 4.dp),
                ) {
                    val backedUp = entry.lastBackupAt
                    if (backedUp != null) {
                        StatusChip(
                            stringResource(R.string.chip_backed_up, dateFormat.format(backedUp)),
                            warning = false,
                            icon = Icons.Filled.CheckCircle,
                        )
                    } else {
                        StatusChip(stringResource(R.string.chip_not_backed_up), warning = true, icon = Icons.Filled.Warning)
                    }
                    if (!entry.hasPasswords) StatusChip(stringResource(R.string.chip_no_passwords), warning = false)
                }
            }
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** The CN of an RFC 2253 name, if there is one. */
internal fun commonName(subject: String): String? = runCatching {
    X500Principal(subject).getName(X500Principal.RFC1779)
        .split(Regex(",\\s*"))
        .firstOrNull { it.startsWith("CN=") }
        ?.removePrefix("CN=")
        ?.trim('"')
}.getOrNull()
