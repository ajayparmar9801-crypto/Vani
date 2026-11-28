package com.example.system

import android.Manifest
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.provider.AlarmClock
import android.provider.ContactsContract
import android.provider.MediaStore
import android.provider.Settings
import android.util.Log
import androidx.core.content.ContextCompat
import com.example.R
import java.net.URLEncoder

private const val TAG = "DeviceController"

enum class DeviceActionType(val wireName: String, val isSystemControl: Boolean) {
    CALL("call", true),
    WHATSAPP_MESSAGE("whatsapp_message", true),
    WHATSAPP_VIDEO_CALL("whatsapp_video_call", true),
    SET_REMINDER("set_reminder", false),
    EMERGENCY_SOS("emergency_sos", false),
    FOCUS_MODE("focus_mode", false),
    FLASHLIGHT("flashlight", true),
    WIFI("wifi", true),
    BLUETOOTH("bluetooth", true),
    LOCK_SCREEN("lock_screen", true),
    BATTERY("battery", false),
    OPEN_APP("open_app", true),
    VOLUME_UP("volume_up", true),
    VOLUME_DOWN("volume_down", true),
    MUTE("mute", true),
    SYSTEM_SETTINGS("system_settings", true),
    CAMERA("camera", true),
    ALARM("alarm", true),
    CHAT("chat", false);

    companion object {
        fun fromWireName(raw: String?): DeviceActionType {
            val normalized = raw?.trim()?.lowercase().orEmpty()
            return entries.firstOrNull { it.wireName == normalized } ?: CHAT
        }
    }
}

data class StructuredCommand(
    val transcript: String,
    val action: DeviceActionType,
    val target: String,
    val targetEnglish: String,
    val message: String,
    val reply: String
)

sealed interface DeviceActionOutcome {
    data class Executed(val gujaratiNote: String? = null) : DeviceActionOutcome
    data object NeedsDeviceAdmin : DeviceActionOutcome
    data class NeedsPermissions(val permissions: List<String>, val explanationGujarati: String) : DeviceActionOutcome
    data class Failed(val reasonGujarati: String) : DeviceActionOutcome
}

class DeviceController(private val context: Context) {

    private val appContext = context.applicationContext
    private val devicePolicyManager =
        appContext.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
    private val adminComponent =
        ComponentName(appContext, VaaniDeviceAdminReceiver::class.java)

    private var isTorchOn = false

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

