package com.astra.studio.mixin;

import com.astra.studio.hit.HurtProgress;
import com.astra.studio.view.ShieldStatus;
import net.minecraft.client.renderer.entity.state.ArmedEntityRenderState;
import net.minecraft.client.renderer.SubmitNodeCollector;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({ItemInHandLayer.class})
public class ShieldHolderMixin {
   @Inject(
      method = {"submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/ArmedEntityRenderState;FF)V"},
      at = {@At("HEAD")}
   )
   private void astra$holder(PoseStack matrices, SubmitNodeCollector collector, int light, ArmedEntityRenderState state, float yRot, float xRot, CallbackInfo ci) {
      ShieldStatus.holderTint = state instanceof HurtProgress p ? p.astra$shieldTint() : 0;
   }

   @Inject(
      method = {"submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/ArmedEntityRenderState;FF)V"},
      at = {@At("RETURN")}
   )
   private void astra$done(PoseStack matrices, SubmitNodeCollector collector, int light, ArmedEntityRenderState state, float yRot, float xRot, CallbackInfo ci) {
      ShieldStatus.holderTint = 0;
   }
}
