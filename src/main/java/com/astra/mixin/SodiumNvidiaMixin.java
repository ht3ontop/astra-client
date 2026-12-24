package com.astra.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Performance › NVIDIA Threaded Optimization (like Lunar): on every NVIDIA card Sodium turns on
 * GL_DEBUG_OUTPUT_SYNCHRONOUS, which makes the driver do all its work on the render thread. Lunar
 * skips that step; so does Astra while this is on. Read straight from the config file because the
 * window (and this) comes before Astra's settings are loaded. Takes effect on the next start.
 */
@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.compatibility.workarounds.nvidia.NvidiaWorkarounds", remap = false)
public class SodiumNvidiaMixin {
   @Inject(method = "applyContextChanges$Windows", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
   private static void astra$keepThreaded(CallbackInfo ci) {
      if (com.astra.EarlyConfig.nvidiaThreaded()) {
         org.slf4j.LoggerFactory.getLogger("astra").info("Astra: leaving NVIDIA threaded optimization on (Performance › NVIDIA Threaded Optimization)");
         ci.cancel();
      }
   }
}
