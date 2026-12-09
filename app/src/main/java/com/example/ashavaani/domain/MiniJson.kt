package com.example.ashavaani.domain

/**
 * Minimal dependency-free JSON reader for the bundled rules file.
 * Supports objects, arrays, strings, numbers, booleans and null.
 * Not a general-purpose library: throws on malformed input.
 */
object MiniJson {
    fun parse(text: String): Any? {
        val parser = Parser(text)
        val value = parser.readValue()
        parser.skipWhitespace()
        require(parser.atEnd()) { "Trailing characters after JSON value" }
        return value
    }

    private class Parser(private val text: String) {
        private var pos = 0

        fun atEnd(): Boolean = pos >= text.length

        fun skipWhitespace() {
            while (!atEnd() && text[pos].isWhitespace()) pos++
        }

        fun readValue(): Any? {
            skipWhitespace()
            require(!atEnd()) { "Unexpected end of JSON" }
            return when (val ch = text[pos]) {
                '{' -> readObject()
                '[' -> readArray()
                '"' -> readString()
                't' -> readLiteral("true", true)
                'f' -> readLiteral("false", false)
                'n' -> readLiteral("null", null)
                else -> if (ch == '-' || ch in '0'..'9') readNumber() else error("Unexpected character '$ch' at $pos")
            }
        }

        private fun readObject(): Map<String, Any?> {
            expect('{')
            val result = LinkedHashMap<String, Any?>()
            skipWhitespace()
            if (peek() == '}') {
                pos++
                return result
            }
            while (true) {
                skipWhitespace()
                val key = readString()
                skipWhitespace()
                expect(':')
                result[key] = readValue()
                skipWhitespace()
                when (peek()) {
                    ',' -> pos++
                    '}' -> {
                        pos++
                        return result
                    }
                    else -> error("Expected ',' or '}' at $pos")
                }
            }
        }

        private fun readArray(): List<Any?> {
            expect('[')
            val result = ArrayList<Any?>()
            skipWhitespace()
            if (peek() == ']') {
                pos++
                return result
            }
            while (true) {
                result.add(readValue())
                skipWhitespace()
                when (peek()) {
                    ',' -> pos++
                    ']' -> {
                        pos++
                        return result
                    }
                    else -> error("Expected ',' or ']' at $pos")
                }
            }
        }

        private fun readString(): String {
            expect('"')
            val sb = StringBuilder()
            while (true) {
                require(!atEnd()) { "Unterminated string" }
                when (val ch = text[pos++]) {
                    '"' -> return sb.toString()
                    '\\' -> sb.append(readEscape())
                    else -> sb.append(ch)
                }
            }
        }

        private fun readEscape(): Char {
            require(!atEnd()) { "Unterminated escape" }
            return when (val ch = text[pos++]) {
                '"' -> '"'
                '\\' -> '\\'
                '/' -> '/'
                'b' -> '\b'
                'f' -> '\u000C'
                'n' -> '\n'
                'r' -> '\r'
                't' -> '\t'
                'u' -> {
                    require(pos + 4 <= text.length) { "Bad unicode escape" }
                    val hex = text.substring(pos, pos + 4)
                    pos += 4
                    hex.toInt(16).toChar()
                }
                else -> error("Bad escape '\\$ch'")
            }
        }

        private fun readNumber(): Double {
            val start = pos
            if (peek() == '-') pos++
            while (!atEnd() && (text[pos].isDigit() || text[pos] in ".eE+-")) pos++
            return text.substring(start, pos).toDouble()
        }

        private fun readLiteral(literal: String, value: Any?): Any? {
            require(text.startsWith(literal, pos)) { "Expected '$literal' at $pos" }
            pos += literal.length
            return value
        }

        private fun peek(): Char {
            require(!atEnd()) { "Unexpected end of JSON" }
            return text[pos]
        }

        private fun expect(ch: Char) {
            require(!atEnd() && text[pos] == ch) { "Expected '$ch' at $pos" }
            pos++
        }
    }
}
