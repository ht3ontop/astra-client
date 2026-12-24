package com.astra.mixin;

import com.astra.shield.ShieldFixes;
import com.astra.shield.ShieldFixesSettings;
import com.astra.shield.ShieldTracker;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.properties.conditional.IsUsingItem;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Shield Fixes: another player's shield shows its blocking model exactly while they hold it up.
 * Port of IsUsingItemMixin from ShieldFixes by Walksy (MIT), as a return-value change so Astra's
 * ShieldBlockPoseMixin (your own shield) keeps working; only other players' blocking items are touched.
 */
@Mixin(IsUsingItem.class)
public class ShieldFixesIsUsingItemMixin {
   @ModifyReturnValue(method = "get", at = @At("RETURN"))
   private boolean astra$remoteShield(boolean using, ItemStack stack, ClientLevel level, LivingEntity owner, int seed, ItemDisplayContext ctx) {
      if (!ShieldFixes.fixesActive() || !(owner instanceof Player player) || owner == Minecraft.getInstance().player
         || !stack.has(DataComponents.BLOCKS_ATTACKS)) {
         return using;
      }
      return ShieldTracker.isUsingShield(player, ShieldFixesSettings.factorDelay);
   }
}
