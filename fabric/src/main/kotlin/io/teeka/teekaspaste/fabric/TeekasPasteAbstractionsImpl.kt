@file:JvmName("TeekasPasteAbstractionsImpl")

package io.teeka.teekaspaste.fabric

import io.teeka.teekaspaste.registry.TeekasPasteRegistrar
import net.minecraft.core.Registry

fun <T : Any> initRegistry(registrar: TeekasPasteRegistrar<T>) {
    val registry = registrar.registry
    registrar.init { id, value -> Registry.register(registry, id, value) }
}
