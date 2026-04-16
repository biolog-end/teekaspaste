package io.teeka.teekaspaste.networking.handler

import dev.architectury.networking.NetworkManager.PacketContext
import io.teeka.teekaspaste.networking.msg.*

fun TeekasPasteMessageC2S.applyOnServer(ctx: PacketContext) = ctx.queue {
    when (this) {
        is MsgRequestClipboardC2S -> {
            ServerCommandHandlers.handleClipboardCommand(ctx.player as net.minecraft.server.level.ServerPlayer, this.code, this.actionId, this.spellName)
        }
    }
}
