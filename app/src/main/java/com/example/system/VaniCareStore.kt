package com.example.system

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

enum class VaniMode(
    val wireName: String,
    val label: String,
    val badgeIcon: String,
    val speechRate: Float
) {
    ELDER("elder", "👴 વડીલ મોડ", "👴", 0.85f),
    STUDENT("student", "🎓 વિદ્યાર્થી મોડ", "🎓", 1.0f);

    companion object {
        fun fromWireName(raw: String?): VaniMode =
            entries.firstOrNull { it.wireName.equals(raw, ignoreCase = true) } ?: ELDER
    }
}

data class MedicineReminder(
    val id: String = UUID.randomUUID().toString(),
    val medicineName: String,
    val timeLabel: String,
    val triggerAtMillis: Long,
    val isTriggered: Boolean = false
)

data class EmergencyContact(
    val name: String = "",
    val phone: String = ""
)

class VaniCareStore(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(
        "vani_care_prefs",
        Context.MODE_PRIVATE
    )

    fun getSelectedMode(): VaniMode =
        VaniMode.fromWireName(prefs.getString(KEY_MODE, VaniMode.ELDER.wireName))

    fun setSelectedMode(mode: VaniMode) {
        prefs.edit().putString(KEY_MODE, mode.wireName).apply()
    }

    fun getSelectedLanguageCode(): String =
        prefs.getString(KEY_LANGUAGE, "gu-IN") ?: "gu-IN"

    fun setSelectedLanguageCode(code: String) {
        prefs.edit().putString(KEY_LANGUAGE, code).apply()
    }

    fun getEmergencyContact(): EmergencyContact {
        return EmergencyContact(
            name = prefs.getString(KEY_SOS_NAME, "") ?: "",
            phone = prefs.getString(KEY_SOS_PHONE, "") ?: ""
        )
    }

    fun saveEmergencyContact(name: String, phone: String) {
        prefs.edit()
            .putString(KEY_SOS_NAME, name.trim())
            .putString(KEY_SOS_PHONE, phone.trim())
            .apply()
    }

    fun getReminders(): List<MedicineReminder> {
        val raw = prefs.getString(KEY_REMINDERS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { idx ->
                val obj = arr.getJSONObject(idx)
                MedicineReminder(
                    id = obj.getString("id"),
                    medicineName = obj.getString("medicineName"),
                    timeLabel = obj.getString("timeLabel"),
                    triggerAtMillis = obj.getLong("triggerAtMillis"),
                    isTriggered = obj.optBoolean("isTriggered", false)
                )
            }
        }.getOrDefault(emptyList())
    }

    fun addReminder(reminder: MedicineReminder): List<MedicineReminder> {
        val updated = (listOf(reminder) + getReminders()).take(15)
        saveReminders(updated)
        return updated
    }

    fun markReminderTriggered(id: String): List<MedicineReminder> {
        val updated = getReminders().map {
            if (it.id == id) it.copy(isTriggered = true) else it
        }
        saveReminders(updated)
        return updated
    }

    fun deleteReminder(id: String): List<MedicineReminder> {
        val updated = getReminders().filterNot { it.id == id }
        saveReminders(updated)
        return updated
    }

    fun hasAcceptedPreLoginPolicy(): Boolean =
        prefs.getBoolean(KEY_POLICY_ACCEPTED, false)

    fun setAcceptedPreLoginPolicy(accepted: Boolean) {
        prefs.edit().putBoolean(KEY_POLICY_ACCEPTED, accepted).apply()
    }

    fun isPreLoginDataSaveEnabled(): Boolean =
        prefs.getBoolean(KEY_DATA_SAVE_ENABLED, true)

    fun setPreLoginDataSaveEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_DATA_SAVE_ENABLED, enabled).apply()
    }

    fun clearAllUserData() {
        prefs.edit()
            .remove(KEY_SOS_NAME)
            .remove(KEY_SOS_PHONE)
            .remove(KEY_REMINDERS)
            .remove(KEY_POLICY_ACCEPTED)
            .remove(KEY_DATA_SAVE_ENABLED)
            .apply()
    }

    private fun saveReminders(list: List<MedicineReminder>) {
        val arr = JSONArray()
        list.forEach { r ->
            arr.put(
                JSONObject().apply {
                    put("id", r.id)
                    put("medicineName", r.medicineName)
                    put("timeLabel", r.timeLabel)
                    put("triggerAtMillis", r.triggerAtMillis)
                    put("isTriggered", r.isTriggered)
                }
            )
        }
        prefs.edit().putString(KEY_REMINDERS, arr.toString()).apply()
    }

    companion object {
        private const val KEY_MODE = "vani_mode"
        private const val KEY_LANGUAGE = "vani_language_code"
        private const val KEY_SOS_NAME = "vani_sos_name"
        private const val KEY_SOS_PHONE = "vani_sos_phone"
        private const val KEY_REMINDERS = "vani_medicine_reminders"
        private const val KEY_POLICY_ACCEPTED = "vani_policy_accepted"
        private const val KEY_DATA_SAVE_ENABLED = "vani_data_save_enabled"
    }
}
