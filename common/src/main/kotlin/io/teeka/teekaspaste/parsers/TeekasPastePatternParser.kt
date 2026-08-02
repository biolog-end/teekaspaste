package io.teeka.teekaspaste.parsers

import at.petrak.hexcasting.api.casting.math.HexDir
import at.petrak.hexcasting.common.casting.PatternRegistryManifest
import at.petrak.hexcasting.xplat.IXplatAbstractions
import dev.architectury.platform.Platform
import io.teeka.teekaspaste.misc.StringEscaper
import net.minecraft.locale.Language
import net.minecraft.nbt.ByteTag
import net.minecraft.nbt.CompoundTag
import net.minecraft.nbt.DoubleTag
import net.minecraft.nbt.ListTag
import net.minecraft.nbt.StringTag
import net.minecraft.server.level.ServerPlayer

object TeekasPastePatternParser {
    private val numberPattern = "[+-]?(?:\\d+(?:\\.\\d*)?|\\.\\d+)(?:[eE][+-]?\\d+)?"
    private val vectorPattern = Regex("""\(\s*($numberPattern)\s*,\s*($numberPattern)\s*,\s*($numberPattern)\s*\)""")
    private val rawPattern = Regex("""^(EAST|WEST|NORTH_EAST|NORTH_WEST|SOUTH_EAST|SOUTH_WEST)(?: ([qweasd]+))?$""")

    private fun reverseNameMap(player: ServerPlayer): Map<String, CompoundTag> {
        val map = mutableMapOf<String, CompoundTag>()
        val registry = IXplatAbstractions.INSTANCE.actionRegistry
        val lang = Language.getInstance()

        map["{"] = IotaFactory.makePattern("qqq", HexDir.WEST)
        map["}"] = IotaFactory.makePattern("eee", HexDir.EAST)
        map["Introspection"] = IotaFactory.makePattern("qqq", HexDir.WEST)
        map["Retrospection"] = IotaFactory.makePattern("eee", HexDir.EAST)

        if (registry != null) {
            for ((key, entry) in registry.entrySet()) {
                val pattern = PatternRegistryManifest.getCanonicalStrokesPerWorld(
                    key,
                    player.serverLevel().server.overworld(),
                ) ?: entry.prototype()
                val tag = IotaFactory.makePattern(pattern.anglesSignature(), pattern.startDir)
                val id = key.location()
                map[lang.getOrDefault("hexcasting.action.$id")] = tag
                map[id.path] = tag
                map[id.toString()] = tag
            }
        }
        return map
    }

    private val numberPrefix: String by lazy {
        Language.getInstance().getOrDefault("hexcasting.action.hexcasting:number")
    }
    private val maskPrefix: String by lazy {
        Language.getInstance().getOrDefault("hexcasting.action.hexcasting:mask")
    }

    @JvmStatic
    fun tryParse(code: String, player: ServerPlayer): CompoundTag? {
        val tokens = tokenize(code) ?: return null
        if (tokens.isEmpty()) return null

        val reverseNameMap = reverseNameMap(player)
        var index = 0
        var sawFormatSignal = tokens.any { it == "[" || it == "]" }

        fun parseSequence(expectClosingBracket: Boolean): ListTag {
            val result = ListTag()
            while (index < tokens.size) {
                when (val token = tokens[index++]) {
                    "[" -> result.add(IotaFactory.makeList(parseSequence(true)))
                    "]" -> {
                        if (!expectClosingBracket) throw IllegalArgumentException("Unexpected closing bracket ]")
                        return result
                    }
                    else -> {
                        val parsed = parseIota(token, reverseNameMap)
                            ?: throw IllegalArgumentException("Unknown TeekasPaste token: $token")
                        if (isFormatToken(token, reverseNameMap)) sawFormatSignal = true
                        result.add(parsed)
                    }
                }
            }
            if (expectClosingBracket) throw IllegalArgumentException("Unclosed bracket [")
            return result
        }

        return try {
            val root = if (hasSingleOuterList(tokens)) {
                index = 1
                parseSequence(true).also {
                    if (index != tokens.size) throw IllegalArgumentException("Unexpected content after root list")
                }
            } else {
                parseSequence(false)
            }
            if (!sawFormatSignal) null else IotaFactory.makeList(root)
        } catch (_: IllegalArgumentException) {
            null
        }
    }

