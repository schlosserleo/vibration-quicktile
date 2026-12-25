package org.twinkspace.vibrationtile.tile

import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.database.ContentObserver
import android.graphics.drawable.Icon
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import android.util.Log
import android.widget.Toast
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import org.twinkspace.vibrationtile.MainActivity
import org.twinkspace.vibrationtile.R
import org.twinkspace.vibrationtile.data.BackendMethod
import org.twinkspace.vibrationtile.data.TogglePreferences
import org.twinkspace.vibrationtile.data.ToggleResult
import org.twinkspace.vibrationtile.data.ToggleScope
import org.twinkspace.vibrationtile.data.VibrationController

class VibrationTileService : TileService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var prefs: TogglePreferences
    private lateinit var controller: VibrationController
    private var isToggling = false

    private val settingsObserver = object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean) {
            refreshTile()
        }
    }

    override fun onCreate() {
        super.onCreate()
        prefs = TogglePreferences(applicationContext)
        controller = VibrationController.create(applicationContext)
    }

    override fun onStartListening() {
        super.onStartListening()
        registerSettingsObserver()
        refreshTile()
    }

    override fun onStopListening() {
        unregisterSettingsObserver()
        super.onStopListening()
    }

    override fun onClick() {
        super.onClick()
        if (isToggling) return

        val scope = prefs.toggleScope
        isToggling = true
        serviceScope.launch {
            try {
                when (val result = controller.toggle(scope)) {
                    is ToggleResult.Success -> {
                        Log.d(TAG, "Toggled ${scope.settingKey} -> ${result.newValue} via ${result.method}")
                        prefs.lastWorkingMethod = result.method
                        refreshTile(overrideEnabled = result.newValue)
                        if (result.newValue && prefs.hapticConfirmationOnEnable) {
                            VibrationController.playEnableFeedback(applicationContext)
                        }
                    }

                    is ToggleResult.PermissionRequired -> {
                        refreshTile()
                        Toast.makeText(
                            applicationContext,
                            getString(R.string.permission_required_toast),
                            Toast.LENGTH_LONG,
                        ).show()
                        if (isLocked) {
                            unlockAndRun { openSetupActivity() }
                        } else {
                            openSetupActivity()
                        }
                    }
                }
            } finally {
                isToggling = false
            }
        }
    }

    override fun onDestroy() {
        unregisterSettingsObserver()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun refreshTile(overrideEnabled: Boolean? = null) {
        val tile = qsTile ?: return
        val scope = prefs.toggleScope
        val enabled = overrideEnabled ?: controller.isEnabled(scope)
        val backend = controller.predictedBackend(scope, prefs.lastWorkingMethod)

        tile.label = getString(R.string.tile_label)
        tile.icon = Icon.createWithResource(
            this,
            if (enabled) R.drawable.ic_vibration_on else R.drawable.ic_vibration_off,
        )
        tile.state = if (enabled) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.subtitle = when {
            backend == BackendMethod.NONE -> getString(R.string.tile_needs_setup)
            enabled -> getString(R.string.tile_state_on)
            else -> getString(R.string.tile_state_off)
        }
        tile.updateTile()
    }

    private fun openSetupActivity() {
        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val pendingIntent = PendingIntent.getActivity(
                this,
                0,
                intent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            startActivityAndCollapse(pendingIntent)
        } else {
            @Suppress("DEPRECATION")
            startActivityAndCollapse(intent)
        }
    }

    private fun registerSettingsObserver() {
        runCatching {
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
        }
    }

    private fun unregisterSettingsObserver() {
        runCatching { contentResolver.unregisterContentObserver(settingsObserver) }
    }

    companion object {
        private const val TAG = "VibrationTileService"

        fun requestTileUpdate(context: Context) {
            runCatching {
                requestListeningState(
                    context.applicationContext,
                    ComponentName(context.applicationContext, VibrationTileService::class.java),
                )
            }
        }
    }
}
