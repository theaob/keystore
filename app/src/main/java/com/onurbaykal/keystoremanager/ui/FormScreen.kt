package com.onurbaykal.keystoremanager.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.onurbaykal.keystoremanager.R
import com.onurbaykal.keystoremanager.core.CertificateProfile
import com.onurbaykal.keystoremanager.core.DistinguishedName
import com.onurbaykal.keystoremanager.core.KeyAlgorithm
import com.onurbaykal.keystoremanager.core.KeystoreFormat
import com.onurbaykal.keystoremanager.core.KeystoreValidator
import com.onurbaykal.keystoremanager.core.ValidationError.Field

private val GenerateStep.label: Int
    get() = when (this) {
        GenerateStep.KEY -> R.string.step_key
        GenerateStep.CERTIFICATE -> R.string.step_certificate
        GenerateStep.PASSWORD -> R.string.step_password
    }

/** The new-keystore wizard: key settings, then certificate owner, then passwords. */
@Composable
fun FormScreen(
    state: UiState,
    onFormChange: ((FormState) -> FormState) -> Unit,
    onGenerateStorePassword: () -> Unit,
    onGenerateKeyPassword: () -> Unit,
    onStepSelected: (GenerateStep) -> Unit,
    onApplyProfile: (id: String) -> Unit,
    onSaveProfile: (name: String) -> Unit,
    contentPadding: PaddingValues,
) {
    val form = state.form
    val step = state.generateStep
    // Keyed so each step starts at the top instead of inheriting the last one's scroll position.
    key(step) {
        ScreenColumn(contentPadding, spacing = 16.dp) {
            StepIndicator(step, enabled = !state.generating, onSelect = onStepSelected)
            when (step) {
                GenerateStep.KEY -> KeyStep(state, onFormChange)
                GenerateStep.CERTIFICATE -> CertificateStep(state, onFormChange, onApplyProfile, onSaveProfile)
                GenerateStep.PASSWORD -> PasswordStep(state, onFormChange, onGenerateStorePassword, onGenerateKeyPassword)
            }
            state.generationError?.let {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                    Text(stringResource(R.string.form_generation_failed, it), modifier = Modifier.padding(16.dp))
                }
            }
            if (step == GenerateStep.PASSWORD) Summary(form)
        }
    }
}

