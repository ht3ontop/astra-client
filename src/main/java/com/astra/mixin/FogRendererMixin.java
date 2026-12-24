package com.astra.mixin;

import com.astra.SkyTint;
import java.util.function.IntUnaryOperator;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.FogRenderer;
import net.minecraft.world.level.material.FogType;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(FogRenderer.class)
public class FogRendererMixin {
   @Inject(method = "computeFogColor", at = @At("RETURN"))
   private void astra$tintFog(
      //#if MC >= 26.1
      //$$ Camera camera, float tickDelta, ClientLevel world, int viewDistance, float skyDarkness, Vector4f c, org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci
      //#else
      Camera camera, float tickDelta, ClientLevel world, int viewDistance, float skyDarkness, CallbackInfoReturnable<Vector4f> cir
      //#endif
   ) {
      int own = com.astra.FogTweaks.colour(camera, world);
      if (own >= 0) {
         //#if MC < 26.1
         Vector4f fog = (Vector4f)cir.getReturnValue();
         //#else
         //$$ Vector4f fog = c;
         //#endif
         fog.set((own >> 16 & 0xFF) / 255.0F, (own >> 8 & 0xFF) / 255.0F, (own & 0xFF) / 255.0F, fog.w);
         return;
      }

      IntUnaryOperator op = SkyTint.activeOp();
      if (op != null && camera.getFluidInCamera() == FogType.NONE) {
         //#if MC < 26.1
         Vector4f c = (Vector4f)cir.getReturnValue();
         //#endif
         int argb = 0xFF000000 | to255(c.x) << 16 | to255(c.y) << 8 | to255(c.z);
         int t = op.applyAsInt(argb);
         c.set((t >> 16 & 0xFF) / 255.0F, (t >> 8 & 0xFF) / 255.0F, (t & 0xFF) / 255.0F, c.w);
      }
   }

   /** Custom Fog: how far away the fog starts and ends (the sky and clouds keep theirs). */
   @com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation(
      method = "setupFog",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/fog/FogRenderer;updateBuffer(Ljava/nio/ByteBuffer;ILorg/joml/Vector4f;FFFFFF)V")
   )
   private void astra$fogDistance(
      FogRenderer self, java.nio.ByteBuffer buf, int offset, Vector4f colour, float envStart, float envEnd, float rdStart, float rdEnd, float skyEnd, float cloudEnd,
      com.llamalad7.mixinextras.injector.wrapoperation.Operation<Void> original, Camera camera, int viewDistance, net.minecraft.client.DeltaTracker tracker, float darkness, ClientLevel world
   ) {
      float k = com.astra.FogTweaks.distance(camera, world);
      original.call(self, buf, offset, colour, envStart * k, envEnd * k, rdStart * k, rdEnd * k, skyEnd, cloudEnd);
   }

   private static int to255(float f) {
      return Math.max(0, Math.min(255, Math.round(f * 255.0F)));
   }
}
