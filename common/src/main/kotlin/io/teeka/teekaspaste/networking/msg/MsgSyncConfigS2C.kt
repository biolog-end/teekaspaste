package io.teeka.teekaspaste.networking.msg

import io.teeka.teekaspaste.config.TeekasPasteServerConfig
import net.minecraft.network.FriendlyByteBuf

data class MsgSyncConfigS2C(val serverConfig: TeekasPasteServerConfig.ServerConfig) : TeekasPasteMessageS2C {
    companion object : TeekasPasteMessageCompanion<MsgSyncConfigS2C> {
        override val type = MsgSyncConfigS2C::class.java

        override fun decode(buf: FriendlyByteBuf) = MsgSyncConfigS2C(
            serverConfig = TeekasPasteServerConfig.ServerConfig().decode(buf),
        )

        override fun MsgSyncConfigS2C.encode(buf: FriendlyByteBuf) {
            serverConfig.encode(buf)
        }
    }
}
