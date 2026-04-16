package io.teeka.teekaspaste.parsers

import at.petrak.hexcasting.api.casting.math.HexDir
import at.petrak.hexcasting.xplat.IXplatAbstractions
import net.minecraft.locale.Language
import net.minecraft.nbt.CompoundTag
import net.minecraft.nbt.ListTag

object HexDebugParser {
    private val reverseNameMap: Map<String, CompoundTag> by lazy {
        val map = mutableMapOf<String, CompoundTag>()
        val registry = IXplatAbstractions.INSTANCE.actionRegistry
        val lang = Language.getInstance()
        
        map["{"] = IotaFactory.makePattern("qqq", HexDir.WEST)
        map["}"] = IotaFactory.makePattern("eee", HexDir.EAST)
        map["Introspection"] = IotaFactory.makePattern("qqq", HexDir.WEST)
        map["Retrospection"] = IotaFactory.makePattern("eee", HexDir.EAST)

        if (registry != null) {
            for ((key, entry) in registry.entrySet()) {
                val locName = lang.getOrDefault("hexcasting.action.${key.location()}")
                map[locName] = IotaFactory.makePattern(entry.prototype().anglesSignature(), entry.prototype().startDir)
            }
        }
        map
    }

    private val numberPrefix: String by lazy { Language.getInstance().getOrDefault("hexcasting.action.hexcasting:number") }
    private val maskPrefix: String by lazy { Language.getInstance().getOrDefault("hexcasting.action.hexcasting:mask") }

    @JvmStatic
    fun tryParse(code: String): CompoundTag? {
        val lines = code.split("\n", "\r\n").map { it.trim() }.filter { it.isNotEmpty() }
        if (lines.isEmpty()) return null

        val listTag = ListTag()
        var isHexDebugFormat = false

        for (line in lines) {
            val parsed = parseIota(line) ?: return null 
            
            if (line == "{" || line == "}" || (line.contains(" ") && reverseNameMap.containsKey(line)) || 
                line.startsWith(numberPrefix) || line.startsWith(maskPrefix) || 
                line.startsWith("Numerical Reflection:") || line.startsWith("Bookkeeper's Gambit:")) {
                isHexDebugFormat = true
            }
            listTag.add(parsed)
        }

        if (!isHexDebugFormat) return null
        return IotaFactory.makeList(listTag)
    }

    private fun parseIota(t: String): CompoundTag? {
        if (t.startsWith("[") && t.endsWith("]")) {
            val inner = t.substring(1, t.length - 1).trim()
            if (inner.isEmpty()) return IotaFactory.makeList(ListTag())
            
            val elements = splitListElements(inner)
            val listTag = ListTag()
            for (el in elements) {
                val parsed = parseIota(el.trim()) ?: return null
                listTag.add(parsed)
            }
            return IotaFactory.makeList(listTag)
        }

        val vecMatch = Regex("""\(\s*(-?[\d.]+)\s*,\s*(-?[\d.]+)\s*,\s*(-?[\d.]+)\s*\)""").matchEntire(t)
        if (vecMatch != null) {
            val x = vecMatch.groupValues[1].toDoubleOrNull() ?: 0.0
            val y = vecMatch.groupValues[2].toDoubleOrNull() ?: 0.0
            val z = vecMatch.groupValues[3].toDoubleOrNull() ?: 0.0
            val vecList = ListTag()
            vecList.add(net.minecraft.nbt.DoubleTag.valueOf(x))
            vecList.add(net.minecraft.nbt.DoubleTag.valueOf(y))
            vecList.add(net.minecraft.nbt.DoubleTag.valueOf(z))
            return IotaFactory.makeType(IotaFactory.TYPE_VECTOR, vecList)
        }

        val num = t.toDoubleOrNull()
        if (num != null) return IotaFactory.makeNum(num)

        if (t.equals("True", ignoreCase = true)) return IotaFactory.makeType(IotaFactory.TYPE_BOOLEAN, net.minecraft.nbt.ByteTag.ONE)
        if (t.equals("False", ignoreCase = true)) return IotaFactory.makeType(IotaFactory.TYPE_BOOLEAN, net.minecraft.nbt.ByteTag.ZERO)
        if (t.equals("Null", ignoreCase = true)) return IotaFactory.makeType(IotaFactory.TYPE_NULL, net.minecraft.nbt.CompoundTag())
        if (t.equals("Garbage", ignoreCase = true)) return IotaFactory.makeType(IotaFactory.TYPE_GARBAGE, net.minecraft.nbt.StringTag.valueOf("Garbage"))

        return parsePattern(t)
    }

    private fun splitListElements(inner: String): List<String> {
        val result = mutableListOf<String>()
        var current = java.lang.StringBuilder()
        var depth = 0
        for (c in inner) {
            when (c) {
                '[' -> { depth++; current.append(c) }
                ']' -> { depth--; current.append(c) }
                ',' -> {
                    if (depth == 0) {
                        result.add(current.toString())
                        current.clear()
                    } else current.append(c)
                }
                else -> current.append(c)
            }
        }
        if (current.isNotBlank()) result.add(current.toString())
        return result
    }

    private fun parsePattern(t: String): CompoundTag? {
        reverseNameMap[t]?.let { return it }

        if (t.startsWith(numberPrefix) || t.startsWith("Numerical Reflection:")) {
            val numStr = t.substringAfter(":").trim()
            val num = numStr.toDoubleOrNull()
            if (num != null) {
                val seq = io.teeka.teekaspaste.misc.NumEvaluatorBrute.getAnglesFromNum(num)
                return IotaFactory.makePattern(seq, if (num < 0) HexDir.NORTH_EAST else HexDir.SOUTH_EAST)
            }
        }

        if (t.startsWith(maskPrefix) || t.startsWith("Bookkeeper's Gambit:")) {
            val mask = t.substringAfter(":").trim()
            val seq = StringBuilder()
            var line = true
            var start = HexDir.EAST
            if (mask.isNotEmpty() && mask[0] == 'v') {
                line = false
                seq.append('a')
                start = HexDir.SOUTH_EAST
            }
            for (i in 1 until mask.length) {
                val c = mask[i]
                if (c == '-') {
                    seq.append(if (line) "w" else "e")
                    line = true
                } else if (c == 'v') {
                    seq.append(if (line) "ea" else "da")
                    line = false
                }
            }
            return IotaFactory.makePattern(seq.toString(), start)
        }

        val rawMatch = Regex("""^(EAST|WEST|NORTH_EAST|NORTH_WEST|SOUTH_EAST|SOUTH_WEST)(?: ([qweasd]+))?$""").matchEntire(t)
        if (rawMatch != null) {
            val dirStr = rawMatch.groupValues[1]
            val sig = rawMatch.groupValues[2]
            val dir = HexDir.valueOf(dirStr)
            return IotaFactory.makePattern(sig, dir)
        }

        return null
    }
}