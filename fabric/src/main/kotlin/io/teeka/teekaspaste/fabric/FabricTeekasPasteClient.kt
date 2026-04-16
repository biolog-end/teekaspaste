package io.teeka.teekaspaste.fabric

import io.teeka.teekaspaste.TeekasPasteClient
import net.fabricmc.api.ClientModInitializer

object FabricTeekasPasteClient : ClientModInitializer {
    override fun onInitializeClient() {
        TeekasPasteClient.init()
    }
}
