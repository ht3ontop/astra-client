package com.astra.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Crash fix for the Skyboxify mod: its "replace" sky blend has no blend function (null), and a pack
 * sky with blend=replace (e.g. The Legend REVAMP) crashes the game as soon as you join a world.
 * "replace" draws the layer over what's there, which is what plain alpha blending does.
 */
@Pseudo
@Mixin(targets = "btw.lowercase.skyboxify.skybox.impl.components.Blend", remap = false)
public class SkyboxifyBlendFixMixin {
   @Inject(method = "getBlendFunction", at = @At("RETURN"), cancellable = true, remap = false, require = 0)
   private void astra$noNullBlend(CallbackInfoReturnable<Object> cir) {
      if (cir.getReturnValue() != null) {
         return;
      }

      try {
         Class<?> blend = Class.forName("btw.lowercase.skyboxify.skybox.impl.components.Blend");
         Object alpha = blend.getField("ALPHA").get(null);
         cir.setReturnValue(blend.getMethod("getBlendFunction").invoke(alpha));
      } catch (ReflectiveOperationException ignored) {
      }
   }
}
