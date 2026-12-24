package com.astra.studio.mixin;

import com.astra.studio.view.ParticleFilter;
import com.astra.studio.view.TotemRings;
import net.minecraft.world.entity.Entity;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.particle.Particle;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({ParticleEngine.class})
public class ParticleManagerMixin {
   @Inject(
      method = {"createParticle(Lnet/minecraft/core/particles/ParticleOptions;DDDDDD)Lnet/minecraft/client/particle/Particle;"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void astra$filter(ParticleOptions effect, double x, double y, double z, double vx, double vy, double vz, CallbackInfoReturnable<Particle> cir) {
      if (ParticleFilter.hidden(effect.getType())) {
         cir.setReturnValue(null);
      }
   }

   @Inject(
      method = {"createTrackingEmitter(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/core/particles/ParticleOptions;)V"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void astra$filterEmitter(Entity entity, ParticleOptions effect, CallbackInfo ci) {
      if (effect.getType() == ParticleTypes.TOTEM_OF_UNDYING) {
         TotemRings.onPop(entity);
      }

      if (ParticleFilter.hidden(effect.getType())) {
         ci.cancel();
      }
   }

   @Inject(
      method = {"createTrackingEmitter(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/core/particles/ParticleOptions;I)V"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void astra$filterEmitterAge(Entity entity, ParticleOptions effect, int maxAge, CallbackInfo ci) {
      if (effect.getType() == ParticleTypes.TOTEM_OF_UNDYING) {
         TotemRings.onPop(entity);
      }

      if (ParticleFilter.hidden(effect.getType())) {
         ci.cancel();
      }
   }
}
