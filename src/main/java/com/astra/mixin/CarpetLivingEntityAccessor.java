package com.astra.mixin;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(LivingEntity.class)
public interface CarpetLivingEntityAccessor {
   @Invoker("checkTotemDeathProtection")
   boolean astra$checkTotemDeathProtection(DamageSource source);

   @Invoker("playSecondaryHurtSound")
   void astra$playSecondaryHurtSound(DamageSource source);

   @Accessor("lastDamageSource")
   void astra$setLastDamageSource(DamageSource source);

   @Accessor("lastDamageStamp")
   void astra$setLastDamageStamp(long stamp);
}
