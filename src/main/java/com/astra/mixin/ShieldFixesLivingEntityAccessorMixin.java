package com.astra.mixin;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Shield Fixes: sets other players' use item / use time (port of ILivingEntity from ShieldFixes by Walksy, MIT). */
@Mixin(LivingEntity.class)
public interface ShieldFixesLivingEntityAccessorMixin {
   @Accessor("useItem")
   void astra$setUseItem(ItemStack stack);

   @Accessor("useItemRemaining")
   void astra$setUseItemRemaining(int ticks);
}
