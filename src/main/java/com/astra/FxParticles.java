package com.astra;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;

/**
 * Particles of effects you chose yourself (kill effects): made straight from their provider and queued in the
 * particle engine, so they show on every particle setting (Minimal too), with particle-hiding mods and with the
 * particle amount limit. Everything else keeps following those settings.
 */
public final class FxParticles {
   private static final List<Object[]> BOOMS = new ArrayList<>();
   private static boolean failed;

   private FxParticles() {
   }

   public static Particle spawn(ParticleOptions options, double x, double y, double z, double vx, double vy, double vz) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level == null) {
         return null;
      }

      if (!failed) {
         try {
            Particle p = ((com.astra.mixin.ParticleEngineAccessor)mc.particleEngine).astra$makeParticle(options, x, y, z, vx, vy, vz);
            if (p != null) {
               ((com.astra.mixin.FxParticleQueueAccessor)mc.particleEngine).astra$particlesToAdd().add(p);
            }

            return p;
         } catch (RuntimeException | LinkageError e) {
            failed = true;
            AstraClient.LOGGER.warn("Effect particles: falling back to normal particles ({})", e.toString());
         }
      }

      mc.level.addParticle(options, true, true, x, y, z, vx, vy, vz);
      return null;
   }

   /**
    * A big explosion that shows on Minimal too: Minecraft's explosion emitter spawns its puffs as normal particles
    * (hidden on Minimal), so the puffs come from here for 8 ticks instead.
    */
   public static void explosion(double x, double y, double z) {
      ClientLevel level = Minecraft.getInstance().level;
      if (level != null && BOOMS.size() < 16) {
         BOOMS.add(new Object[]{level, x, y, z, new int[1]});
      }
   }

   /** Every client tick (from KillEffects.tick). */
   public static void tick() {
      if (BOOMS.isEmpty()) {
         return;
      }

      ClientLevel now = Minecraft.getInstance().level;
      BOOMS.removeIf(b -> b[0] != now || ((int[])b[4])[0] >= 8);
      for (Object[] b : BOOMS) {
         RandomSource r = now.getRandom();
         int[] age = (int[])b[4];
         double x = (double)b[1];
         double y = (double)b[2];
         double z = (double)b[3];
         for (int i = 0; i < 6; i++) {
            spawn(ParticleTypes.EXPLOSION, x + (r.nextDouble() - r.nextDouble()) * 4.0, y + (r.nextDouble() - r.nextDouble()) * 4.0,
               z + (r.nextDouble() - r.nextDouble()) * 4.0, age[0] / 8.0F, 0.0, 0.0);
         }

         age[0]++;
      }
   }
}
