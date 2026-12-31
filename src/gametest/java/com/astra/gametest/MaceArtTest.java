package com.astra.gametest;

import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.EntityType;

/**
 * ASTRA_ONLY=macefx2 (or azbmace): a real mace smash on a husk for each of the second set of mace slam effects
 * (styles.MaceArt), checks that the effect started, and takes two screenshots of each (macefx2-id-a / -b).
 */
final class MaceArtTest {
   private static final String[] IDS = {"twinwave", "circle", "firemeteor", "thunder", "cracks", "runes", "blackhole", "crystals", "blades", "windburst", "nova"};

   private MaceArtTest() {
   }

   private static LivingEntity target(Minecraft mc) {
      for (var e : mc.level.entitiesForRendering()) {
         if (e.getType() == EntityType.HUSK && e instanceof LivingEntity h) {
            return h;
         }
      }
      throw new AssertionError("no husk");
   }

   private static int running() {
      try {
         var f = com.astra.styles.MaceEffect.class.getDeclaredField("FX");
         f.setAccessible(true);
         return ((java.util.List<?>)f.get(null)).size();
      } catch (ReflectiveOperationException e) {
         throw new AssertionError(e);
      }
   }

   static void run(ClientGameTestContext context) {
      try (TestSingleplayerContext sp = context.worldBuilder().create()) {
         var server = sp.getServer();
         server.runCommand("time set 14500");
         server.runCommand("weather clear");
         server.runCommand("gamerule advance_time false");
         server.runCommand("gamerule spawn_mobs false");
         server.runCommand("gamerule fall_damage false");
         server.runCommand("kill @e[type=!player]");
         server.runCommand("gamemode survival @a");
         server.runCommand("item replace entity @a hotbar.0 with mace");
         server.runCommand("execute at @a run summon husk ~ ~ ~6 {NoAI:1b,PersistenceRequired:1b,Silent:1b,Health:1000f,attributes:[{id:\"minecraft:max_health\",base:1000}]}");
         context.waitTicks(40);
         context.runOnClient(mc -> {
            mc.player.getInventory().setSelectedSlot(0);
            com.astra.Effects.maceRing = false;
            com.astra.styles.StyleFx.maceColor = 0xFF8A2A;
            com.astra.styles.StyleFx.maceSize = 100;
            mc.options.hideGui = true;
         });
         int failed = 0;
         StringBuilder bad = new StringBuilder();
         for (String id : IDS) {
            context.runOnClient(mc -> com.astra.styles.StyleFx.maceEffect = id);
            server.runCommand("data merge entity @e[type=husk,limit=1] {Health:1000f}");
            final double[] at = new double[3];
            context.runOnClient(mc -> {
               var p = target(mc).position();
               at[0] = p.x;
               at[1] = p.y;
               at[2] = p.z;
               mc.options.setCameraType(CameraType.FIRST_PERSON);
            });
            server.runCommand(String.format(java.util.Locale.ROOT, "tp @a %.2f %.2f %.2f 0 80", at[0], at[1] + 7.5, at[2] - 0.9));
            context.waitTicks(3);
            context.waitFor(mc -> mc.player.getEyePosition().distanceTo(target(mc).position().add(0, 1.4, 0)) < 2.8 && mc.player.fallDistance > 1.6, 80);
            int before = context.computeOnClient(mc -> running());
            context.runOnClient(mc -> mc.gameMode.attack(mc.player, target(mc)));
            context.waitTicks(3);
            context.runOnClient(mc -> {
               mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
               mc.player.setXRot(38.0F);
               mc.player.setYRot(0.0F);
            });
            context.waitTicks(3);
            int after = context.computeOnClient(mc -> running());
            if (after <= before) {
               failed++;
               bad.append(id).append(' ');
            }
            context.takeScreenshot("macefx2-" + id + "-a");
            context.waitTicks(7);
            context.takeScreenshot("macefx2-" + id + "-b");
            context.waitTicks(45);
         }
         context.runOnClient(mc -> {
            mc.options.hideGui = false;
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            com.astra.styles.StyleFx.maceEffect = "off";
         });
         if (failed > 0) {
            throw new AssertionError("mace effect did not start after a real smash: " + bad);
         }
      }
   }
}
