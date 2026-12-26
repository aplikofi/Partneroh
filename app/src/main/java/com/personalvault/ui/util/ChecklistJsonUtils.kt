package com.personalvault.ui.util

import com.personalvault.data.local.model.ChecklistItem

data class ChecklistProgress(
    val doneCount: Int,
    val totalCount: Int,
    val isAllDone: Boolean
)

/**
 * Pure-Kotlin checklist JSON serializer/parser compatible with existing `org.json` payloads
 * stored in Room, with zero Android framework dependencies so domain logic runs directly on JVM.
 */
object ChecklistJsonUtils {

    fun serializeChecklist(items: List<ChecklistItem>): String {
        val sb = StringBuilder()
        sb.append('[')
        items.forEachIndexed { index, item ->
            if (index > 0) sb.append(',')
            sb.append("{\"id\":")
            appendJsonString(sb, item.id)
            sb.append(",\"text\":")
            appendJsonString(sb, item.text)
            sb.append(",\"isDone\":")
            sb.append(item.isDone)
            sb.append('}')
        }
        sb.append(']')
        return sb.toString()
    }

    fun deserializeChecklist(json: String?): List<ChecklistItem> {
        if (json.isNullOrBlank()) return emptyList()
        return runCatching {
            val parsed = JsonMiniParser(json).parseValue() as? List<*> ?: return emptyList()
            parsed.mapNotNull { entry ->
                val obj = entry as? Map<*, *> ?: return@mapNotNull null
                ChecklistItem(
                    id = obj["id"] as? String ?: "",
                    text = obj["text"] as? String ?: "",
                    isDone = obj["isDone"] as? Boolean ?: false
                )
            }
        }.getOrDefault(emptyList())
    }

    fun serializeCompletedIds(ids: Set<String>): String {
        val sb = StringBuilder()
        sb.append('[')
        var first = true
        for (id in ids) {
            if (id.isBlank()) continue
            if (!first) sb.append(',')
            appendJsonString(sb, id)
            first = false
        }
        sb.append(']')
        return sb.toString()
    }

    fun deserializeCompletedIds(json: String?): Set<String> {
        if (json.isNullOrBlank()) return emptySet()
        return runCatching {
            val parsed = JsonMiniParser(json).parseValue() as? List<*> ?: return emptySet()
            val set = linkedSetOf<String>()
            for (entry in parsed) {
                val id = entry as? String ?: continue
                if (id.isNotBlank()) set.add(id)
            }
            set
        }.getOrDefault(emptySet())
    }

    fun evaluateHabitChecklist(itemsJson: String?, completedIdsJson: String?): ChecklistProgress {
        val items = deserializeChecklist(itemsJson)
        val completedIds = deserializeCompletedIds(completedIdsJson)
        return evaluateItemsAgainstIds(items, completedIds)
    }

    fun evaluateItemsAgainstIds(items: List<ChecklistItem>, completedIds: Set<String>): ChecklistProgress {
        val total = items.size
        val done = items.count { it.id in completedIds }
        return ChecklistProgress(
            doneCount = done,
            totalCount = total,
            isAllDone = total > 0 && done == total
        )
    }

    fun evaluateTaskChecklist(itemsJson: String?): ChecklistProgress {
        val items = deserializeChecklist(itemsJson)
        val total = items.size
        val done = items.count { it.isDone }
        return ChecklistProgress(
            doneCount = done,
            totalCount = total,
            isAllDone = total > 0 && done == total
        )
    }

    fun toggleTaskChecklistItem(itemsJson: String?, itemId: String, isDone: Boolean): Pair<String, ChecklistProgress> {
        val items = deserializeChecklist(itemsJson)
        val updated = items.map { item ->
            if (item.id == itemId) item.copy(isDone = isDone) else item
        }
        return serializeChecklist(updated) to evaluateItemsAgainstIds(
            items = updated,
            completedIds = updated.filter { it.isDone }.map { it.id }.toSet()
        )
    }

    private fun appendJsonString(sb: StringBuilder, value: String) {
        sb.append('"')
        for (ch in value) {
            when (ch) {
                '"' -> sb.append("\\\"")
                '\\' -> sb.append("\\\\")
                '\b' -> sb.append("\\b")
                '\u000C' -> sb.append("\\f")
                '\n' -> sb.append("\\n")
                '\r' -> sb.append("\\r")
                '\t' -> sb.append("\\t")
                else -> {
                    if (ch.code < 0x20) {
                        sb.append("\\u")
                        sb.append(ch.code.toString(16).padStart(4, '0'))
                    } else {
                        sb.append(ch)
                    }
                }
            }
        }
        sb.append('"')
    }

    private class JsonMiniParser(private val src: String) {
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
                else -> throw IllegalArgumentException("Unexpected char '${src[pos]}' at $pos")
            }
        }

        private fun parseObject(): Map<String, Any?> {
            expect('{')
            val map = linkedMapOf<String, Any?>()
            skipWhitespace()
            if (peek() == '}') {
                pos++
                return map
            }
            while (true) {
                skipWhitespace()
                val key = parseString()
                skipWhitespace()
                expect(':')
                val value = parseValue()
                map[key] = value
                skipWhitespace()
                when (peek()) {
                    ',' -> pos++
                    '}' -> {
                        pos++
                        return map
                    }
                    else -> throw IllegalArgumentException("Expected ',' or '}' at $pos")
                }
            }
        }

        private fun parseArray(): List<Any?> {
            expect('[')
            val list = mutableListOf<Any?>()
            skipWhitespace()
            if (peek() == ']') {
                pos++
                return list
            }
            while (true) {
                list.add(parseValue())
                skipWhitespace()
                when (peek()) {
                    ',' -> pos++
                    ']' -> {
                        pos++
                        return list
                    }
                    else -> throw IllegalArgumentException("Expected ',' or ']' at $pos")
                }
            }
        }

        private fun parseString(): String {
            expect('"')
            val sb = StringBuilder()
            while (pos < src.length) {
                val ch = src[pos++]
                if (ch == '"') return sb.toString()
                if (ch == '\\') {
                    if (pos >= src.length) throw IllegalArgumentException("Unterminated escape")
                    when (val esc = src[pos++]) {
                        '"' -> sb.append('"')
                        '\\' -> sb.append('\\')
                        '/' -> sb.append('/')
                        'b' -> sb.append('\b')
                        'f' -> sb.append('\u000C')
                        'n' -> sb.append('\n')
                        'r' -> sb.append('\r')
                        't' -> sb.append('\t')
                        'u' -> {
                            if (pos + 4 > src.length) throw IllegalArgumentException("Invalid unicode escape")
                            val hex = src.substring(pos, pos + 4)
                            sb.append(hex.toInt(16).toChar())
                            pos += 4
                        }
                        else -> throw IllegalArgumentException("Invalid escape '\\$esc'")
                    }
                } else {
                    sb.append(ch)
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

        private fun parseNumber(): Double {
            val start = pos
            if (src[pos] == '-') pos++
            while (pos < src.length && (src[pos] in '0'..'9' || src[pos] == '.' || src[pos] == 'e' || src[pos] == 'E' || src[pos] == '+' || src[pos] == '-')) {
                pos++
            }
            return src.substring(start, pos).toDouble()
        }

        private fun skipWhitespace() {
            while (pos < src.length && src[pos].isWhitespace()) pos++
        }

        private fun peek(): Char? = if (pos < src.length) src[pos] else null

        private fun expect(expected: Char) {
            if (pos >= src.length || src[pos] != expected) {
                throw IllegalArgumentException("Expected '$expected' at $pos")
            }
            pos++
        }
    }
}
