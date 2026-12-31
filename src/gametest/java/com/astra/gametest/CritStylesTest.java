package com.astra.gametest;

import com.astra.CritRise;
import com.astra.PvpFx;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.CameraType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.phys.Vec3;

/**
 * ASTRA_ONLY=critrise: real falling crits on a husk with each new "rise" crit style of the Crit Effects
 * module (Vanilla+, Magic, Flames, Glitter, Cherry, Blood, Snow, Colour), one screenshot per style.
 */
final class CritStylesTest {
   private CritStylesTest() {
   }

   private static Entity husk(net.minecraft.client.Minecraft mc) {
      for (Entity e : mc.level.entitiesForRendering()) {
         if (e.getType() == EntityType.HUSK) {
            return e;
         }
      }
      return null;
   }

   static void run(ClientGameTestContext context) {
      try (var sp = context.worldBuilder().create()) {
         sp.getServer().runCommand("time set noon");
         sp.getServer().runCommand("weather clear");
         sp.getServer().runCommand("gamerule doDaylightCycle false");
         sp.getServer().runCommand("gamemode survival @a");
         sp.getServer().runCommand("effect give @a resistance infinite 4 true");
         context.waitTicks(40);
         Vec3 base = context.computeOnClient(mc -> new Vec3(Math.floor(mc.player.getX()) + 0.5, Math.floor(mc.player.getY() + 0.01), Math.floor(mc.player.getZ()) + 0.5));
         sp.getServer().runCommand(String.format(java.util.Locale.ROOT,
            "summon husk %.2f %.2f %.2f {NoAI:1b,Silent:1b,PersistenceRequired:1b,Rotation:[180f,0f],Health:1000f,attributes:[{id:\"minecraft:max_health\",base:1000d}]}",
            base.x, base.y, base.z + 2.6));
         context.waitTicks(20);
         context.runOnClient(mc -> {
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            mc.options.hideGui = true;
            PvpFx.load();
            PvpFx.critHideVanilla = false;
            PvpFx.critOnlyMine = true;
            PvpFx.critAmount = 60;
            PvpFx.critColor = 0x7FD8FF;
         });

         int real = 0;
         for (int i = 0; i < CritRise.NAMES.length; i++) {
            int style = CritRise.FIRST + i;
            String name = CritRise.NAMES[i].toLowerCase(java.util.Locale.ROOT).replace("+", "plus");
            context.runOnClient(mc -> PvpFx.critStyle = style);
            int before = context.computeOnClient(mc -> CritRise.spawned);
            sp.getServer().runCommand(String.format(java.util.Locale.ROOT, "tp @p %.2f %.2f %.2f 0 26", base.x, base.y + 3.0, base.z));
            context.waitTicks(2);
            for (int t = 0; t < 40 && !context.computeOnClient(mc -> mc.player.fallDistance > 0.5 && !mc.player.onGround()); t++) {
               context.waitTick();
            }
            context.runOnClient(mc -> {
               Entity h = husk(mc);
               if (h != null) {
                  mc.gameMode.attack(mc.player, h);
                  mc.player.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
               }
            });
            context.waitTicks(5);
            boolean ok = context.computeOnClient(mc -> CritRise.spawned > before);
            if (ok) {
               real++;
            } else {
               // no crit came back from the server: show the style on the husk directly
               context.runOnClient(mc -> {
                  Entity h = husk(mc);
                  if (h != null) {
                     CritRise.spawn(style, h.position(), h.getBbHeight(), PvpFx.critAmount, PvpFx.critColor);
                  }
               });
               context.waitTicks(4);
            }
            System.out.println("[astra-test] critrise " + name + " real crit: " + ok);
            context.takeScreenshot("critrise-" + (i + 1) + "-" + name);
            context.waitTicks(30);
         }

         System.out.println("[astra-test] critrise real crits " + real + "/" + CritRise.NAMES.length);
         context.runOnClient(mc -> {
            PvpFx.critStyle = 0;
            mc.options.hideGui = false;
         });
         sp.getServer().runCommand("kill @e[type=husk]");
         context.waitTicks(5);
      }
   }
}
