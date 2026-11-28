package com.example.system

import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.os.BatteryManager
import android.os.Build
import android.provider.AlarmClock
import android.provider.MediaStore
import android.provider.Settings
import android.util.Log
import com.example.R

private const val TAG = "DeviceController"

enum class DeviceActionType(val isSystemControl: Boolean) {
    LOCK_SCREEN(true),
    FLASHLIGHT_ON(true),
    FLASHLIGHT_OFF(true),
    VOLUME_UP(true),
    VOLUME_DOWN(true),
    MUTE_MEDIA(true),
    OPEN_WIFI_SETTINGS(true),
    OPEN_BLUETOOTH_SETTINGS(true),
    OPEN_SYSTEM_SETTINGS(true),
    OPEN_CAMERA(true),
    OPEN_DIALER(true),
    OPEN_ALARM(true),
    CHECK_BATTERY(false),
    CHAT_REPLY(false)
}

sealed interface DeviceActionOutcome {
    data class Executed(val gujaratiNote: String? = null) : DeviceActionOutcome
    data object NeedsDeviceAdmin : DeviceActionOutcome
    data class Failed(val reasonGujarati: String) : DeviceActionOutcome
}

class DeviceController(private val context: Context) {

    private val appContext = context.applicationContext
    private val devicePolicyManager =
        appContext.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
    private val adminComponent =
        ComponentName(appContext, VaaniDeviceAdminReceiver::class.java)

    fun isDeviceAdminActive(): Boolean =
        devicePolicyManager.isAdminActive(adminComponent)

    fun buildEnableDeviceAdminIntent(): Intent {
        return Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
            putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, adminComponent)
            putExtra(
                DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                appContext.getString(R.string.device_admin_explanation)
            )
        }
    }

    fun disableDeviceAdmin() {
        if (isDeviceAdminActive()) {
            devicePolicyManager.removeActiveAdmin(adminComponent)
        }
    }

    fun execute(action: DeviceActionType): DeviceActionOutcome {
        return when (action) {
            DeviceActionType.LOCK_SCREEN -> lockDeviceScreen()
            DeviceActionType.FLASHLIGHT_ON -> setTorch(true)
            DeviceActionType.FLASHLIGHT_OFF -> setTorch(false)
            DeviceActionType.VOLUME_UP -> adjustVolume(AudioManager.ADJUST_RAISE)
            DeviceActionType.VOLUME_DOWN -> adjustVolume(AudioManager.ADJUST_LOWER)
            DeviceActionType.MUTE_MEDIA -> adjustVolume(AudioManager.ADJUST_MUTE)
            DeviceActionType.OPEN_WIFI_SETTINGS -> openWifiPanelOrSettings()
            DeviceActionType.OPEN_BLUETOOTH_SETTINGS -> launchActivityIntent(
                Intent(Settings.ACTION_BLUETOOTH_SETTINGS),
                "બ્લૂટૂથ સેટિંગ્સ ખોલી શકાયા નહીં."
            )
            DeviceActionType.OPEN_SYSTEM_SETTINGS -> launchActivityIntent(
                Intent(Settings.ACTION_SETTINGS),
                "સિસ્ટમ સેટિંગ્સ ખોલી શકાયા નહીં."
            )
            DeviceActionType.OPEN_CAMERA -> launchActivityIntent(
                Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA),
                "કેમેરા એપ મળી નથી."
            )
            DeviceActionType.OPEN_DIALER -> launchActivityIntent(
                Intent(Intent.ACTION_DIAL),
                "ફોન ડાયલર ખોલી શકાયું નહીં."
            )
            DeviceActionType.OPEN_ALARM -> launchActivityIntent(
                Intent(AlarmClock.ACTION_SHOW_ALARMS),
                "અલાર્મ એપ મળી નથી."
            )
            DeviceActionType.CHECK_BATTERY -> readBatteryStatus()
            DeviceActionType.CHAT_REPLY -> DeviceActionOutcome.Executed()
        }
    }

    private fun lockDeviceScreen(): DeviceActionOutcome {
        return if (isDeviceAdminActive()) {
            try {
                devicePolicyManager.lockNow()
                DeviceActionOutcome.Executed("ફોનની સિસ્ટમ સ્ક્રીન લોક કરી દેવામાં આવી છે.")
            } catch (e: SecurityException) {
                Log.e(TAG, "lockNow failed with SecurityException", e)
                DeviceActionOutcome.NeedsDeviceAdmin
            }
        } else {
            DeviceActionOutcome.NeedsDeviceAdmin
        }
    }

    private fun setTorch(enabled: Boolean): DeviceActionOutcome {
        return try {
            val cameraManager = appContext.getSystemService(Context.CAMERA_SERVICE) as CameraManager
            val torchCameraId = cameraManager.cameraIdList.firstOrNull { id ->
                cameraManager.getCameraCharacteristics(id)
                    .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
            if (torchCameraId != null) {
                cameraManager.setTorchMode(torchCameraId, enabled)
                val msg = if (enabled) "ફ્લેશલાઇટ ચાલુ કરી દેવામાં આવી છે." else "ફ્લેશલાઇટ બંધ કરી દેવામાં આવી છે."
                DeviceActionOutcome.Executed(msg)
            } else {
                DeviceActionOutcome.Failed("આ ડિવાઇસમાં ફ્લેશલાઇટ ઉપલબ્ધ નથી.")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Torch toggle failed", e)
            DeviceActionOutcome.Failed("ફ્લેશલાઇટ નિયંત્રિત કરવામાં ભૂલ આવી.")
        }
    }

    private fun adjustVolume(direction: Int): DeviceActionOutcome {
        return try {
            val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            audioManager.adjustStreamVolume(
                AudioManager.STREAM_MUSIC,
                direction,
                AudioManager.FLAG_SHOW_UI
            )
            DeviceActionOutcome.Executed()
        } catch (e: Exception) {
            Log.e(TAG, "Volume adjust failed", e)
            DeviceActionOutcome.Failed("વોલ્યુમ બદલવામાં ભૂલ આવી.")
        }
    }

    private fun openWifiPanelOrSettings(): DeviceActionOutcome {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            Intent(Settings.Panel.ACTION_WIFI)
        } else {
            Intent(Settings.ACTION_WIFI_SETTINGS)
        }
        return launchActivityIntent(intent, "વાઇફાઇ સેટિંગ્સ ખોલી શકાયા નહીં.")
    }

    private fun launchActivityIntent(intent: Intent, fallbackError: String): DeviceActionOutcome {
        return try {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            appContext.startActivity(intent)
            DeviceActionOutcome.Executed()
        } catch (e: Exception) {
            Log.e(TAG, "Failed to launch system intent: ${intent.action}", e)
            DeviceActionOutcome.Failed(fallbackError)
        }
    }

    private fun readBatteryStatus(): DeviceActionOutcome {
        return try {
            val bm = appContext.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
            val level = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
            val charging = bm.isCharging
            val statusText = if (charging) "અને ફોન ચાર્જ થઈ રહ્યો છે" else ""
            DeviceActionOutcome.Executed("તમારા ફોનની બેટરી હાલમાં $level ટકા છે $statusText.".trim())
        } catch (e: Exception) {
            Log.e(TAG, "Battery check failed", e)
            DeviceActionOutcome.Failed("બેટરીની માહિતી મળી શકી નહીં.")
        }
    }
}
