package com.astra.mixin;

import com.astra.Modules;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** While zooming, the mouse wheel zooms further in or out instead of changing the hotbar slot. */
@Mixin(MouseHandler.class)
public class ModuleMouseMixin {
   /** Zoomed in, the mouse turns slower (like Zoomify's relative sensitivity). */
   @com.llamalad7.mixinextras.injector.ModifyExpressionValue(
      method = "turnPlayer", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/OptionInstance;get()Ljava/lang/Object;", ordinal = 0)
   )
   private Object astra$zoomSensitivity(Object value) {
      return value instanceof Double d ? (Object)(d / Modules.mouseDivisor()) : value;
   }

   @Inject(method = "onScroll", at = @At("HEAD"), cancellable = true)
   private void astra$zoomScroll(long window, double horizontal, double vertical, CallbackInfo ci) {
      if (Modules.onScroll(vertical)) {
         ci.cancel();
      }
   }
}