/** Numbered steps; finished ones can be tapped to go back to them. */
@Composable
private fun StepIndicator(current: GenerateStep, enabled: Boolean, onSelect: (GenerateStep) -> Unit) {
    Row(verticalAlignment = Alignment.Top, modifier = Modifier.fillMaxWidth()) {
        GenerateStep.entries.forEachIndexed { index, step ->
            val done = step < current
            val active = step == current
            val stateText = stringResource(
                when {
                    done -> R.string.step_state_done
                    active -> R.string.step_state_current
                    else -> R.string.step_state_upcoming
                },
            )
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .weight(1f)
                    .clip(MaterialTheme.shapes.small)
                    .clickable(enabled = done && enabled, role = Role.Button) { onSelect(step) }
                    .padding(vertical = 4.dp)
                    .semantics(mergeDescendants = true) { stateDescription = stateText },
            ) {
                Box(
                    Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                active || done -> MaterialTheme.colorScheme.primary
                                else -> MaterialTheme.colorScheme.surfaceContainerHighest
                            },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    if (done) {
                        Icon(
                            Icons.Filled.Check,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(18.dp),
                        )
                    } else {
                        Text(
                            "${index + 1}",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (active) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    }
                }
                Text(
                    stringResource(step.label),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (active) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun StepHeader(title: String, body: String, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.semantics { heading() })
        Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun KeyStep(state: UiState, onFormChange: ((FormState) -> FormState) -> Unit) {
    val form = state.form
    val errors = state.errors
    StepHeader(stringResource(R.string.step_key_title), stringResource(R.string.step_key_body))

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
        stringResource(if (form.format == KeystoreFormat.JKS) R.string.form_format_jks else R.string.form_format_pkcs12),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    OutlinedTextField(
        value = form.alias,
        onValueChange = { value -> onFormChange { it.copy(alias = value) } },
        label = { Text(stringResource(R.string.form_alias)) },
        singleLine = true,
        isError = Field.ALIAS in errors,
        supportingText = { Text(errors[Field.ALIAS] ?: stringResource(R.string.form_alias_hint, form.fileName)) },
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
        modifier = Modifier.fillMaxWidth().showOnError(errors[Field.ALIAS]),
    )

    Text(stringResource(R.string.form_algorithm), style = MaterialTheme.typography.labelLarge)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        KeyAlgorithm.entries.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { algorithm ->
                    AlgorithmOption(
                        algorithm = algorithm,
                        selected = form.algorithm == algorithm,
                        onClick = { onFormChange { it.copy(algorithm = algorithm) } },
                        modifier = Modifier.weight(1f),
                    )
                }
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
        stringResource(R.string.form_validity_hint)
    }
    OutlinedTextField(
        value = form.validityYears,
        onValueChange = { value -> onFormChange { it.copy(validityYears = value.filter(Char::isDigit).take(3)) } },
        label = { Text(stringResource(R.string.form_validity)) },
        singleLine = true,
        isError = Field.VALIDITY in errors || state.showValidityWarning,
        supportingText = { Text(validityMessage) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
        modifier = Modifier.fillMaxWidth().showOnError(errors[Field.VALIDITY]),
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AlgorithmOption(algorithm: KeyAlgorithm, selected: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val description = stringResource(
        when (algorithm) {
            KeyAlgorithm.RSA_2048 -> R.string.algorithm_rsa2048
            KeyAlgorithm.RSA_3072 -> R.string.algorithm_rsa3072
            KeyAlgorithm.RSA_4096 -> R.string.algorithm_rsa4096
            KeyAlgorithm.EC_P256 -> R.string.algorithm_ec
        },
    )
    OutlinedCard(
        onClick = onClick,
        modifier = modifier.semantics { this.selected = selected },
        colors = CardDefaults.outlinedCardColors(
            containerColor = if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface,
        ),
        border = BorderStroke(
            if (selected) 2.dp else 1.dp,
            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
        ),
    ) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(algorithm.displayName, style = MaterialTheme.typography.titleSmall)
            Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun CertificateStep(
    state: UiState,
    onFormChange: ((FormState) -> FormState) -> Unit,
    onApplyProfile: (String) -> Unit,
    onSaveProfile: (String) -> Unit,
) {
    val form = state.form
    var showSaveProfile by rememberSaveable { mutableStateOf(false) }
    if (showSaveProfile) {
        ProfileNameDialog(
            initialName = form.organization.ifBlank { form.commonName }.trim(),
            onDismiss = { showSaveProfile = false },
            onSave = { name ->
                showSaveProfile = false
                onSaveProfile(name)
            },
        )
    }

    StepHeader(
        stringResource(R.string.step_certificate_title),
        stringResource(R.string.form_certificate_intro),
        Modifier.showOnError(state.errors[Field.DISTINGUISHED_NAME]),
    )
    state.errors[Field.DISTINGUISHED_NAME]?.let {
        Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
    }
    ProfilePicker(
        profiles = state.profiles,
        selectedId = form.profileId,
        canSave = !form.distinguishedName.isEmpty,
        onApply = onApplyProfile,
        onSaveNew = { showSaveProfile = true },
    )
    DistinguishedNameFields(
        dn = form.distinguishedName,
        countryError = state.errors[Field.COUNTRY_CODE],
        onChange = { dn -> onFormChange { it.withDistinguishedName(dn) } },
    )
}

@Composable
private fun PasswordStep(
    state: UiState,
    onFormChange: ((FormState) -> FormState) -> Unit,
    onGenerateStorePassword: () -> Unit,
    onGenerateKeyPassword: () -> Unit,
) {
    val form = state.form
    val errors = state.errors
    StepHeader(stringResource(R.string.step_password_title), stringResource(R.string.step_password_body))
    PasswordField(
        label = stringResource(R.string.label_store_password),
        value = form.storePassword,
        error = errors[Field.STORE_PASSWORD],
        onValueChange = { value -> onFormChange { it.copy(storePassword = value) } },
        onGenerate = onGenerateStorePassword,
        imeAction = if (form.format == KeystoreFormat.JKS && !form.keyPasswordSameAsStore) ImeAction.Next else ImeAction.Done,
    )
    if (form.format == KeystoreFormat.JKS) {
        SwitchRow(
            text = stringResource(R.string.form_same_password),
            checked = form.keyPasswordSameAsStore,
            onCheckedChange = { checked -> onFormChange { it.copy(keyPasswordSameAsStore = checked) } },
        )
        if (!form.keyPasswordSameAsStore) {
            PasswordField(
                label = stringResource(R.string.label_key_password),
                value = form.keyPassword,
                error = errors[Field.KEY_PASSWORD],
                onValueChange = { value -> onFormChange { it.copy(keyPassword = value) } },
                onGenerate = onGenerateKeyPassword,
                imeAction = ImeAction.Done,
            )
        }
    }
}

/** What will be generated, so it can be checked before tapping Generate. */
@Composable
private fun Summary(form: FormState) {
    SectionCard(title = stringResource(R.string.summary_title)) {
        SummaryRow(stringResource(R.string.summary_file), form.fileName)
        SummaryRow(stringResource(R.string.label_alias), form.alias.trim())
        SummaryRow(stringResource(R.string.label_key), form.algorithm.displayName)
        SummaryRow(
            stringResource(R.string.summary_validity),
            stringResource(R.string.summary_years, form.validityYears.ifEmpty { "?" }),
        )
        SummaryRow(stringResource(R.string.label_owner), form.distinguishedName.displayLines().joinToString("\n"))
    }
}

@Composable
private fun SummaryRow(label: String, value: String) {
    Row(Modifier.semantics(mergeDescendants = true) {}, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.widthIn(min = 72.dp),
        )
        Text(value, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f), textAlign = TextAlign.End)
    }
}

/** Back / Next (or Generate on the last step), kept above the navigation bar and keyboard. */
@Composable
internal fun WizardBar(
    step: GenerateStep,
    generating: Boolean,
    onBack: () -> Unit,
    onNext: () -> Unit,
    onGenerate: () -> Unit,
) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
        Column {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                Modifier
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (step.ordinal > 0) {
                    OutlinedButton(onClick = onBack, enabled = !generating, modifier = Modifier.height(48.dp)) {
                        Text(stringResource(R.string.action_back))
                    }
                }
                val last = step == GenerateStep.entries.last()
                Button(
                    onClick = if (last) onGenerate else onNext,
                    enabled = !generating,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                ) {
                    if (generating) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                        Spacer(Modifier.size(8.dp))
                        Text(stringResource(R.string.form_generating))
                    } else {
                        Text(stringResource(if (last) R.string.form_generate else R.string.action_next))
                    }
                }
            }
        }
    }
}

@Composable
internal fun SwitchRow(text: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
            .padding(vertical = 4.dp),
    ) {
        Text(text, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = null)
    }
}

