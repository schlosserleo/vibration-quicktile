package org.twinkspace.vibrationtile.data

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlinx.coroutines.delay
import org.twinkspace.vibrationtile.shizuku.ShizukuState

class VibrationController(
    private val settings: SystemSettingsAdapter,
    private val shizuku: ShizukuSettingsAdapter,
) {
    fun isEnabled(scope: ToggleScope): Boolean =
        settings.getSystemInt(scope.settingKey, 1) != 0

    fun predictedBackend(
        scope: ToggleScope,
        lastWorkingMethod: BackendMethod? = null,
    ): BackendMethod {
        val canDirectWrite = settings.canWriteSystemSettings()
        val hasSecure = settings.hasWriteSecureSettings()
        val shizukuReady = shizuku.getState() == ShizukuState.READY
        val rootReady = settings.isRootAvailable()

        return when (scope) {
            ToggleScope.TOUCH_HAPTICS_ONLY -> when {
                canDirectWrite -> BackendMethod.DIRECT
                shizukuReady -> BackendMethod.SHIZUKU
                rootReady -> BackendMethod.ROOT
                else -> BackendMethod.NONE
            }

            ToggleScope.FULL_VIBRATION_AND_HAPTICS -> when {
                lastWorkingMethod == BackendMethod.DIRECT && canDirectWrite -> BackendMethod.DIRECT
                canDirectWrite && hasSecure -> BackendMethod.DIRECT
                shizukuReady -> BackendMethod.SHIZUKU
                rootReady -> BackendMethod.ROOT
                canDirectWrite -> BackendMethod.DIRECT
                else -> BackendMethod.NONE
            }
        }
    }

    suspend fun toggle(scope: ToggleScope): ToggleResult {
        val target = !isEnabled(scope)
        return setEnabled(scope, target)
    }

    suspend fun setEnabled(scope: ToggleScope, enabled: Boolean): ToggleResult {
        val key = scope.settingKey
        val targetInt = if (enabled) 1 else 0

        // 1. Try direct ContentResolver write first (works for touch haptics and permissive/ADB-granted ROMs)
        if (settings.canWriteSystemSettings()) {
            val wrote = settings.putSystemIntDirect(key, targetInt)
            if (wrote && verifyWritten(key, targetInt)) {
                return ToggleResult.Success(enabled, BackendMethod.DIRECT)
            }
        }

        // 2. Try Shizuku UserService (shell/root privileges — reliable on Pixel Android 13-16)
        if (shizuku.getState() == ShizukuState.READY) {
            val wrote = shizuku.putSystemInt(key, targetInt)
            if (wrote && verifyWritten(key, targetInt)) {
                return ToggleResult.Success(enabled, BackendMethod.SHIZUKU)
            }
        }

        // 3. Try Root (su) fallback if present
        if (settings.isRootAvailable()) {
            val wrote = settings.putSystemIntRoot(key, targetInt)
            if (wrote && verifyWritten(key, targetInt)) {
                return ToggleResult.Success(enabled, BackendMethod.ROOT)
            }
        }

        return ToggleResult.PermissionRequired(key)
    }

    private fun verifyWritten(key: String, expected: Int): Boolean =
        settings.getSystemInt(key, -1) == expected

    companion object {
        fun create(context: Context): VibrationController = VibrationController(
            settings = AndroidSystemSettingsAdapter(context),
            shizuku = AndroidShizukuSettingsAdapter(context),
        )

        suspend fun playEnableFeedback(context: Context) {
            // Brief settle time so VibratorManagerService picks up vibrate_on=1 before buzzing
            delay(75)
            runCatching {
                val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    context.getSystemService(VibratorManager::class.java)?.defaultVibrator
                } else {
                    @Suppress("DEPRECATION")
                    context.getSystemService(Vibrator::class.java)
                }
                vibrator?.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK))
            }
        }
    }
}
