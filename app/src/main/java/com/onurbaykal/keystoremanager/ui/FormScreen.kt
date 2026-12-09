package com.onurbaykal.keystoremanager.ui

import com.onurbaykal.keystoremanager.core.KeystoreValidator
import androidx.compose.ui.res.stringResource
import com.onurbaykal.keystoremanager.R
import androidx.compose.foundation.layout.Arrangement
import com.onurbaykal.keystoremanager.core.CertificateProfile
import androidx.compose.material3.TextButton
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AlertDialog
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Add
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.onurbaykal.keystoremanager.ui.theme.LocalAccentText
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.heading
import com.onurbaykal.keystoremanager.core.KeyAlgorithm
import com.onurbaykal.keystoremanager.core.KeystoreFormat
import com.onurbaykal.keystoremanager.core.ValidationError.Field

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FormScreen(
    state: UiState,
    onFormChange: ((FormState) -> FormState) -> Unit,
    onGenerateStorePassword: () -> Unit,
    onGenerateKeyPassword: () -> Unit,
    onGenerate: () -> Unit,
    onApplyProfile: (id: String) -> Unit,
    onSaveProfile: (name: String) -> Unit,
    onDeleteProfile: (id: String) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val form = state.form
    val errors = state.errors
    var showSaveProfile by rememberSaveable { mutableStateOf(false) }
    var showManageProfiles by rememberSaveable { mutableStateOf(false) }

    if (showSaveProfile) {
        SaveProfileDialog(
            initialName = form.organization.ifBlank { form.commonName }.trim(),
            onDismiss = { showSaveProfile = false },
            onSave = { name ->
                showSaveProfile = false
                onSaveProfile(name)
            },
        )
    }
    if (showManageProfiles) {
        ManageProfilesDialog(
            profiles = state.profiles,
            onDelete = onDeleteProfile,
            onDismiss = { showManageProfiles = false },
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            // contentPadding already includes the keyboard (Scaffold uses safeDrawing insets).
            .padding(contentPadding)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SectionTitle(stringResource(R.string.section_keystore))

        Text(stringResource(R.string.form_format), style = MaterialTheme.typography.labelLarge)
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            KeystoreFormat.entries.forEachIndexed { index, format ->
                SegmentedButton(
                    selected = form.format == format,
                    onClick = { onFormChange { it.copy(format = format) } },
                    shape = SegmentedButtonDefaults.itemShape(index, KeystoreFormat.entries.size),
                ) { Text(format.displayName) }
            }
        }
        Text(
            if (form.format == KeystoreFormat.JKS) {
                stringResource(R.string.form_format_jks)
            } else {
                stringResource(R.string.form_format_pkcs12)
            },
            style = MaterialTheme.typography.bodySmall,
        )

        OutlinedTextField(
            value = form.alias,
            onValueChange = { value -> onFormChange { it.copy(alias = value) } },
            label = { Text(stringResource(R.string.form_alias)) },
            singleLine = true,
            isError = Field.ALIAS in errors,
            supportingText = errors[Field.ALIAS]?.let { message -> @Composable { Text(message) } },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            modifier = Modifier.fillMaxWidth(),
        )

        PasswordField(
            label = stringResource(R.string.label_store_password),
            value = form.storePassword,
            error = errors[Field.STORE_PASSWORD],
            onValueChange = { value -> onFormChange { it.copy(storePassword = value) } },
            onGenerate = onGenerateStorePassword,
        )

        if (form.format == KeystoreFormat.JKS) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    checked = form.keyPasswordSameAsStore,
                    onCheckedChange = { checked -> onFormChange { it.copy(keyPasswordSameAsStore = checked) } },
                )
                Text(stringResource(R.string.form_same_password))
            }
            if (!form.keyPasswordSameAsStore) {
                PasswordField(
                    label = stringResource(R.string.label_key_password),
                    value = form.keyPassword,
                    error = errors[Field.KEY_PASSWORD],
                    onValueChange = { value -> onFormChange { it.copy(keyPassword = value) } },
                    onGenerate = onGenerateKeyPassword,
                )
            }
        }

        Text(stringResource(R.string.form_algorithm), style = MaterialTheme.typography.labelLarge)
        // Two per row so every option is visible without sideways scrolling.
        KeyAlgorithm.entries.chunked(2).forEach { rowAlgorithms ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                rowAlgorithms.forEach { algorithm ->
                    FilterChip(
                        selected = form.algorithm == algorithm,
                        onClick = { onFormChange { it.copy(algorithm = algorithm) } },
                        label = { Text(algorithm.displayName) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        val validityMessage = errors[Field.VALIDITY] ?: if (state.showValidityWarning) {
            stringResource(
                R.string.validity_play_warning,
                KeystoreValidator.PLAY_MIN_EXPIRY_YEAR,
                KeystoreValidator.RECOMMENDED_VALIDITY_YEARS,
            )
        } else {
            null
        }
        OutlinedTextField(
            value = form.validityYears,
            onValueChange = { value ->
                onFormChange { it.copy(validityYears = value.filter(Char::isDigit).take(3)) }
            },
            label = { Text(stringResource(R.string.form_validity)) },
            singleLine = true,
            isError = Field.VALIDITY in errors,
            supportingText = validityMessage?.let { message -> @Composable { Text(message) } },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
            modifier = Modifier.fillMaxWidth(),
        )

        SectionTitle(stringResource(R.string.section_certificate))
        Text(
            stringResource(R.string.form_certificate_intro),
            style = MaterialTheme.typography.bodySmall,
        )
        errors[Field.DISTINGUISHED_NAME]?.let {
            Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }

        ProfilePicker(
            profiles = state.profiles,
            selectedId = form.profileId,
            canSave = !form.distinguishedName.isEmpty,
            onApply = onApplyProfile,
            onSaveNew = { showSaveProfile = true },
            onManage = { showManageProfiles = true },
        )

        DnField(stringResource(R.string.dn_cn), form.commonName) { v -> onFormChange { it.copy(commonName = v) } }
        DnField(stringResource(R.string.dn_ou), form.organizationalUnit) { v ->
            onFormChange { it.copy(organizationalUnit = v) }
        }
        DnField(stringResource(R.string.dn_o), form.organization) { v -> onFormChange { it.copy(organization = v) } }
        DnField(stringResource(R.string.dn_l), form.locality) { v -> onFormChange { it.copy(locality = v) } }
        DnField(stringResource(R.string.dn_st), form.state) { v -> onFormChange { it.copy(state = v) } }
        OutlinedTextField(
            value = form.countryCode,
            onValueChange = { value -> onFormChange { it.copy(countryCode = value.take(2).uppercase()) } },
            label = { Text(stringResource(R.string.dn_c)) },
            placeholder = { Text(stringResource(R.string.dn_c_placeholder)) },
            singleLine = true,
            isError = Field.COUNTRY_CODE in errors,
            supportingText = errors[Field.COUNTRY_CODE]?.let { message -> @Composable { Text(message) } },
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Characters,
                imeAction = ImeAction.Done,
            ),
            modifier = Modifier.fillMaxWidth(),
        )

        state.generationError?.let {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                Text(stringResource(R.string.form_generation_failed, it), modifier = Modifier.padding(16.dp))
            }
        }

        Button(
            onClick = onGenerate,
            enabled = !state.generating,
            modifier = Modifier.fillMaxWidth(),
        ) {
            if (state.generating) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                Spacer(Modifier.size(8.dp))
                Text(stringResource(R.string.form_generating))
            } else {
                Text(stringResource(R.string.form_generate))
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleMedium,
        color = LocalAccentText.current,
        modifier = Modifier.semantics { heading() },
    )
}

@Composable
private fun DnField(label: String, value: String, onValueChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
internal fun PasswordField(
    label: String,
    value: String,
    error: String?,
    onValueChange: (String) -> Unit,
    onGenerate: (() -> Unit)?,
    hint: String = stringResource(R.string.password_hint),
    imeAction: ImeAction = ImeAction.Next,
) {
    var visible by rememberSaveable { mutableStateOf(false) }
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        isError = error != null,
        supportingText = { Text(error ?: hint) },
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = imeAction),
        trailingIcon = {
            Row {
                IconButton(onClick = { visible = !visible }) {
                    Icon(
                        if (visible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                        contentDescription = stringResource(
                            if (visible) R.string.password_hide else R.string.password_show,
                        ),
                    )
                }
                if (onGenerate != null) {
                    IconButton(onClick = {
                        onGenerate()
                        visible = true
                    }) {
                        Icon(Icons.Filled.Casino, contentDescription = stringResource(R.string.password_generate))
                    }
                }
            }
        },
        modifier = Modifier.fillMaxWidth(),
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProfilePicker(
    profiles: List<CertificateProfile>,
    selectedId: String?,
    canSave: Boolean,
    onApply: (String) -> Unit,
    onSaveNew: () -> Unit,
    onManage: () -> Unit,
) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(stringResource(R.string.profile_label), style = MaterialTheme.typography.labelLarge)
            if (profiles.isEmpty()) {
                Text(
                    stringResource(R.string.profile_empty_hint),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                profiles.forEach { profile ->
                    FilterChip(
                        selected = profile.id == selectedId,
                        onClick = { onApply(profile.id) },
                        label = { Text(profile.name) },
                    )
                }
                AssistChip(
                    onClick = onSaveNew,
                    enabled = canSave,
                    label = {
                        Text(stringResource(if (selectedId == null) R.string.profile_save else R.string.profile_save_new))
                    },
                    leadingIcon = { Icon(Icons.Filled.Add, contentDescription = null, Modifier.size(18.dp)) },
                )
            }
            if (profiles.isNotEmpty()) {
                TextButton(onClick = onManage, contentPadding = PaddingValues(horizontal = 0.dp)) {
                    Text(stringResource(R.string.profile_manage))
                }
            }
        }
    }
}

@Composable
private fun SaveProfileDialog(initialName: String, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var name by rememberSaveable { mutableStateOf(initialName) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.profile_save_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    stringResource(R.string.profile_save_body),
                    style = MaterialTheme.typography.bodyMedium,
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(40) },
                    label = { Text(stringResource(R.string.profile_name)) },
                    placeholder = { Text(stringResource(R.string.profile_name_placeholder)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Done,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(name) }, enabled = name.isNotBlank()) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}

@Composable
private fun ManageProfilesDialog(
    profiles: List<CertificateProfile>,
    onDelete: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.profiles_title)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                if (profiles.isEmpty()) Text(stringResource(R.string.profiles_none))
                profiles.forEach { profile ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(profile.name, style = MaterialTheme.typography.titleSmall)
                            Text(
                                profile.distinguishedName.toX500String(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(onClick = { onDelete(profile.id) }) {
                            Icon(
                                Icons.Filled.Delete,
                                contentDescription = stringResource(R.string.delete_named, profile.name),
                            )
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_done)) } },
    )
}