/** The six certificate owner fields, shared by the wizard and the profile editor. */
@Composable
internal fun DistinguishedNameFields(dn: DistinguishedName, countryError: String?, onChange: (DistinguishedName) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        DnField(stringResource(R.string.dn_cn), dn.commonName) { onChange(dn.copy(commonName = it)) }
        DnField(stringResource(R.string.dn_o), dn.organization) { onChange(dn.copy(organization = it)) }
        DnField(stringResource(R.string.dn_ou), dn.organizationalUnit) { onChange(dn.copy(organizationalUnit = it)) }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DnField(stringResource(R.string.dn_l), dn.locality, Modifier.weight(1f)) { onChange(dn.copy(locality = it)) }
            DnField(stringResource(R.string.dn_st), dn.state, Modifier.weight(1f)) { onChange(dn.copy(state = it)) }
        }
        OutlinedTextField(
            value = dn.countryCode,
            onValueChange = { value -> onChange(dn.copy(countryCode = value.take(2).uppercase())) },
            label = { Text(stringResource(R.string.dn_c)) },
            placeholder = { Text(stringResource(R.string.dn_c_placeholder)) },
            singleLine = true,
            isError = countryError != null,
            supportingText = countryError?.let { message -> @Composable { Text(message) } },
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Characters,
                imeAction = ImeAction.Done,
            ),
            modifier = Modifier.fillMaxWidth().showOnError(countryError),
        )
    }
}

@Composable
private fun DnField(label: String, value: String, modifier: Modifier = Modifier, onValueChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
        modifier = modifier.fillMaxWidth(),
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
        supportingText = if (error != null || hint.isNotEmpty()) {
            @Composable { Text(error ?: hint) }
        } else {
            null
        },
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = imeAction),
        trailingIcon = {
            Row {
                IconButton(onClick = { visible = !visible }) {
                    Icon(
                        if (visible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                        contentDescription = stringResource(if (visible) R.string.password_hide else R.string.password_show),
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
        modifier = Modifier.fillMaxWidth().showOnError(error),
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
) {
    SectionCard(
        title = null,
        subtitle = if (profiles.isEmpty()) stringResource(R.string.profile_empty_hint) else null,
    ) {
        Text(stringResource(R.string.profile_label), style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            profiles.forEach { profile ->
                FilterChip(
                    selected = profile.id == selectedId,
                    onClick = { onApply(profile.id) },
                    label = { Text(profile.name) },
                    leadingIcon = if (profile.id == selectedId) {
                        @Composable { Icon(Icons.Filled.Check, contentDescription = null, Modifier.size(18.dp)) }
                    } else {
                        null
                    },
                )
            }
            if (selectedId == null) {
                AssistChip(
                    onClick = onSaveNew,
                    enabled = canSave,
                    label = { Text(stringResource(R.string.profile_save)) },
                    leadingIcon = { Icon(Icons.Filled.Add, contentDescription = null, Modifier.size(18.dp)) },
                )
            }
        }
    }
}

@Composable
private fun ProfileNameDialog(initialName: String, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var name by rememberSaveable { mutableStateOf(initialName) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.profile_save_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.profile_save_body), style = MaterialTheme.typography.bodyMedium)
                ProfileNameField(name) { name = it }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(name) }, enabled = name.isNotBlank()) { Text(stringResource(R.string.action_save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}

@Composable
internal fun ProfileNameField(name: String, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = name,
        onValueChange = { onChange(it.take(40)) },
        label = { Text(stringResource(R.string.profile_name)) },
        placeholder = { Text(stringResource(R.string.profile_name_placeholder)) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
        modifier = Modifier.fillMaxWidth(),
    )
}