    fun execute(command: StructuredCommand, isFocusModeActive: Boolean = false): DeviceActionOutcome {
        return when (command.action) {
            DeviceActionType.CALL -> placeDirectPhoneCall(command)
            DeviceActionType.WHATSAPP_MESSAGE -> openWhatsAppMessage(command)
            DeviceActionType.WHATSAPP_VIDEO_CALL -> triggerWhatsAppVideoCall(command)
            DeviceActionType.SET_REMINDER -> DeviceActionOutcome.Executed(command.reply)
            DeviceActionType.EMERGENCY_SOS -> DeviceActionOutcome.Executed(command.reply)
            DeviceActionType.FOCUS_MODE -> DeviceActionOutcome.Executed(command.reply)
            DeviceActionType.FLASHLIGHT -> controlFlashlight(command.target, command.message)
            DeviceActionType.WIFI -> openWifiPanelOrSettings()
            DeviceActionType.BLUETOOTH -> launchActivityIntent(
                Intent(Settings.ACTION_BLUETOOTH_SETTINGS),
                "બ્લૂટૂથ સેટિંગ્સ ખોલી શકાયા નહીં."
            )
            DeviceActionType.LOCK_SCREEN -> lockDeviceScreen()
            DeviceActionType.BATTERY -> readBatteryStatus()
            DeviceActionType.OPEN_APP -> openTargetApp(command.target, command.targetEnglish, isFocusModeActive)
            DeviceActionType.VOLUME_UP -> adjustVolume(AudioManager.ADJUST_RAISE)
            DeviceActionType.VOLUME_DOWN -> adjustVolume(AudioManager.ADJUST_LOWER)
            DeviceActionType.MUTE -> adjustVolume(AudioManager.ADJUST_MUTE)
            DeviceActionType.SYSTEM_SETTINGS -> launchActivityIntent(
                Intent(Settings.ACTION_SETTINGS),
                "સિસ્ટમ સેટિંગ્સ ખોલી શકાયા નહીં."
            )
            DeviceActionType.CAMERA -> launchActivityIntent(
                Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA),
                "કેમેરા એપ મળી નથી."
            )
            DeviceActionType.ALARM -> launchActivityIntent(
                Intent(AlarmClock.ACTION_SHOW_ALARMS),
                "અલાર્મ એપ મળી નથી."
            )
            DeviceActionType.CHAT -> DeviceActionOutcome.Executed()
        }
    }

    fun launchEmergencyWhatsApp(phone: String, sosMessage: String): DeviceActionOutcome {
        val waPkg = findInstalledWhatsAppPackage()
            ?: return DeviceActionOutcome.Failed("WhatsApp ઇન્સ્ટોલ થયેલ નથી.")
        val encodedMsg = URLEncoder.encode(sosMessage, Charsets.UTF_8.name())
        val waPhone = ContactResolver.formatForWhatsAppUrl(phone)
        val url = if (waPhone.isNotBlank()) {
            "https://api.whatsapp.com/send?phone=$waPhone&text=$encodedMsg"
        } else {
            "https://api.whatsapp.com/send?text=$encodedMsg"
        }
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            setPackage(waPkg)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return launchActivityIntent(intent, "WhatsApp SOS સંદેશ ખોલી શકાયો નહીં.")
    }

    fun launchEmergencySms(phone: String, sosMessage: String): DeviceActionOutcome {
        val smsUri = Uri.parse("smsto:${Uri.encode(phone.trim())}")
        val intent = Intent(Intent.ACTION_SENDTO, smsUri).apply {
            putExtra("sms_body", sosMessage)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return launchActivityIntent(intent, "SMS એપ ખોલી શકાઈ નહીં.")
    }

    private fun hasPermission(permission: String): Boolean =
        ContextCompat.checkSelfPermission(appContext, permission) == PackageManager.PERMISSION_GRANTED

    private fun looksLikeDirectPhoneNumber(text: String): Boolean =
        text.count { it.isDigit() } >= 5

    private fun placeDirectPhoneCall(command: StructuredCommand): DeviceActionOutcome {
        val candidates = listOf(command.target, command.targetEnglish).filter { it.isNotBlank() }
        if (candidates.isEmpty()) {
            return launchActivityIntent(
                Intent(Intent.ACTION_DIAL),
                "ફોન ડાયલર ખોલી શકાયું નહીં."
            )
        }

        val isDirectNumber = candidates.any { looksLikeDirectPhoneNumber(it) }
        if (!isDirectNumber && !hasPermission(Manifest.permission.READ_CONTACTS)) {
            return DeviceActionOutcome.NeedsPermissions(
                permissions = listOf(Manifest.permission.READ_CONTACTS, Manifest.permission.CALL_PHONE),
                explanationGujarati = "કોન્ટેક્ટ શોધવા અને ડાયરેક્ટ કૉલ કરવા માટે Contacts અને Phone પરવાનગી આપો."
            )
        }

        val match = ContactResolver.resolvePhoneTarget(appContext, candidates)
            ?: return DeviceActionOutcome.Failed(
                "“${command.target}” નામનો કોન્ટેક્ટ ફોનબુકમાં મળ્યો નથી."
            )

        val telUri = Uri.parse("tel:${Uri.encode(match.phoneNumber)}")
        return if (hasPermission(Manifest.permission.CALL_PHONE)) {
            val callIntent = Intent(Intent.ACTION_CALL, telUri)
            launchActivityIntent(
                callIntent,
                "કૉલ શરૂ કરવામાં ભૂલ આવી."
            ).let { outcome ->
                if (outcome is DeviceActionOutcome.Executed) {
                    DeviceActionOutcome.Executed("${match.displayName} ને કૉલ લગાવી રહ્યો છું.")
                } else {
                    outcome
                }
            }
        } else {
            DeviceActionOutcome.NeedsPermissions(
                permissions = listOf(Manifest.permission.CALL_PHONE),
                explanationGujarati = "${match.displayName} ને ડાયરેક્ટ કૉલ કરવા માટે Phone Call પરવાનગી આપો."
            )
        }
    }

    private fun openWhatsAppMessage(command: StructuredCommand): DeviceActionOutcome {
        val candidates = listOf(command.target, command.targetEnglish).filter { it.isNotBlank() }
        if (candidates.isEmpty()) {
            return openTargetApp("whatsapp", "whatsapp", false)
        }

        val isDirectNumber = candidates.any { looksLikeDirectPhoneNumber(it) }
        if (!isDirectNumber && !hasPermission(Manifest.permission.READ_CONTACTS)) {
            return DeviceActionOutcome.NeedsPermissions(
                permissions = listOf(Manifest.permission.READ_CONTACTS),
                explanationGujarati = "કોન્ટેક્ટનો નંબર શોધીને WhatsApp ચેટ ખોલવા Contacts પરવાનગી આપો."
            )
        }

        val match = ContactResolver.resolvePhoneTarget(appContext, candidates)
            ?: return DeviceActionOutcome.Failed(
                "“${command.target}” નામનો કોન્ટેક્ટ WhatsApp માટે ફોનબુકમાં મળ્યો નથી."
            )

        val waPhone = ContactResolver.formatForWhatsAppUrl(match.phoneNumber)
        val encodedMsg = URLEncoder.encode(command.message.trim(), Charsets.UTF_8.name())
        val url = if (encodedMsg.isNotEmpty()) {
            "https://api.whatsapp.com/send?phone=$waPhone&text=$encodedMsg"
        } else {
            "https://api.whatsapp.com/send?phone=$waPhone"
        }

        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            val waPkg = findInstalledWhatsAppPackage()
            if (waPkg != null) setPackage(waPkg)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        return try {
            appContext.startActivity(intent)
            DeviceActionOutcome.Executed(
                "${match.displayName} માટે WhatsApp ચેટ મેસેજ સાથે તૈયાર છે."
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed to open WhatsApp chat", e)
            DeviceActionOutcome.Failed("WhatsApp એપ ખોલી શકાઈ નહીં. કૃપા કરીને WhatsApp ઇન્સ્ટોલ છે કે નહીં તે તપાસો.")
        }
    }

    private fun triggerWhatsAppVideoCall(command: StructuredCommand): DeviceActionOutcome {
        val candidates = listOf(command.target, command.targetEnglish).filter { it.isNotBlank() }
        if (candidates.isEmpty()) {
            return openTargetApp("whatsapp", "whatsapp", false)
        }

        if (!hasPermission(Manifest.permission.READ_CONTACTS)) {
            return DeviceActionOutcome.NeedsPermissions(
                permissions = listOf(Manifest.permission.READ_CONTACTS),
                explanationGujarati = "WhatsApp વિડિયો કૉલ માટે Contacts પરવાનગી આપવી જરૂરી છે."
            )
        }

        val match = ContactResolver.resolvePhoneTarget(appContext, candidates)
        val dataId = ContactResolver.findWhatsAppVideoCallDataId(
            context = appContext,
            contactId = match?.contactId ?: -1L,
            queries = candidates
        )

        val waPkg = findInstalledWhatsAppPackage()
            ?: return DeviceActionOutcome.Failed("આ ડિવાઇસ પર WhatsApp ઇન્સ્ટોલ થયેલ નથી.")

        if (dataId != null) {
            val videoUri = Uri.withAppendedPath(ContactsContract.Data.CONTENT_URI, dataId.toString())
            val videoIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(videoUri, ContactResolver.WHATSAPP_VIDEO_CALL_MIME)
                setPackage(waPkg)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            try {
                appContext.startActivity(videoIntent)
                val label = match?.displayName ?: command.target
                return DeviceActionOutcome.Executed("$label ને WhatsApp વિડિયો કૉલ લગાવી રહ્યો છું.")
            } catch (e: Exception) {
                Log.w(TAG, "Direct WhatsApp video call MIME intent failed, falling back to chat", e)
            }
        }

        if (match != null) {
            val waPhone = ContactResolver.formatForWhatsAppUrl(match.phoneNumber)
            val fallbackIntent = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("https://api.whatsapp.com/send?phone=$waPhone")
            ).apply {
                setPackage(waPkg)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            return try {
                appContext.startActivity(fallbackIntent)
                DeviceActionOutcome.Executed(
                    "${match.displayName} ની WhatsApp ચેટ ખોલી છે; ઉપરના વિડિયો આઇકોનથી કૉલ કરી શકો છો."
                )
            } catch (e: Exception) {
                Log.e(TAG, "WhatsApp chat fallback failed", e)
                DeviceActionOutcome.Failed("WhatsApp વિડિયો કૉલ શરૂ થઈ શક્યો નહીં.")
            }
        }

        return DeviceActionOutcome.Failed("“${command.target}” નામનો WhatsApp કોન્ટેક્ટ મળ્યો નથી.")
    }

    private fun findInstalledWhatsAppPackage(): String? {
        val pm = appContext.packageManager
        return listOf("com.whatsapp", "com.whatsapp.w4b").firstOrNull { pkg ->
            pm.getLaunchIntentForPackage(pkg) != null
        }
    }

    private fun controlFlashlight(target: String, message: String): DeviceActionOutcome {
        val hint = "${target.lowercase()} ${message.lowercase()}"
        val desiredState = when {
            hint.contains("off") || hint.contains("બંધ") || hint.contains("bandh") -> false
            hint.contains("on") || hint.contains("ચાલુ") || hint.contains("chalu") -> true
            else -> !isTorchOn
        }

        return try {
            val cameraManager = appContext.getSystemService(Context.CAMERA_SERVICE) as CameraManager
            val torchCameraId = cameraManager.cameraIdList.firstOrNull { id ->
                cameraManager.getCameraCharacteristics(id)
                    .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
            if (torchCameraId != null) {
                cameraManager.setTorchMode(torchCameraId, desiredState)
                isTorchOn = desiredState
                val msg = if (desiredState) {
                    "ફ્લેશલાઇટ ચાલુ કરી દેવામાં આવી છે."
                } else {
                    "ફ્લેશલાઇટ બંધ કરી દેવામાં આવી છે."
                }
                DeviceActionOutcome.Executed(msg)
            } else {
                DeviceActionOutcome.Failed("આ ડિવાઇસમાં ફ્લેશલાઇટ ઉપલબ્ધ નથી.")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Torch toggle failed", e)
            DeviceActionOutcome.Failed("ફ્લેશલાઇટ નિયંત્રિત કરવામાં ભૂલ આવી.")
        }
    }

    private fun openTargetApp(
        target: String,
        targetEnglish: String,
        isFocusModeActive: Boolean
    ): DeviceActionOutcome {
        val combined = "${target.lowercase()} ${targetEnglish.lowercase()}".trim()

        if (isFocusModeActive && (combined.contains("instagram") || combined.contains("insta") ||
                combined.contains("youtube") || combined.contains("facebook") || combined.contains("fb"))
        ) {
            return DeviceActionOutcome.Failed(
                "ફોકસ મોડ સક્રિય છે! અભ્યાસ પૂરો ન થાય ત્યાં સુધી $target અટકાવવામાં આવી છે."
            )
        }

        val packageMapping = listOf(
            listOf("whatsapp", "વોટ્સએપ") to ("WhatsApp" to "com.whatsapp"),
            listOf("youtube", "યુટ્યુબ", "યૂટ્યૂબ") to ("YouTube" to "com.google.android.youtube"),
            listOf("facebook", "ફેસબુક", "fb") to ("Facebook" to "com.facebook.katana"),
            listOf("instagram", "ઇન્સ્ટાગ્રામ", "insta") to ("Instagram" to "com.instagram.android"),
            listOf("chrome", "ક્રોમ") to ("Chrome" to "com.android.chrome"),
            listOf("maps", "મેપ્સ", "google maps") to ("Google Maps" to "com.google.android.apps.maps")
        )

        val matched = packageMapping.firstOrNull { (keywords, _) ->
            keywords.any { combined.contains(it) }
        }?.second

        if (matched != null) {
            val (displayName, pkgName) = matched
            val launchIntent = appContext.packageManager.getLaunchIntentForPackage(pkgName)
            if (launchIntent != null) {
                launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                appContext.startActivity(launchIntent)
                return DeviceActionOutcome.Executed("$displayName એપ ખોલી રહ્યો છું.")
            }
            return DeviceActionOutcome.Failed("તમારા ફોનમાં $displayName એપ ઇન્સ્ટોલ થયેલ નથી.")
        }

        return DeviceActionOutcome.Failed("“$target” એપ ખોલવા માટે સપોર્ટેડ નથી. WhatsApp, YouTube, Facebook અથવા Instagram કહો.")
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
