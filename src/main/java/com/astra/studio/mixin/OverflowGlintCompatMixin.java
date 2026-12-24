package com.astra.studio.mixin;

import com.astra.studio.glow.BlastGlint;
import java.util.List;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * OneClient compat (OverflowAnimations draws its own armour glint layers): while armour with an own Blast Prot / Prot
 * glint is drawn, its extra layers are skipped so only Astra's coloured glint shows. Does nothing without that mod.
 */
@Pseudo
@Mixin(targets = "org/polyfrost/overflowanimations/handler/rendering/pipeline/ArmorGlint", remap = false)
public abstract class OverflowGlintCompatMixin {
   @Inject(method = "layers", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
   private static void astra$ownGlint(CallbackInfoReturnable<List<?>> cir) {
      if (BlastGlint.wearing != 0) {
         cir.setReturnValue(List.of());
      }
   }
}
