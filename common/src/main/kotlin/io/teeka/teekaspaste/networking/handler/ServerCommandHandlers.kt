package io.teeka.teekaspaste.networking.handler

import at.petrak.hexcasting.api.casting.eval.vm.CastingVM
import at.petrak.hexcasting.api.casting.iota.ListIota
import at.petrak.hexcasting.api.casting.iota.PatternIota
import at.petrak.hexcasting.api.casting.iota.IotaType
import at.petrak.hexcasting.common.lib.HexItems
import at.petrak.hexcasting.xplat.IXplatAbstractions
import at.petrak.hexcasting.api.misc.MediaConstants
import io.teeka.teekaspaste.parsers.ParserMain
import io.teeka.teekaspaste.format.TeekasPastePatternFormat
import io.teeka.teekaspaste.parsers.TeekasPastePatternParser
import io.teeka.teekaspaste.casting.TeekaDictionarySavedData
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.InteractionHand
import net.minecraft.world.item.ItemStack
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.chat.Component
import net.minecraft.ChatFormatting
import io.teeka.teekaspaste.networking.msg.MsgSetClipboardS2C

object ServerCommandHandlers {

    private fun isEscaped(text: String, index: Int): Boolean {
        var backslashes = 0
        var cursor = index - 1
        while (cursor >= 0 && text[cursor] == '\\') {
            backslashes++
            cursor--
        }
        return backslashes % 2 == 1
    }

    private fun formatSpellPretty(rawCode: String): String {
        val code = io.teeka.teekaspaste.misc.StringProcessors.READ_DEFAULT.apply(rawCode)
        
        val sb = java.lang.StringBuilder()
        var indent = 0
        var inString = false
        val indentStr = "    "
        
        for (i in code.indices) {
            val c = code[i]
            
            if (c == '"' && !isEscaped(code, i)) {
                inString = !inString
                sb.append(c)
                continue
            }
            
            if (!inString) {
                when (c) {
                    '[', '(' -> {
                        sb.append("\n\n").append(indentStr.repeat(indent)).append(c).append("\n")
                        indent++
                        sb.append(indentStr.repeat(indent))
                    }
                    ']', ')' -> {
                        indent = Math.max(0, indent - 1)
                        sb.append("\n").append(indentStr.repeat(indent)).append(c).append("\n\n")
                        sb.append(indentStr.repeat(indent))
                    }
                    ',' -> {
                        sb.append(",\n").append(indentStr.repeat(indent))
                    }
                    ' ', '\n', '\r' -> { }
                    else -> sb.append(c)
                }
            } else {
                sb.append(c)
            }
        }
        
        var result = sb.toString()
        result = result.replace(Regex("\\n[ \\t]*,\\n"), ",\n")
        result = result.replace(Regex("\\n\\s*\\n+"), "\n\n")
        return result.trim()
    }

