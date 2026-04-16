package io.teeka.teekaspaste.networking.msg

import dev.architectury.networking.NetworkChannel
import dev.architectury.networking.NetworkManager.PacketContext
import io.teeka.teekaspaste.TeekasPaste
import io.teeka.teekaspaste.networking.TeekasPasteNetworking
import io.teeka.teekaspaste.networking.handler.applyOnClient
import io.teeka.teekaspaste.networking.handler.applyOnServer
import net.fabricmc.api.EnvType
import net.minecraft.network.FriendlyByteBuf
import net.minecraft.server.level.ServerPlayer
import java.util.function.Supplier

sealed interface TeekasPasteMessage

sealed interface TeekasPasteMessageC2S : TeekasPasteMessage {
    fun sendToServer() {
        TeekasPasteNetworking.CHANNEL.sendToServer(this)
    }
}

sealed interface TeekasPasteMessageS2C : TeekasPasteMessage {
    fun sendToPlayer(player: ServerPlayer) {
        TeekasPasteNetworking.CHANNEL.sendToPlayer(player, this)
    }

    fun sendToPlayers(players: Iterable<ServerPlayer>) {
        TeekasPasteNetworking.CHANNEL.sendToPlayers(players, this)
    }
}

sealed interface TeekasPasteMessageCompanion<T : TeekasPasteMessage> {
    val type: Class<T>

    fun decode(buf: FriendlyByteBuf): T

    fun T.encode(buf: FriendlyByteBuf)

    fun apply(msg: T, supplier: Supplier<PacketContext>) {
        val ctx = supplier.get()
        when (ctx.env) {
            EnvType.SERVER, null -> {
                TeekasPaste.LOGGER.debug("Server received packet from {}: {}", ctx.player.name.string, this)
                when (msg) {
                    is TeekasPasteMessageC2S -> msg.applyOnServer(ctx)
                    else -> TeekasPaste.LOGGER.warn("Message not handled on server: {}", msg::class)
                }
            }
            EnvType.CLIENT -> {
                TeekasPaste.LOGGER.debug("Client received packet: {}", this)
                when (msg) {
                    is TeekasPasteMessageS2C -> msg.applyOnClient(ctx)
                    else -> TeekasPaste.LOGGER.warn("Message not handled on client: {}", msg::class)
                }
            }
        }
    }

    fun register(channel: NetworkChannel) {
        channel.register(type, { msg, buf -> msg.encode(buf) }, ::decode, ::apply)
    }
}
