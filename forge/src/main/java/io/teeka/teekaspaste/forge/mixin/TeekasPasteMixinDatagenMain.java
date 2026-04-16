package io.teeka.teekaspaste.forge.mixin;

import io.teeka.teekaspaste.TeekasPaste;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// scuffed workaround for https://github.com/architectury/architectury-loom/issues/189
@Mixin(net.minecraft.data.Main.class)
public class TeekasPasteMixinDatagenMain {
    @Inject(method = "main", at = @At("TAIL"), remap = false)
    private static void teekaspaste$systemExitAfterDatagenFinishes(String[] strings, CallbackInfo ci) {
        TeekasPaste.LOGGER.info("Terminating datagen.");
        System.exit(0);
    }
}
