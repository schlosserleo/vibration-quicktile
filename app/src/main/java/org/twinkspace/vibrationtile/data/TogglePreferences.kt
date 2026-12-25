package org.twinkspace.vibrationtile.data

import android.content.Context
import android.os.Build
import androidx.core.content.edit

enum class ToggleScope(val settingKey: String) {
    FULL_VIBRATION_AND_HAPTICS("vibrate_on"),
    TOUCH_HAPTICS_ONLY("haptic_feedback_enabled"),
    ;

    companion object {
        fun defaultForDevice(sdkInt: Int = Build.VERSION.SDK_INT): ToggleScope =
            if (sdkInt >= Build.VERSION_CODES.TIRAMISU) {
                FULL_VIBRATION_AND_HAPTICS
            } else {
                TOUCH_HAPTICS_ONLY
            }

        fun fromStorage(raw: String?, sdkInt: Int = Build.VERSION.SDK_INT): ToggleScope =
            entries.firstOrNull { it.name == raw } ?: defaultForDevice(sdkInt)
    }
}

class TogglePreferences(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var toggleScope: ToggleScope
        get() = ToggleScope.fromStorage(prefs.getString(KEY_SCOPE, null))
        set(value) {
            prefs.edit { putString(KEY_SCOPE, value.name) }
        }

    var hapticConfirmationOnEnable: Boolean
        get() = prefs.getBoolean(KEY_HAPTIC_CONFIRM, true)
        set(value) {
            prefs.edit { putBoolean(KEY_HAPTIC_CONFIRM, value) }
        }

    var lastWorkingMethod: BackendMethod?
        get() = prefs.getString(KEY_LAST_METHOD, null)?.let { raw ->
            BackendMethod.entries.firstOrNull { it.name == raw }
        }
        set(value) {
            prefs.edit { putString(KEY_LAST_METHOD, value?.name) }
        }

    companion object {
        private const val PREFS_NAME = "haptic_tile_prefs"
        private const val KEY_SCOPE = "toggle_scope"
        private const val KEY_HAPTIC_CONFIRM = "haptic_confirm"
        private const val KEY_LAST_METHOD = "last_working_method"
    }
}
