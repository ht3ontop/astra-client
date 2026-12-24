package com.astra.mixin;

import com.astra.styles.KillEffect;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** the kill effects: a death (status 3), a totem pop (35) and health dropping to 0. */
@Mixin(LivingEntity.class)
public abstract class StyleKillMixin {
   @Shadow
   @Final
   private static EntityDataAccessor<Float> DATA_HEALTH_ID;

   @Shadow
   public abstract float getHealth();

   @Inject(method = "handleEntityEvent", at = @At("HEAD"))
   private void astra$styleDied(byte status, CallbackInfo ci) {
      if (status == 3) {
         KillEffect.onDeath((LivingEntity)(Object)this);
      } else if (status == 35) {
         KillEffect.onTotemPop((LivingEntity)(Object)this);
      }
   }

   @Inject(method = "onSyncedDataUpdated", at = @At("TAIL"))
   private void astra$styleHealth(EntityDataAccessor<?> data, CallbackInfo ci) {
      if (DATA_HEALTH_ID.equals(data) && this.getHealth() <= 0.0F) {
         KillEffect.onHealthZero((LivingEntity)(Object)this);
      }
   }
}
