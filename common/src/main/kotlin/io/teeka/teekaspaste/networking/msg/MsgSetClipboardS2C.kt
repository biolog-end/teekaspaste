package io.teeka.teekaspaste.networking.msg

import net.minecraft.network.FriendlyByteBuf

data class MsgSetClipboardS2C(
    val text: String
) : TeekasPasteMessageS2C {

    fun serialize(buf: FriendlyByteBuf) {
        buf.writeUtf(text)
    }

    companion object : TeekasPasteMessageCompanion<MsgSetClipboardS2C> {
        override val type = MsgSetClipboardS2C::class.java

        override fun decode(buf: FriendlyByteBuf) = MsgSetClipboardS2C(
            buf.readUtf()
        )

        override fun MsgSetClipboardS2C.encode(buf: FriendlyByteBuf) = this.serialize(buf)
    }
}
