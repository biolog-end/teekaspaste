package io.teeka.teekaspaste.forge.datagen

import io.teeka.teekaspaste.TeekasPaste
import net.minecraft.data.PackOutput
import net.minecraft.data.recipes.FinishedRecipe
import net.minecraft.data.recipes.RecipeProvider
import java.util.function.Consumer

class TeekasPasteRecipes(output: PackOutput) : RecipeProvider(output) {
    override fun buildRecipes(writer: Consumer<FinishedRecipe>) {
        // No recipes yet
    }
}