    fun handleClipboardCommand(player: ServerPlayer, code: String, actionId: Int, spellName: String) {
        if (actionId == 4) { // add to dictionary
            if (spellName.isNotBlank() && code.isNotBlank()) {
                val data = TeekaDictionarySavedData.get(player.serverLevel())
                data.addSpell(player.uuid, spellName, code)
                player.displayClientMessage(Component.literal("Added '$spellName' to dictionary.").withStyle(ChatFormatting.GREEN), false)
            }
            return
        }

        var actualCode = code
        
        val isBuildCommand = (actionId == 6 || actionId == 7)
        if (actualCode.isBlank() && spellName.isNotBlank() && !isBuildCommand) {
            val data = TeekaDictionarySavedData.get(player.serverLevel())
            actualCode = data.getSpell(player.uuid, spellName) ?: ""
            if (actualCode.isBlank()) {
                player.displayClientMessage(Component.literal("Spell '$spellName' not found in dictionary.").withStyle(ChatFormatting.RED), false)
                return
            }
        }

        if (actualCode.isBlank()) {
            player.displayClientMessage(Component.literal("Clipboard is empty or contains no valid patterns!").withStyle(ChatFormatting.RED), false)
            return
        }

        val actionName = when (actionId) {
            0 -> "FOCUS"; 1 -> "ARTIFACT"; 2 -> "CAST"; 3 -> "WRITE"
            5 -> "CIRCLE"; 6 -> "CIRCLE_BUILD"; 7 -> "CIRCLE_3D_BUILD"
            else -> "UNKNOWN ($actionId)"
        }
        
        val logMsg = "Command $actionName. Code received from ${if (code.isNotBlank()) "clipboard" else "dictionary ('$spellName')"}"
        player.sendSystemMessage(Component.literal(logMsg).withStyle(ChatFormatting.GRAY))

        var parsedTag = TeekasPastePatternParser.tryParse(actualCode, player)

        if (parsedTag == null) {
            parsedTag = ParserMain.ParseCode(actualCode, player)
        }

        val rawShortCode = ParserMain.ParseIotaNbt(parsedTag, player) { s -> s }
        val shortCode = io.teeka.teekaspaste.misc.StringProcessors.READ_DEFAULT.apply(rawShortCode)
        player.sendSystemMessage(Component.literal("Spell (short):\n$shortCode").withStyle(ChatFormatting.DARK_GRAY))

        when (actionId) {
            0 -> {
                val focus = ItemStack(HexItems.FOCUS)
                val holder = IXplatAbstractions.INSTANCE.findDataHolder(focus)
                if (holder != null) {
                    val serverLevel = player.serverLevel()
                    holder.writeIota(IotaType.deserialize(parsedTag, serverLevel), false)
                    player.inventory.add(focus)
                    player.displayClientMessage(Component.literal("Given Focus.").withStyle(ChatFormatting.GREEN), false)
                }
            }
            1 -> { // artifact
                val artifact = ItemStack(HexItems.ARTIFACT)
                val holder = IXplatAbstractions.INSTANCE.findHexHolder(artifact)
                if (holder != null) {
                    val serverLevel = player.serverLevel()
                    val iota = IotaType.deserialize(parsedTag, serverLevel) as? ListIota
                    if (iota != null) {
                        val mediaAmount = 640L * MediaConstants.DUST_UNIT 
                        holder.writeHex(iota.list.toList(), null, mediaAmount)
                        
                        player.inventory.add(artifact)
                        player.displayClientMessage(
                            Component.literal("Given Artifact with 640 Dust.").withStyle(ChatFormatting.GREEN), false
                        )
                    }
                }
            }
            2 -> {
                val serverLevel = player.serverLevel()
                val vm = IXplatAbstractions.INSTANCE.getStaffcastVM(player, InteractionHand.MAIN_HAND)
                val idx = IotaType.deserialize(parsedTag, serverLevel) as? ListIota
                if (idx != null) {
                    vm.queueExecuteAndWrapIotas(idx.list.toList(), serverLevel)
                    player.displayClientMessage(Component.literal("Cast queued.").withStyle(ChatFormatting.GREEN), false)
                }
            }
            3 -> { // write 
                val item = player.mainHandItem
                if (!item.isEmpty) {
                    val dataHolder = IXplatAbstractions.INSTANCE.findDataHolder(item)
                    if (dataHolder != null) {
                        val serverLevel = player.serverLevel()
                        dataHolder.writeIota(IotaType.deserialize(parsedTag, serverLevel), false)
                        player.displayClientMessage(
                            Component.literal("Written to item.").withStyle(ChatFormatting.GREEN), false
                        )
                    } else {
                        val hexHolder = IXplatAbstractions.INSTANCE.findHexHolder(item)
                        if (hexHolder != null) {
                            val serverLevel = player.serverLevel()
                            val iota = IotaType.deserialize(parsedTag, serverLevel) as? ListIota
                            if (iota != null) {
                                val mediaAmount = 640L * MediaConstants.DUST_UNIT
                                hexHolder.writeHex(iota.list.toList(), null, mediaAmount)
                                player.displayClientMessage(
                                    Component.literal("Written to Hex Holder with 640 Dust.").withStyle(ChatFormatting.GREEN), false
                                )
                            }
                        } else {
                            player.displayClientMessage(
                                Component.literal("Item is not a writable hex/data holder.").withStyle(ChatFormatting.RED), false
                            )
                        }
                    }
                } else {
                    player.displayClientMessage(
                        Component.literal("Main hand is empty.").withStyle(ChatFormatting.RED), false
                    )
                }
            }
            5 -> {
                val serverLevel = player.serverLevel()
                val iotaList = IotaType.deserialize(parsedTag, serverLevel) as? ListIota
                if (iotaList != null) {
                    var count = 0
                    fun extractAndGive(iota: at.petrak.hexcasting.api.casting.iota.Iota) {
                        if (iota is PatternIota) {
                            val slateItem = net.minecraft.core.registries.BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation("hexcasting", "slate"))
                            val slateStack = ItemStack(slateItem)
                            val blockEntityTag = CompoundTag()
                            val patternTag = CompoundTag()
                            val anglesList = iota.pattern.angles
                            val anglesBytes = ByteArray(anglesList.size) { i -> anglesList[i].ordinal.toByte() }
                            patternTag.putByteArray("angles", anglesBytes)
                            patternTag.putByte("start_dir", iota.pattern.startDir.ordinal.toByte())
                            blockEntityTag.put("pattern", patternTag)
                            slateStack.getOrCreateTag().put("BlockEntityTag", blockEntityTag)
                            if (!player.inventory.add(slateStack)) player.drop(slateStack, false)
                            count++
                        } else if (iota is ListIota) iota.list.forEach { extractAndGive(it) }
                    }
                    iotaList.list.forEach { extractAndGive(it) }
                    player.displayClientMessage(Component.literal("Given $count Slates.").withStyle(ChatFormatting.GREEN), false)
                }
            }
            6 -> { // circle_build
                val serverLevel = player.serverLevel()
                val iotaList = IotaType.deserialize(parsedTag, serverLevel) as? ListIota
                if (iotaList != null) {
                    val patterns = mutableListOf<PatternIota>()
                    fun extractPatterns(iota: at.petrak.hexcasting.api.casting.iota.Iota) {
                        if (iota is PatternIota) patterns.add(iota)
                        else if (iota is ListIota) iota.list.forEach { extractPatterns(it) }
                    }
                    iotaList.list.forEach { extractPatterns(it) }
                    val n = patterns.size
                    if (n == 0) return
                    
                    val requestedSize = spellName.toIntOrNull()
                    var size = requestedSize ?: Math.ceil((n + 5) / 4.0).toInt()
                    if (size < 2) size = 2
                    val maxCapacity = 4 * size - 5
                    
                    if (requestedSize != null && maxCapacity < n) {
                        player.sendSystemMessage(Component.literal("Warning: Size $size is too small for $n patterns.").withStyle(ChatFormatting.YELLOW))
                    }
                    
                    val center = player.blockPosition()
                    val startX = center.x - size / 2
                    val startZ = center.z - size / 2
                    val y = center.y
                    val slateBlock = net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation("hexcasting", "slate"))
                    val baseBlock = net.minecraft.world.level.block.Blocks.SMOOTH_STONE
                    
                    val activatorPos = net.minecraft.core.BlockPos(startX, y, startZ)
                    serverLevel.setBlockAndUpdate(activatorPos.below(), baseBlock.defaultBlockState())
                    
                    val perimeterCoords = mutableListOf<net.minecraft.core.BlockPos>()
                    for (i in 1 until size) perimeterCoords.add(net.minecraft.core.BlockPos(startX + i, y, startZ))
                    for (i in 1 until size) perimeterCoords.add(net.minecraft.core.BlockPos(startX + size - 1, y, startZ + i))
                    for (i in size - 2 downTo 0) perimeterCoords.add(net.minecraft.core.BlockPos(startX + i, y, startZ + size - 1))
                    for (i in size - 2 downTo 1) perimeterCoords.add(net.minecraft.core.BlockPos(startX, y, startZ + i))
                    
                    var patternIndex = 0
                    for (pos in perimeterCoords) {
                        serverLevel.setBlockAndUpdate(pos.below(), baseBlock.defaultBlockState())
                        serverLevel.setBlockAndUpdate(pos, slateBlock.defaultBlockState())
                        if (patternIndex < n) {
                            val be = serverLevel.getBlockEntity(pos)
                            if (be != null) {
                                val beTag = be.saveWithFullMetadata()
                                val patternTag = CompoundTag()
                                val anglesBytes = ByteArray(patterns[patternIndex].pattern.angles.size) { i -> patterns[patternIndex].pattern.angles[i].ordinal.toByte() }
                                patternTag.putByteArray("angles", anglesBytes)
                                patternTag.putByte("start_dir", patterns[patternIndex].pattern.startDir.ordinal.toByte())
                                beTag.put("pattern", patternTag)
                                be.load(beTag)
                                be.setChanged()
                                serverLevel.sendBlockUpdated(pos, slateBlock.defaultBlockState(), slateBlock.defaultBlockState(), 3)
                            }
                        }
                        patternIndex++
                    }
                    player.displayClientMessage(Component.literal("Magic circle built! Place the Impetus in the empty corner.").withStyle(ChatFormatting.GREEN), false)
                }
            }
            7 -> { // circle_3d_build 
                val serverLevel = player.serverLevel()
                val iotaList = IotaType.deserialize(parsedTag, serverLevel) as? ListIota
                if (iotaList != null) {
                    val patterns = mutableListOf<PatternIota>()
                    fun extractPatterns(iota: at.petrak.hexcasting.api.casting.iota.Iota) {
                        if (iota is PatternIota) patterns.add(iota)
                        else if (iota is ListIota) iota.list.forEach { extractPatterns(it) }
                    }
                    iotaList.list.forEach { extractPatterns(it) }
                    
                    val nPatternsCount = patterns.size
                    if (nPatternsCount == 0) return

                    val args = spellName.trim().split("\\s+".toRegex()).filter { it.isNotEmpty() }
                    
                    val n: Int
                    val m: Int
                    val h: Int

                    if (args.isEmpty()) {
                        var tempSize = 2
                        while (2 * tempSize + 4 * tempSize + 2 * (tempSize - 2) + 1 < nPatternsCount) { tempSize++ }
                        n = tempSize; m = tempSize; h = tempSize
                    } else {
                        n = args.getOrNull(0)?.toIntOrNull()?.coerceAtLeast(2) ?: 2
                        m = args.getOrNull(1)?.toIntOrNull()?.coerceAtLeast(2) ?: n
                        h = args.getOrNull(2)?.toIntOrNull()?.coerceAtLeast(2) ?: n
                    }
                    
                    val center = player.blockPosition()
                    val startX = center.x - n / 2
                    val startZ = center.z - h / 2
                    val y = center.y
                    
                    class SlateNode(
                        val pos: net.minecraft.core.BlockPos,
                        val support: net.minecraft.core.BlockPos,
                        val face: net.minecraft.world.level.block.state.properties.AttachFace,
                        val facing: net.minecraft.core.Direction
                    )
                    
                    val path = mutableListOf<SlateNode>()
                    val floorFace = net.minecraft.world.level.block.state.properties.AttachFace.FLOOR
                    val wallFace = net.minecraft.world.level.block.state.properties.AttachFace.WALL

                    for (x in 1..n) path.add(SlateNode(net.minecraft.core.BlockPos(startX + x, y, startZ), net.minecraft.core.BlockPos(startX + x, y - 1, startZ), floorFace, net.minecraft.core.Direction.EAST))
                    for (i in 0 until m) path.add(SlateNode(net.minecraft.core.BlockPos(startX + n, y + i, startZ + 1), net.minecraft.core.BlockPos(startX + n + 1, y + i, startZ + 1), wallFace, net.minecraft.core.Direction.WEST))
                    for (z in 2 until h) path.add(SlateNode(net.minecraft.core.BlockPos(startX + n, y + m - 1, startZ + z), net.minecraft.core.BlockPos(startX + n + 1, y + m - 1, startZ + z), wallFace, net.minecraft.core.Direction.WEST))
                    for (i in m - 1 downTo 0) path.add(SlateNode(net.minecraft.core.BlockPos(startX + n, y + i, startZ + h), net.minecraft.core.BlockPos(startX + n + 1, y + i, startZ + h), wallFace, net.minecraft.core.Direction.WEST))
                    for (x in n downTo 0) path.add(SlateNode(net.minecraft.core.BlockPos(startX + x, y, startZ + h + 1), net.minecraft.core.BlockPos(startX + x, y - 1, startZ + h + 1), floorFace, net.minecraft.core.Direction.WEST))
                    for (i in 0 until m) path.add(SlateNode(net.minecraft.core.BlockPos(startX, y + i, startZ + h), net.minecraft.core.BlockPos(startX - 1, y + i, startZ + h), wallFace, net.minecraft.core.Direction.EAST))
                    for (z in h - 1 downTo 2) path.add(SlateNode(net.minecraft.core.BlockPos(startX, y + m - 1, startZ + z), net.minecraft.core.BlockPos(startX - 1, y + m - 1, startZ + z), wallFace, net.minecraft.core.Direction.EAST))
                    for (i in m - 1 downTo 0) path.add(SlateNode(net.minecraft.core.BlockPos(startX, y + i, startZ + 1), net.minecraft.core.BlockPos(startX - 1, y + i, startZ + 1), wallFace, net.minecraft.core.Direction.EAST))

                    val slateBlock = net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation("hexcasting", "slate"))
                    val baseBlock = net.minecraft.world.level.block.Blocks.SMOOTH_STONE
                    val faceProp = net.minecraft.world.level.block.state.properties.BlockStateProperties.ATTACH_FACE
                    val facingProp = net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING
                    
                    serverLevel.setBlockAndUpdate(net.minecraft.core.BlockPos(startX, y - 1, startZ), baseBlock.defaultBlockState())
                    
                    var pIdx = 0
                    for (node in path) {
                        serverLevel.setBlockAndUpdate(node.support, baseBlock.defaultBlockState())
                        var state = slateBlock.defaultBlockState()
                        if (state.hasProperty(faceProp)) state = state.setValue(faceProp, node.face)
                        if (state.hasProperty(facingProp)) state = state.setValue(facingProp, node.facing)
                        serverLevel.setBlockAndUpdate(node.pos, state)
                        
                        if (pIdx < nPatternsCount) {
                            val be = serverLevel.getBlockEntity(node.pos)
                            if (be != null) {
                                val beTag = be.saveWithFullMetadata()
                                val patternTag = CompoundTag()
                                val anglesBytes = ByteArray(patterns[pIdx].pattern.angles.size) { i -> patterns[pIdx].pattern.angles[i].ordinal.toByte() }
                                patternTag.putByteArray("angles", anglesBytes)
                                patternTag.putByte("start_dir", patterns[pIdx].pattern.startDir.ordinal.toByte())
                                beTag.put("pattern", patternTag)
                                be.load(beTag)
                                be.setChanged()
                                serverLevel.sendBlockUpdated(node.pos, state, state, 3)
                            }
                        }
                        pIdx++
                    }
                    player.displayClientMessage(Component.literal("3D Cube built!").withStyle(ChatFormatting.GREEN), false)
                }
            }
        }
    }

    fun handleReadCommand(player: ServerPlayer, format: String = "pretty") {
        val item = player.mainHandItem
        if (!item.isEmpty) {
            val dataHolder = IXplatAbstractions.INSTANCE.findDataHolder(item)
            val hexHolder = IXplatAbstractions.INSTANCE.findHexHolder(item)

            var rootTag: CompoundTag? = null
            if (hexHolder != null && hexHolder.hasHex()) {
                val hex = hexHolder.getHex(player.serverLevel()) ?: emptyList()
                rootTag = IotaType.serialize(ListIota(hex))
            } else if (dataHolder != null) {
                rootTag = IotaType.serialize(dataHolder.readIota(player.serverLevel()))
            }

            if (rootTag != null) {
                val rawCode = ParserMain.ParseIotaNbt(rootTag, player) { s -> s }
                val shortCode = io.teeka.teekaspaste.misc.StringProcessors.READ_DEFAULT.apply(rawCode)
                
                val formattedCode = when (format) {
                    "hexpattern" -> TeekasPastePatternFormat.format(rootTag, player)
                    "raw" -> TeekasPastePatternFormat.formatRaw(rootTag, player)
                    "short" -> shortCode
                    else -> formatSpellPretty(shortCode)
                }
                 
                // Print ONLY short format to console
                player.sendSystemMessage(Component.literal("Read spell:\n$shortCode").withStyle(ChatFormatting.GRAY))
                
                // Copy selected format to clipboard
                MsgSetClipboardS2C(formattedCode).sendToPlayer(player)
                player.displayClientMessage(Component.literal("Read spell and copied to clipboard!").withStyle(ChatFormatting.GREEN), false)
            } else {
                 player.displayClientMessage(Component.literal("No spell found in item.").withStyle(ChatFormatting.RED), false)
            }
        } else {
             player.displayClientMessage(Component.literal("Main hand is empty.").withStyle(ChatFormatting.RED), false)
        }
    }
}
