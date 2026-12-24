package com.astra.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.astra.Effects;
import com.astra.Modules;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Zoom (smaller field of view) and Clean View's "no hurt camera" (no tilt when you take damage). */
@Mixin(GameRenderer.class)
public class ModuleGameRendererMixin {
   @ModifyReturnValue(method = "getFov", at = @At("RETURN"))
   private float astra$zoom(float fov, Camera camera, float tickDelta, boolean changing) {
      float out = fov / Modules.fovDivisor(tickDelta);
      com.astra.Waypoints.fov = out;
      return out;
   }

   /** Zoom › Hide hand: no hand or item while zoomed in (nor behind a live effect preview). */
   @Inject(method = "renderItemInHand", at = @At("HEAD"), cancellable = true)
   private void astra$zoomHand(float tickDelta, boolean sleeping, org.joml.Matrix4f projection, CallbackInfo ci) {
      if (Effects.zoomHideHand && Modules.zooming() || com.astra.EffectPreview.live()) {
         ci.cancel();
      }
   }

   @Inject(method = "bobHurt", at = @At("HEAD"), cancellable = true)
   private void astra$noHurtCam(PoseStack matrices, float tickDelta, CallbackInfo ci) {
      if (Effects.noHurtCam) {
         ci.cancel();
      }
   }
}
