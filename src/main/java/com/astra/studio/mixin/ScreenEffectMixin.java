package com.astra.studio.mixin;

import com.astra.studio.view.ClearView;
import net.minecraft.client.renderer.ScreenEffectRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({ScreenEffectRenderer.class})
public abstract class ScreenEffectMixin {
   @Inject(
      method = {"renderWater"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private static void astra$clearWater(CallbackInfo ci) {
      if (ClearView.clearWater()) {
         ci.cancel();
      }
   }
}
