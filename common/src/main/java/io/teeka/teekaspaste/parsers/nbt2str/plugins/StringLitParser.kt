package io.teeka.teekaspaste.parsers.nbt2str.plugins

import at.petrak.hexcasting.common.lib.hex.HexIotaTypes
import io.teeka.teekaspaste.misc.StringEscaper
import io.teeka.teekaspaste.parsers.PluginIotaFactory
import io.teeka.teekaspaste.parsers.nbt2str.INbt2Str
import net.minecraft.nbt.CompoundTag

class StringLitParser : INbt2Str {
    override fun match(node: CompoundTag): Boolean = isType(node, PluginIotaFactory.TYPE_STRING)

    override fun parse(node: CompoundTag): String? {
        var data = node.getString(HexIotaTypes.KEY_DATA)
        data = StringEscaper.escape(data)
        return '"' + data + '"'
    }
}
