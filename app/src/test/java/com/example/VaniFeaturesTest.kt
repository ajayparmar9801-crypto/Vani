package com.example

import com.example.data.AccountStatus
import com.example.system.ContactResolver
import com.example.system.DeviceActionType
import com.example.system.StructuredCommandParser
import com.example.system.VaniInputValidators
import com.example.system.VaniMode
import com.example.ui.i18n.stringsForLanguage
import com.example.voice.AssistantLanguage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VaniFeaturesTest {

    @Test
    fun structuredCommandParser_parsesAllSupportedActions() {
        val actions = listOf(
            "call", "whatsapp_message", "whatsapp_video_call", "set_reminder",
            "emergency_sos", "focus_mode", "flashlight", "wifi", "bluetooth",
            "lock_screen", "battery", "open_app", "volume_up", "volume_down",
            "mute", "system_settings", "camera", "alarm", "chat"
        )
        actions.forEach { wire ->
            val json = """
                {
                  "transcript": "test $wire",
                  "action": "$wire",
                  "target": "YouTube",
                  "targetEnglish": "YouTube",
                  "message": "Hello \"Vani\"\nLine 2",
                  "reply": "Done $wire"
                }
            """.trimIndent()
            val parsed = StructuredCommandParser.parse(
                rawJson = json,
                fallbackTranscript = "fallback",
                fallbackReply = "fallback reply"
            )
            assertEquals(wire, parsed.action.wireName)
            assertEquals("test $wire", parsed.transcript)
            assertEquals("YouTube", parsed.target)
            assertEquals("Hello \"Vani\"\nLine 2", parsed.message)
            assertEquals("Done $wire", parsed.reply)
        }
    }

    @Test
    fun structuredCommandParser_stripsCodeFencesAndHandlesUnicodeAndFallbacks() {
        val fenced = """
            ```json
            {
              "transcript": "",
              "action": "whatsapp_message",
              "target": "\u0AA6\u0AC0\u0A95\u0AB0\u0ABE",
              "targetEnglish": "Dikra",
              "message": "\u0A9C\u0AAE\u0AB5\u0ABE \u0A86\u0AB5\u0ACB",
              "reply": ""
            }
            ```
        """.trimIndent()

        val cmd = StructuredCommandParser.parse(
            rawJson = fenced,
            fallbackTranscript = "મારો કમાન્ડ",
            fallbackReply = "તૈયાર છે"
        )

        assertEquals(DeviceActionType.WHATSAPP_MESSAGE, cmd.action)
        assertEquals("મારો કમાન્ડ", cmd.transcript)
        assertEquals("દીકરા", cmd.target)
        assertEquals("Dikra", cmd.targetEnglish)
        assertEquals("જમવા આવો", cmd.message)
        assertEquals("તૈયાર છે", cmd.reply)
    }

    @Test
    fun structuredCommandParser_unknownActionFallsBackToChatAndThrowsOnEmpty() {
        val unknown = """{"transcript":"hi","action":"unknown_xyz","reply":"Hello!"}"""
        val cmd = StructuredCommandParser.parse(unknown, "fallback", "reply")
        assertEquals(DeviceActionType.CHAT, cmd.action)
        assertEquals("Hello!", cmd.reply)

        val failed = runCatching {
            StructuredCommandParser.parse("   ", "t", "r")
        }.isFailure
        assertTrue(failed)
    }

    @Test
    fun allSixteenLanguages_haveCompleteUiAndPolicyStrings() {
        assertEquals(16, AssistantLanguage.entries.size)
        AssistantLanguage.entries.forEach { lang ->
            val s = stringsForLanguage(lang)
            assertTrue("Missing welcomeTitle for ${lang.code}", s.welcomeTitle.isNotBlank())
            assertTrue("Missing elderModeLabel for ${lang.code}", s.elderModeLabel.isNotBlank())
            assertTrue("Missing studentModeLabel for ${lang.code}", s.studentModeLabel.isNotBlank())
            assertTrue("Missing privacyPolicyFull for ${lang.code}", s.privacyPolicyFull.isNotBlank())
            assertTrue("Missing termsFull for ${lang.code}", s.termsFull.isNotBlank())
            assertTrue("Missing dataSavePolicyFull for ${lang.code}", s.dataSavePolicyFull.isNotBlank())
            assertTrue("Missing validationPhoneInvalid for ${lang.code}", s.validationPhoneInvalid.isNotBlank())
            assertEquals(lang, AssistantLanguage.fromCode(lang.code.uppercase()))
        }
        assertEquals(AssistantLanguage.GUJARATI, AssistantLanguage.fromCode("xx-XX"))
        assertEquals("ar", AssistantLanguage.ARABIC.ttsLanguage)
    }

    @Test
    fun dualModes_elderAndStudentRatesAndWireNamesWork() {
        assertEquals(0.85f, VaniMode.ELDER.speechRate)
        assertEquals(1.0f, VaniMode.STUDENT.speechRate)
        assertEquals(VaniMode.STUDENT, VaniMode.fromWireName("STUDENT"))
        assertEquals(VaniMode.ELDER, VaniMode.fromWireName("unknown"))
    }

    @Test
    fun focusMode_blocksDistractingAppsAndAllowsStudyTools() {
        assertTrue(VaniInputValidators.isDistractingAppBlockedInFocusMode("Instagram"))
        assertTrue(VaniInputValidators.isDistractingAppBlockedInFocusMode("ઇન્સ્ટાગ્રામ", "insta"))
        assertTrue(VaniInputValidators.isDistractingAppBlockedInFocusMode("YouTube"))
        assertTrue(VaniInputValidators.isDistractingAppBlockedInFocusMode("Facebook"))
        assertTrue(VaniInputValidators.isDistractingAppBlockedInFocusMode("ફેસબુક", "fb"))

        assertFalse(VaniInputValidators.isDistractingAppBlockedInFocusMode("WhatsApp"))
        assertFalse(VaniInputValidators.isDistractingAppBlockedInFocusMode("Chrome"))
        assertFalse(VaniInputValidators.isDistractingAppBlockedInFocusMode("Google Maps"))
    }

    @Test
    fun flashlightControl_detectsOnOffAndToggles() {
        assertTrue(VaniInputValidators.resolveFlashlightDesiredState("on", "", currentTorchOn = false))
        assertTrue(VaniInputValidators.resolveFlashlightDesiredState("ટોર્ચ ચાલુ", "", currentTorchOn = false))
        assertFalse(VaniInputValidators.resolveFlashlightDesiredState("off", "", currentTorchOn = true))
        assertFalse(VaniInputValidators.resolveFlashlightDesiredState("", "ટોર્ચ બંધ કરો", currentTorchOn = true))
        assertTrue(VaniInputValidators.resolveFlashlightDesiredState("", "", currentTorchOn = false))
        assertFalse(VaniInputValidators.resolveFlashlightDesiredState("", "", currentTorchOn = true))
    }

    @Test
    fun contactResolver_formatsWhatsAppNumbersProperly() {
        assertEquals("919876543210", ContactResolver.formatForWhatsAppUrl("98765 43210"))
        assertEquals("919876543210", ContactResolver.formatForWhatsAppUrl("09876543210"))
        assertEquals("15551234567", ContactResolver.formatForWhatsAppUrl("+1 (555) 123-4567"))
        assertEquals("", ContactResolver.formatForWhatsAppUrl("   "))
    }

    @Test
    fun formValidators_validatePhonesPinsAndTopics() {
        assertTrue(VaniInputValidators.isValidPhone("+91 98765 43210"))
        assertTrue(VaniInputValidators.isValidPhone("9876543210"))
        assertFalse(VaniInputValidators.isValidPhone("123"))
        assertFalse(VaniInputValidators.isValidPhone("98abc43210"))
        assertFalse(VaniInputValidators.isValidPhone("1234567890123456"))

        assertTrue(VaniInputValidators.isValidOwnerPin("1234"))
        assertTrue(VaniInputValidators.isValidOwnerPin("123456"))
        assertFalse(VaniInputValidators.isValidOwnerPin("123"))
        assertFalse(VaniInputValidators.isValidOwnerPin("1234567"))
        assertFalse(VaniInputValidators.isValidOwnerPin("12ab"))

        assertTrue(VaniInputValidators.isValidTopicOrTarget("Photosynthesis"))
        assertFalse(VaniInputValidators.isValidTopicOrTarget("a"))
        assertFalse(VaniInputValidators.isValidTopicOrTarget("   "))
    }

    @Test
    fun accountStatus_wireParsingHandlesActiveAndDeactivated() {
        assertEquals(AccountStatus.ACTIVE, AccountStatus.fromWire("ACTIVE"))
        assertEquals(AccountStatus.DEACTIVATED, AccountStatus.fromWire("DEACTIVATED"))
        assertEquals(AccountStatus.ACTIVE, AccountStatus.fromWire(null))
    }
}
