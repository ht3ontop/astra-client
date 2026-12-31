package com.astra;

import com.astra.compat.Game;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/** The particle kill effects (everything after Lightning/Firework). Only the killer sees them. */
public final class KillEffects {
   private static final RandomSource RANDOM = RandomSource.create();

   private KillEffects() {
   }

   /** Sounds and particles that belong to a later moment of an effect (the vampire's bite…). */
   private static final java.util.List<Object[]> LATER = new java.util.ArrayList<>();

   private static void later(long ms, Runnable r) {
      LATER.add(new Object[]{System.currentTimeMillis() + ms, r});
   }

   /** Every client tick. */
   public static void tick() {
      FxParticles.tick();
      if (LATER.isEmpty()) {
         return;
      }

      long now = System.currentTimeMillis();
      java.util.List<Runnable> due = new java.util.ArrayList<>();
      LATER.removeIf(o -> {
         if ((long)o[0] <= now) {
            due.add((Runnable)o[1]);
            return true;
         }

         return false;
      });
      due.forEach(Runnable::run);
   }

   public static void play(ClientLevel w, Effects.KillEffect k, Vec3 pos, double height) {
      play(w, k, pos, height, 0.0F);
   }

   /** yaw: where the player who died looked (the vampire stands behind them). */
   public static void play(ClientLevel w, Effects.KillEffect k, Vec3 pos, double height, float yaw) {
      double x = pos.x;
      double y = pos.y;
      double z = pos.z;
      int colour = Effects.killColor;
      if (k.render != null) {
         if (Effects.vanillaFx) {
            // "Minecraft particles": the same idea built from Minecraft's own particles instead of drawn shapes.
            particles(w, k, x, y, z, height, colour);
         } else {
            WorldFx.add(k.render, pos, k.seconds, colour, (float)height, k == Effects.KillEffect.POPUP ? WorldFx4.nextStreak() : yaw);
         }

         switch (k) {
            case VAMPIRE -> {
               // Behind the player: where the vampire appears and later turns into bats.
               double bx = x + Math.sin(Math.toRadians(yaw)) * 0.62;
               double bz = z - Math.cos(Math.toRadians(yaw)) * 0.62;
               sound(w, x, y, z, SoundEvents.PHANTOM_AMBIENT, 0.8F, 0.6F);
               burst(w, ParticleTypes.LARGE_SMOKE, bx, y + 0.8, bz, 14, 0.35, 0.02);
               later(800L, () -> {
                  sound(w, x, y, z, SoundEvents.PHANTOM_BITE, 1.0F, 0.8F);
                  burst(w, new net.minecraft.core.particles.DustParticleOptions(0xA0101A, 1.0F), x, y + 1.4, z, 12, 0.15, 0.0);
               });
               later(2400L, () -> {
                  sound(w, bx, y, bz, SoundEvents.BAT_TAKEOFF, 1.0F, 1.0F);
                  burst(w, ParticleTypes.SMOKE, bx, y + 1.2, bz, 20, 0.4, 0.03);
               });
            }
            case RUNE_SEAL -> sound(w, x, y, z, SoundEvents.BEACON_ACTIVATE, 1.0F, 1.4F);
            case LIGHT_PILLAR -> sound(w, x, y, z, SoundEvents.TRIDENT_THUNDER.value(), 0.5F, 1.6F);
            case SHATTER -> {
               sound(w, x, y, z, SoundEvents.AMETHYST_CLUSTER_BREAK, 1.0F, 0.9F);
               sound(w, x, y, z, SoundEvents.GLASS_BREAK, 0.6F, 1.2F);
            }
            case SHOCKWAVE -> sound(w, x, y, z, SoundEvents.GENERIC_EXPLODE.value(), 0.5F, 1.5F);
            case BLACK_HOLE -> sound(w, x, y, z, SoundEvents.PORTAL_TRIGGER, 0.4F, 1.8F);
            case ASCENSION -> sound(w, x, y, z, SoundEvents.EVOKER_CAST_SPELL, 0.8F, 1.3F);
            case PIXEL_BURST -> sound(w, x, y, z, SoundEvents.AMETHYST_BLOCK_BREAK, 1.0F, 1.5F);
            case FLAME_CROWN -> sound(w, x, y, z, SoundEvents.FIRECHARGE_USE, 0.8F, 0.8F);
            case ICE_STATUE -> {
               sound(w, x, y, z, SoundEvents.POWDER_SNOW_BREAK, 1.0F, 0.8F);
               sound(w, x, y, z, SoundEvents.GLASS_BREAK, 0.7F, 1.5F);
               burst(w, ParticleTypes.SNOWFLAKE, x, y + height * 0.5, z, 30, 0.6, 0.05);
            }
            case BLIZZARD -> {
               sound(w, x, y, z, SoundEvents.POWDER_SNOW_BREAK, 1.0F, 0.6F);
               for (int i = 0; i < 50; i++) {
                  double a = i / 50.0 * Math.PI * 6;
                  double r = 0.4 + i / 50.0 * 0.8;
                  spawn(w, ParticleTypes.SNOWFLAKE, x + Math.cos(a) * r, y + i / 50.0 * height * 1.4, z + Math.sin(a) * r, -Math.sin(a) * 0.15, 0.02, Math.cos(a) * 0.15);
               }
            }
            case GIFT -> {
               sound(w, x, y, z, SoundEvents.ITEM_PICKUP, 1.0F, 0.6F);
               burst(w, ParticleTypes.HAPPY_VILLAGER, x, y + 0.8, z, 12, 0.6, 0.05);
            }
            case METEOR -> {
               sound(w, x, y, z, SoundEvents.FIRECHARGE_USE, 1.0F, 0.5F);
               sound(w, x, y, z, SoundEvents.GENERIC_EXPLODE.value(), 0.6F, 1.2F);
               burst(w, ParticleTypes.LARGE_SMOKE, x, y + 0.3, z, 14, 1.0, 0.05);
            }
            case GRAVESTONE -> sound(w, x, y, z, SoundEvents.GRAVEL_BREAK, 1.0F, 0.7F);
            case ICE_SPIKES -> {
               sound(w, x, y, z, SoundEvents.AMETHYST_CLUSTER_PLACE, 1.0F, 1.6F);
               sound(w, x, y, z, SoundEvents.GLASS_BREAK, 0.5F, 1.8F);
            }
            case STARFALL -> sound(w, x, y, z, SoundEvents.AMETHYST_BLOCK_CHIME, 1.0F, 1.2F);
            case BALLOON -> sound(w, x, y, z, SoundEvents.ITEM_PICKUP, 0.8F, 1.6F);
            case DRONE -> {
               sound(w, x, y, z, SoundEvents.BEACON_AMBIENT, 1.0F, 1.6F);
               later(900L, () -> sound(w, x, y, z, SoundEvents.BEACON_POWER_SELECT, 0.8F, 1.8F));
            }
            case STONE_STATUE -> {
               sound(w, x, y, z, SoundEvents.STONE_PLACE, 1.0F, 0.6F);
               later(1900L, () -> {
                  sound(w, x, y, z, SoundEvents.STONE_BREAK, 1.0F, 0.6F);
                  burst(w, ParticleTypes.POOF, x, y + 0.6, z, 14, 0.6, 0.04);
               });
            }
            case WITHERING -> {
               sound(w, x, y, z, SoundEvents.WITHER_SKELETON_AMBIENT, 0.5F, 0.6F);
               burst(w, ParticleTypes.ASH, x, y + height * 0.5, z, 25, 0.6, 0.05);
            }
            case SOUL -> sound(w, x, y, z, SoundEvents.SOUL_ESCAPE.value(), 1.0F, 1.0F);
            case WINGS -> sound(w, x, y, z, SoundEvents.AMETHYST_BLOCK_CHIME, 1.0F, 1.6F);
            case GLITCH -> {
               sound(w, x, y, z, SoundEvents.NOTE_BLOCK_BIT.value(), 1.0F, 0.5F);
               later(250L, () -> sound(w, x, y, z, SoundEvents.NOTE_BLOCK_BIT.value(), 1.0F, 1.9F));
               later(500L, () -> sound(w, x, y, z, SoundEvents.NOTE_BLOCK_BIT.value(), 1.0F, 0.8F));
            }
            case ASHES -> {
               sound(w, x, y, z, SoundEvents.FIRECHARGE_USE, 0.8F, 1.0F);
               burst(w, ParticleTypes.ASH, x, y + height * 0.5, z, 30, 0.6, 0.05);
            }
            case POPUP -> sound(w, x, y, z, SoundEvents.EXPERIENCE_ORB_PICKUP, 0.9F, 0.7F);
            case SNAP -> {
               sound(w, x, y, z, SoundEvents.AMETHYST_BLOCK_BREAK, 1.0F, 0.6F);
               later(500L, () -> burst(w, ParticleTypes.ASH, x, y + height * 0.5, z, 24, 0.5, 0.06));
            }
            case ROCKET -> {
               sound(w, x, y, z, SoundEvents.FIREWORK_ROCKET_LAUNCH, 1.0F, 0.8F);
               later(1900L, () -> sound(w, x, y + 20.0, z, SoundEvents.FIREWORK_ROCKET_BLAST, 0.8F, 1.0F));
            }
            case TORNADO -> sound(w, x, y, z, SoundEvents.BREEZE_WIND_CHARGE_BURST.value(), 1.0F, 0.6F);
            case SKY_BEAM, ORBITAL_BEAM, VOID_BEAM, ICE_BEAM, SNOW_CLOUD, STARDUST, FIRE_RING -> BeamKillFx.sound(k, w, x, y, z);
            case OBSIDIAN_CUT -> {
               // Freeze into glass, the gold cut rings, then the slabs open.
               long len = Math.round(Trails.fxLength * 1000.0);
               sound(w, x, y, z, SoundEvents.AMETHYST_BLOCK_PLACE, 1.0F, 0.6F);
               later(len * 2 / 10, () -> sound(w, x, y, z, SoundEvents.AMETHYST_BLOCK_RESONATE, 1.0F, 1.4F));
               later(len * 65 / 100, () -> {
                  sound(w, x, y, z, SoundEvents.GLASS_BREAK, 0.7F, 0.7F);
                  sound(w, x, y, z, SoundEvents.AMETHYST_CLUSTER_BREAK, 0.8F, 0.6F);
               });
            }
            case ANVIL -> later(450L, () -> {
               sound(w, x, y, z, SoundEvents.ANVIL_LAND, 1.0F, 0.9F);
               burst(w, ParticleTypes.POOF, x, y + 0.2, z, 16, 0.8, 0.06);
            });
            default -> {
            }
         }

         return;
      }

      switch (k) {
         case EXPLOSION -> {
            spawn(w, ParticleTypes.EXPLOSION_EMITTER, x, y + 1.0, z, 0, 0, 0);
            burst(w, ParticleTypes.EXPLOSION, x, y + height / 2, z, 6, 0.8, 0.0);
            sound(w, x, y, z, SoundEvents.GENERIC_EXPLODE.value(), 0.8F, 1.0F);
         }
         case BLOOD -> {
            burst(w, Game.dust(0x9B0000, 1.6F), x, y + height * 0.6, z, 40, 0.5, 0.15);
            burst(w, Game.dust(0xD10A0A, 1.0F), x, y + height * 0.6, z, 30, 0.35, 0.25);
            sound(w, x, y, z, SoundEvents.GLASS_BREAK, 0.5F, 0.6F);
         }
         case SOULS -> {
            for (int i = 0; i < 14; i++) {
               spawn(w, i % 2 == 0 ? ParticleTypes.SOUL : ParticleTypes.SCULK_SOUL, x + off(0.6), y + RANDOM.nextDouble() * height, z + off(0.6), 0, 0.06 + RANDOM.nextDouble() * 0.05, 0);
            }
            sound(w, x, y, z, SoundEvents.SOUL_ESCAPE.value(), 1.0F, 1.0F);
         }
         case HEARTS -> {
            for (int i = 0; i < 12; i++) {
               double a = i / 12.0 * Math.PI * 2;
               spawn(w, ParticleTypes.HEART, x + Math.cos(a) * 0.8, y + height + 0.3, z + Math.sin(a) * 0.8, 0, 0.05, 0);
            }
            sound(w, x, y, z, SoundEvents.EXPERIENCE_ORB_PICKUP, 0.8F, 1.4F);
         }
         case TOTEM -> {
            burst(w, ParticleTypes.TOTEM_OF_UNDYING, x, y + height * 0.6, z, 60, 0.2, 0.6);
            sound(w, x, y, z, SoundEvents.TOTEM_USE, 0.5F, 1.2F);
         }
         case ENDER -> {
            for (int i = 0; i < 70; i++) {
               spawn(w, ParticleTypes.PORTAL, x + off(0.5), y + RANDOM.nextDouble() * height, z + off(0.5), off(2.0), -RANDOM.nextDouble(), off(2.0));
            }
            sound(w, x, y, z, SoundEvents.ENDERMAN_TELEPORT, 1.0F, 0.8F);
         }
         case CONFETTI -> {
            int[] cols = {0xFF4D6D, 0xFFD60A, 0x3A86FF, 0x8AC926, 0xB5179E, 0xFF9F1C};
            for (int i = 0; i < 70; i++) {
               spawn(w, Game.dust(cols[i % cols.length], 1.2F), x + off(0.3), y + height + 0.2, z + off(0.3), off(0.6), 0.2 + RANDOM.nextDouble() * 0.4, off(0.6));
            }
            sound(w, x, y, z, SoundEvents.FIREWORK_ROCKET_BLAST, 0.8F, 1.3F);
         }
         case FLAMES -> {
            for (int i = 0; i < 40; i++) {
               double a = i / 40.0 * Math.PI * 4;
               double r = 0.3 + i / 40.0 * 0.6;
               spawn(w, i % 3 == 0 ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.FLAME, x + Math.cos(a) * r, y + i / 40.0 * (height + 0.5), z + Math.sin(a) * r, 0, 0.02, 0);
            }
            sound(w, x, y, z, SoundEvents.BLAZE_SHOOT, 0.7F, 0.8F);
         }
         case ANGEL -> {
            for (int i = 0; i < 30; i++) {
               spawn(w, ParticleTypes.END_ROD, x + off(0.4), y + RANDOM.nextDouble() * height, z + off(0.4), 0, 0.15 + RANDOM.nextDouble() * 0.1, 0);
            }
            for (int i = 0; i < 16; i++) {
               double a = i / 16.0 * Math.PI * 2;
               spawn(w, Game.dust(0xFFE27A, 1.0F), x + Math.cos(a) * 0.4, y + height + 0.45, z + Math.sin(a) * 0.4, 0, 0, 0);
            }
            sound(w, x, y, z, SoundEvents.AMETHYST_BLOCK_CHIME, 1.0F, 1.2F);
         }
         case SONIC_BOOM -> {
            spawn(w, ParticleTypes.SONIC_BOOM, x, y + height / 2, z, 0, 0, 0);
            sound(w, x, y, z, SoundEvents.WARDEN_SONIC_BOOM, 0.6F, 1.0F);
         }
         case FROST -> {
            burst(w, ParticleTypes.SNOWFLAKE, x, y + height / 2, z, 50, 0.5, 0.15);
            burst(w, Game.dust(0xBDEFFF, 1.3F), x, y + height / 2, z, 30, 0.5, 0.05);
            sound(w, x, y, z, SoundEvents.SNOW_GOLEM_DEATH, 1.0F, 1.0F);
         }
         case INK -> burst(w, ParticleTypes.SQUID_INK, x, y + height / 2, z, 40, 0.3, 0.2);
         case CHERRY -> {
            for (int i = 0; i < 50; i++) {
               spawn(w, ParticleTypes.CHERRY_LEAVES, x + off(1.2), y + height + RANDOM.nextDouble(), z + off(1.2), 0, 0, 0);
            }
            sound(w, x, y, z, SoundEvents.ALLAY_ITEM_TAKEN, 1.0F, 1.0F);
         }
         case VORTEX -> {
            for (int i = 0; i < 60; i++) {
               double t = i / 60.0;
               double a = t * Math.PI * 6;
               double r = 1.2 * (1 - t);
               spawn(w, Game.dust(colour, 1.0F), x + Math.cos(a) * r, y + t * (height + 1.0), z + Math.sin(a) * r, 0, 0, 0);
               spawn(w, ParticleTypes.REVERSE_PORTAL, x + Math.cos(a + Math.PI) * r, y + t * (height + 1.0), z + Math.sin(a + Math.PI) * r, 0, 0, 0);
            }
            sound(w, x, y, z, SoundEvents.WITHER_SPAWN, 0.3F, 1.6F);
         }
         case NOTES -> {
            for (int i = 0; i < 14; i++) {
               double a = i / 14.0 * Math.PI * 2;
               spawn(w, ParticleTypes.NOTE, x + Math.cos(a) * 0.9, y + height + 0.2 + (i % 3) * 0.2, z + Math.sin(a) * 0.9, i / 14.0, 0, 0);
            }
            sound(w, x, y, z, SoundEvents.NOTE_BLOCK_BELL.value(), 1.0F, 1.0F);
         }
         default -> {
         }
      }
   }

