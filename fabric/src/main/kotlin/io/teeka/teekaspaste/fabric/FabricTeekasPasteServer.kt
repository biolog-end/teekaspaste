package io.teeka.teekaspaste.fabric

import io.teeka.teekaspaste.TeekasPaste
import net.fabricmc.api.DedicatedServerModInitializer

object FabricTeekasPasteServer : DedicatedServerModInitializer {
    override fun onInitializeServer() {
        TeekasPaste.initServer()
    }
}
