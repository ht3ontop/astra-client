package com.astra.mixin;

import com.astra.DamageTint;
import com.astra.Effects;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntityRenderer.class)
public class LivingEntityRendererMixin {
   @ModifyReturnValue(method = "getOverlayCoords", at = @At("RETURN"))
   private static int astra$armourOnly(int original, LivingEntityRenderState state, float whiteOverlayProgress) {
      return Effects.damageTint && Effects.tintTarget == Effects.TintTarget.ARMOUR && state.hasRedOverlay
         ? OverlayTexture.pack(OverlayTexture.u(whiteOverlayProgress), OverlayTexture.v(false))
         : original;
   }

   @Inject(
      method = "submit(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/CameraRenderState;)V",
      at = @At("HEAD")
   )
   private void astra$gradientStart(LivingEntityRenderState state, PoseStack matrices, SubmitNodeCollector queue, CameraRenderState camera, CallbackInfo ci) {
      DamageTint.currentGradient = -1;
      if (state.hasRedOverlay && DamageTint.gradientActive()) {
         float feetY = matrices.last().pose().m31();
         DamageTint.currentGradient = DamageTint.gradientOverlay(0, feetY, Math.max(0.5F, state.boundingBoxHeight));
      }
   }

   @ModifyExpressionValue(
      method = "submit(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/CameraRenderState;)V",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/entity/LivingEntityRenderer;getOverlayCoords(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)I")
   )
   private int astra$gradientBody(int overlay) {
      int g = DamageTint.currentGradient;
      return g >= 0 && Effects.tintTarget != Effects.TintTarget.ARMOUR ? g & -16 | overlay & 15 : overlay;
   }

   @Inject(
      method = "submit(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/CameraRenderState;)V",
      at = @At("RETURN")
   )
   private void astra$gradientEnd(LivingEntityRenderState state, PoseStack matrices, SubmitNodeCollector queue, CameraRenderState camera, CallbackInfo ci) {
      DamageTint.currentGradient = -1;
   }
}
