package io.teeka.teekaspaste.misc

class StringEscaper {
    companion object {
        fun escape(string: String): String {
            var string = string.replace("\\", "\\\\")
            string = string.replace("\r", "\\r")
            string = string.replace("\n", "\\n")
            string = string.replace("\"", "\\\"")
            return string
        }


        fun unescape(string: String): String {
            val result = StringBuilder()
            var index = 0
            while (index < string.length) {
                val current = string[index++]
                if (current != '\\') {
                    result.append(current)
                    continue
                }

                require(index < string.length) { "illegal escape pattern, trailing backslash" }
                result.append(
                    when (val escaped = string[index++]) {
                        'n' -> '\n'
                        'r' -> '\r'
                        '\\' -> '\\'
                        '"' -> '"'
                        else -> throw IllegalArgumentException("invalid escape sequence: \\$escaped")
                    }
                )
            }
            return result.toString()
        }
    }
}
