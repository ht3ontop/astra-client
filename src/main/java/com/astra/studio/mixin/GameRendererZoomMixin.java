package com.astra.studio.mixin;

import com.astra.studio.zoom.Zoom;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({GameRenderer.class})
public abstract class GameRendererZoomMixin {
   @Inject(
      method = {"getFov"},
      at = {@At("RETURN")},
      cancellable = true
   )
   private void astra$zoom(Camera camera, float tickProgress, boolean changingFov, CallbackInfoReturnable<Float> cir) {
      if (changingFov) {
         float f = Zoom.factor();
         float fov = (Float)cir.getReturnValue();
         if (f > 1.001F) {
            fov /= f;
            cir.setReturnValue(fov);
         }

         Zoom.noteWorldFov(fov);
      }
   }
}