   private static double off(double spread) {
      return (RANDOM.nextDouble() - 0.5) * spread;
   }

   /** A drawn kill effect as Minecraft particles: a ring in your colour on the ground and the effect's own particle rising. */
   private static void particles(ClientLevel w, Effects.KillEffect k, double x, double y, double z, double height, int colour) {
      ParticleOptions own = switch (k) {
         case LIGHT_PILLAR, ASCENSION, STARFALL, RUNE_SEAL -> ParticleTypes.END_ROD;
         case BLACK_HOLE -> ParticleTypes.PORTAL;
         case FLAME_CROWN, METEOR -> ParticleTypes.FLAME;
         case ICE_STATUE, BLIZZARD, ICE_SPIKES -> ParticleTypes.SNOWFLAKE;
         case SHATTER, PIXEL_BURST, OBSIDIAN_CUT -> ParticleTypes.ELECTRIC_SPARK;
         case GIFT, BALLOON -> ParticleTypes.HAPPY_VILLAGER;
         case GRAVESTONE, ASHES, WITHERING -> ParticleTypes.ASH;
         case SOUL -> ParticleTypes.SOUL;
         case GLITCH -> ParticleTypes.ELECTRIC_SPARK;
         case STONE_STATUE, ANVIL, TORNADO, SNAP -> ParticleTypes.POOF;
         case ROCKET -> ParticleTypes.FIREWORK;
         case POPUP -> ParticleTypes.HAPPY_VILLAGER;
         case DRONE, WINGS -> ParticleTypes.END_ROD;
         case VAMPIRE -> ParticleTypes.CRIMSON_SPORE;
         case SHOCKWAVE -> ParticleTypes.POOF;
         case SNOW_CLOUD, ICE_BEAM -> ParticleTypes.SNOWFLAKE;
         case FIRE_RING -> ParticleTypes.FLAME;
         case VOID_BEAM -> ParticleTypes.PORTAL;
         case STARDUST -> ParticleTypes.WAX_ON;
         default -> ParticleTypes.END_ROD;
      };
      ParticleOptions dust = Game.dust(colour & 0xFFFFFF, 1.2F);
      for (int i = 0; i < 28; i++) {
         double a = i / 28.0 * Math.PI * 2;
         spawn(w, dust, x + Math.cos(a) * 0.6, y + 0.1, z + Math.sin(a) * 0.6, Math.cos(a) * 0.12, 0.02, Math.sin(a) * 0.12);
      }

      for (int i = 0; i < 24; i++) {
         double a = i / 24.0 * Math.PI * 4;
         double r = k == Effects.KillEffect.BLACK_HOLE ? 1.0 - i / 24.0 * 0.8 : 0.35;
         spawn(w, own, x + Math.cos(a) * r, y + i / 24.0 * height * 1.2, z + Math.sin(a) * r, 0, 0.04, 0);
      }

      burst(w, dust, x, y + height * 0.6, z, 16, 0.35, 0.05);
   }

   private static void burst(ClientLevel w, ParticleOptions fx, double x, double y, double z, int n, double spread, double speed) {
      for (int i = 0; i < n; i++) {
         spawn(w, fx, x + off(spread), y + off(spread), z + off(spread), off(speed * 2), off(speed * 2) + speed * 0.3, off(speed * 2));
      }
   }

   // Forced like the cosmetics, so the effect shows on Decreased/Minimal particles too.
   private static void spawn(ClientLevel w, ParticleOptions fx, double x, double y, double z, double vx, double vy, double vz) {
      FxParticles.spawn(fx, x, y, z, vx, vy, vz);
   }

   private static void sound(ClientLevel w, double x, double y, double z, SoundEvent s, float vol, float pitch) {
      Game.playSound(w, x, y, z, s, vol, pitch);
   }
}
