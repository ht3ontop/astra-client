package com.astra.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.world.entity.item.ItemEntity;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Item Scale: dropped items drawn bigger / smaller (only the item in the world). */
@Mixin(ItemEntityRenderer.class)
public abstract class ItemScaleMixin {
   @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/item/ItemEntity;Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;F)V", at = @At("TAIL"))
   private void astra$size(ItemEntity entity, ItemEntityRenderState state, float partial, CallbackInfo ci) {
      com.astra.ItemScale.remember(state, entity);
   }

   /** Wrapped whole, so the scale always comes off again even when another mod cancels the item's drawing. */
   @WrapMethod(method = "submit(Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/CameraRenderState;)V")
   private void astra$scale(ItemEntityRenderState state, PoseStack pose, SubmitNodeCollector queue, CameraRenderState camera, com.llamalad7.mixinextras.injector.wrapoperation.Operation<Void> original) {
      float s = com.astra.ItemScale.scaleOf(state);
      if (s == 1.0F) {
         original.call(state, pose, queue, camera);
         return;
      }

      pose.pushPose();
      try {
         pose.scale(s, s, s);
         original.call(state, pose, queue, camera);
      } finally {
         pose.popPose();
      }
   }
}
