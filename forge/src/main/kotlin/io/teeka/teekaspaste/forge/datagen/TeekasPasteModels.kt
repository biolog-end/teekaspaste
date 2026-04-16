@file:OptIn(ExperimentalStdlibApi::class)

package io.teeka.teekaspaste.forge.datagen

import io.teeka.teekaspaste.TeekasPaste
import net.minecraft.data.PackOutput
import net.minecraftforge.client.model.generators.ItemModelProvider
import net.minecraftforge.client.model.generators.ModelBuilder
import net.minecraftforge.common.data.ExistingFileHelper

class TeekasPasteModels(output: PackOutput, efh: ExistingFileHelper) : ItemModelProvider(output, TeekasPaste.MODID, efh) {
    override fun registerModels() {
        // No custom items to generate models for yet
    }
}

fun <T : ModelBuilder<T>> T.layers(start: Int, vararg layers: String?): T {
    var index = start
    for (layer in layers) {
        if (layer != null) {
            texture("layer$index", layer)
            index += 1
        }
    }
    return this
}
