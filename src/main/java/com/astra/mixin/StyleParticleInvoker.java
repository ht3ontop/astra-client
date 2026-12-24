package com.astra.mixin;

import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.core.particles.ParticleOptions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(ParticleEngine.class)
public interface StyleParticleInvoker {
   @Invoker("createParticle")
   Particle astraStyles$create(ParticleOptions effect, double x, double y, double z, double vx, double vy, double vz);
}
