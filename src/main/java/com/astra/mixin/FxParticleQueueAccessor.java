package com.astra.mixin;

import java.util.Queue;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The particles that join the engine next tick (FxParticles puts effect particles straight in here). */
@Mixin(ParticleEngine.class)
public interface FxParticleQueueAccessor {
   @Accessor("particlesToAdd")
   Queue<Particle> astra$particlesToAdd();
}
