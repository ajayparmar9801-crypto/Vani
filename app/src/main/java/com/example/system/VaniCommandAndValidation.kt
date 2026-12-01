package com.example.system

object VaniInputValidators {

    private val PIN_REGEX = Regex("^\\d{4,6}$")

    fun isValidPhone(raw: String): Boolean {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return false
        if (!trimmed.all { it.isDigit() || it == '+' || it == '-' || it == ' ' || it == '(' || it == ')' }) {
            return false
        }
        val digits = trimmed.count { it.isDigit() }
        return digits in 7..15
    }

    fun isValidOwnerPin(pin: String): Boolean = pin.matches(PIN_REGEX)

    fun isValidTopicOrTarget(raw: String): Boolean = raw.trim().length >= 2

    fun isDistractingAppBlockedInFocusMode(target: String, targetEnglish: String = ""): Boolean {
        val combined = "${target.lowercase()} ${targetEnglish.lowercase()}".trim()
        return combined.contains("instagram") ||
            combined.contains("insta") ||
            combined.contains("youtube") ||
            combined.contains("facebook") ||
            combined.contains("fb") ||
            combined.contains("ઇન્સ્ટાગ્રામ") ||
            combined.contains("યુટ્યુબ") ||
            combined.contains("યૂટ્યૂબ") ||
            combined.contains("ફેસબુક")
    }

    fun resolveFlashlightDesiredState(
        target: String,
        message: String,
        currentTorchOn: Boolean
    ): Boolean {
        val hint = "${target.lowercase()} ${message.lowercase()}"
        return when {
            hint.contains("off") || hint.contains("બંધ") || hint.contains("bandh") -> false
            hint.contains("on") || hint.contains("ચાલુ") || hint.contains("chalu") -> true
            else -> !currentTorchOn
        }
    }
}

object StructuredCommandParser {

    fun parse(
        rawJson: String?,
        fallbackTranscript: String,
        fallbackReply: String
    ): StructuredCommand {
        val raw = rawJson?.trim().orEmpty()
        if (raw.isEmpty()) throw IllegalStateException("Empty model response")

        val stripped = stripMarkdownCodeFences(raw)
        val objStart = stripped.indexOf('{')
        val objEnd = stripped.lastIndexOf('}')
        if (objStart < 0 || objEnd <= objStart) {
            throw IllegalStateException("Malformed JSON command payload")
        }
        val jsonSlice = stripped.substring(objStart, objEnd + 1)
        val fields = parseFlatJsonObject(jsonSlice)

        val transcript = fields["transcript"]?.trim()?.ifBlank { fallbackTranscript } ?: fallbackTranscript
        val action = DeviceActionType.fromWireName(fields["action"])
        val target = fields["target"]?.trim().orEmpty()
        val targetEnglish = fields["targetEnglish"]?.trim().orEmpty()
        val message = fields["message"]?.trim().orEmpty()
        val reply = fields["reply"]?.trim()?.ifBlank { fallbackReply } ?: fallbackReply

        return StructuredCommand(
            transcript = transcript,
            action = action,
            target = target,
            targetEnglish = targetEnglish,
            message = message,
            reply = reply
        )
    }

    private fun stripMarkdownCodeFences(input: String): String {
        val trimmed = input.trim()
        if (!trimmed.startsWith("```")) return trimmed
        val firstNewline = trimmed.indexOf('\n')
        val lastFence = trimmed.lastIndexOf("```")
        return if (firstNewline in 0 until lastFence) {
            trimmed.substring(firstNewline + 1, lastFence).trim()
        } else {
            trimmed
        }
    }

    private fun parseFlatJsonObject(json: String): Map<String, String> {
        val result = linkedMapOf<String, String>()
        var i = 0
        val len = json.length

        fun skipWs() {
            while (i < len && json[i].isWhitespace()) i++
        }

        fun readString(): String {
            if (i >= len || json[i] != '"') {
                throw IllegalStateException("Expected '\"' at index $i")
            }
            i++ // skip opening quote
            val sb = StringBuilder()
            while (i < len) {
                val ch = json[i++]
                when (ch) {
                    '"' -> return sb.toString()
                    '\\' -> {
                        if (i >= len) throw IllegalStateException("Unterminated escape")
                        when (val esc = json[i++]) {
                            '"' -> sb.append('"')
                            '\\' -> sb.append('\\')
                            '/' -> sb.append('/')
                            'b' -> sb.append('\b')
                            'f' -> sb.append('\u000C')
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            'u' -> {
                                if (i + 4 <= len) {
                                    val hex = json.substring(i, i + 4)
                                    val code = hex.toIntOrNull(16)
                                    if (code != null) {
                                        sb.append(code.toChar())
                                        i += 4
                                    }
                                }
                            }
                            else -> sb.append(esc)
                        }
                    }
                    else -> sb.append(ch)
                }
            }
            throw IllegalStateException("Unterminated string literal")
        }

        fun skipNestedValue() {
            skipWs()
            if (i >= len) return
            when (json[i]) {
                '"' -> readString()
                '{', '[' -> {
                    var depth = 0
                    while (i < len) {
                        val c = json[i]
                        if (c == '"') {
                            readString()
                            continue
                        } else if (c == '{' || c == '[') {
                            depth++
                        } else if (c == '}' || c == ']') {
                            depth--
                            i++
                            if (depth <= 0) break
                            continue
                        }
                        i++
                    }
                }
                else -> {
                    while (i < len && json[i] != ',' && json[i] != '}') i++
                }
            }
        }

        skipWs()
        if (i >= len || json[i] != '{') throw IllegalStateException("Expected '{'")
        i++

        while (i < len) {
            skipWs()
            if (i < len && json[i] == '}') break
            val key = readString()
            skipWs()
            if (i >= len || json[i] != ':') throw IllegalStateException("Expected ':' after key $key")
            i++
            skipWs()
            if (i < len && json[i] == '"') {
                result[key] = readString()
            } else if (json.startsWith("null", i)) {
                i += 4
            } else {
                val start = i
                skipNestedValue()
                val rawVal = json.substring(start, i).trim()
                if (rawVal.isNotEmpty() && !rawVal.startsWith("{") && !rawVal.startsWith("[")) {
                    result[key] = rawVal
                }
            }
            skipWs()
            if (i < len && json[i] == ',') i++
        }
        return result
    }
}
