package org.twinkspace.vibrationtile.shizuku

import android.content.Context
import android.util.Log
import androidx.annotation.Keep
import org.twinkspace.vibrationtile.ISettingsUserService
import java.util.concurrent.TimeUnit
import kotlin.system.exitProcess

/**
 * Runs inside Shizuku's privileged app_process (UID 2000 shell or UID 0 root).
 * Strictly allowlists the vibration settings keys it can read or mutate.
 */
@Keep
class SettingsUserService : ISettingsUserService.Stub {

    @Keep
    constructor()

    @Keep
    constructor(@Suppress("UNUSED_PARAMETER") context: Context)

    override fun destroy() {
        exitProcess(0)
    }

    override fun putSystemInt(key: String?, value: Int): Boolean {
        if (key == null || key !in ALLOWED_KEYS || (value != 0 && value != 1)) {
            Log.w(TAG, "Rejected disallowed setting write: key=$key value=$value")
            return false
        }

        return try {
            val process = ProcessBuilder("settings", "put", "system", key, value.toString())
                .redirectErrorStream(true)
                .start()
            val output = process.inputStream.bufferedReader().use { it.readText() }
            val finished = process.waitFor(COMMAND_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            if (!finished) {
                process.destroyForcibly()
                Log.e(TAG, "settings put timed out for $key")
                return false
            }
            if (process.exitValue() != 0) {
                Log.e(TAG, "settings put failed (${process.exitValue()}): $output")
                false
            } else {
                true
            }
        } catch (t: Throwable) {
            Log.e(TAG, "Exception while writing $key=$value", t)
            false
        }
    }

    override fun getSystemInt(key: String?, defaultValue: Int): Int {
        if (key == null || key !in ALLOWED_KEYS) return defaultValue

        return try {
            val process = ProcessBuilder("settings", "get", "system", key)
                .redirectErrorStream(true)
                .start()
            val output = process.inputStream.bufferedReader().use { it.readText().trim() }
            val finished = process.waitFor(COMMAND_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            if (!finished) {
                process.destroyForcibly()
                return defaultValue
            }
            output.toIntOrNull() ?: defaultValue
        } catch (t: Throwable) {
            Log.e(TAG, "Exception while reading $key", t)
            defaultValue
        }
    }

    companion object {
        private const val TAG = "SettingsUserService"
        private const val COMMAND_TIMEOUT_SECONDS = 3L
        private val ALLOWED_KEYS = setOf("vibrate_on", "haptic_feedback_enabled")
    }
}
