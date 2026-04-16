package io.teeka.teekaspaste.forge

import dev.architectury.platform.forge.EventBuses
import io.teeka.teekaspaste.TeekasPaste
import io.teeka.teekaspaste.forge.datagen.TeekasPasteModels
import io.teeka.teekaspaste.forge.datagen.TeekasPasteRecipes
import net.minecraft.data.DataProvider
import net.minecraft.data.DataProvider.Factory
import net.minecraft.data.PackOutput
import net.minecraftforge.data.event.GatherDataEvent
import net.minecraftforge.fml.common.Mod
import thedarkcolour.kotlinforforge.forge.MOD_BUS

/**
 * This is your loading entrypoint on forge, in case you need to initialize
 * something platform-specific.
 */
@Mod(TeekasPaste.MODID)
class TeekasPasteForge {
    init {
        MOD_BUS.apply {
            EventBuses.registerModEventBus(TeekasPaste.MODID, this)
            addListener(ForgeTeekasPasteClient::init)
            addListener(::gatherData)
        }
        TeekasPaste.init()
    }

    private fun gatherData(event: GatherDataEvent) {
        event.apply {
            val efh = existingFileHelper
            addProvider(includeClient()) { TeekasPasteModels(it, efh) }
            addProvider(includeServer()) { TeekasPasteRecipes(it) }
        }
    }
}

fun <T : DataProvider> GatherDataEvent.addProvider(run: Boolean, factory: (PackOutput) -> T) =
    generator.addProvider(run, Factory { factory(it) })
