package com.astra.mixin;

import com.astra.shield.ShieldFixes;
import com.astra.shield.ShieldFixesSettings;
import com.astra.shield.ShieldTracker;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Shield Fixes: other players' arms show the blocking pose exactly while their shield is up.
 * Port of AvatarRendererMixin from ShieldFixes by Walksy (MIT); instead of replacing the whole pose logic it
 * only corrects vanilla's result for shields (and a charged crossbow held while blocking).
 */
@Mixin(AvatarRenderer.class)
public class ShieldFixesAvatarRendererMixin {
   @ModifyReturnValue(
      method = "getArmPose(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/client/model/HumanoidModel$ArmPose;",
      at = @At("RETURN")
   )
   private static HumanoidModel.ArmPose astra$remoteShieldPose(HumanoidModel.ArmPose pose, Avatar avatar, ItemStack stack, InteractionHand hand) {
      if (!ShieldFixes.fixesActive() || !(avatar instanceof Player player) || avatar == Minecraft.getInstance().player || stack.isEmpty()) {
         return pose;
      }
      boolean usingShield = ShieldTracker.isUsingShield(player, ShieldFixesSettings.factorDelay);
      if (pose == HumanoidModel.ArmPose.CROSSBOW_HOLD && usingShield) {
         return HumanoidModel.ArmPose.ITEM;
      }
      if (stack.is(Items.SHIELD)) {
         if (usingShield && player.getUsedItemHand() == hand && player.getUseItemRemainingTicks() > 0) {
            return HumanoidModel.ArmPose.BLOCK;
         }
         if (pose == HumanoidModel.ArmPose.BLOCK) {
            return HumanoidModel.ArmPose.ITEM;
         }
      }
      return pose;
   }
}
