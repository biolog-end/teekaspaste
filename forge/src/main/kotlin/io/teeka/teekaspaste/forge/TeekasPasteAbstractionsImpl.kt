@file:JvmName("TeekasPasteAbstractionsImpl")

package io.teeka.teekaspaste.forge

import io.teeka.teekaspaste.registry.TeekasPasteRegistrar
import net.minecraftforge.registries.RegisterEvent
import thedarkcolour.kotlinforforge.forge.MOD_BUS

fun <T : Any> initRegistry(registrar: TeekasPasteRegistrar<T>) {
    MOD_BUS.addListener { event: RegisterEvent ->
        event.register(registrar.registryKey) { helper ->
            registrar.init(helper::register)
        }
    }
}
