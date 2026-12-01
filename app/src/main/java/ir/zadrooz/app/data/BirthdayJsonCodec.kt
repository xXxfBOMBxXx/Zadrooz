package ir.zadrooz.app.data

import ir.zadrooz.app.calendar.BirthdayCalendarBasis
import ir.zadrooz.app.calendar.BirthdayPerson
import ir.zadrooz.app.calendar.LeapDayPolicy
import ir.zadrooz.app.calendar.RelationCategory
import ir.zadrooz.app.calendar.ShahanshahiCalendar
import java.time.LocalDate

enum class ThemeMode(val labelFa: String) {
    DARK("تاریک سلطنتی"),
    LIGHT("روشن عاجی"),
    SYSTEM("همگام با گوشی")
}

data class ZadroozStoragePayload(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val sampleInitialized: Boolean = true,
    val people: List<BirthdayPerson> = emptyList()
)

/**
 * Dependency-free JSON codec for Zadrooz backup & persistence so that serialization
 * behaves identically on Android and pure-JVM unit tests.
 */
object BirthdayJsonCodec {

    fun encode(payload: ZadroozStoragePayload): String = buildString {
        append("{\n")
        append("  \"version\": 1,\n")
        append("  \"themeMode\": \"${payload.themeMode.name}\",\n")
        append("  \"sampleInitialized\": ${payload.sampleInitialized},\n")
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

    fun decode(raw: String): ZadroozStoragePayload {
        val parsed = MiniJsonParser(raw).parseValue() as? Map<*, *>
            ?: throw IllegalArgumentException("Invalid JSON root")

        val themeName = parsed["themeMode"] as? String
        val themeMode = ThemeMode.entries.firstOrNull { it.name == themeName } ?: ThemeMode.DARK
        val sampleInitialized = (parsed["sampleInitialized"] as? Boolean) ?: true
        val rawPeople = parsed["people"] as? List<*> ?: emptyList<Any?>()

        val people = rawPeople.mapNotNull { item ->
            val obj = item as? Map<*, *> ?: return@mapNotNull null
            val id = (obj["id"] as? String)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val name = (obj["name"] as? String)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val birthStr = obj["birthGregorian"] as? String
            val birthDate = birthStr?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
                ?: (obj["birthShahanshahi"] as? String)?.let { parseShahanshahiIso(it) }
                ?: return@mapNotNull null

            val pref = BirthdayCalendarBasis.entries.firstOrNull { it.name == obj["preferredCalendar"] }
                ?: BirthdayCalendarBasis.SHAHANSHAHI
            val leap = LeapDayPolicy.entries.firstOrNull { it.name == obj["leapDayPolicy"] }
                ?: LeapDayPolicy.BEFORE_DAY
            val rel = RelationCategory.entries.firstOrNull { it.name == obj["relation"] }
                ?: RelationCategory.FRIEND
            val notes = (obj["notes"] as? String).orEmpty()
            val colorIdx = ((obj["avatarColorIndex"] as? Number)?.toInt() ?: 0).coerceAtLeast(0)

            BirthdayPerson(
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

        return ZadroozStoragePayload(
            themeMode = themeMode,
            sampleInitialized = sampleInitialized,
            people = people
        )
    }

    private fun parseShahanshahiIso(value: String): LocalDate? {
        val parts = value.split("-")
        if (parts.size != 3) return null
        val y = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        val d = parts[2].toIntOrNull() ?: return null
        val date = ir.zadrooz.app.calendar.ShahanshahiDate(y, m, d)
        return if (ShahanshahiCalendar.isValidShahanshahiDate(y, m, d)) {
            ShahanshahiCalendar.toGregorian(date)
        } else {
            null
        }
    }

    private fun escape(text: String): String = buildString(text.length) {
        for (ch in text) {
            when (ch) {
                '\\' -> append("\\\\")
                '"' -> append("\\\"")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> append(ch)
            }
        }
    }

    private class MiniJsonParser(private val src: String) {
        private var pos = 0

        fun parseValue(): Any? {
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
                } else {
                    expect('}')
                    break
                }
            }
            return map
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
                } else {
                    expect(']')
                    break
                }
            }
            return list
        }

        private fun parseString(): String {
            expect('"')
            val sb = StringBuilder()
            while (pos < src.length) {
                val ch = src[pos++]
                when (ch) {
                    '"' -> return sb.toString()
                    '\\' -> {
                        if (pos >= src.length) throw IllegalArgumentException("Unterminated escape")
                        when (val esc = src[pos++]) {
                            '"', '\\', '/' -> sb.append(esc)
                            'b' -> sb.append('\b')
                            'f' -> sb.append('\u000C')
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            'u' -> {
                                val hex = src.substring(pos, pos + 4)
                                sb.append(hex.toInt(16).toChar())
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
            if (src[pos] == '-') pos++
            while (pos < src.length && (src[pos].isDigit() || src[pos] in ".eE+-")) {
                pos++
            }
            val token = src.substring(start, pos)
            return if (token.contains('.') || token.contains('e') || token.contains('E')) {
                token.toDouble()
            } else {
                token.toLong()
            }
        }

        private fun skipWhitespace() {
            while (pos < src.length && src[pos].isWhitespace()) pos++
        }

        private fun expect(expected: Char) {
            if (pos >= src.length || src[pos] != expected) {
                throw IllegalArgumentException("Expected '$expected' at $pos")
            }
            pos++
        }
    }
}
