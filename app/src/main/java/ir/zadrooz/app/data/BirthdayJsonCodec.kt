package ir.zadrooz.app.data

import ir.zadrooz.app.calendar.BirthdayCalendarBasis
import ir.zadrooz.app.calendar.BirthdayPerson
import ir.zadrooz.app.calendar.CalendarYearSystem
import ir.zadrooz.app.calendar.LeapDayPolicy
import ir.zadrooz.app.calendar.RelationCategory
import ir.zadrooz.app.calendar.ShahanshahiCalendar
import ir.zadrooz.app.calendar.ShahanshahiDate
import java.time.LocalDate

enum class ThemeMode(val labelFa: String) {
    DARK("تاریک سلطنتی"),
    LIGHT("روشن عاجی"),
    SYSTEM("همگام با گوشی")
}

data class ZadroozStoragePayload(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val calendarSystem: CalendarYearSystem = CalendarYearSystem.SHAHANSHAHI,
    val sampleInitialized: Boolean = false,
    val reminderEnabled: Boolean = false,
    val reminderHour: Int = 9,
    val reminderMinute: Int = 0,
    val people: List<BirthdayPerson> = emptyList()
)

data class JsonDecodeReport(
    val payload: ZadroozStoragePayload,
    val totalPeopleInFile: Int,
    val skippedCount: Int
)

data class ImportReport(
    val importedCount: Int,
    val addedOrUpdatedCount: Int,
    val skippedCount: Int,
    val merged: Boolean,
    val restoredTheme: ThemeMode?,
    val restoredCalendarSystem: CalendarYearSystem?
)

/**
 * Dependency-free RFC 8259-compliant JSON codec for Zadrooz backup & persistence so that
 * serialization behaves identically on Android and pure-JVM unit tests.
 */
object BirthdayJsonCodec {

    private const val CURRENT_SCHEMA_VERSION = 2

    fun encode(payload: ZadroozStoragePayload): String = buildString {
        append("{\n")
        append("  \"version\": $CURRENT_SCHEMA_VERSION,\n")
        append("  \"themeMode\": \"${payload.themeMode.name}\",\n")
        append("  \"calendarSystem\": \"${payload.calendarSystem.name}\",\n")
        append("  \"sampleInitialized\": ${payload.sampleInitialized},\n")
        append("  \"reminderEnabled\": ${payload.reminderEnabled},\n")
        append("  \"reminderHour\": ${payload.reminderHour.coerceIn(0, 23)},\n")
        append("  \"reminderMinute\": ${payload.reminderMinute.coerceIn(0, 59)},\n")
        append("  \"people\": [\n")
        payload.people.forEachIndexed { index, person ->
            val shah = person.birthShahanshahi
            append("    {\n")
            append("      \"id\": \"${escape(person.id)}\",\n")
            append("      \"name\": \"${escape(person.name)}\",\n")
            append("      \"birthGregorian\": \"${person.birthGregorian}\",\n")
            append("      \"birthShahanshahi\": \"${shah.year}-${shah.month.toString().padStart(2, '0')}-${shah.day.toString().padStart(2, '0')}\",\n")
            append("      \"preferredCalendar\": \"${person.preferredCalendar.name}\",\n")
            append("      \"leapDayPolicy\": \"${person.leapDayPolicy.name}\",\n")
            append("      \"relation\": \"${person.relation.name}\",\n")
            append("      \"notes\": \"${escape(person.notes)}\",\n")
            append("      \"avatarColorIndex\": ${person.avatarColorIndex}\n")
            append("    }")
            if (index < payload.people.lastIndex) append(",")
            append("\n")
        }
        append("  ]\n")
        append("}")
    }

    fun decode(raw: String): ZadroozStoragePayload = decodeWithReport(raw).payload

