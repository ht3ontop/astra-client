package com.astra.studio.fun;

import java.util.List;
import java.util.Random;
import com.astra.studio.access.AccessControl;
import com.astra.studio.config.ModConfig;
import com.astra.studio.online.DiscordLink;
import com.astra.studio.view.GroundFx;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

public final class WalkTrail {
   public static final List<String> KINDS = List.of("", "blossom", "sparks", "snow", "steps", "gold", "stars");
   private static final Random RANDOM = new Random();

   public static boolean locked(String kind) {
      return ("gold".equals(kind) || "stars".equals(kind)) && !DiscordLink.has(32);
   }

   public static void tick(Minecraft mc) {
      String kind = ModConfig.get().walkTrail;
      if (kind != null && !kind.isEmpty() && !locked(kind) && AccessControl.isAllowed()) {
         LocalPlayer p = mc.player;
         if (p != null
            && mc.level != null
            && !mc.isPaused()
            && p.onGround()
            && !p.isSpectator()
            && !p.isInvisible()
            && !p.isPassenger()
            && !p.isInWater()) {
            double dx = p.getX() - p.xo;
            double dz = p.getZ() - p.zo;
            double speed = Math.sqrt(dx * dx + dz * dz);
            if (!(speed < 0.03) && !(speed > 3.0)) {
               if ("steps".equals(kind)) {
                  GroundFx.walk(p, dx, dz, speed);
               } else if (!"gold".equals(kind) && !"stars".equals(kind)) {
                  ParticleOptions type = switch (kind) {
                     case "blossom" -> ParticleTypes.CHERRY_LEAVES;
                     case "sparks" -> ParticleTypes.ELECTRIC_SPARK;
                     case "snow" -> ParticleTypes.SNOWFLAKE;
                     default -> null;
                  };
                  if (type != null) {
                     int n = speed > 0.2 ? 2 : 1;

                     for (int i = 0; i < n; i++) {
                        double back = 0.5 + RANDOM.nextDouble();
                        double x = p.getX() - dx * back + (RANDOM.nextDouble() - 0.5) * 0.4;
                        double z = p.getZ() - dz * back + (RANDOM.nextDouble() - 0.5) * 0.4;
                        double y = p.getY() + ("blossom".equals(kind) ? 0.35 : 0.08) + RANDOM.nextDouble() * 0.12;
                        double vy = "sparks".equals(kind) ? 0.04 + RANDOM.nextDouble() * 0.04 : 0.0;
                        mc.level.addParticle(type, x, y, z, (RANDOM.nextDouble() - 0.5) * 0.02, vy, (RANDOM.nextDouble() - 0.5) * 0.02);
                     }
                  }
               } else {
                  boolean gold = "gold".equals(kind);

                  for (int i = 0; i < (gold ? 4 : 2); i++) {
                     double back = 0.3 + RANDOM.nextDouble() * 1.4;
                     double x = p.getX() - dx * back + (RANDOM.nextDouble() - 0.5) * 0.55;
                     double z = p.getZ() - dz * back + (RANDOM.nextDouble() - 0.5) * 0.55;
                     double y = p.getY() + 0.06 + RANDOM.nextDouble() * (gold ? 0.3 : 0.5);
                     if (gold) {
                        mc.level
                           .addParticle(new DustParticleOptions(RANDOM.nextInt(3) == 0 ? 16773296 : 16758816, 0.7F + RANDOM.nextFloat() * 0.5F), x, y, z, 0.0, 0.02, 0.0);
                     } else {
                        mc.level
                           .addParticle(
                              RANDOM.nextInt(3) == 0 ? ParticleTypes.FIREWORK : ParticleTypes.END_ROD,
                              x,
                              y,
                              z,
                              (RANDOM.nextDouble() - 0.5) * 0.02,
                              0.01 + RANDOM.nextDouble() * 0.03,
                              (RANDOM.nextDouble() - 0.5) * 0.02
                           );
                     }
                  }

                  if (gold && RANDOM.nextInt(3) == 0) {
                     mc.level.addParticle(ParticleTypes.WAX_ON, p.getX() - dx, p.getY() + 0.2, p.getZ() - dz, 0.0, 1.5, 0.0);
                  }
               }
            }
         }
      }
   }

   private WalkTrail() {
   }
}
