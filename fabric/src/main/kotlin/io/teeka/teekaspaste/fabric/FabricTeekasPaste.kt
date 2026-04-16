package io.teeka.teekaspaste.fabric

import io.teeka.teekaspaste.TeekasPaste
import net.fabricmc.api.ModInitializer

object FabricTeekasPaste : ModInitializer {
    override fun onInitialize() {
        TeekasPaste.init()
    }
}
