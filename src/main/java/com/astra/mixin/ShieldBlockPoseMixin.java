package com.astra.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.properties.conditional.IsUsingItem;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Shields › Block anim off: your shield keeps its normal model while you block (no raised pose). */
@Mixin(IsUsingItem.class)
public class ShieldBlockPoseMixin {
   @ModifyReturnValue(method = "get", at = @At("RETURN"))
   private boolean astra$noBlockPose(boolean using, ItemStack stack, ClientLevel level, LivingEntity entity, int seed, ItemDisplayContext ctx) {
      return using && !(com.astra.Effects.noShieldAnimation && stack.is(Items.SHIELD) && entity == net.minecraft.client.Minecraft.getInstance().player);
   }
}
