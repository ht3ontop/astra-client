package com.astra.mixin;

import com.astra.SkyTint;
import java.util.function.IntUnaryOperator;
import net.minecraft.client.renderer.SkyRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(SkyRenderer.class)
public class SkyRenderingMixin {
   // A photo sky replaces the plain sky colour; sun, moon and stars are drawn after it as usual.
   @org.spongepowered.asm.mixin.injection.Inject(method = "renderSkyDisc", at = @At("HEAD"), cancellable = true)
   private void astra$photoSky(int color, org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
      if (com.astra.PhotoSky.render()) {
         ci.cancel();
      }
   }

   // Skies from resource packs (OptiFine / FabricSkyboxes) go over the sky colour.
   @org.spongepowered.asm.mixin.injection.Inject(method = "renderSkyDisc", at = @At("TAIL"))
   private void astra$packSky(int color, org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
      com.astra.PackSky.render();
   }

   @ModifyVariable(method = "renderSkyDisc", at = @At("HEAD"), argsOnly = true)
   private int astra$tintSky(int color) {
      IntUnaryOperator op = SkyTint.activeOp();
      return op == null ? color : color & 0xFF000000 | op.applyAsInt(color | 0xFF000000) & 16777215;
   }
}
