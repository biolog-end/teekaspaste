@file:JvmName("TeekasPasteAbstractions")

package io.teeka.teekaspaste

import dev.architectury.injectables.annotations.ExpectPlatform
import io.teeka.teekaspaste.registry.TeekasPasteRegistrar

fun initRegistries(vararg registries: TeekasPasteRegistrar<*>) {
    for (registry in registries) {
        initRegistry(registry)
    }
}

@ExpectPlatform
fun <T : Any> initRegistry(registrar: TeekasPasteRegistrar<T>) {
    throw AssertionError()
}
