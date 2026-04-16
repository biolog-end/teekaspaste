package io.teeka.teekaspaste

import io.teeka.teekaspaste.config.TeekasPasteClientConfig
import me.shedaniel.autoconfig.AutoConfig
import net.minecraft.client.gui.screens.Screen

object TeekasPasteClient {
    fun init() {
        TeekasPasteClientConfig.init()
    }

    fun getConfigScreen(parent: Screen): Screen {
        return AutoConfig.getConfigScreen(TeekasPasteClientConfig.GlobalConfig::class.java, parent).get()
    }
}
