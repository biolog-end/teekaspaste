package io.teeka.teekaspaste.forge

import io.teeka.teekaspaste.TeekasPaste
import net.minecraftforge.fml.event.lifecycle.FMLDedicatedServerSetupEvent

object ForgeTeekasPasteServer {
    @Suppress("UNUSED_PARAMETER")
    fun init(event: FMLDedicatedServerSetupEvent) {
        TeekasPaste.initServer()
    }
}
