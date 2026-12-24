package com.astra.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.CapeLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.spongepowered.asm.mixin.Mixin;

/**
 * A backpack (or another back item) on: the cape hangs over it instead of cutting through it.
 * Wraps the whole method, so the pose always comes off again - also when another mod (WaveyCapes, client cosmetics)
 * cancels the vanilla cape; a HEAD push / RETURN pop pair left the pose on and crashed with "Pose stack not empty".
 */
@Mixin(CapeLayer.class)
public class CapeOverBackMixin {
   @WrapMethod(method = "submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/AvatarRenderState;FF)V")
   private void astra$overBack(PoseStack matrices, SubmitNodeCollector queue, int light, AvatarRenderState state, float yaw, float pitch, Operation<Void> original) {
      float out = com.astra.geo.GeoCosmetics.capeOffset(state);
      if (out <= 0.0F) {
         original.call(matrices, queue, light, state, yaw, pitch);
         return;
      }

      matrices.pushPose();
      try {
         matrices.translate(0.0F, 0.0F, out);
         original.call(matrices, queue, light, state, yaw, pitch);
      } finally {
         matrices.popPose();
      }
   }
}
