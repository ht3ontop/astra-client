package com.astra.mixin;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Far Items: vanilla works out how far an item on the ground is drawn from its tiny size times the entity distance
 * setting, so at 50 % items vanish after a few blocks. With Far Items they show up to the set distance instead.
 * Only drawing on your screen - nothing changes on the server.
 */
@Mixin(Entity.class)
public abstract class FarItemsMixin {
   @Inject(method = "shouldRenderAtSqrDistance", at = @At("HEAD"), cancellable = true)
   private void astra$farItems(double distSq, CallbackInfoReturnable<Boolean> cir) {
      if ((Object)this instanceof ItemEntity && com.astra.Effects.farItems) {
         double d = com.astra.Effects.farItemDistance;
         cir.setReturnValue(distSq < d * d);
      }
   }
}
