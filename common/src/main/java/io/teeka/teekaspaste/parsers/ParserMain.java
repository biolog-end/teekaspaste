package io.teeka.teekaspaste.parsers;

import at.petrak.hexcasting.common.lib.hex.HexIotaTypes;
import io.teeka.teekaspaste.TeekasPaste;
import io.teeka.teekaspaste.misc.CodeHelpers;
import io.teeka.teekaspaste.misc.StringProcessors;
import io.teeka.teekaspaste.parsers.nbt2str.*;
import io.teeka.teekaspaste.parsers.nbt2str.plugins.*;
import io.teeka.teekaspaste.parsers.str2nbt.*;
import io.teeka.teekaspaste.parsers.str2nbt.plugins.PluginConstParsers;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.*;

import static io.teeka.teekaspaste.parsers.str2nbt.ConstParsers.*;

public class ParserMain {
    static boolean mutableFlag = false;
    static List<IStr2Nbt> str2nbtParsers = new ArrayList<>();
    static List<INbt2Str> nbt2strParsers = new ArrayList<>();
    static CompoundTag IGNORED = new CompoundTag();

    public static CompoundTag ParseSingleNode(String frag) {
        for (var p : str2nbtParsers) {
            if (p.match(frag)) {
                if (p.ignored()) return IGNORED;
                var res = p.parse(frag);
                CostTracker.INSTANCE.addCost(p.getCost());
                return res;
            }
        }
        return null;
    }

    public static synchronized CompoundTag ParseCode(String code, ServerPlayer caller) {
        List<String> cutterResult;
        try {
            cutterResult = CodeCutter.splitCode(code);
        } catch (Throwable e) {
            caller.sendSystemMessage(CodeHelpers.dumpError(Component.translatable("teekaspaste.msg.parse_error", e.getLocalizedMessage()), e));
            cutterResult = CodeCutter.tryRecoverSplittedCode();
        }
        return ParseCode(cutterResult, caller);
    }

    public static synchronized CompoundTag ParseCode(List<String> nodes, ServerPlayer caller) {
        if (caller == null) return IotaFactory.makeList(new ListTag());
        CodeHelpers.autoRefresh(caller.getServer());
        for (var p : str2nbtParsers) if (p instanceof IPlayerBinder pb) pb.BindPlayer(caller);
        try (var ignored = CostTracker.INSTANCE.beginTrack(caller)) {
            return _parseCode(nodes, caller);
        }
    }

    private static CompoundTag _parseCode(List<String> nodes, ServerPlayer caller) {
        var stack = new Stack<ListTag>();
        stack.add(new ListTag());
        try {
            for (String frag : nodes) {
                switch (frag) {
                    // special: nested list
                    case "[":
                        stack.push(new ListTag());
                        break;
                    case "]":
                        if (stack.size() <= 1) {
                            throw new RuntimeException("Unexpected closing bracket ]");
                        }
                        var inner = IotaFactory.makeList(stack.pop());
                        stack.peek().add(inner);
                        break;
                    default:
                        try {
                            var parsed = ParseSingleNode(frag);
                            if (parsed == null)
                                caller.sendSystemMessage(Component.translatable("teekaspaste.msg.error.unknown_symbol", frag).withStyle(ChatFormatting.GOLD));
                            else if (parsed != IGNORED) stack.peek().add(parsed);
                        } catch (Throwable e) {
                            caller.sendSystemMessage(CodeHelpers.dumpError(Component.translatable("teekaspaste.msg.parse_error_node", frag, e.getLocalizedMessage()), e));
                        }
                        break;
                }
            }
            if (stack.size() > 1) {
                throw new RuntimeException("Unclosed bracket [");
            }
        } catch (Throwable e) {
            caller.sendSystemMessage(CodeHelpers.dumpError(Component.translatable("teekaspaste.msg.parse_error", e.getLocalizedMessage()), e));
            // try fix data anyway
            while (stack.size() > 1) {
                var sub = IotaFactory.makeList(stack.pop());
                stack.peek().add(sub);
            }
            return IotaFactory.makeList(stack.isEmpty() ? new ListTag() : stack.pop());
        }
        return IotaFactory.makeList(stack.pop());
    }

    public static List<String> preMatchClipboardClient(String code) {
        var res = new ArrayList<String>();
        List<String> frags;
        try {
            frags = CodeCutter.splitCode(code);
        } catch (Throwable e) {
            return res;
        }

        for (var frag : frags) {
            var matched = false;
            if ("[".equals(frag) || "]".equals(frag)) {
                res.add(frag);
                matched = true;
            } else for (var p : str2nbtParsers) {
                if (p.match(frag) && !p.ignored()) {
                    res.add(frag);
                    matched = true;
                    break;
                }
            }
        }
        return res;
    }

