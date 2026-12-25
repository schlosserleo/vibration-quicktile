package org.twinkspace.vibrationtile

import android.app.StatusBarManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Intent
import android.database.ContentObserver
import android.graphics.drawable.Icon
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.net.toUri
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import org.twinkspace.vibrationtile.data.AndroidSystemSettingsAdapter
import org.twinkspace.vibrationtile.data.TogglePreferences
import org.twinkspace.vibrationtile.data.ToggleResult
import org.twinkspace.vibrationtile.data.ToggleScope
import org.twinkspace.vibrationtile.data.VibrationController
import org.twinkspace.vibrationtile.shizuku.ShizukuSettingsBridge
import org.twinkspace.vibrationtile.shizuku.ShizukuState
import org.twinkspace.vibrationtile.tile.VibrationTileService
import org.twinkspace.vibrationtile.ui.MainScreen
import org.twinkspace.vibrationtile.ui.MainUiState
import org.twinkspace.vibrationtile.ui.theme.HapticTileTheme
import rikka.shizuku.Shizuku

class MainActivity : ComponentActivity() {

    private lateinit var prefs: TogglePreferences
    private lateinit var settingsAdapter: AndroidSystemSettingsAdapter
    private lateinit var controller: VibrationController

    private var uiState by mutableStateOf(MainUiState())
    private val snackbarHostState = SnackbarHostState()

