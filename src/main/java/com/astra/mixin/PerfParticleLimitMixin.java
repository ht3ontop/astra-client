package com.astra.mixin;

import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Performance › particle amount: every particle (packets, block breaking, effects) passes through add. */
@Mixin(ParticleEngine.class)
public abstract class PerfParticleLimitMixin {
   @Inject(method = "add(Lnet/minecraft/client/particle/Particle;)V", at = @At("HEAD"), cancellable = true)
   private void astra$limit(Particle particle, CallbackInfo ci) {
      if (com.astra.PerfLimits.dropParticle(particle)) {
         ci.cancel();
      }
   }
}
