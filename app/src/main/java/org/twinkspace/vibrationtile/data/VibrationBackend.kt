package org.twinkspace.vibrationtile.data

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.Settings
import android.util.Log
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.twinkspace.vibrationtile.shizuku.ShizukuSettingsBridge
import org.twinkspace.vibrationtile.shizuku.ShizukuState
import java.io.File
import java.util.concurrent.TimeUnit

enum class BackendMethod {
    DIRECT,
    SHIZUKU,
    ROOT,
    NONE,
}

sealed interface ToggleResult {
    data class Success(
        val newValue: Boolean,
        val method: BackendMethod,
    ) : ToggleResult

    data class PermissionRequired(
        val settingKey: String,
    ) : ToggleResult
}

interface SystemSettingsAdapter {
    fun getSystemInt(key: String, defaultValue: Int): Int
    fun putSystemIntDirect(key: String, value: Int): Boolean
    fun canWriteSystemSettings(): Boolean
    fun hasWriteSecureSettings(): Boolean
    fun isRootAvailable(): Boolean
    suspend fun putSystemIntRoot(key: String, value: Int): Boolean
}

interface ShizukuSettingsAdapter {
    fun getState(): ShizukuState
    suspend fun putSystemInt(key: String, value: Int): Boolean
}

class AndroidSystemSettingsAdapter(context: Context) : SystemSettingsAdapter {
    private val appContext = context.applicationContext

    override fun getSystemInt(key: String, defaultValue: Int): Int =
        runCatching {
            Settings.System.getInt(appContext.contentResolver, key, defaultValue)
        }.getOrDefault(defaultValue)

    override fun putSystemIntDirect(key: String, value: Int): Boolean =
        try {
            Settings.System.putInt(appContext.contentResolver, key, value)
        } catch (t: Throwable) {
            Log.w(TAG, "Direct putSystemInt($key=$value) failed: ${t.javaClass.simpleName}: ${t.message}")
            false
        }

    override fun canWriteSystemSettings(): Boolean =
        runCatching { Settings.System.canWrite(appContext) }.getOrDefault(false)

    override fun hasWriteSecureSettings(): Boolean =
        ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.WRITE_SECURE_SETTINGS,
        ) == PackageManager.PERMISSION_GRANTED

    override fun isRootAvailable(): Boolean =
        SU_PATHS.any { File(it).canExecute() }

    override suspend fun putSystemIntRoot(key: String, value: Int): Boolean =
        withContext(Dispatchers.IO) {
            if (key !in ALLOWED_KEYS || (value != 0 && value != 1)) return@withContext false
            runCatching {
                val process = ProcessBuilder("su", "-c", "settings put system $key $value")
                    .redirectErrorStream(true)
                    .start()
                process.inputStream.bufferedReader().use { reader ->
                    while (reader.readLine() != null) {
                        // Drain output to avoid blocking child process
                    }
                }
                val finished = process.waitFor(3, TimeUnit.SECONDS)
                if (!finished) {
                    process.destroyForcibly()
                    false
                } else {
                    process.exitValue() == 0
                }
            }.getOrDefault(false)
        }

    companion object {
        private const val TAG = "VibrationBackend"
        private val ALLOWED_KEYS = setOf("vibrate_on", "haptic_feedback_enabled")
        private val SU_PATHS = listOf(
            "/system/bin/su",
            "/system/xbin/su",
            "/sbin/su",
            "/su/bin/su",
            "/data/adb/ksu/bin/su",
            "/data/adb/ap/bin/su",
        )
    }
}

class AndroidShizukuSettingsAdapter(context: Context) : ShizukuSettingsAdapter {
    private val appContext = context.applicationContext

    override fun getState(): ShizukuState = ShizukuSettingsBridge.getState(appContext)

    override suspend fun putSystemInt(key: String, value: Int): Boolean =
        ShizukuSettingsBridge.putSystemInt(appContext, key, value)
}