    fun decodeWithReport(raw: String): JsonDecodeReport {
        val parser = MiniJsonParser(raw)
        val root = parser.parseDocument()
        val parsed = root as? Map<*, *>
            ?: throw IllegalArgumentException("Invalid JSON root: expected an object")

        if (!parsed.containsKey("people")) {
            throw IllegalArgumentException("Missing required 'people' array in JSON")
        }
        val rawPeople = parsed["people"] as? List<*>
            ?: throw IllegalArgumentException("'people' field must be a JSON array")

        val themeName = parsed["themeMode"] as? String
        val themeMode = ThemeMode.entries.firstOrNull { it.name == themeName } ?: ThemeMode.DARK

        val calendarName = parsed["calendarSystem"] as? String
        val calendarSystem = CalendarYearSystem.entries.firstOrNull { it.name == calendarName }
            ?: CalendarYearSystem.SHAHANSHAHI

        val sampleInitialized = (parsed["sampleInitialized"] as? Boolean) ?: false
        val reminderEnabled = (parsed["reminderEnabled"] as? Boolean) ?: false
        val reminderHour = ((parsed["reminderHour"] as? Number)?.toInt() ?: 9).coerceIn(0, 23)
        val reminderMinute = ((parsed["reminderMinute"] as? Number)?.toInt() ?: 0).coerceIn(0, 59)

        var skipped = 0
        val people = mutableListOf<BirthdayPerson>()
        for (item in rawPeople) {
            val obj = item as? Map<*, *>
            if (obj == null) {
                skipped++
                continue
            }
            val id = (obj["id"] as? String)?.takeIf { it.isNotBlank() }
            val name = (obj["name"] as? String)?.takeIf { it.isNotBlank() }
            val birthStr = obj["birthGregorian"] as? String
            val birthDate = birthStr?.let {
                runCatching { LocalDate.parse(it) }.getOrNull()
                    ?.takeIf { d -> ShahanshahiCalendar.isValidGregorianDate(d) }
            } ?: (obj["birthShahanshahi"] as? String)?.let { parseShahanshahiIso(it) }

            if (id == null || name == null || birthDate == null) {
                skipped++
                continue
            }

            val pref = BirthdayCalendarBasis.entries.firstOrNull { it.name == obj["preferredCalendar"] }
                ?: BirthdayCalendarBasis.SHAHANSHAHI
            val leap = LeapDayPolicy.entries.firstOrNull { it.name == obj["leapDayPolicy"] }
                ?: LeapDayPolicy.BEFORE_DAY
            val rel = RelationCategory.entries.firstOrNull { it.name == obj["relation"] }
                ?: RelationCategory.FRIEND
            val notes = (obj["notes"] as? String).orEmpty()
            val colorIdx = ((obj["avatarColorIndex"] as? Number)?.toInt() ?: 0).coerceAtLeast(0)

            people += BirthdayPerson(
                id = id,
                name = name,
                birthGregorian = birthDate,
                preferredCalendar = pref,
                leapDayPolicy = leap,
                relation = rel,
                notes = notes,
                avatarColorIndex = colorIdx
            )
        }

        return JsonDecodeReport(
            payload = ZadroozStoragePayload(
                themeMode = themeMode,
                calendarSystem = calendarSystem,
                sampleInitialized = sampleInitialized,
                reminderEnabled = reminderEnabled,
                reminderHour = reminderHour,
                reminderMinute = reminderMinute,
                people = people
            ),
            totalPeopleInFile = rawPeople.size,
            skippedCount = skipped
        )
    }

    private fun parseShahanshahiIso(value: String): LocalDate? {
        val parts = value.split("-")
        if (parts.size != 3) return null
        val y = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        val d = parts[2].toIntOrNull() ?: return null
        return if (ShahanshahiCalendar.isValidShahanshahiDate(y, m, d)) {
            ShahanshahiCalendar.toGregorian(ShahanshahiDate(y, m, d))
        } else {
            null
        }
    }

    private fun escape(text: String): String = buildString(text.length) {
        for (ch in text) {
            when {
                ch == '\\' -> append("\\\\")
                ch == '"' -> append("\\\"")
                ch == '\b' -> append("\\b")
                ch == '\u000C' -> append("\\f")
                ch == '\n' -> append("\\n")
                ch == '\r' -> append("\\r")
                ch == '\t' -> append("\\t")
                ch.code < 0x20 -> {
                    append("\\u")
                    append(ch.code.toString(16).padStart(4, '0'))
                }
                else -> append(ch)
            }
        }
    }

    private class MiniJsonParser(private val src: String) {
        private var pos = 0

        fun parseDocument(): Any? {
            val value = parseValue()
            skipWhitespace()
            if (pos != src.length) {
                throw IllegalArgumentException("Unexpected trailing character '${src[pos]}' at $pos")
            }
            return value
        }

        private fun parseValue(): Any? {
            skipWhitespace()
            if (pos >= src.length) throw IllegalArgumentException("Unexpected end of JSON")
            return when (src[pos]) {
                '{' -> parseObject()
                '[' -> parseArray()
                '"' -> parseString()
                't', 'f' -> parseBoolean()
                'n' -> parseNull()
                '-', in '0'..'9' -> parseNumber()
                else -> throw IllegalArgumentException("Unexpected character '${src[pos]}' at $pos")
            }
        }

        private fun parseObject(): Map<String, Any?> {
            pos++ // '{'
            skipWhitespace()
            val map = linkedMapOf<String, Any?>()
            if (pos < src.length && src[pos] == '}') {
                pos++
                return map
            }
            while (pos < src.length) {
                skipWhitespace()
                val key = parseString()
                skipWhitespace()
                expect(':')
                val value = parseValue()
                map[key] = value
                skipWhitespace()
                if (pos < src.length && src[pos] == ',') {
                    pos++
                    skipWhitespace()
                    if (pos >= src.length || src[pos] == '}') {
                        throw IllegalArgumentException("Trailing comma in object at $pos")
                    }
                } else {
                    expect('}')
                    return map
                }
            }
            throw IllegalArgumentException("Unterminated object")
        }

