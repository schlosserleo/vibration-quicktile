package org.twinkspace.vibrationtile.ui

import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import org.twinkspace.vibrationtile.R
import org.twinkspace.vibrationtile.data.BackendMethod
import org.twinkspace.vibrationtile.data.ToggleScope
import org.twinkspace.vibrationtile.shizuku.ShizukuState

data class MainUiState(
    val isEnabled: Boolean = true,
    val scope: ToggleScope = ToggleScope.defaultForDevice(),
    val activeBackend: BackendMethod = BackendMethod.NONE,
    val canWriteSettings: Boolean = false,
    val hasWriteSecureSettings: Boolean = false,
    val shizukuState: ShizukuState = ShizukuState.NOT_INSTALLED,
    val hapticConfirmOnEnable: Boolean = true,
    val isBusy: Boolean = false,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    state: MainUiState,
    snackbarHostState: SnackbarHostState,
    adbGrantCommand: String,
    onToggle: (Boolean) -> Unit,
    onScopeChange: (ToggleScope) -> Unit,
    onHapticConfirmChange: (Boolean) -> Unit,
    onAddTile: () -> Unit,
    onOpenSystemSettings: () -> Unit,
    onGrantWriteSettings: () -> Unit,
    onShizukuAction: () -> Unit,
    onCopyAdbCommand: () -> Unit,
) {
    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(R.string.app_name)) },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            StatusHeroCard(
                state = state,
                onToggle = onToggle,
                onHapticConfirmChange = onHapticConfirmChange,
            )

            QuickSettingsCard(
                onAddTile = onAddTile,
                onOpenSystemSettings = onOpenSystemSettings,
            )

            ModeSelectionCard(
                selectedScope = state.scope,
                onScopeChange = onScopeChange,
            )

            PermissionsCard(
                state = state,
                adbGrantCommand = adbGrantCommand,
                onGrantWriteSettings = onGrantWriteSettings,
                onShizukuAction = onShizukuAction,
                onCopyAdbCommand = onCopyAdbCommand,
            )

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun StatusHeroCard(
    state: MainUiState,
    onToggle: (Boolean) -> Unit,
    onHapticConfirmChange: (Boolean) -> Unit,
) {
    val containerColor = if (state.isEnabled) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceVariant
    }
    val contentColor = if (state.isEnabled) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    val statusText = when (state.scope) {
        ToggleScope.FULL_VIBRATION_AND_HAPTICS -> if (state.isEnabled) {
            stringResource(R.string.status_enabled)
        } else {
            stringResource(R.string.status_disabled)
        }

        ToggleScope.TOUCH_HAPTICS_ONLY -> if (state.isEnabled) {
            stringResource(R.string.status_touch_enabled)
        } else {
            stringResource(R.string.status_touch_disabled)
        }
    }

    val backendName = when (state.activeBackend) {
        BackendMethod.DIRECT -> stringResource(R.string.backend_direct)
        BackendMethod.SHIZUKU -> stringResource(R.string.backend_shizuku)
        BackendMethod.ROOT -> stringResource(R.string.backend_root)
        BackendMethod.NONE -> stringResource(R.string.backend_none)
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = containerColor,
            contentColor = contentColor,
        ),
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Vibration,
                        contentDescription = null,
                        modifier = Modifier.size(32.dp),
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column {
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(R.string.backend_label, backendName),
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
                Switch(
                    checked = state.isEnabled,
                    enabled = !state.isBusy,
                    onCheckedChange = onToggle,
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = contentColor.copy(alpha = 0.2f))
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(R.string.haptic_feedback_on_enable),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f),
                )
                Switch(
                    checked = state.hapticConfirmOnEnable,
                    onCheckedChange = onHapticConfirmChange,
                )
            }
        }
    }
}

@Composable
private fun QuickSettingsCard(
    onAddTile: () -> Unit,
    onOpenSystemSettings: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = stringResource(R.string.section_quick_settings),
                style = MaterialTheme.typography.titleMedium,
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                Button(
                    onClick = onAddTile,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.add_tile_button))
                }
            } else {
                Text(
                    text = stringResource(R.string.add_tile_manual_hint),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }

            OutlinedButton(
                onClick = onOpenSystemSettings,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Rounded.Settings, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.open_system_settings))
            }
        }
    }
}

