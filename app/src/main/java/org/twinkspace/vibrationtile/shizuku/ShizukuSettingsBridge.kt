package org.twinkspace.vibrationtile.shizuku

import android.content.ComponentName
import android.content.Context
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.Build
import android.os.IBinder
import android.util.Log
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.twinkspace.vibrationtile.BuildConfig
import org.twinkspace.vibrationtile.ISettingsUserService
import rikka.shizuku.Shizuku

enum class ShizukuState {
    NOT_INSTALLED,
    NOT_RUNNING,
    PERMISSION_REQUIRED,
    READY,
}

object ShizukuSettingsBridge {
    private const val TAG = "ShizukuSettingsBridge"
    const val SHIZUKU_PACKAGE = "moe.shizuku.privileged.api"
    const val PERMISSION_REQUEST_CODE = 4201
    private const val BIND_TIMEOUT_MS = 3_500L

    private val mutex = Mutex()

    @Volatile
    private var cachedService: ISettingsUserService? = null

    fun isShizukuInstalled(context: Context): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(
                    SHIZUKU_PACKAGE,
                    PackageManager.PackageInfoFlags.of(0),
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(SHIZUKU_PACKAGE, 0)
            }
            true
        } catch (_: PackageManager.NameNotFoundException) {
            false
        }
    }

    fun getState(context: Context): ShizukuState {
        val binderAlive = runCatching { Shizuku.pingBinder() }.getOrDefault(false)
        if (!binderAlive) {
            return if (isShizukuInstalled(context)) {
                ShizukuState.NOT_RUNNING
            } else {
                ShizukuState.NOT_INSTALLED
            }
        }
        val preV11 = runCatching { Shizuku.isPreV11() }.getOrDefault(true)
        if (preV11) return ShizukuState.NOT_RUNNING

        val granted = runCatching {
            Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
        }.getOrDefault(false)

        return if (granted) ShizukuState.READY else ShizukuState.PERMISSION_REQUIRED
    }

    fun requestPermission(): Boolean {
        return runCatching {
            if (!Shizuku.pingBinder() || Shizuku.isPreV11()) return false
            if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) return true
            Shizuku.requestPermission(PERMISSION_REQUEST_CODE)
            true
        }.getOrDefault(false)
    }

    suspend fun putSystemInt(context: Context, key: String, value: Int): Boolean =
        withContext(Dispatchers.IO) {
            if (getState(context) != ShizukuState.READY) return@withContext false

            mutex.withLock {
                val appContext = context.applicationContext
                repeat(2) { attempt ->
                    val service = getOrBindServiceLocked(appContext) ?: return@withContext false
                    try {
                        return@withContext service.putSystemInt(key, value)
                    } catch (t: Throwable) {
                        Log.w(TAG, "Shizuku IPC failed on attempt ${attempt + 1}", t)
                        cachedService = null
                    }
                }
                false
            }
        }

    private suspend fun getOrBindServiceLocked(context: Context): ISettingsUserService? {
        val existing = cachedService
        if (existing != null && runCatching { existing.asBinder().pingBinder() }.getOrDefault(false)) {
            return existing
        }

        val deferred = CompletableDeferred<ISettingsUserService?>()
        val connection = object : ServiceConnection {
            override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
                val svc = if (binder != null && binder.pingBinder()) {
                    ISettingsUserService.Stub.asInterface(binder)
                } else {
                    null
                }
                cachedService = svc
                if (!deferred.isCompleted) {
                    deferred.complete(svc)
                }
            }

            override fun onServiceDisconnected(name: ComponentName?) {
                cachedService = null
                if (!deferred.isCompleted) {
                    deferred.complete(null)
                }
            }
        }

        val args = Shizuku.UserServiceArgs(
            ComponentName(context.packageName, SettingsUserService::class.java.name),
        )
            .daemon(false)
            .processNameSuffix("settings_service")
            .debuggable(BuildConfig.DEBUG)
            .version(BuildConfig.VERSION_CODE)

        return try {
            Shizuku.bindUserService(args, connection)
            withTimeoutOrNull(BIND_TIMEOUT_MS) { deferred.await() }
        } catch (t: Throwable) {
            Log.e(TAG, "Failed to bind Shizuku UserService", t)
            cachedService = null
            null
        }
    }
}
