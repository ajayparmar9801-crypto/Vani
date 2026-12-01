package com.example.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import android.util.Log
import org.json.JSONArray
import org.json.JSONObject
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec

private const val TAG = "OwnerSecurityStore"
private const val PREFS_NAME = "vaani_owner_security_prefs"
private const val KEY_ALIAS = "vaani_owner_voice_aes_key"
private const val ANDROID_KEYSTORE = "AndroidKeyStore"
private const val AES_MODE = "AES/GCM/NoPadding"

private const val KEY_VOICEPRINT_ENC = "voiceprint_enc"
private const val KEY_VOICEPRINT_IV = "voiceprint_iv"
private const val KEY_GUARD_ENABLED = "voice_guard_enabled"
private const val KEY_SENSITIVITY = "voice_sensitivity"
private const val KEY_PIN_HASH = "owner_pin_hash"
private const val KEY_PIN_SALT = "owner_pin_salt"
private const val KEY_AUDIT_LOGS = "security_audit_logs"

enum class AuditStatus {
    VERIFIED,
    BLOCKED,
    SYSTEM
}

data class SecurityAuditEntry(
    val timestampLabel: String,
    val title: String,
    val detail: String,
    val status: AuditStatus
)

class OwnerSecurityStore(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getEnrolledVoiceprint(): FloatArray? {
        val encB64 = prefs.getString(KEY_VOICEPRINT_ENC, null) ?: return null
        val ivB64 = prefs.getString(KEY_VOICEPRINT_IV, null) ?: return null
        return try {
            val cipher = Cipher.getInstance(AES_MODE)
            val iv = Base64.decode(ivB64, Base64.NO_WRAP)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateSecretKey(), GCMParameterSpec(128, iv))
            val plainJson = String(cipher.doFinal(Base64.decode(encB64, Base64.NO_WRAP)), Charsets.UTF_8)
            val array = JSONArray(plainJson)
            FloatArray(array.length()) { i -> array.getDouble(i).toFloat() }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to decrypt enrolled voiceprint", e)
            null
        }
    }

    fun saveEnrolledVoiceprint(embedding: FloatArray): Boolean {
        return try {
            val json = JSONArray().apply {
                embedding.forEach { put(it.toDouble()) }
            }.toString()
            val cipher = Cipher.getInstance(AES_MODE)
            cipher.init(Cipher.ENCRYPT_MODE, getOrCreateSecretKey())
            val encrypted = cipher.doFinal(json.toByteArray(Charsets.UTF_8))
            prefs.edit()
                .putString(KEY_VOICEPRINT_ENC, Base64.encodeToString(encrypted, Base64.NO_WRAP))
                .putString(KEY_VOICEPRINT_IV, Base64.encodeToString(cipher.iv, Base64.NO_WRAP))
                .putBoolean(KEY_GUARD_ENABLED, true)
                .apply()
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to encrypt and save voiceprint", e)
            false
        }
    }

    fun clearVoiceprint() {
        prefs.edit()
            .remove(KEY_VOICEPRINT_ENC)
            .remove(KEY_VOICEPRINT_IV)
            .putBoolean(KEY_GUARD_ENABLED, false)
            .apply()
    }

    fun clearAllSecurityData() {
        prefs.edit().clear().apply()
    }

    fun isVoiceEnrolled(): Boolean = prefs.contains(KEY_VOICEPRINT_ENC)

    fun isVoiceGuardEnabled(): Boolean =
        prefs.getBoolean(KEY_GUARD_ENABLED, false) && isVoiceEnrolled()

    fun setVoiceGuardEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_GUARD_ENABLED, enabled && isVoiceEnrolled()).apply()
    }

    fun getSensitivity(): VoiceSensitivity {
        val raw = prefs.getString(KEY_SENSITIVITY, VoiceSensitivity.BALANCED.name)
        return runCatching { VoiceSensitivity.valueOf(raw ?: "") }
            .getOrDefault(VoiceSensitivity.BALANCED)
    }

    fun setSensitivity(sensitivity: VoiceSensitivity) {
        prefs.edit().putString(KEY_SENSITIVITY, sensitivity.name).apply()
    }

    fun hasOwnerPin(): Boolean =
        prefs.contains(KEY_PIN_HASH) && prefs.contains(KEY_PIN_SALT)

    fun saveOwnerPin(pin: String): Boolean {
        if (!com.example.system.VaniInputValidators.isValidOwnerPin(pin)) return false
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val hash = pbkdf2(pin, salt)
        prefs.edit()
            .putString(KEY_PIN_HASH, Base64.encodeToString(hash, Base64.NO_WRAP))
            .putString(KEY_PIN_SALT, Base64.encodeToString(salt, Base64.NO_WRAP))
            .apply()
        return true
    }

    fun verifyOwnerPin(pin: String): Boolean {
        val storedHashB64 = prefs.getString(KEY_PIN_HASH, null) ?: return false
        val saltB64 = prefs.getString(KEY_PIN_SALT, null) ?: return false
        val storedHash = Base64.decode(storedHashB64, Base64.NO_WRAP)
        val salt = Base64.decode(saltB64, Base64.NO_WRAP)
        val candidate = pbkdf2(pin, salt)
        return MessageDigest.isEqual(storedHash, candidate)
    }

    fun appendAuditLog(title: String, detail: String, status: AuditStatus): List<SecurityAuditEntry> {
        val formatter = SimpleDateFormat("hh:mm a • dd MMM", Locale.getDefault())
        val entry = SecurityAuditEntry(
            timestampLabel = formatter.format(Date()),
            title = title,
            detail = detail,
            status = status
        )
        val updated = (listOf(entry) + getAuditLogs()).take(25)
        val array = JSONArray().apply {
            updated.forEach { item ->
                put(
                    JSONObject().apply {
                        put("ts", item.timestampLabel)
                        put("title", item.title)
                        put("detail", item.detail)
                        put("status", item.status.name)
                    }
                )
            }
        }
        prefs.edit().putString(KEY_AUDIT_LOGS, array.toString()).apply()
        return updated
    }

    fun getAuditLogs(): List<SecurityAuditEntry> {
        val raw = prefs.getString(KEY_AUDIT_LOGS, null) ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            (0 until array.length()).map { idx ->
                val obj = array.getJSONObject(idx)
                SecurityAuditEntry(
                    timestampLabel = obj.optString("ts"),
                    title = obj.optString("title"),
                    detail = obj.optString("detail"),
                    status = runCatching {
                        AuditStatus.valueOf(obj.optString("status"))
                    }.getOrDefault(AuditStatus.SYSTEM)
                )
            }
        } catch (e: Exception) {
            Log.w(TAG, "Corrupt audit logs reset", e)
            emptyList()
        }
    }

    private fun pbkdf2(pin: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(pin.toCharArray(), salt, 100_000, 256)
        return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            .generateSecret(spec)
            .encoded
    }

    private fun getOrCreateSecretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val keyGen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        keyGen.init(spec)
        return keyGen.generateKey()
    }
}