@Composable
private fun ModeSelectionCard(
    selectedScope: ToggleScope,
    onScopeChange: (ToggleScope) -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(R.string.section_mode),
                style = MaterialTheme.typography.titleMedium,
            )

            ScopeOptionRow(
                title = stringResource(R.string.mode_full_title),
                description = stringResource(R.string.mode_full_desc),
                selected = selectedScope == ToggleScope.FULL_VIBRATION_AND_HAPTICS,
                onClick = { onScopeChange(ToggleScope.FULL_VIBRATION_AND_HAPTICS) },
            )

            HorizontalDivider()

            ScopeOptionRow(
                title = stringResource(R.string.mode_touch_title),
                description = stringResource(R.string.mode_touch_desc),
                selected = selectedScope == ToggleScope.TOUCH_HAPTICS_ONLY,
                onClick = { onScopeChange(ToggleScope.TOUCH_HAPTICS_ONLY) },
            )
        }
    }
}

@Composable
private fun ScopeOptionRow(
    title: String,
    description: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectable(selected = selected, onClick = onClick, role = Role.RadioButton)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.Top,
    ) {
        RadioButton(selected = selected, onClick = null)
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge)
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun PermissionsCard(
    state: MainUiState,
    adbGrantCommand: String,
    onGrantWriteSettings: () -> Unit,
    onShizukuAction: () -> Unit,
    onCopyAdbCommand: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.section_permissions),
                style = MaterialTheme.typography.titleMedium,
            )

            // 1. WRITE_SETTINGS (sufficient on Pixel / AOSP Android 13+)
            PermissionRow(
                title = stringResource(R.string.perm_write_settings_title),
                subtitle = stringResource(R.string.perm_write_settings_desc),
                granted = state.canWriteSettings,
                actionLabel = if (state.canWriteSettings) {
                    stringResource(R.string.action_granted)
                } else {
                    stringResource(R.string.action_grant)
                },
                onAction = onGrantWriteSettings,
            )

            HorizontalDivider()

            // 2. Shizuku (optional fallback for restricted OEM ROMs)
            val shizukuSubtitle = when (state.shizukuState) {
                ShizukuState.READY -> stringResource(R.string.perm_shizuku_ready)
                ShizukuState.PERMISSION_REQUIRED -> stringResource(R.string.perm_shizuku_needs_auth)
                ShizukuState.NOT_RUNNING -> stringResource(R.string.perm_shizuku_not_running)
                ShizukuState.NOT_INSTALLED -> stringResource(R.string.perm_shizuku_not_installed)
            }
            PermissionRow(
                title = stringResource(R.string.perm_shizuku_title),
                subtitle = shizukuSubtitle,
                granted = state.shizukuState == ShizukuState.READY,
                actionLabel = when (state.shizukuState) {
                    ShizukuState.READY -> stringResource(R.string.action_granted)
                    ShizukuState.PERMISSION_REQUIRED -> stringResource(R.string.action_authorize)
                    ShizukuState.NOT_RUNNING -> stringResource(R.string.action_open_shizuku)
                    ShizukuState.NOT_INSTALLED -> null
                },
                onAction = onShizukuAction,
            )

            HorizontalDivider()

            // 3. ADB WRITE_SECURE_SETTINGS
            PermissionRow(
                title = stringResource(R.string.perm_adb_title),
                subtitle = stringResource(R.string.perm_adb_desc),
                granted = state.hasWriteSecureSettings,
                actionLabel = if (state.hasWriteSecureSettings) {
                    stringResource(R.string.action_granted)
                } else {
                    stringResource(R.string.action_copy_adb)
                },
                onAction = onCopyAdbCommand,
            )

            if (!state.hasWriteSecureSettings) {
                Surface(
                    onClick = onCopyAdbCommand,
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = adbGrantCommand,
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PermissionRow(
    title: String,
    subtitle: String,
    granted: Boolean,
    actionLabel: String?,
    onAction: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            imageVector = if (granted) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
            contentDescription = null,
            tint = if (granted) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (actionLabel != null) {
            FilledTonalButton(
                onClick = onAction,
                enabled = !granted,
            ) {
                Text(actionLabel)
            }
        }
    }
}
