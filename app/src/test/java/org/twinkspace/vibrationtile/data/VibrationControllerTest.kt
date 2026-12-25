package org.twinkspace.vibrationtile.data

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.twinkspace.vibrationtile.shizuku.ShizukuState

class VibrationControllerTest {

    @Test
    fun `touch haptics uses direct write when WRITE_SETTINGS is granted`() = runTest {
        val settings = FakeSystemSettingsAdapter(
            initialValues = mutableMapOf("haptic_feedback_enabled" to 1),
            canWrite = true,
            allowDirectKeys = setOf("haptic_feedback_enabled"),
        )
        val shizuku = FakeShizukuAdapter(settings, ShizukuState.NOT_INSTALLED)
        val controller = VibrationController(settings, shizuku)

        assertTrue(controller.isEnabled(ToggleScope.TOUCH_HAPTICS_ONLY))

        val offResult = controller.toggle(ToggleScope.TOUCH_HAPTICS_ONLY)
        assertEquals(ToggleResult.Success(false, BackendMethod.DIRECT), offResult)
        assertFalse(controller.isEnabled(ToggleScope.TOUCH_HAPTICS_ONLY))

        val onResult = controller.toggle(ToggleScope.TOUCH_HAPTICS_ONLY)
        assertEquals(ToggleResult.Success(true, BackendMethod.DIRECT), onResult)
        assertTrue(controller.isEnabled(ToggleScope.TOUCH_HAPTICS_ONLY))
    }

    @Test
    fun `global vibrate_on falls back from blocked direct write to Shizuku`() = runTest {
        val settings = FakeSystemSettingsAdapter(
            initialValues = mutableMapOf("vibrate_on" to 1),
            canWrite = true,
            allowDirectKeys = setOf("haptic_feedback_enabled"), // simulates Pixel Android 15/16 blocking vibrate_on
        )
        val shizuku = FakeShizukuAdapter(settings, ShizukuState.READY)
        val controller = VibrationController(settings, shizuku)

        val result = controller.toggle(ToggleScope.FULL_VIBRATION_AND_HAPTICS)
        assertEquals(ToggleResult.Success(false, BackendMethod.SHIZUKU), result)
        assertEquals(0, settings.values["vibrate_on"])
    }

    @Test
    fun `falls back to root when direct fails and Shizuku is unavailable`() = runTest {
        val settings = FakeSystemSettingsAdapter(
            initialValues = mutableMapOf("vibrate_on" to 0),
            canWrite = false,
            rootAvailable = true,
        )
        val shizuku = FakeShizukuAdapter(settings, ShizukuState.NOT_RUNNING)
        val controller = VibrationController(settings, shizuku)

        val result = controller.toggle(ToggleScope.FULL_VIBRATION_AND_HAPTICS)
        assertEquals(ToggleResult.Success(true, BackendMethod.ROOT), result)
        assertEquals(1, settings.values["vibrate_on"])
    }

    @Test
    fun `returns PermissionRequired when no backend can write vibrate_on`() = runTest {
        val settings = FakeSystemSettingsAdapter(
            initialValues = mutableMapOf("vibrate_on" to 1),
            canWrite = true,
            allowDirectKeys = emptySet(),
            rootAvailable = false,
        )
        val shizuku = FakeShizukuAdapter(settings, ShizukuState.PERMISSION_REQUIRED)
        val controller = VibrationController(settings, shizuku)

        val result = controller.toggle(ToggleScope.FULL_VIBRATION_AND_HAPTICS)
        assertEquals(ToggleResult.PermissionRequired("vibrate_on"), result)
        assertEquals(1, settings.values["vibrate_on"])
    }

    @Test
    fun `silent OEM ignore on direct write falls through to Shizuku via readback verification`() = runTest {
        val settings = FakeSystemSettingsAdapter(
            initialValues = mutableMapOf("vibrate_on" to 1),
            canWrite = true,
            allowDirectKeys = emptySet(),
            silentDirectIgnore = true,
        )
        val shizuku = FakeShizukuAdapter(settings, ShizukuState.READY)
        val controller = VibrationController(settings, shizuku)

        val result = controller.setEnabled(ToggleScope.FULL_VIBRATION_AND_HAPTICS, false)
        assertEquals(ToggleResult.Success(false, BackendMethod.SHIZUKU), result)
        assertEquals(0, settings.values["vibrate_on"])
    }

    @Test
    fun `predictedBackend selects best available method per scope`() {
        val settingsWithDirect = FakeSystemSettingsAdapter(
            canWrite = true,
            hasSecure = false,
            rootAvailable = false,
        )
        val shizukuReady = FakeShizukuAdapter(settingsWithDirect, ShizukuState.READY)
        val controller = VibrationController(settingsWithDirect, shizukuReady)

        assertEquals(
            BackendMethod.DIRECT,
            controller.predictedBackend(ToggleScope.TOUCH_HAPTICS_ONLY),
        )
        assertEquals(
            BackendMethod.DIRECT,
            controller.predictedBackend(ToggleScope.FULL_VIBRATION_AND_HAPTICS),
        )
        assertEquals(
            BackendMethod.SHIZUKU,
            controller.predictedBackend(
                ToggleScope.FULL_VIBRATION_AND_HAPTICS,
                lastWorkingMethod = BackendMethod.SHIZUKU,
            ),
        )

        val settingsWithoutDirect = FakeSystemSettingsAdapter(canWrite = false)
        val controllerNoDirect = VibrationController(
            settingsWithoutDirect,
            FakeShizukuAdapter(settingsWithoutDirect, ShizukuState.READY),
        )
        assertEquals(
            BackendMethod.SHIZUKU,
            controllerNoDirect.predictedBackend(ToggleScope.FULL_VIBRATION_AND_HAPTICS),
        )
    }

    private class FakeSystemSettingsAdapter(
        initialValues: MutableMap<String, Int> = mutableMapOf(),
        private val canWrite: Boolean = false,
        private val hasSecure: Boolean = false,
        private val allowDirectKeys: Set<String> = setOf("vibrate_on", "haptic_feedback_enabled"),
        private val silentDirectIgnore: Boolean = false,
        private val rootAvailable: Boolean = false,
    ) : SystemSettingsAdapter {
        val values = initialValues

        override fun getSystemInt(key: String, defaultValue: Int): Int =
            values[key] ?: defaultValue

        override fun putSystemIntDirect(key: String, value: Int): Boolean {
            if (!canWrite) return false
            if (silentDirectIgnore) return true // claims success without changing value
            if (key !in allowDirectKeys) return false
            values[key] = value
            return true
        }

        override fun canWriteSystemSettings(): Boolean = canWrite
        override fun hasWriteSecureSettings(): Boolean = hasSecure
        override fun isRootAvailable(): Boolean = rootAvailable

        override suspend fun putSystemIntRoot(key: String, value: Int): Boolean {
            if (!rootAvailable) return false
            values[key] = value
            return true
        }
    }

    private class FakeShizukuAdapter(
        private val settings: FakeSystemSettingsAdapter,
        private val state: ShizukuState,
    ) : ShizukuSettingsAdapter {
        override fun getState(): ShizukuState = state

        override suspend fun putSystemInt(key: String, value: Int): Boolean {
            if (state != ShizukuState.READY) return false
            settings.values[key] = value
            return true
        }
    }
}
