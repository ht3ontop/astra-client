package com.astra.mixin;

import com.astra.Effects;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.particle.Particle;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Performance › Particle Physics off: particles skip the block collision check (they fly through blocks). */
@Mixin(Particle.class)
public abstract class PerfParticleMixin {
   // an expression change instead of @Redirect, so other mods that hook the same spot keep working
   @ModifyExpressionValue(method = "move", at = @At(value = "FIELD", target = "Lnet/minecraft/client/particle/Particle;hasPhysics:Z", opcode = org.objectweb.asm.Opcodes.GETFIELD))
   private boolean astra$physics(boolean original) {
      return original && !Effects.perfNoParticlePhysics;
   }
}
