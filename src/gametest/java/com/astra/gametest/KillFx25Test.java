package com.astra.gametest;

import com.astra.CombatTracker;
import com.astra.Effects;
import com.astra.WorldFx;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.CameraType;
import net.minecraft.world.phys.Vec3;

/**
 * ASTRA_ONLY=killfx25: the seven 2.5 kill effects (Sky / Orbital / Void / Ice Beam, Snow Cloud, Stardust,
 * Fire Ring). For each one an armor stand 5 blocks ahead is killed and the effect is played through the
 * real kill path (CombatTracker.externalKill), then frozen at a few moments for screenshots.
 */
final class KillFx25Test {
   private KillFx25Test() {
   }

   static final Effects.KillEffect[] NEW = {
      Effects.KillEffect.SKY_BEAM, Effects.KillEffect.ORBITAL_BEAM, Effects.KillEffect.VOID_BEAM, Effects.KillEffect.ICE_BEAM,
      Effects.KillEffect.SNOW_CLOUD, Effects.KillEffect.STARDUST, Effects.KillEffect.FIRE_RING
   };

   static void run(ClientGameTestContext context) {
      boolean vanilla = context.computeOnClient(client -> Effects.vanillaFx);
      try (var sp = context.worldBuilder().create()) {
         sp.getServer().runCommand("time set noon");
         sp.getServer().runCommand("weather clear");
         sp.getServer().runCommand("gamerule doDaylightCycle false");
         context.waitTicks(40);
         context.runOnClient(client -> {
            client.options.setCameraType(CameraType.FIRST_PERSON);
            client.player.setYRot(0.0F);
            client.player.setXRot(8.0F);
            client.options.hideGui = true;
            Effects.vanillaFx = false;
         });
         context.waitTicks(10);
         int n = 0;
         for (Effects.KillEffect k : NEW) {
            int idx = n++;
            sp.getServer().runCommand("execute at @p run summon armor_stand ~ ~ ~5 {Tags:[\"kfx\"],ShowArms:1b,Rotation:[180f,0f]}");
            context.waitTicks(10);
            sp.getServer().runCommand("kill @e[tag=kfx]");
            context.runOnClient(client -> {
               Effects.killEffect = k;
               Vec3 at = new Vec3(client.player.getX(), Math.floor(client.player.getY() + 0.01), client.player.getZ() + 5.0);
               CombatTracker.externalKill("KillFx" + idx, at, 1.8F);
            });
            context.waitTicks(2);
            boolean running = context.computeOnClient(client -> WorldFx.activeForTest(k.render));
            if (!running) {
               throw new AssertionError("Kill effect did not start: " + k.name());
            }

            for (float frac : new float[]{0.1F, 0.3F, 0.55F, 0.8F}) {
               context.runOnClient(client -> WorldFx.testSeconds = k.seconds * com.astra.Trails.fxLength * frac);
               context.waitTicks(2);
               context.takeScreenshot("killfx25-" + k.render + "-" + Math.round(frac * 100));
            }

            context.runOnClient(client -> {
               WorldFx.testSeconds = -1.0;
               WorldFx.clear();
            });
            context.waitTicks(5);
         }

         context.runOnClient(client -> {
            Effects.killEffect = Effects.KillEffect.OFF;
            Effects.vanillaFx = vanilla;
            client.options.hideGui = false;
         });
      }
   }
}
