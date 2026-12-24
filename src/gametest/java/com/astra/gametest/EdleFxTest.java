package com.astra.gametest;

import com.astra.Effects;
import com.astra.EffectPreview;
import com.astra.SilverMoment;
import com.astra.WorldFx;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.CameraType;
import net.minecraft.world.phys.Vec3;

/**
 * ASTRA_ONLY=edlefx: the three noble effects frozen at several moments: Obsidian Cut (kill effect, on the
 * preview stand-in), Moonfall (mace smash) and Silver Moment (module, first and third person).
 */
final class EdleFxTest {
   private EdleFxTest() {
   }

   static void run(ClientGameTestContext context) {
      try (var sp = context.worldBuilder().create()) {
         sp.getServer().runCommand("time set noon");
         sp.getServer().runCommand("weather clear");
         sp.getServer().runCommand("gamerule doDaylightCycle false");
         context.waitTicks(40);
         context.runOnClient(client -> {
            client.options.setCameraType(CameraType.FIRST_PERSON);
            client.player.setYRot(0.0F);
            client.player.setXRot(12.0F);
            client.options.hideGui = true;
         });
         context.waitTicks(10);

         // --- Obsidian Cut: the preview stand-in dies with it -----------------------------------------
         context.runOnClient(client -> {
            Effects.killEffect = Effects.KillEffect.OBSIDIAN_CUT;
            EffectPreview.start("kill");
         });
         context.waitTicks(17);
         for (double s : new double[]{0.05, 0.2, 0.4, 0.55, 0.75, 0.95, 1.2, 1.5, 1.8}) {
            context.runOnClient(client -> WorldFx.testSeconds = s);
            context.waitTicks(2);
            context.takeScreenshot("edle-obsidian-" + s);
         }

         context.runOnClient(client -> {
            WorldFx.testSeconds = -1.0;
            WorldFx.clear();
            EffectPreview.stop();
         });
         context.waitTicks(10);

         // --- Moonfall: a smash 5 blocks ahead, a zombie next to it for size ---------------------------
         sp.getServer().runCommand("execute at @p run summon zombie ~1.2 ~ ~6 {NoAI:1b,Silent:1b,Rotation:[180f,0f]}");
         context.waitTicks(10);
         context.runOnClient(client -> {
            Effects.maceRing = true;
            Effects.maceStyle = 11;
            client.player.setXRot(18.0F);
            Vec3 at = new Vec3(client.player.getX(), Math.floor(client.player.getY() + 0.01), client.player.getZ() + 5.0);
            WorldFx.add("mace_moonfall", at, 2.0F, Effects.maceColor, 0.0F);
         });
         for (double h : new double[]{0.08, 0.2, 0.35, 0.5, 0.65, 0.8, 1.0, 1.3, 1.7}) {
            context.runOnClient(client -> WorldFx.testSeconds = h * com.astra.Trails.fxLength);
            context.waitTicks(2);
            context.takeScreenshot("edle-moonfall-" + h);
         }

         context.runOnClient(client -> {
            WorldFx.testSeconds = -1.0;
            WorldFx.clear();
         });
         // the mace preview path plays it too
         context.runOnClient(client -> EffectPreview.start("mace"));
         for (int i = 0; i < 6; i++) {
            context.waitTicks(8);
            context.takeScreenshot("edle-moonfall-preview-" + i);
         }
         context.runOnClient(client -> EffectPreview.stop());
         sp.getServer().runCommand("kill @e[type=zombie]");
         context.waitTicks(10);

         // --- Silver Moment: colourful blocks around, a sword in hand -----------------------------------
         sp.getServer().runCommand("execute at @p run fill ~-6 ~ ~4 ~6 ~3 ~4 minecraft:red_wool");
         sp.getServer().runCommand("execute at @p run fill ~-6 ~ ~12 ~6 ~5 ~12 minecraft:lime_wool");
         sp.getServer().runCommand("execute at @p run fill ~-2 ~ ~4 ~2 ~2 ~4 minecraft:air");
         sp.getServer().runCommand("execute at @p run setblock ~3 ~ ~8 minecraft:gold_block");
         sp.getServer().runCommand("execute at @p run setblock ~-3 ~ ~7 minecraft:blue_wool");
         sp.getServer().runCommand("execute at @p run summon zombie ~-1 ~ ~7 {NoAI:1b,Silent:1b}");
         sp.getServer().runCommand("item replace entity @p weapon.mainhand with minecraft:diamond_sword");
         context.waitTicks(20);
         context.runOnClient(client -> {
            client.player.setXRot(8.0F);
            client.options.hideGui = false;
            SilverMoment.start(new Vec3(client.player.getX() + 0.5, Math.floor(client.player.getY()), client.player.getZ() + 6.0));
         });
         for (double s : new double[]{0.0, 0.3, 0.6, 1.0, 2.0, 3.4, 3.8, 4.3}) {
            context.runOnClient(client -> SilverMoment.testSeconds = s);
            context.waitTicks(2);
            context.takeScreenshot("edle-silver-first-" + s);
         }

         context.runOnClient(client -> {
            client.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            SilverMoment.start(new Vec3(client.player.getX() + 0.5, Math.floor(client.player.getY()), client.player.getZ() + 6.0));
         });
         for (double s : new double[]{0.5, 1.2, 2.5}) {
            context.runOnClient(client -> SilverMoment.testSeconds = s);
            context.waitTicks(3);
            context.takeScreenshot("edle-silver-third-" + s);
         }

         context.runOnClient(client -> {
            client.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            SilverMoment.start(new Vec3(client.player.getX() + 0.5, Math.floor(client.player.getY()), client.player.getZ() + 6.0));
            SilverMoment.testSeconds = 2.5;
         });
         context.waitTicks(3);
         context.takeScreenshot("edle-silver-front-2.5");
         context.runOnClient(client -> {
            System.out.println("[astra-test] silver ran = " + SilverMoment.ranForTest());
            SilverMoment.testSeconds = -1.0;
            client.options.setCameraType(CameraType.FIRST_PERSON);
            client.options.hideGui = false;
         });
      }
   }
}