    private val settingsObserver = object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean) {
            refreshState()
        }
    }

    private val shizukuPermissionListener =
        Shizuku.OnRequestPermissionResultListener { requestCode, _ ->
            if (requestCode == ShizukuSettingsBridge.PERMISSION_REQUEST_CODE) {
                runOnUiThread { refreshState() }
            }
        }

    private val shizukuBinderListener = Shizuku.OnBinderReceivedListener {
        runOnUiThread { refreshState() }
    }

    private val shizukuBinderDeadListener = Shizuku.OnBinderDeadListener {
        runOnUiThread { refreshState() }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        prefs = TogglePreferences(applicationContext)
        settingsAdapter = AndroidSystemSettingsAdapter(applicationContext)
        controller = VibrationController.create(applicationContext)

        Shizuku.addRequestPermissionResultListener(shizukuPermissionListener)
        Shizuku.addBinderReceivedListenerSticky(shizukuBinderListener)
        Shizuku.addBinderDeadListener(shizukuBinderDeadListener)

        val adbGrantCommand =
            "adb shell pm grant $packageName android.permission.WRITE_SECURE_SETTINGS"

        refreshState()

        setContent {
            HapticTileTheme {
                MainScreen(
                    state = uiState,
                    snackbarHostState = snackbarHostState,
                    adbGrantCommand = adbGrantCommand,
                    onToggle = ::handleToggle,
                    onScopeChange = ::handleScopeChange,
                    onHapticConfirmChange = ::handleHapticConfirmChange,
                    onAddTile = ::requestAddQuickSettingsTile,
                    onOpenSystemSettings = ::openSystemVibrationSettings,
                    onGrantWriteSettings = ::openWriteSettingsPermission,
                    onShizukuAction = ::handleShizukuAction,
                    onCopyAdbCommand = { copyToClipboard(adbGrantCommand) },
                )
            }
        }
    }

    override fun onStart() {
        super.onStart()
        registerSettingsObserver()
    }

    override fun onResume() {
        super.onResume()
        refreshState()
    }

    override fun onStop() {
        unregisterSettingsObserver()
        super.onStop()
    }

    override fun onDestroy() {
        Shizuku.removeRequestPermissionResultListener(shizukuPermissionListener)
        Shizuku.removeBinderReceivedListener(shizukuBinderListener)
        Shizuku.removeBinderDeadListener(shizukuBinderDeadListener)
        super.onDestroy()
    }

    private fun refreshState() {
        val scope = prefs.toggleScope
        uiState = uiState.copy(
            isEnabled = controller.isEnabled(scope),
            scope = scope,
            activeBackend = controller.predictedBackend(scope, prefs.lastWorkingMethod),
            canWriteSettings = settingsAdapter.canWriteSystemSettings(),
            hasWriteSecureSettings = settingsAdapter.hasWriteSecureSettings(),
            shizukuState = ShizukuSettingsBridge.getState(applicationContext),
            hapticConfirmOnEnable = prefs.hapticConfirmationOnEnable,
        )
    }

    private fun handleToggle(targetEnabled: Boolean) {
        if (uiState.isBusy) return
        val scope = prefs.toggleScope
        uiState = uiState.copy(isBusy = true)
        lifecycleScope.launch {
            try {
                when (val result = controller.setEnabled(scope, targetEnabled)) {
                    is ToggleResult.Success -> {
                        prefs.lastWorkingMethod = result.method
                        VibrationTileService.requestTileUpdate(applicationContext)
                        if (result.newValue && prefs.hapticConfirmationOnEnable) {
                            VibrationController.playEnableFeedback(applicationContext)
                        }
                    }

                    is ToggleResult.PermissionRequired -> {
                        snackbarHostState.showSnackbar(
                            getString(R.string.toggle_failed_message, result.settingKey),
                        )
                    }
                }
            } finally {
                uiState = uiState.copy(isBusy = false)
                refreshState()
            }
        }
    }

    private fun handleScopeChange(scope: ToggleScope) {
        prefs.toggleScope = scope
        refreshState()
        VibrationTileService.requestTileUpdate(applicationContext)
    }

    private fun handleHapticConfirmChange(enabled: Boolean) {
        prefs.hapticConfirmationOnEnable = enabled
        refreshState()
    }

    private fun requestAddQuickSettingsTile() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        val statusBarManager = getSystemService(StatusBarManager::class.java) ?: return
        statusBarManager.requestAddTileService(
            ComponentName(this, VibrationTileService::class.java),
            getString(R.string.tile_label),
            Icon.createWithResource(this, R.drawable.ic_vibration_on),
            mainExecutor,
        ) { result ->
            val msgRes = when (result) {
                StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED -> R.string.tile_added_toast
                StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED ->
                    R.string.tile_already_added_toast
                else -> null
            }
            if (msgRes != null) {
                Toast.makeText(this, getString(msgRes), Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun openSystemVibrationSettings() {
        val intent = Intent(Settings.ACTION_SOUND_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { startActivity(intent) }.onFailure {
            startActivity(Intent(Settings.ACTION_SETTINGS))
        }
    }

    private fun openWriteSettingsPermission() {
        val intent = Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS).apply {
            data = "package:$packageName".toUri()
        }
        startActivity(intent)
    }

    private fun handleShizukuAction() {
        when (ShizukuSettingsBridge.getState(applicationContext)) {
            ShizukuState.PERMISSION_REQUIRED -> {
                ShizukuSettingsBridge.requestPermission()
            }

            ShizukuState.NOT_RUNNING -> {
                packageManager.getLaunchIntentForPackage(ShizukuSettingsBridge.SHIZUKU_PACKAGE)
                    ?.let { startActivity(it) }
            }

            else -> Unit
        }
    }

    private fun copyToClipboard(command: String) {
        val clipboard = getSystemService(ClipboardManager::class.java)
        clipboard?.setPrimaryClip(ClipData.newPlainText("ADB command", command))
        Toast.makeText(this, getString(R.string.adb_copied_toast), Toast.LENGTH_SHORT).show()
    }

    private fun registerSettingsObserver() {
        try {
            contentResolver.registerContentObserver(
                Settings.System.getUriFor(ToggleScope.FULL_VIBRATION_AND_HAPTICS.settingKey),
                false,
                settingsObserver,
            )
            contentResolver.registerContentObserver(
                Settings.System.getUriFor(ToggleScope.TOUCH_HAPTICS_ONLY.settingKey),
                false,
                settingsObserver,
            )
        } catch (_: Throwable) {
        }
    }

    private fun unregisterSettingsObserver() {
        try {
            contentResolver.unregisterContentObserver(settingsObserver)
        } catch (_: Throwable) {
        }
    }
}
