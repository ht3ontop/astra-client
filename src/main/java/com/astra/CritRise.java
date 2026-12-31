package com.astra;

import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/**
 * The "rise" crit styles of the Crit Effects module (PvpFx styles from {@link #FIRST} on): particles
 * pop out around the hit body and drift up, instead of Astra's older outward burst.
 * Vanilla+ adds a ring of magic sparks to the normal stars.
 */
public final class CritRise {
   /** PvpFx.CRIT_STYLES index of the first rise style. */
   public static final int FIRST = 10;
   /** Labels, in PvpFx.CRIT_STYLES order from FIRST on. */
   public static final String[] NAMES = {"Vanilla+", "Magic", "Flames", "Glitter", "Cherry", "Blood", "Snow", "Colour"};

   /** Bursts spawned so far (the game test checks real crits reach here). */
   public static int spawned;

   private CritRise() {
   }

   public static boolean handles(int style) {
      return style >= FIRST && style < FIRST + NAMES.length;
   }

   /**
    * Spawns the burst. {@code feet} is the bottom centre of the hit body, {@code height} its height.
    * {@code amount} is PvpFx.critAmount (10..100).
    */
   public static void spawn(int style, Vec3 feet, float height, int amount, int rgb) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level == null || !handles(style)) {
         return;
      }

      spawned++;
      int kind = style - FIRST;
      RandomSource r = mc.level.getRandom();
      int level = Math.max(1, Math.min(5, Math.round(amount / 20.0F)));
      int per = kind == 4 ? 4 : 8;
      int n = per * level;
      double speed = switch (kind) {
         case 2 -> 0.12; // flames
         case 4 -> 0.06; // cherry petals
         case 6 -> 0.10; // snow
         default -> 0.35;
      };
      double tall = Math.max(0.6, height * 0.65);
      double base = Math.min(0.6, height * 0.33);
      ParticleOptions blood = new DustParticleOptions(0xC81E1E, 1.1F);
      ParticleOptions colour = new DustParticleOptions(rgb & 0xFFFFFF, 1.0F);

      for (int i = 0; i < n; i++) {
         ParticleOptions p = switch (kind) {
            case 0 -> ParticleTypes.CRIT;
            case 1 -> ParticleTypes.ENCHANTED_HIT;
            case 2 -> ParticleTypes.FLAME;
            case 3 -> ParticleTypes.END_ROD;
            case 4 -> ParticleTypes.CHERRY_LEAVES;
            case 5 -> blood;
            case 6 -> ParticleTypes.SNOWFLAKE;
            default -> colour;
         };
         double vx = r.nextGaussian() * speed;
         double vy = r.nextDouble() * speed * 1.2 + 0.05;
         double vz = r.nextGaussian() * speed;
         if (kind == 3) {
            // end rods glide far: keep the glitter close to the body
            vx *= 0.35;
            vy *= 0.35;
            vz *= 0.35;
         }

         mc.level.addParticle(p,
            feet.x + r.nextGaussian() * 0.3,
            feet.y + base + r.nextDouble() * tall,
            feet.z + r.nextGaussian() * 0.3,
            vx, vy, vz);
      }

      if (kind == 0) {
         for (int i = 0; i < 4 * level; i++) {
            mc.level.addParticle(ParticleTypes.ENCHANTED_HIT,
               feet.x + r.nextGaussian() * 0.3,
               feet.y + base + r.nextDouble() * tall,
               feet.z + r.nextGaussian() * 0.3,
               r.nextGaussian() * 0.3, r.nextDouble() * 0.3, r.nextGaussian() * 0.3);
         }
      }
   }
}
