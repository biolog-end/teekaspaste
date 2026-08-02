package io.teeka.teekaspaste.parsers.str2nbt;

import at.petrak.hexcasting.api.casting.math.HexDir;
import at.petrak.hexcasting.api.mod.HexTags;
import at.petrak.hexcasting.api.utils.HexUtils;
import at.petrak.hexcasting.common.casting.PatternRegistryManifest;
import at.petrak.hexcasting.xplat.IXplatAbstractions;
import io.teeka.teekaspaste.parsers.IPlayerBinder;
import io.teeka.teekaspaste.parsers.IotaFactory;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.Map;

public class ToPattern implements IStr2Nbt {
    Map<String, CompoundTag> target = null;
    final boolean isLazy;

    ToPattern(boolean isLazy) {
        this.isLazy = isLazy;
    }

    ToPattern(Map<String, CompoundTag> map) {
        this.target = map;
        this.isLazy = false;
    }

    private void ensureLoaded() {
        if (!isLazy || target != null) return;
        target = new HashMap<>();
        var registry = IXplatAbstractions.INSTANCE.getActionRegistry();
        if (registry == null) return;
        for (var entry : registry.entrySet()) {
            // Great spells receive a different pattern for every world. Their
            // prototypes are only used to generate it, so never expose those
            // prototypes through the regular action parser.
            if (HexUtils.isOfTag(registry, entry.getKey(), HexTags.Actions.PER_WORLD_PATTERN)) continue;
            var id = entry.getKey().location();
            var are = entry.getValue();
            var shortName = id.getPath();
            var nbt = IotaFactory.makePattern(are.prototype().anglesSignature(), are.prototype().getStartDir());
            target.put(shortName, nbt);
            target.put(id.toString(), nbt);
        }
    }

    @Override
    public boolean match(String node) {
        ensureLoaded();
        return this.target != null && this.target.containsKey(node);
    }

    @Override
    public CompoundTag parse(String node) {
        ensureLoaded();
        return this.target != null ? this.target.get(node) : null;
    }

    public static final ToPattern NORMAL = new ToPattern(true);
    public static final ToPattern META;
    public static final ToGreatPattern GREAT = new ToGreatPattern();

    static {
        var metaMap = new HashMap<String, CompoundTag>();
        metaMap.put("\\", IotaFactory.makePattern("qqqaw", HexDir.WEST));
        metaMap.put("del", IotaFactory.makePattern("eeedw", HexDir.EAST));
        metaMap.put("(", IotaFactory.makePattern("qqq", HexDir.WEST));
        metaMap.put(")", IotaFactory.makePattern("eee", HexDir.EAST));
        META = new ToPattern(metaMap);
    }

    public static class ToGreatPattern extends ToPattern implements IPlayerBinder {
        ToGreatPattern() {
            super(false); // Great паттерны теперь работают без проверок через NORMAL
            this.target = new HashMap<>();
        }

        @Override
        public void BindPlayer(ServerPlayer p) {
            target.clear();

            var registry = IXplatAbstractions.INSTANCE.getActionRegistry();
            if (registry == null || p.getServer() == null) return;

            var overworld = p.getServer().overworld();
            for (var entry : registry.entrySet()) {
                var key = entry.getKey();
                if (!HexUtils.isOfTag(registry, key, HexTags.Actions.PER_WORLD_PATTERN)) continue;

                // This reads Hexcasting's SavedData, which preserves the actual
                // generated pattern for this particular world.
                var pattern = PatternRegistryManifest.getCanonicalStrokesPerWorld(key, overworld);
                if (pattern == null) continue;

                var id = key.location();
                var nbt = IotaFactory.makePattern(pattern.anglesSignature(), pattern.getStartDir());
                target.put(id.getPath(), nbt);
                target.put(id.toString(), nbt);
            }
        }
    }
}
