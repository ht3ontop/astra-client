package com.astra.mixin;

import com.astra.carpet.CarpetPvp;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Carpet PVP's knockback fix: a hit that lands in the target's hurt time gives no extra knockback. */
@Mixin(LivingEntity.class)
public abstract class CarpetLivingEntityMixin {
   @Inject(method = "getKnockback", at = @At("HEAD"), cancellable = true)
   private void astra$noKnockbackInHurtTime(Entity entity, DamageSource source, CallbackInfoReturnable<Float> cir) {
      if (CarpetPvp.on() && entity instanceof LivingEntity target && target.invulnerableTime < 20) {
         cir.setReturnValue(0.0F);
      }
   }
}
