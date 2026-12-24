package com.astra.mixin;

import com.astra.Effects;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.ParticleTypes;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(ParticleEngine.class)
public class ParticleManagerMixin {
   /** The particle being made comes from a totem pop (Custom Totem Particle may swap it for another). */
   @Unique
   private boolean astra$fromTotem;

   @ModifyVariable(method = "createParticle(Lnet/minecraft/core/particles/ParticleOptions;DDDDDD)Lnet/minecraft/client/particle/Particle;", at = @At("HEAD"), argsOnly = true)
   private ParticleOptions astra$totemStyle(ParticleOptions effect) {
      this.astra$fromTotem = effect.getType() == ParticleTypes.TOTEM_OF_UNDYING;
      return com.astra.TotemFx.particle(effect);
   }

   /** Custom Totem Particle "Amount": the burst sprays for longer or shorter. */
   @ModifyVariable(method = "createTrackingEmitter(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/core/particles/ParticleOptions;I)V", at = @At("HEAD"), argsOnly = true)
   private int astra$totemAmount(int lifetime, net.minecraft.world.entity.Entity entity, ParticleOptions effect) {
      return effect.getType() == ParticleTypes.TOTEM_OF_UNDYING ? com.astra.TotemFx.lifetime(lifetime) : lifetime;
   }

   @ModifyReturnValue(method = "createParticle(Lnet/minecraft/core/particles/ParticleOptions;DDDDDD)Lnet/minecraft/client/particle/Particle;", at = @At("RETURN"))
   private Particle astra$recolour(Particle particle, ParticleOptions effect) {
      if (!(particle instanceof SingleQuadParticle b)) {
         return particle;
      } else {
         ParticleType type = effect.getType();
         int c = -1;
         if (!Effects.hitParticles || type != ParticleTypes.CRIT && type != ParticleTypes.ENCHANTED_HIT && type != ParticleTypes.SWEEP_ATTACK) {
            if (this.astra$fromTotem && Effects.customTotem) {
               c = com.astra.TotemFx.tinted() ? com.astra.TotemFx.colour() : -1;
            } else if (Effects.totemParticles && type == ParticleTypes.TOTEM_OF_UNDYING) {
               float k = 0.75F + (float)Math.random() * 0.25F;
               c = scale(Effects.totemColor, k);
            }
         } else {
            c = Effects.hitColor;
         }

         if (c >= 0) {
            b.setColor((c >> 16 & 0xFF) / 255.0F, (c >> 8 & 0xFF) / 255.0F, (c & 0xFF) / 255.0F);
         }

         return particle;
      }
   }

   private static int scale(int rgb, float k) {
      return Math.round((rgb >> 16 & 0xFF) * k) << 16 | Math.round((rgb >> 8 & 0xFF) * k) << 8 | Math.round((rgb & 0xFF) * k);
   }
}
