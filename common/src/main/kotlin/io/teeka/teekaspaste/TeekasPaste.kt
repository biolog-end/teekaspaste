package io.teeka.teekaspaste

import net.minecraft.resources.ResourceLocation
import org.apache.logging.log4j.LogManager
import org.apache.logging.log4j.Logger
import io.teeka.teekaspaste.networking.TeekasPasteNetworking

object TeekasPaste {
    const val MODID = "teekaspaste"

    @JvmField
    val LOGGER: Logger = LogManager.getLogger(MODID)

    @JvmStatic
    fun id(path: String) = ResourceLocation(MODID, path)

    fun init() {
        io.teeka.teekaspaste.parsers.ParserMain.init() // Initialize the parser
        TeekasPasteNetworking.init()
        io.teeka.teekaspaste.networking.handler.TeekasPasteCommands.register()
    }

    fun initServer() {
        // dedicated-server-only setup goes here
    }
}
