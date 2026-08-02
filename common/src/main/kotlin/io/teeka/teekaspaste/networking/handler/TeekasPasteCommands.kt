package io.teeka.teekaspaste.networking.handler

import com.mojang.brigadier.CommandDispatcher
import com.mojang.brigadier.arguments.StringArgumentType
import com.mojang.brigadier.arguments.IntegerArgumentType
import com.mojang.brigadier.context.CommandContext
import dev.architectury.event.events.common.CommandRegistrationEvent
import io.teeka.teekaspaste.networking.msg.MsgSetClipboardS2C
import io.teeka.teekaspaste.networking.msg.MsgTriggerClipboardReadS2C
import io.teeka.teekaspaste.casting.TeekaDictionarySavedData
import net.minecraft.commands.CommandBuildContext
import net.minecraft.commands.CommandSourceStack
import net.minecraft.commands.Commands

object TeekasPasteCommands {
    fun register() {
        CommandRegistrationEvent.EVENT.register { dispatcher: CommandDispatcher<CommandSourceStack>, _: CommandBuildContext, _: Commands.CommandSelection ->
            registerTree(dispatcher, "mg")
            registerTree(dispatcher, "teekaspaste")
            registerTree(dispatcher, "ts")
        }
    }

    private fun registerTree(dispatcher: CommandDispatcher<CommandSourceStack>, alias: String) {
        val root = Commands.literal(alias)

        // Actions mapping
        val actions = mapOf(
            "f" to 0, "focus" to 0,
            "a" to 1, "artifact" to 1,
            "c" to 2, "cast" to 2,
            "w" to 3, "write" to 3,
            "circle" to 5
        )

        for ((cmd, id) in actions) {
            val cmdNode = Commands.literal(cmd)
                .executes { ctx -> triggerAction(ctx, id, "") }
                .then(Commands.argument("name", StringArgumentType.word())
                    .executes { ctx -> triggerAction(ctx, id, StringArgumentType.getString(ctx, "name")) }
                )
            root.then(cmdNode)
        }

        root.then(Commands.literal("circle_build")
            .executes { ctx -> triggerAction(ctx, 6, "") }
            .then(Commands.argument("size", IntegerArgumentType.integer(1, 2048))
                .executes { ctx -> triggerAction(ctx, 6, IntegerArgumentType.getInteger(ctx, "size").toString()) }
            )
        )

        root.then(Commands.literal("circle_3d_build")
            .executes { ctx -> triggerAction(ctx, 7, "") }
            .then(Commands.argument("n", IntegerArgumentType.integer(2, 2048))
                .executes { ctx -> triggerAction(ctx, 7, IntegerArgumentType.getInteger(ctx, "n").toString()) }
                .then(Commands.argument("m", IntegerArgumentType.integer(2, 2048))
                    .executes { ctx -> triggerAction(ctx, 7, IntegerArgumentType.getInteger(ctx, "n").toString() + " " + IntegerArgumentType.getInteger(ctx, "m").toString()) }
                    .then(Commands.argument("h", IntegerArgumentType.integer(2, 2048))
                        .executes { ctx -> triggerAction(ctx, 7, IntegerArgumentType.getInteger(ctx, "n").toString() + " " + IntegerArgumentType.getInteger(ctx, "m").toString() + " " + IntegerArgumentType.getInteger(ctx, "h").toString()) }
                    )
                )
            )
        )

        root.then(Commands.literal("add")
            .then(Commands.argument("name", StringArgumentType.word())
                .executes { ctx -> triggerAction(ctx, 4, StringArgumentType.getString(ctx, "name")) }
            )
        )

        root.then(Commands.literal("del")
            .then(Commands.argument("name", StringArgumentType.word())
                .executes { ctx ->
                    val name = StringArgumentType.getString(ctx, "name")
                    val player = ctx.source.playerOrException
                    val data = TeekaDictionarySavedData.get(player.serverLevel())
                    data.removeSpell(player.uuid, name)
                    ctx.source.sendSuccess({ net.minecraft.network.chat.Component.literal("Deleted '$name' from dictionary.") }, false)
                    1
                }
            )
        )

        // READ - With optional output formats
        root.then(Commands.literal("read")
            .executes { ctx ->
                ServerCommandHandlers.handleReadCommand(ctx.source.playerOrException, "pretty")
                1
            }
            .then(Commands.literal("short")
                .executes { ctx ->
                    ServerCommandHandlers.handleReadCommand(ctx.source.playerOrException, "short")
                    1
                }
            )
            .then(Commands.literal("hexpattern")
                .executes { ctx ->
                    ServerCommandHandlers.handleReadCommand(ctx.source.playerOrException, "hexpattern")
                    1
                }
            )
            .then(Commands.literal("raw")
                .executes { ctx ->
                    ServerCommandHandlers.handleReadCommand(ctx.source.playerOrException, "raw")
                    1
                }
            )
        )

        root.then(Commands.literal("r")
            .executes { ctx ->
                ServerCommandHandlers.handleReadCommand(ctx.source.playerOrException, "pretty")
                1
            }
            .then(Commands.literal("short")
                .executes { ctx ->
                    ServerCommandHandlers.handleReadCommand(ctx.source.playerOrException, "short")
                    1
                }
            )
            .then(Commands.literal("hexpattern")
                .executes { ctx ->
                    ServerCommandHandlers.handleReadCommand(ctx.source.playerOrException, "hexpattern")
                    1
                }
            )
            .then(Commands.literal("raw")
                .executes { ctx ->
                    ServerCommandHandlers.handleReadCommand(ctx.source.playerOrException, "raw")
                    1
                }
            )
        )

root.then(Commands.literal("doc")
            .executes { ctx ->
                val player = ctx.source.playerOrException
                val docText = """
=== TEEKASPASTE DOCUMENTATION ===
Base commands: /teekaspaste, /ts, or /mg

READING
/ts read                 Readable TeekasPaste output
/ts read short           Compact TeekasPaste output
/ts read hexpattern      One-iota-per-line TeekasPaste output
/ts read raw             Raw directions and turn angles

WRITING AND CASTING
/ts focus [name]         Create a Focus
/ts artifact [name]      Create a charged Artifact
/ts write [name]         Write to the item in your main hand
/ts cast [name]          Queue the spell for casting

If [name] is omitted, TeekasPaste reads from the clipboard. Otherwise it uses
the named personal-dictionary entry.

SYNTAX
Patterns: get_caster, hexcasting:get_caster, or EAST qweasd
Numbers: 5.5; Numerical Reflection pattern: num_5
Vectors: vec_1_2_3 (compact) or (1, 2, 3) (hexpattern)
Lists: [get_caster, 5, [True, Null]]
Strings: "hello", "line one\nline two", "quote: \"yes\""
Masks: mask_v-v or Bookkeeper's Gambit: v-v
Comments: // line comment or /* block comment */

In .hexpattern text, translated pattern names go one per line. Outer [ and ]
around the entire spell are optional and do not add another nested list.

OTHER COMMANDS
/ts circle [name]
/ts circle_build <size>
/ts circle_3d_build <n> <m> <h>
/ts add <name>
/ts del <name>
/ts dump
                """.trimIndent()
                
                player.sendSystemMessage(net.minecraft.network.chat.Component.literal(docText).withStyle(net.minecraft.ChatFormatting.AQUA))
                
                MsgSetClipboardS2C(docText).sendToPlayer(player)
                
                ctx.source.sendSuccess({ net.minecraft.network.chat.Component.literal("Documentation printed to chat and copied to clipboard!").withStyle(net.minecraft.ChatFormatting.GREEN) }, false)
                1
            }
        )

        root.then(Commands.literal("dump")
            .executes { ctx ->
                val player = ctx.source.playerOrException
                val registry = at.petrak.hexcasting.xplat.IXplatAbstractions.INSTANCE.actionRegistry
                val sb = java.lang.StringBuilder("=== LIST OF ALL REGISTERED PATTERNS ===\n")
                sb.append("Format: In-game Name -> how to write in code\n\n")

                if (registry != null) {
                    for (entry in registry.entrySet()) {
                        val id = entry.key.location()
                        val transKey = "hexcasting.action.${id}"
                        val localName = net.minecraft.locale.Language.getInstance().getOrDefault(transKey)
                        val modPrefix = if (id.namespace == at.petrak.hexcasting.api.HexAPI.MOD_ID) "" else "${id.namespace}:"
                        
                        sb.append(localName).append(" -> ").append(modPrefix).append(id.path).append("\n")
                    }
                }

                io.teeka.teekaspaste.networking.msg.MsgSetClipboardS2C(sb.toString()).sendToPlayer(player)
                ctx.source.sendSuccess({ net.minecraft.network.chat.Component.literal("List of all patterns copied to clipboard!") }, false)
                1
            }
        )

        dispatcher.register(root)
    }

    private fun triggerAction(ctx: CommandContext<CommandSourceStack>, actionId: Int, arg: String): Int {
        val player = ctx.source.playerOrException
        
        val isBuildCommand = (actionId == 6 || actionId == 7)
        
        if (arg.isBlank() || isBuildCommand) {
            MsgTriggerClipboardReadS2C(actionId, arg).sendToPlayer(player)
        } else {
            if (actionId == 4) {
                 MsgTriggerClipboardReadS2C(actionId, arg).sendToPlayer(player)
            } else {
                 ServerCommandHandlers.handleClipboardCommand(player, "", actionId, arg)
            }
        }
        return 1
    }
}
