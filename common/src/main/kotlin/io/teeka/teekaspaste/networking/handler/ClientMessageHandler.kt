package io.teeka.teekaspaste.networking.handler

import dev.architectury.networking.NetworkManager.PacketContext
import io.teeka.teekaspaste.config.TeekasPasteServerConfig
import io.teeka.teekaspaste.networking.msg.*

fun TeekasPasteMessageS2C.applyOnClient(ctx: PacketContext) = ctx.queue {
    when (this) {
        is MsgSyncConfigS2C -> {
            TeekasPasteServerConfig.onSyncConfig(serverConfig)
        }
        is MsgSetClipboardS2C -> {
            net.minecraft.client.Minecraft.getInstance().keyboardHandler.clipboard = this.text
            net.minecraft.client.Minecraft.getInstance().player?.displayClientMessage(
                net.minecraft.network.chat.Component.translatable("teekaspaste.msg.clipboard.copied")
                    .withStyle(net.minecraft.ChatFormatting.GREEN),
                false
            )
        }
        is MsgTriggerClipboardReadS2C -> {
            val text = net.minecraft.client.Minecraft.getInstance().keyboardHandler.clipboard
            MsgRequestClipboardC2S(text, this.actionId, this.spellName).sendToServer()
        }
    }
}
