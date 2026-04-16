package io.teeka.teekaspaste.fabric.datagen

import io.teeka.teekaspaste.datagen.TeekasPasteActionTags
import net.fabricmc.fabric.api.datagen.v1.DataGeneratorEntrypoint
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator

object FabricTeekasPasteDatagen : DataGeneratorEntrypoint {
    override fun onInitializeDataGenerator(gen: FabricDataGenerator) {
        val pack = gen.createPack()

        pack.addProvider(::TeekasPasteActionTags)
    }
}
