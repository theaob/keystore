package com.onurbaykal.keystoremanager.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.onurbaykal.keystoremanager.R
import com.onurbaykal.keystoremanager.core.CertificateProfile
import com.onurbaykal.keystoremanager.core.DistinguishedName

/** Saved certificate owners, reused when creating keystores. */
@Composable
fun ProfilesScreen(
    profiles: List<CertificateProfile>,
    creating: Boolean,
    onCreatingDone: () -> Unit,
    onSave: (name: String, dn: DistinguishedName) -> Unit,
    onDelete: (id: String) -> Unit,
    onUse: (id: String) -> Unit,
    contentPadding: PaddingValues,
) {
    var editingId by rememberSaveable { mutableStateOf<String?>(null) }
    var deletingId by rememberSaveable { mutableStateOf<String?>(null) }
    val editing = profiles.firstOrNull { it.id == editingId }

    if (creating || editing != null) {
        ProfileEditorDialog(
            profile = editing,
            onDismiss = {
                editingId = null
                onCreatingDone()
            },
            onSave = { name, dn ->
                editingId = null
                onCreatingDone()
                onSave(name, dn)
            },
        )
    }
    profiles.firstOrNull { it.id == deletingId }?.let { profile ->
        AlertDialog(
            onDismissRequest = { deletingId = null },
            icon = { Icon(Icons.Filled.Delete, contentDescription = null) },
            title = { Text(stringResource(R.string.delete_confirm_title, profile.name)) },
            text = { Text(stringResource(R.string.profile_delete_body)) },
            confirmButton = {
                TextButton(onClick = {
                    deletingId = null
                    onDelete(profile.id)
                }) { Text(stringResource(R.string.delete_named, profile.name), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { deletingId = null }) { Text(stringResource(R.string.action_cancel)) } },
        )
    }

    ScreenColumn(contentPadding, bottomSpace = FabClearance) {
        Text(
            stringResource(R.string.profiles_intro),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (profiles.isEmpty()) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    IconBadge(Icons.Filled.Badge, size = 56.dp)
                    Text(stringResource(R.string.profiles_none), style = MaterialTheme.typography.titleMedium)
                    Text(
                        stringResource(R.string.profiles_empty_body),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        profiles.forEach { profile ->
            ProfileCard(
                profile = profile,
                onUse = { onUse(profile.id) },
                onEdit = { editingId = profile.id },
                onDelete = { deletingId = profile.id },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProfileCard(profile: CertificateProfile, onUse: () -> Unit, onEdit: () -> Unit, onDelete: () -> Unit) {
    val dn = profile.distinguishedName
    Card(
        onClick = onEdit,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(start = 16.dp, top = 16.dp, end = 8.dp, bottom = 12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                IconBadge(Icons.Filled.Badge)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(profile.name, style = MaterialTheme.typography.titleMedium)
                    // Plain words instead of the raw X.500 string.
                    listOfNotNull(
                        dn.commonName.ifBlank { null },
                        listOf(dn.organization, dn.organizationalUnit).filter { it.isNotBlank() }.joinToString(" · ").ifBlank { null },
                        listOf(dn.locality, dn.state, dn.countryCode).filter { it.isNotBlank() }.joinToString(", ").ifBlank { null },
                    ).forEach { line ->
                        Text(
                            line,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onDelete) {
                    Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.delete_named, profile.name))
                }
                IconButton(onClick = onEdit) {
                    Icon(Icons.Filled.Edit, contentDescription = stringResource(R.string.edit_named, profile.name))
                }
                FilledTonalButton(onClick = onUse) { Text(stringResource(R.string.profile_use)) }
            }
        }
    }
}

/** Creates a profile, or edits [profile] (its name stays, so it's updated in place). */
@Composable
private fun ProfileEditorDialog(
    profile: CertificateProfile?,
    onDismiss: () -> Unit,
    onSave: (String, DistinguishedName) -> Unit,
) {
    var name by rememberSaveable { mutableStateOf(profile?.name.orEmpty()) }
    val initial = profile?.distinguishedName ?: DistinguishedName()
    var commonName by rememberSaveable { mutableStateOf(initial.commonName) }
    var organizationalUnit by rememberSaveable { mutableStateOf(initial.organizationalUnit) }
    var organization by rememberSaveable { mutableStateOf(initial.organization) }
    var locality by rememberSaveable { mutableStateOf(initial.locality) }
    var region by rememberSaveable { mutableStateOf(initial.state) }
    var countryCode by rememberSaveable { mutableStateOf(initial.countryCode) }
    val dn = DistinguishedName(commonName, organizationalUnit, organization, locality, region, countryCode)
    val countryError = if (countryCode.isNotEmpty() && !Regex("[A-Z]{2}").matches(countryCode)) {
        stringResource(R.string.error_country_code)
    } else {
        null
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(if (profile == null) R.string.profile_new_title else R.string.profile_edit_title)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (profile == null) {
                    ProfileNameField(name) { name = it }
                } else {
                    Text(profile.name, style = MaterialTheme.typography.titleMedium)
                }
                DistinguishedNameFields(dn, countryError) { changed ->
                    commonName = changed.commonName
                    organizationalUnit = changed.organizationalUnit
                    organization = changed.organization
                    locality = changed.locality
                    region = changed.state
                    countryCode = changed.countryCode
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(name.trim(), dn) },
                enabled = name.isNotBlank() && !dn.isEmpty && countryError == null,
            ) { Text(stringResource(R.string.action_save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}
