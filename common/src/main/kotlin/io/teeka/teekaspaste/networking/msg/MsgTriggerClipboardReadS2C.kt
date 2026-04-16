package io.teeka.teekaspaste.networking.msg

import net.minecraft.network.FriendlyByteBuf

data class MsgTriggerClipboardReadS2C(
    val actionId: Int,
    val spellName: String
) : TeekasPasteMessageS2C {

    fun serialize(buf: FriendlyByteBuf) {
        buf.writeInt(actionId)
        buf.writeUtf(spellName)
    }

    companion object : TeekasPasteMessageCompanion<MsgTriggerClipboardReadS2C> {
        override val type = MsgTriggerClipboardReadS2C::class.java

        override fun decode(buf: FriendlyByteBuf) = MsgTriggerClipboardReadS2C(
            buf.readInt(),
            buf.readUtf()
        )

        override fun MsgTriggerClipboardReadS2C.encode(buf: FriendlyByteBuf) = this.serialize(buf)
    }
}