    private fun tokenize(code: String): List<String>? {
        val result = mutableListOf<String>()
        val current = StringBuilder()
        var inString = false
        var escaped = false
        var parenthesisDepth = 0
        var inLineComment = false
        var inBlockComment = false
        var index = 0

        fun flush() {
            current.toString().trim().takeIf { it.isNotEmpty() }?.let(result::add)
            current.clear()
        }

        while (index < code.length) {
            val char = code[index]
            val next = code.getOrNull(index + 1)

            if (inLineComment) {
                if (char == '\n' || char == '\r') {
                    inLineComment = false
                    flush()
                }
                index++
                continue
            }
            if (inBlockComment) {
                if (char == '*' && next == '/') {
                    inBlockComment = false
                    index += 2
                } else {
                    index++
                }
                continue
            }
            if (inString) {
                current.append(char)
                if (escaped) {
                    escaped = false
                } else if (char == '\\') {
                    escaped = true
                } else if (char == '"') {
                    inString = false
                }
                index++
                continue
            }

            if (char == '/' && next == '/') {
                inLineComment = true
                index += 2
                continue
            }
            if (char == '/' && next == '*') {
                inBlockComment = true
                index += 2
                continue
            }

            when (char) {
                '"' -> {
                    inString = true
                    current.append(char)
                }
                '(' -> {
                    parenthesisDepth++
                    current.append(char)
                }
                ')' -> {
                    if (parenthesisDepth == 0) return null
                    parenthesisDepth--
                    current.append(char)
                }
                '[', ']', '{', '}' -> {
                    if (parenthesisDepth == 0) {
                        flush()
                        result.add(char.toString())
                    } else {
                        current.append(char)
                    }
                }
                ',', '\n', '\r' -> {
                    if (parenthesisDepth == 0) flush() else current.append(char)
                }
                else -> current.append(char)
            }
            index++
        }

        if (inString || escaped || inBlockComment || parenthesisDepth != 0) return null
        flush()
        return result
    }

    private fun hasSingleOuterList(tokens: List<String>): Boolean {
        if (tokens.firstOrNull() != "[" || tokens.lastOrNull() != "]") return false
        var depth = 0
        for ((index, token) in tokens.withIndex()) {
            when (token) {
                "[" -> depth++
                "]" -> depth--
            }
            if (depth < 0 || (depth == 0 && index != tokens.lastIndex)) return false
        }
        return depth == 0
    }

    private fun isFormatToken(token: String, reverseNameMap: Map<String, CompoundTag>): Boolean {
        return reverseNameMap.containsKey(token) ||
            token.startsWith(numberPrefix) ||
            token.startsWith(maskPrefix) ||
            token.startsWith("Numerical Reflection:") ||
            token.startsWith("Bookkeeper's Gambit:") ||
            rawPattern.matches(token) ||
            vectorPattern.matches(token) ||
            (token.startsWith('"') && token.endsWith('"'))
    }

    private fun parseIota(token: String, reverseNameMap: Map<String, CompoundTag>): CompoundTag? {
        reverseNameMap[token]?.let { return it }

        vectorPattern.matchEntire(token)?.let { match ->
            val vector = ListTag()
            vector.add(DoubleTag.valueOf(match.groupValues[1].toDouble()))
            vector.add(DoubleTag.valueOf(match.groupValues[2].toDouble()))
            vector.add(DoubleTag.valueOf(match.groupValues[3].toDouble()))
            return IotaFactory.makeType(IotaFactory.TYPE_VECTOR, vector)
        }

        token.toDoubleOrNull()?.let { return IotaFactory.makeNum(it) }

        if (token.equals("True", ignoreCase = true)) {
            return IotaFactory.makeType(IotaFactory.TYPE_BOOLEAN, ByteTag.ONE)
        }
        if (token.equals("False", ignoreCase = true)) {
            return IotaFactory.makeType(IotaFactory.TYPE_BOOLEAN, ByteTag.ZERO)
        }
        if (token.equals("Null", ignoreCase = true)) {
            return IotaFactory.makeType(IotaFactory.TYPE_NULL, CompoundTag())
        }
        if (token.equals("Garbage", ignoreCase = true)) {
            return IotaFactory.makeType(IotaFactory.TYPE_GARBAGE, StringTag.valueOf("Garbage"))
        }
        if (token.startsWith('"') && token.endsWith('"') && token.length >= 2 && Platform.isModLoaded("moreiotas")) {
            return PluginIotaFactory.makeString(StringEscaper.unescape(token.substring(1, token.length - 1)))
        }

        return parsePattern(token)
    }

    private fun parsePattern(token: String): CompoundTag? {
        if (token.startsWith(numberPrefix) || token.startsWith("Numerical Reflection:")) {
            val number = token.substringAfter(':').trim().toDoubleOrNull() ?: return null
            val angles = io.teeka.teekaspaste.misc.NumEvaluatorBrute.getAnglesFromNum(number)
            return IotaFactory.makePattern(angles, if (number < 0) HexDir.NORTH_EAST else HexDir.SOUTH_EAST)
        }

        if (token.startsWith(maskPrefix) || token.startsWith("Bookkeeper's Gambit:")) {
            val mask = token.substringAfter(':').trim()
            if (mask.any { it != '-' && it != 'v' }) return null
            val angles = StringBuilder()
            var line = true
            var start = HexDir.EAST
            if (mask.firstOrNull() == 'v') {
                line = false
                angles.append('a')
                start = HexDir.SOUTH_EAST
            }
            for (char in mask.drop(1)) {
                when (char) {
                    '-' -> {
                        angles.append(if (line) "w" else "e")
                        line = true
                    }
                    'v' -> {
                        angles.append(if (line) "ea" else "da")
                        line = false
                    }
                }
            }
            return IotaFactory.makePattern(angles.toString(), start)
        }

        rawPattern.matchEntire(token)?.let { match ->
            return IotaFactory.makePattern(match.groupValues[2], HexDir.valueOf(match.groupValues[1]))
        }
        return null
    }
}
