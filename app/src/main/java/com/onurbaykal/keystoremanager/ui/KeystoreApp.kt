package com.onurbaykal.keystoremanager.ui

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.os.PersistableBundle
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.onurbaykal.keystoremanager.R
import com.onurbaykal.keystoremanager.ads.BannerAd
import com.onurbaykal.keystoremanager.vault.showUnlockPrompt

private data class NavTab(val screen: Screen, val label: Int, val selectedIcon: ImageVector, val icon: ImageVector)

private val tabs = listOf(
    NavTab(Screen.Home, R.string.tab_keystores, Icons.Filled.Key, Icons.Outlined.Key),
    NavTab(Screen.Profiles, R.string.tab_profiles, Icons.Filled.Badge, Icons.Outlined.Badge),
    NavTab(Screen.Settings, R.string.tab_settings, Icons.Filled.Settings, Icons.Outlined.Settings),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KeystoreApp(viewModel: KeystoreViewModel = viewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val screen = state.screen

    BackHandler(enabled = screen != Screen.Home) { viewModel.back() }

    val context = LocalContext.current
    val unlockFor = state.vault.unlockFor
    LaunchedEffect(unlockFor) {
        if (unlockFor != null) {
            val name = state.vault.entries.firstOrNull { it.id == unlockFor }?.fileName ?: context.getString(R.string.keystore_fallback_name)
            showUnlockPrompt(
                context = context,
                title = context.getString(R.string.unlock_title, name),
                onSuccess = viewModel::unlockSucceeded,
                onError = viewModel::unlockFailed,
            )
        }
    }

    var editingProfile by rememberSaveable { mutableStateOf(false) }
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    val shownDetails = (screen as? Screen.Details)?.details
    val storedId = shownDetails?.storedId
    if (confirmDelete && shownDetails != null && storedId != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            icon = { Icon(Icons.Filled.Delete, contentDescription = null) },
            title = { Text(stringResource(R.string.delete_confirm_title, shownDetails.fileName)) },
            text = { Text(stringResource(R.string.delete_confirm_body)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    viewModel.deleteStored(storedId)
                }) {
                    Text(stringResource(R.string.delete_named, shownDetails.fileName), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.action_cancel)) }
            },
        )
    }

    // Edge-to-edge (the default when targeting Android 15+): pad for the "safe drawing" area, which
    // covers the status and navigation bars, display cutouts (e.g. a camera notch in landscape)
    // and the keyboard, so nothing is drawn under them.
    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                windowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top),
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
                title = {
                    Text(
                        when (screen) {
                            Screen.Home -> stringResource(R.string.app_name)
                            Screen.Profiles -> stringResource(R.string.profiles_title)
                            Screen.Settings -> stringResource(R.string.tab_settings)
                            Screen.Generate -> stringResource(R.string.title_new_keystore)
                            Screen.Import -> stringResource(R.string.title_import)
                            Screen.Restore -> stringResource(R.string.title_restore)
                            is Screen.Details -> screen.details.title
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = {
                    if (!screen.isTopLevel) {
                        IconButton(onClick = viewModel::back) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
                        }
                    }
                },
                actions = {
                    if (storedId != null) {
                        IconButton(onClick = { confirmDelete = true }) {
                            Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.details_delete))
                        }
                    }
                },
            )
        },
        bottomBar = {
            when {
                screen.isTopLevel -> Column {
                    // Ads only on the home tab, never next to keys or passwords.
                    // Spaced out from the buttons around it so it isn't tapped by accident.
                    if (screen == Screen.Home) {
                        BannerAd(
                            Modifier
                                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                                .padding(vertical = 8.dp),
                        )
                    }
                    NavigationBar(
                        windowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom),
                    ) {
                        tabs.forEach { tab ->
                            val selected = tab.screen == screen
                            NavigationBarItem(
                                selected = selected,
                                onClick = { if (!selected) viewModel.openTab(tab.screen) },
                                icon = { Icon(if (selected) tab.selectedIcon else tab.icon, contentDescription = null) },
                                label = { Text(stringResource(tab.label)) },
                            )
                        }
                    }
                }
                screen == Screen.Generate -> WizardBar(
                    step = state.generateStep,
                    generating = state.generating,
                    onBack = viewModel::back,
                    onNext = viewModel::nextStep,
                    onGenerate = viewModel::generate,
                )
            }
        },
        floatingActionButton = {
            when {
                // The empty home screen already has a "Create a new keystore" card.
                screen == Screen.Home && state.vault.entries.isNotEmpty() -> ExtendedFloatingActionButton(
                    onClick = { viewModel.open(Screen.Generate) },
                    icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                    text = { Text(stringResource(R.string.fab_new_keystore)) },
                )
                screen == Screen.Profiles -> ExtendedFloatingActionButton(
                    onClick = { editingProfile = true },
                    icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                    text = { Text(stringResource(R.string.fab_new_profile)) },
                )
            }
        },
    ) { padding ->
        when (screen) {
            Screen.Home -> HomeScreen(
                vault = state.vault,
                onOpen = viewModel::open,
                onOpenStored = viewModel::openStored,
                contentPadding = padding,
            )
            Screen.Profiles -> ProfilesScreen(
                profiles = state.profiles,
                creating = editingProfile,
                onCreatingDone = { editingProfile = false },
                onSave = viewModel::saveProfile,
                onDelete = viewModel::deleteProfile,
                onUse = viewModel::newKeystoreWithProfile,
                contentPadding = padding,
            )
            Screen.Settings -> SettingsScreen(contentPadding = padding)
            Screen.Generate -> FormScreen(
                state = state,
                onFormChange = viewModel::updateForm,
                onGenerateStorePassword = viewModel::generateStorePassword,
                onGenerateKeyPassword = viewModel::generateKeyPassword,
                onStepSelected = viewModel::goToStep,
                onApplyProfile = viewModel::applyProfile,
                onSaveProfile = viewModel::saveProfile,
                contentPadding = padding,
            )
            Screen.Import -> ImportScreen(
                state = state.importing,
                onFileChosen = viewModel::importFileChosen,
                onChange = viewModel::updateImport,
                onVerify = viewModel::verifyImport,
                contentPadding = padding,
            )
            Screen.Restore -> RestoreScreen(
                state = state.restore,
                onFileChosen = viewModel::backupFileChosen,
                onChange = viewModel::updateRestore,
                onRestore = viewModel::restoreBackup,
                contentPadding = padding,
            )
            is Screen.Details -> DetailsScreen(
                details = screen.details,
                backup = state.backup,
                onCreateBackup = viewModel::createBackup,
                onPendingBackupHandled = viewModel::pendingBackupHandled,
                vault = state.vault,
                onKeepInApp = viewModel::keepInApp,
                onKeystoreFileSaved = viewModel::keystoreFileSaved,
                tab = state.detailsTab,
                onTabSelected = viewModel::selectDetailsTab,
                contentPadding = padding,
            )
        }
    }
}

/** Copies [text] to the clipboard, flagging secrets so Android 13+ hides them in the preview. */
internal fun copyToClipboard(context: Context, label: String, text: String, sensitive: Boolean) {
    val clipboard = context.getSystemService(ClipboardManager::class.java)
    val clip = ClipData.newPlainText(label, text)
    if (sensitive) {
        clip.description.extras = PersistableBundle().apply {
            val key = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ClipDescription.EXTRA_IS_SENSITIVE
            } else {
                "android.content.extra.IS_SENSITIVE"
            }
            putBoolean(key, true)
        }
    }
    clipboard.setPrimaryClip(clip)
    // Android 13+ shows its own confirmation.
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
        Toast.makeText(context, context.getString(R.string.copied, label), Toast.LENGTH_SHORT).show()
    }
}
