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
        )

root.then(Commands.literal("doc")
            .executes { ctx ->
                val player = ctx.source.playerOrException
                val docText = """
=== TEEKAS PASTE: COMPLETE DOCUMENTATION ===
A powerful import/export tool for Hex Casting.
Words in code are separated by spaces or commas. Line breaks are supported.

[ 🪄 COMMANDS & ALIASES ]
Base command: /mg, /teekaspaste, or /ts

[ 📖 READING SPELLS ]
/ts read [short | hexpattern] (or /ts r)
  Reads the spell from the item in your main hand (Focus, Spellbook, Artifact, etc).
  The output is sent to your chat in 'short' format and copied to your clipboard.
  Formats to copy:
  - (none): Beautifully formatted code with indents and brackets.
  - short: Compact, single-line code without spaces.
  - hexpattern: Special format compatible with the HexPattern mod/tool.

[ ✍️ WRITING & CASTING ]
Note: If [name] is provided, the spell is taken from your personal dictionary.
      Otherwise, it is automatically read from your clipboard.

/ts f [name] (or /ts focus)
  Creates a new Focus containing the spell.
/ts a[name] (or /ts artifact)
  Creates a new Artifact containing the spell. Automatically charges it with 640 Dust!
/ts w [name] (or /ts write)
  Writes the spell directly into the data holder item currently in your hand.
/ts c [name] (or /ts cast)
  Immediately queues and casts the spell from your clipboard/dictionary.

[ ⭕ MAGIC CIRCLES (RITUALS) ]
/ts circle [name]
  Gives you a set of individual Slates in your inventory containing the spell patterns.
/ts circle_build <size> [name]
  Automatically builds a flat 2D Magic Circle of Slates on the ground around you.
  Leaves exactly one empty corner for you to place the Impetus (Activator).
  If <size> is too small, the mod will calculate the required size automatically!
/ts circle_3d_build <n> <m> <h> [name]
  Builds an advanced 3D Magic Circle (a hollow cube of Slates).
  Used for rituals that require constructing physical 3D objects or structures inside them.
  Requires dimensions: N (width), M (length), H (height).

[ 📚 PERSONAL DICTIONARY ]
/ts add <name>
  Saves the current spell in your clipboard to your personal dictionary under <name>.
/ts del <name>
  Removes the specified spell from your personal dictionary.

[ 📝 SYNTAX & EXAMPLES ]
1. Normal Runes: Mind's Reflection, get_caster, or raw angles (EAST qweasd)
2. Nested Lists: Use [ get_caster, print ] or curly brackets { }
3. Numbers & Vectors: 5.5, (1.0, 2.0, 3.0), Numerical Reflection: 5
4. Constants: True, False, Null
5. Masks: mask_v-v, or Bookkeeper's Gambit: v-v
6. Great Spells: <teleport/great> (Handled automatically)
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