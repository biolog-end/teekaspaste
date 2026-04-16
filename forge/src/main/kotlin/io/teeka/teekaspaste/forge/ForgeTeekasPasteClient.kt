package io.teeka.teekaspaste.forge

import io.teeka.teekaspaste.TeekasPasteClient
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent

object ForgeTeekasPasteClient {
    fun init(event: FMLClientSetupEvent) {
        TeekasPasteClient.init()
    }
}
