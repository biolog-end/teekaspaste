package io.teeka.teekaspaste.parsers.nbt2str.plugins;

import at.petrak.hexcasting.common.lib.hex.HexIotaTypes;
import io.teeka.teekaspaste.misc.StringProcessors;
import io.teeka.teekaspaste.parsers.PluginIotaFactory;
import io.teeka.teekaspaste.parsers.nbt2str.INbt2Str;
import net.minecraft.nbt.CompoundTag;

public class DimParser implements INbt2Str {
    @Override
    public boolean match(CompoundTag node) {
        return isType(node, PluginIotaFactory.TYPE_DIM);
    }

    @Override
    public String parse(CompoundTag node) {
        node = node.getCompound(HexIotaTypes.KEY_DATA);
        var dim = node.getString("dim_key");
        return "dim_%s".formatted(StringProcessors.OMIT_MC.apply(dim));
    }
}
