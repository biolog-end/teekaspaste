package io.teeka.teekaspaste.format

import at.petrak.hexcasting.api.casting.PatternShapeMatch
import at.petrak.hexcasting.api.casting.eval.env.StaffCastEnv
import at.petrak.hexcasting.api.casting.iota.*
import at.petrak.hexcasting.api.casting.math.HexDir
import at.petrak.hexcasting.common.casting.PatternRegistryManifest
import net.minecraft.nbt.CompoundTag
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.InteractionHand
import net.minecraft.locale.Language

object HexDebugFormat {
    fun format(rootTag: CompoundTag, player: ServerPlayer): String {
        val iota = IotaType.deserialize(rootTag, player.serverLevel())
        if (iota is ListIota) {
            val sb = StringBuilder()
            var indent = 0
            for (item in iota.list) {
                val str = toHexDebugStr(item, player)
                
                if (str == "}") indent = Math.max(0, indent - 1)
                
                sb.append("    ".repeat(indent)).append(str).append("\n")
                
                
                if (str == "{") indent++
            }
            return sb.toString().trimEnd()
        }
        return toHexDebugStr(iota, player)
    }

    private fun toHexDebugStr(iota: Iota, player: ServerPlayer): String {
        return when (iota) {
            is PatternIota -> {
                val sig = iota.pattern.anglesSignature()
                val dir = iota.pattern.startDir

                if (sig == "qqq" && dir == HexDir.WEST) return "{"
                if (sig == "eee" && dir == HexDir.EAST) return "}"

                val env = StaffCastEnv(player, InteractionHand.MAIN_HAND)
                val match = PatternRegistryManifest.matchPattern(iota.pattern, env, false)

                when (match) {
                    is PatternShapeMatch.Normal -> Language.getInstance().getOrDefault("hexcasting.action.${match.key.location()}")
                    is PatternShapeMatch.PerWorld -> Language.getInstance().getOrDefault("hexcasting.action.${match.key.location()}")
                    is PatternShapeMatch.Special -> {
                        val handler = match.handler
                        if (handler is at.petrak.hexcasting.common.casting.actions.math.SpecialHandlerNumberLiteral) {
                            val num = handler.x
                            val numStr = if (num == num.toLong().toDouble()) num.toLong().toString() else num.toString()
                            "Numerical Reflection: $numStr"
                        } 
                        else if (handler is at.petrak.hexcasting.common.casting.actions.stack.SpecialHandlerMask) {
                            val maskStr = handler.mask.joinToString("") { if (it) "-" else "v" }
                            "Bookkeeper's Gambit: $maskStr"
                        } else {
                            "${dir.name} $sig".trim()
                        }
                    }
                    else -> "${dir.name} $sig".trim()
                }
            }
            is ListIota -> iota.list.joinToString(", ", "[", "]") { toHexDebugStr(it, player) }
            is DoubleIota -> {
                val num = iota.double
                if (num == num.toLong().toDouble()) num.toLong().toString() else num.toString()
            }
            is Vec3Iota -> "(${iota.vec3.x}, ${iota.vec3.y}, ${iota.vec3.z})"
            is BooleanIota -> if (iota.bool) "True" else "False"
            is NullIota -> "Null"
            is GarbageIota -> "Garbage"
            else -> iota.display().string
        }
    }
}