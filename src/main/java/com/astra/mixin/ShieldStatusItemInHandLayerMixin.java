package com.astra.mixin;

import com.astra.shield.ShieldStatus;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.PlayerItemInHandLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Shield Status: remembers which player's held items are being drawn, so their shield gets that player's colour.
 * Port of PlayerItemInHandLayerMixin from ShieldStatus by Walksy (MIT). Read-only; does nothing while inactive.
 */
@Mixin(PlayerItemInHandLayer.class)
public class ShieldStatusItemInHandLayerMixin {
   @Inject(
      method = "submitArmWithItem(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;Lnet/minecraft/client/renderer/item/ItemStackRenderState;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/HumanoidArm;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;I)V",
      at = @At("HEAD")
   )
   private void astra$focusPlayer(AvatarRenderState state, ItemStackRenderState item, ItemStack stack, HumanoidArm arm, PoseStack poseStack,
                                  SubmitNodeCollector collector, int light, CallbackInfo ci) {
      if (!ShieldStatus.active()) {
         return;
      }
      Minecraft mc = Minecraft.getInstance();
      if (mc.level == null) {
         return;
      }
      Entity entity = mc.level.getEntity(state.id);
      if (entity instanceof Player player) {
         ShieldStatus.setCurrentFocusedPlayer(player);
      }
   }
}
