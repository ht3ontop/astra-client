package com.astra.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import net.minecraft.world.entity.item.ItemEntity;
import org.joml.Quaternionf;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Item Physics + the Item Highlighter's ground glow: work done while a dropped item's state is filled and drawn. */
@Mixin(ItemEntityRenderer.class)
public abstract class ItemPhysicsMixin {
   @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/item/ItemEntity;Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;F)V", at = @At("TAIL"))
   private void astra$extract(ItemEntity entity, ItemEntityRenderState state, float partial, CallbackInfo ci) {
      com.astra.ItemPhysics.extract(entity, state, partial);
      if (com.astra.Effects.itemHighlight && com.astra.Effects.itemHighlightGround && com.astra.ItemHighlighter.listed(entity.getItem())) {
         state.outlineColor = 0xFF000000 | com.astra.ItemHighlighter.listColour();
      }
   }

   @WrapOperation(method = "submit(Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/CameraRenderState;)V",
      at = @At(value = "INVOKE", target = "Lcom/mojang/math/Axis;rotation(F)Lorg/joml/Quaternionf;"))
   private Quaternionf astra$turn(Axis axis, float spin, Operation<Quaternionf> original, @Local(argsOnly = true) ItemEntityRenderState state) {
      if (com.astra.ItemPhysics.on()) {
         return com.astra.ItemPhysics.rotation(state, spin);
      }

      return original.call(axis, spin);
   }

   @WrapOperation(method = "submit(Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/CameraRenderState;)V",
      at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;translate(FFF)V"))
   private void astra$height(PoseStack pose, float x, float y, float z, Operation<Void> original, @Local(argsOnly = true) ItemEntityRenderState state) {
      original.call(pose, x, com.astra.ItemPhysics.on() ? com.astra.ItemPhysics.height(state, y) : y, z);
   }
}
