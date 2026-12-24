package com.astra.studio.mixin;

import com.astra.studio.config.ModConfig;
import com.astra.studio.zoom.Zoom;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({MouseHandler.class})
public abstract class MouseMixin {
   @Shadow
   private double accumulatedDX;
   @Shadow
   private double accumulatedDY;

   @Inject(
      method = {"onScroll"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void astra$zoomScroll(long window, double horizontal, double vertical, CallbackInfo ci) {
      if (Zoom.active() && ModConfig.get().zoomScroll && vertical != 0.0) {
         Zoom.scroll(vertical);
         ci.cancel();
      }
   }

   @Inject(
      method = {"turnPlayer"},
      at = {@At("HEAD")}
   )
   private void astra$zoomSensitivity(double timeDelta, CallbackInfo ci) {
      float f = Zoom.currentFactor();
      if (f > 1.01F) {
         this.accumulatedDX /= f;
         this.accumulatedDY /= f;
      }
   }
}
