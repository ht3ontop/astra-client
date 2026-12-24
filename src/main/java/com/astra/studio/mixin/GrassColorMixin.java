package com.astra.studio.mixin;

import com.astra.studio.view.GrassColor;
import net.minecraft.client.renderer.BiomeColors;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({BiomeColors.class})
public abstract class GrassColorMixin {
   @Inject(
      method = {"getAverageGrassColor"},
      at = {@At("RETURN")},
      cancellable = true
   )
   private static void astra$grass(CallbackInfoReturnable<Integer> cir) {
      if (GrassColor.active()) {
         cir.setReturnValue(GrassColor.color(cir.getReturnValueI()));
      }
   }
}