        private fun parseArray(): List<Any?> {
            pos++ // '['
            skipWhitespace()
            val list = mutableListOf<Any?>()
            if (pos < src.length && src[pos] == ']') {
                pos++
                return list
            }
            while (pos < src.length) {
                list += parseValue()
                skipWhitespace()
                if (pos < src.length && src[pos] == ',') {
                    pos++
                    skipWhitespace()
                    if (pos >= src.length || src[pos] == ']') {
                        throw IllegalArgumentException("Trailing comma in array at $pos")
                    }
                } else {
                    expect(']')
                    return list
                }
            }
            throw IllegalArgumentException("Unterminated array")
        }

        private fun parseString(): String {
            expect('"')
            val sb = StringBuilder()
            while (pos < src.length) {
                val ch = src[pos++]
                when {
                    ch == '"' -> return sb.toString()
                    ch.code < 0x20 -> throw IllegalArgumentException("Unescaped control character 0x${ch.code.toString(16)} at ${pos - 1}")
                    ch == '\\' -> {
                        if (pos >= src.length) throw IllegalArgumentException("Unterminated escape")
                        when (val esc = src[pos++]) {
                            '"', '\\', '/' -> sb.append(esc)
                            'b' -> sb.append('\b')
                            'f' -> sb.append('\u000C')
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            'u' -> {
                                if (pos + 4 > src.length) {
                                    throw IllegalArgumentException("Incomplete unicode escape at $pos")
                                }
                                val hex = src.substring(pos, pos + 4)
                                val codePoint = hex.toIntOrNull(16)
                                    ?: throw IllegalArgumentException("Invalid unicode escape \\u$hex")
                                sb.append(codePoint.toChar())
                                pos += 4
                            }
                            else -> throw IllegalArgumentException("Invalid escape \\$esc")
                        }
                    }
                    else -> sb.append(ch)
                }
            }
            throw IllegalArgumentException("Unterminated string")
        }

        private fun parseBoolean(): Boolean {
            return if (src.startsWith("true", pos)) {
                pos += 4
                true
            } else if (src.startsWith("false", pos)) {
                pos += 5
                false
            } else {
                throw IllegalArgumentException("Invalid boolean at $pos")
            }
        }

        private fun parseNull(): Any? {
            if (src.startsWith("null", pos)) {
                pos += 4
                return null
            }
            throw IllegalArgumentException("Invalid null at $pos")
        }

        private fun parseNumber(): Number {
            val start = pos
            if (src[pos] == '-') {
                pos++
                if (pos >= src.length) throw IllegalArgumentException("Incomplete number at $start")
            }
            when {
                src[pos] == '0' -> pos++
                src[pos] in '1'..'9' -> {
                    pos++
                    while (pos < src.length && src[pos] in '0'..'9') pos++
                }
                else -> throw IllegalArgumentException("Invalid number at $start")
            }
            var isFloating = false
            if (pos < src.length && src[pos] == '.') {
                isFloating = true
                pos++
                if (pos >= src.length || src[pos] !in '0'..'9') {
                    throw IllegalArgumentException("Invalid fractional number at $start")
                }
                while (pos < src.length && src[pos] in '0'..'9') pos++
            }
            if (pos < src.length && (src[pos] == 'e' || src[pos] == 'E')) {
                isFloating = true
                pos++
                if (pos < src.length && (src[pos] == '+' || src[pos] == '-')) pos++
                if (pos >= src.length || src[pos] !in '0'..'9') {
                    throw IllegalArgumentException("Invalid exponent in number at $start")
                }
                while (pos < src.length && src[pos] in '0'..'9') pos++
            }
            val token = src.substring(start, pos)
            return if (isFloating) {
                token.toDoubleOrNull() ?: throw IllegalArgumentException("Invalid floating number '$token'")
            } else {
                token.toLongOrNull() ?: token.toDoubleOrNull()
                    ?: throw IllegalArgumentException("Invalid integer '$token'")
            }
        }

        private fun skipWhitespace() {
            while (pos < src.length && (src[pos] == ' ' || src[pos] == '\n' || src[pos] == '\r' || src[pos] == '\t')) {
                pos++
            }
        }

        private fun expect(expected: Char) {
            if (pos >= src.length || src[pos] != expected) {
                throw IllegalArgumentException("Expected '$expected' at $pos")
            }
            pos++
        }
    }
}
