package io.teeka.teekaspaste.networking.msg

import net.minecraft.network.FriendlyByteBuf

data class MsgRequestClipboardC2S(
    val code: String,
    val actionId: Int, // 0-focus, 1-artifact, 2-cast, 3-write, 4-add to dict
    val spellName: String
) : TeekasPasteMessageC2S {

    fun serialize(buf: FriendlyByteBuf) {
        buf.writeUtf(code)
        buf.writeInt(actionId)
        buf.writeUtf(spellName)
    }

    companion object : TeekasPasteMessageCompanion<MsgRequestClipboardC2S> {
        override val type = MsgRequestClipboardC2S::class.java

        override fun decode(buf: FriendlyByteBuf) = MsgRequestClipboardC2S(
            buf.readUtf(),
            buf.readInt(),
            buf.readUtf()
        )

        override fun MsgRequestClipboardC2S.encode(buf: FriendlyByteBuf) = this.serialize(buf)
    }
}
