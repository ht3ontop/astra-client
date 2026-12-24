package com.astra.mixin;

import com.astra.shield.ShieldFixes;
import com.astra.shield.ShieldTracker;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Shield Fixes: entity event 30 (shield disabled) plays the shield-break sound, which vanilla 1.21.11 does not
 * do for this event, and marks the shield as disabled for Shield Status.
 * Port of LivingEntityMixin from ShieldFixes by Walksy (MIT). Never cancels.
 */
@Mixin(LivingEntity.class)
public class ShieldFixesLivingEntityMixin {
   @Inject(method = "handleEntityEvent", at = @At("HEAD"))
   private void astra$shieldDisabledEvent(byte id, CallbackInfo ci) {
      LivingEntity self = (LivingEntity)(Object)this;
      if (id == 30 && ShieldTracker.enabled() && self.level().isClientSide()) {
         ShieldFixes.onDisable(self);
      }
   }
}