    public static synchronized String ParseIotaNbt(CompoundTag node, ServerPlayer caller, StringProcessors.F post) {
        return ParseIotaNbt(node, caller, 0, post);
    }
    public static synchronized String ParseIotaNbt(CompoundTag node, ServerPlayer caller, int configNum, StringProcessors.F post) {
        var res = _parseIotaNbt(node, caller, configNum, true);
        res = post.apply(res);
        return res;
    }

    private static synchronized String _parseIotaNbt(CompoundTag node, ServerPlayer caller, int configNum, boolean isRoot) {
        // bind caller
        if (isRoot) for (var p : nbt2strParsers) {
            p.receiveConfigNum(configNum);
            if (p instanceof IPlayerBinder pb) pb.BindPlayer(caller);
        }

        try {
            // handle nested list
            if (node.getString(HexIotaTypes.KEY_TYPE).equals(IotaFactory.TYPE_LIST)) {
                var sb = new StringBuilder();
                if (!isRoot) sb.append('[');
                var isFirst = true;
                for (var sub : node.getList(HexIotaTypes.KEY_DATA, ListTag.TAG_COMPOUND)) {
                    if (isFirst) isFirst = false;
                    else sb.append(',');
                    sb.append(_parseIotaNbt((CompoundTag) sub, caller, configNum, false));
                }
                if (!isRoot) sb.append(']');
                return sb.toString();
            }
            for (var p : nbt2strParsers) {
                if (p.match(node)) return p.parse(node);
            }
            return FallbackBinaryParser.NBT2STR.INSTANCE.parse(node);
        } catch (Throwable e) {
            caller.sendSystemMessage(CodeHelpers.dumpError(Component.translatable("teekaspaste.msg.parse_error_node", node, e.getLocalizedMessage()), e));
            return "ERROR";
        }
    }

    public static <T> T loadUnsafe(Class<T> target, String subPath) {
        try {
            var clazz = Class.forName("io.teeka.teekaspaste.parsers." + subPath);
            var inst = clazz.getDeclaredField("INSTANCE").get(null);
            return target.cast(inst);
        } catch (Throwable e) {
            throw new RuntimeException(e);
        }
    }

    public static void init() {
        str2nbtParsers.addAll(List.of(
                ToPattern.META,
                ToMiscConst.INSTANCE,
                FallbackBinaryParser.STR2NBT.INSTANCE,
                ToPattern.NORMAL, ToPattern.GREAT,
                TO_TAB, TO_COMMENT, TO_SCOMMENT,
                TO_NUM, TO_VEC,
                TO_MASK, TO_NUM_PATTERN,
                new ToEntity(),
                ToDialect.INSTANCE,
                TO_RAW_PATTERN
        ));

        nbt2strParsers.addAll(List.of(
                new PatternParser(),
                new CommentParser(),
                new NumParser(), new VecParser(),
                new EntityParser(),
                new BoolParser(),
                new NullParser(),
                new GarbageParser()
        ));

        // hexal integration removed


        if (dev.architectury.platform.Platform.isModLoaded("moreiotas")) {
            str2nbtParsers.add(PluginConstParsers.TO_ENTITY_TYPE);
            str2nbtParsers.add(PluginConstParsers.TO_IOTA_TYPE);
            str2nbtParsers.add(PluginConstParsers.TO_ITEM_TYPE);
            str2nbtParsers.add(PluginConstParsers.TO_BLOCK_TYPE);
            nbt2strParsers.add(StringParser.IOTA);
            nbt2strParsers.add(StringParser.ENTITY);
            nbt2strParsers.add(new ItemTypeParser());
            str2nbtParsers.add(PluginConstParsers.TO_STRING);
            str2nbtParsers.add(PluginConstParsers.TO_STRING_LIT);
            nbt2strParsers.add(new StringLitParser());
            str2nbtParsers.add(PluginConstParsers.TO_MATRIX);
            nbt2strParsers.add(MatrixParser.INSTANCE);
        }

        if (dev.architectury.platform.Platform.isModLoaded("hexcellular")) {
            str2nbtParsers.add(PluginConstParsers.TO_PROPERTY);
            str2nbtParsers.add(PluginConstParsers.TO_MY_PROPERTY);
            nbt2strParsers.add(PropertyParser.INSTANCE);
        }

        if (dev.architectury.platform.Platform.isModLoaded("hexpose")) {
            str2nbtParsers.add(PluginConstParsers.TO_IDENTIFIER);
            nbt2strParsers.add(IdentifierParser.INSTANCE);
        }

        if (dev.architectury.platform.Platform.isModLoaded("oneironaut")) {
            str2nbtParsers.add(PluginConstParsers.TO_DIMENSION);
            nbt2strParsers.add(new DimParser());
        }

        if (dev.architectury.platform.Platform.isModLoaded("ephemera")) {
            str2nbtParsers.add(PluginConstParsers.TO_POTION);
            nbt2strParsers.add(new PotionParser());
        }
    }

    public static void AddForthParser(IStr2Nbt p) {
        str2nbtParsers.add(p);
    }

    public static void AddBackParser(INbt2Str p) {
        nbt2strParsers.add(p);
    }
}
