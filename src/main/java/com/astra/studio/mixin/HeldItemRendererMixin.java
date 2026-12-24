package com.astra.studio.mixin;

import com.astra.studio.access.AccessControl;
import com.astra.studio.config.ModConfig;
import com.astra.studio.view.ItemOpacity;
import com.astra.studio.view.ShieldStatus;
import com.astra.studio.view.TotemSteady;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemDisplayContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({ItemInHandRenderer.class})
public class HeldItemRendererMixin {
   private static final String RENDER_ITEM = "renderItem(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemDisplayContext;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;I)V";
   private static final String FIRST_PERSON = "renderArmWithItem(Lnet/minecraft/client/player/AbstractClientPlayer;FFLnet/minecraft/world/InteractionHand;FLnet/minecraft/world/item/ItemStack;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;I)V";

   @Inject(
      method = {"renderArmWithItem(Lnet/minecraft/client/player/AbstractClientPlayer;FFLnet/minecraft/world/InteractionHand;FLnet/minecraft/world/item/ItemStack;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;I)V"},
      at = {@At("HEAD")}
   )
   private void astra$handStart(
      AbstractClientPlayer player,
      float tickProgress,
      float pitch,
      InteractionHand hand,
      float swingProgress,
      ItemStack item,
      float equipProgress,
      PoseStack matrices,
      SubmitNodeCollector queue,
      int light,
      CallbackInfo ci
   ) {
      matrices.pushPose();
      ShieldStatus.firstPersonNow = true;
      TotemSteady.arm(matrices, item);
      if (AccessControl.isAllowed()) {
         ModConfig c = ModConfig.get();
         HumanoidArm arm = hand == InteractionHand.MAIN_HAND ? player.getMainArm() : player.getMainArm().getOpposite();
         float side = arm == HumanoidArm.RIGHT ? 1.0F : -1.0F;
         matrices.translate(c.handX * side, c.handY, -c.handZ);
      }
   }

   @Inject(
      method = {"renderArmWithItem(Lnet/minecraft/client/player/AbstractClientPlayer;FFLnet/minecraft/world/InteractionHand;FLnet/minecraft/world/item/ItemStack;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;I)V"},
      at = {@At("RETURN")}
   )
   private void astra$handEnd(
      AbstractClientPlayer player,
      float tickProgress,
      float pitch,
      InteractionHand hand,
      float swingProgress,
      ItemStack item,
      float equipProgress,
      PoseStack matrices,
      SubmitNodeCollector queue,
      int light,
      CallbackInfo ci
   ) {
      matrices.popPose();
      ShieldStatus.firstPersonNow = false;
   }

   @Inject(
      method = {"renderItem(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemDisplayContext;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;I)V"},
      at = {@At("HEAD")}
   )
   private void astra$shrinkStart(LivingEntity entity, ItemStack stack, ItemDisplayContext mode, PoseStack matrices, SubmitNodeCollector queue, int light, CallbackInfo ci) {
      ItemOpacity.begin(stack, mode);
      float s = astra$scale(stack, mode);
      if (s != 1.0F) {
         matrices.pushPose();
         matrices.scale(s, s, s);
      }
   }

   @Inject(
      method = {"renderItem(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemDisplayContext;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;I)V"},
      at = {@At("RETURN")}
   )
   private void astra$shrinkEnd(LivingEntity entity, ItemStack stack, ItemDisplayContext mode, PoseStack matrices, SubmitNodeCollector queue, int light, CallbackInfo ci) {
      ItemOpacity.end();
      if (astra$scale(stack, mode) != 1.0F) {
         matrices.popPose();
      }
   }

   private static float astra$scale(ItemStack stack, ItemDisplayContext mode) {
      if (mode.firstPerson() && !stack.isEmpty() && AccessControl.isAllowed()) {
         ModConfig c = ModConfig.get();
         float v = c.itemSizes.isEmpty() ? 1.0F : c.itemSizes.getOrDefault(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString(), 1.0F);
         return Math.max(0.05F, v) * c.handSize;
      } else {
         return 1.0F;
      }
   }
}
