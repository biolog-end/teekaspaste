package io.teeka.teekaspaste.format

import at.petrak.hexcasting.api.casting.PatternShapeMatch
import at.petrak.hexcasting.api.casting.eval.env.StaffCastEnv
import at.petrak.hexcasting.api.casting.iota.BooleanIota
import at.petrak.hexcasting.api.casting.iota.DoubleIota
import at.petrak.hexcasting.api.casting.iota.GarbageIota
import at.petrak.hexcasting.api.casting.iota.Iota
import at.petrak.hexcasting.api.casting.iota.IotaType
import at.petrak.hexcasting.api.casting.iota.ListIota
import at.petrak.hexcasting.api.casting.iota.NullIota
import at.petrak.hexcasting.api.casting.iota.PatternIota
import at.petrak.hexcasting.api.casting.iota.Vec3Iota
import at.petrak.hexcasting.api.casting.math.HexDir
import at.petrak.hexcasting.common.casting.PatternRegistryManifest
import net.minecraft.locale.Language
import net.minecraft.nbt.CompoundTag
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.InteractionHand

object TeekasPastePatternFormat {
    fun format(rootTag: CompoundTag, player: ServerPlayer): String {
        return format(rootTag, player, rawPatterns = false)
    }

    fun formatRaw(rootTag: CompoundTag, player: ServerPlayer): String {
        return format(rootTag, player, rawPatterns = true)
    }

    private fun format(rootTag: CompoundTag, player: ServerPlayer, rawPatterns: Boolean): String {
        val iota = IotaType.deserialize(rootTag, player.serverLevel())
        if (iota !is ListIota) return toTeekasPasteString(iota, player, rawPatterns)

        val output = StringBuilder("[\n")
        var indent = 1
        for (item in iota.list) {
            val value = toTeekasPasteString(item, player, rawPatterns)
            if (value == "}") indent = maxOf(1, indent - 1)
            output.append("    ".repeat(indent)).append(value).append('\n')
            if (value == "{") indent++
        }
        return output.append(']').toString()
    }

    private fun toTeekasPasteString(iota: Iota, player: ServerPlayer, rawPatterns: Boolean): String {
        return when (iota) {
            is PatternIota -> {
                val signature = iota.pattern.anglesSignature()
                val direction = iota.pattern.startDir

                if (rawPatterns) return "${direction.name} $signature".trim()
                if (signature == "qqq" && direction == HexDir.WEST) return "{"
                if (signature == "eee" && direction == HexDir.EAST) return "}"

                val environment = StaffCastEnv(player, InteractionHand.MAIN_HAND)
                when (val match = PatternRegistryManifest.matchPattern(iota.pattern, environment, false)) {
                    is PatternShapeMatch.Normal -> Language.getInstance().getOrDefault("hexcasting.action.${match.key.location()}")
                    is PatternShapeMatch.PerWorld -> Language.getInstance().getOrDefault("hexcasting.action.${match.key.location()}")
                    is PatternShapeMatch.Special -> {
                        when (val handler = match.handler) {
                            is at.petrak.hexcasting.common.casting.actions.math.SpecialHandlerNumberLiteral -> {
                                val number = handler.x
                                val value = if (number == number.toLong().toDouble()) number.toLong().toString() else number.toString()
                                "Numerical Reflection: $value"
                            }
                            is at.petrak.hexcasting.common.casting.actions.stack.SpecialHandlerMask -> {
                                val mask = handler.mask.joinToString("") { if (it) "-" else "v" }
                                "Bookkeeper's Gambit: $mask"
                            }
                            else -> "${direction.name} $signature".trim()
                        }
                    }
                    else -> "${direction.name} $signature".trim()
                }
            }
            is ListIota -> iota.list.joinToString(", ", "[", "]") {
                toTeekasPasteString(it, player, rawPatterns)
            }
            is DoubleIota -> {
                val number = iota.double
                if (number == number.toLong().toDouble()) number.toLong().toString() else number.toString()
            }
            is Vec3Iota -> "(${iota.vec3.x}, ${iota.vec3.y}, ${iota.vec3.z})"
            is BooleanIota -> if (iota.bool) "True" else "False"
            is NullIota -> "Null"
            is GarbageIota -> "Garbage"
            else -> iota.display().string
        }
    }
}
