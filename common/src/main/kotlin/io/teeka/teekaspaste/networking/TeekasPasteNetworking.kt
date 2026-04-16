package io.teeka.teekaspaste.networking

import dev.architectury.networking.NetworkChannel
import io.teeka.teekaspaste.TeekasPaste
import io.teeka.teekaspaste.networking.msg.TeekasPasteMessageCompanion

object TeekasPasteNetworking {
    val CHANNEL: NetworkChannel = NetworkChannel.create(TeekasPaste.id("networking_channel"))

    fun init() {
        for (subclass in TeekasPasteMessageCompanion::class.sealedSubclasses) {
            subclass.objectInstance?.register(CHANNEL)
        }
    }
}
