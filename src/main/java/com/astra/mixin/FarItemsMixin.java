package com.astra.mixin;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;

/**
 * Far Items: vanilla works out how far an item on the ground is drawn from its tiny size times the entity distance
 * setting, so at 50 % items vanish after a few blocks. With Far Items they show up to the set distance instead.
 * Only drawing on your screen - nothing changes on the server.
 */
@Mixin(Entity.class)
public abstract class FarItemsMixin {
   // @ModifyReturnValue instead of a cancellable HEAD inject: no CallbackInfoReturnable per entity per frame
   // (vanilla's check has no side effects, so working it out first and then replacing it gives the same answer)
   @ModifyReturnValue(method = "shouldRenderAtSqrDistance", at = @At("RETURN"))
   private boolean astra$farItems(boolean vanilla, double distSq) {
      if ((Object)this instanceof ItemEntity && com.astra.Effects.farItems) {
         double d = com.astra.Effects.farItemDistance;
         return distSq < d * d;
      }

      return vanilla;
   }
}
