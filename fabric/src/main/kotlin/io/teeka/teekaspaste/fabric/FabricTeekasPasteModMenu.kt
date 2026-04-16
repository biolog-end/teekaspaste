package io.teeka.teekaspaste.fabric

import com.terraformersmc.modmenu.api.ConfigScreenFactory
import com.terraformersmc.modmenu.api.ModMenuApi
import io.teeka.teekaspaste.TeekasPasteClient

object FabricTeekasPasteModMenu : ModMenuApi {
    override fun getModConfigScreenFactory() = ConfigScreenFactory(TeekasPasteClient::getConfigScreen)
}
