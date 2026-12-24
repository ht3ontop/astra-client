package com.astra.studio.mixin;

import com.astra.studio.glow.BlastGlint;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * OneClient compat (Polydium bakes GUI items with the normal glint): items that get an own Blast Prot / Prot glint are
 * not baked with the normal one, so the coloured glint shows in the inventory too. Does nothing without that mod.
 */
@Pseudo
@Mixin(targets = "org/polyfrost/polydium/client/perf/GuiItemBake", remap = false)
public abstract class PolydiumGlintCompatMixin {
   @Inject(method = "glint", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
   private static void astra$ownGlint(CallbackInfoReturnable<Boolean> cir) {
      if (BlastGlint.resolving != 0) {
         cir.setReturnValue(false);
      }
   }
}
