package com.astra.mixin;

import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.core.particles.ParticleOptions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(ParticleEngine.class)
public interface ParticleEngineAccessor {
   /** makeParticle: builds a particle from its provider without the checks mods hang on createParticle. */
   @Invoker("makeParticle")
   Particle astra$makeParticle(ParticleOptions options, double x, double y, double z, double vx, double vy, double vz);
}
