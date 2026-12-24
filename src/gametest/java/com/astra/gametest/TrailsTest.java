package com.astra.gametest;

import com.astra.Effects;
import com.astra.Trails;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.CameraType;

/** Trails + the effects on its page. ASTRA_ONLY=trails (ribbons) or trailsfx (new kill / mace effects). */
final class TrailsTest {
   private TrailsTest() {
   }

   static boolean run(ClientGameTestContext context) {
      String mode = System.getenv("ASTRA_ONLY");
      if ("trails".equals(mode)) {
         ribbons(context);
      } else if ("trailsfx".equals(mode)) {
         effects(context);
      } else if ("trailsmenu".equals(mode)) {
         menu(context);
      } else {
         return false;
      }

      context.setScreen(() -> new net.minecraft.client.gui.screens.TitleScreen());
      return true;
   }

   private static void ribbons(ClientGameTestContext context) {
      try (var sp = context.worldBuilder().create()) {
         sp.getClientWorld().waitForChunksRender();
         context.runOnClient(client -> {
            Trails.on = true;
            Trails.selfTrail = true;
            Trails.playerTrail = false;
            Trails.minSpeed = 0.0;
            client.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
         });
         int[][] looks = {{4, 0}, {4, 1}, {7, 2}};
         for (int[] l : looks) {
            context.runOnClient(client -> {
               Trails.applyPreset(l[0]);
               Trails.strands = l[1];
            });
            context.getInput().holdKey(o -> o.keyUp);
            context.getInput().holdKey(o -> o.keySprint);
            for (int i = 0; i < 60; i++) {
               context.runOnClient(client -> client.player.setYRot(client.player.getYRot() + 7.0F));
               context.waitTicks(1);
            }

            context.takeScreenshot("trails-" + l[0] + "-strands-" + l[1]);
            context.getInput().releaseKey(o -> o.keyUp);
            context.getInput().releaseKey(o -> o.keySprint);
         }

         context.runOnClient(client -> {
            Trails.on = false;
            client.options.setCameraType(CameraType.FIRST_PERSON);
         });
      }
   }

   private static void menu(ClientGameTestContext context) {
      context.runOnClient(client -> {
         Trails.on = true;
         Trails.selfTrail = true;
         Effects.killEffect = Effects.KillEffect.POPUP;
         Effects.maceRing = true;
         Effects.maceStyle = 6;
      });
      context.setScreen(() -> new com.astra.gui.AstraScreen(null));
      context.waitTicks(3);
      context.runOnClient(client -> ((com.astra.gui.AstraScreen)client.screen).showGroupForTest(com.astra.Group.MOD_TRAILS));
      for (int t = 0; t < 4; t++) {
         int tt = t;
         context.runOnClient(client -> Trails.panelTab = tt);
         context.waitTicks(20);
         context.takeScreenshot("trailsmenu-tab" + t);
      }

      context.runOnClient(client -> Trails.panelTab = 0);
   }

   private static void effects(ClientGameTestContext context) {
      try (var sp = context.worldBuilder().create()) {
         sp.getClientWorld().waitForChunksRender();
         context.runOnClient(client -> {
            client.player.setXRot(8.0F);
            Effects.vanillaFx = false;
            Effects.maceRing = true;
            Effects.maceSize = 100;
         });
         Effects.KillEffect[] kills = {Effects.KillEffect.POPUP, Effects.KillEffect.SNAP, Effects.KillEffect.ROCKET, Effects.KillEffect.TORNADO};
         for (Effects.KillEffect k : kills) {
            context.runOnClient(client -> {
               Effects.killEffect = k;
               Trails.tryKill();
            });
            context.waitTicks(k == Effects.KillEffect.ROCKET ? 14 : 34);
            context.takeScreenshot("trailsfx-kill-" + k.name().toLowerCase());
            context.waitTicks(70);
         }

         for (int style = 5; style <= 10; style++) {
            int st = style;
            context.runOnClient(client -> {
               Effects.maceStyle = st;
               Trails.tryMace();
            });
            context.waitTicks(st == 9 ? 10 : 7);
            context.takeScreenshot("trailsfx-mace-" + Effects.MACE_STYLES[st].toLowerCase());
            context.waitTicks(40);
         }
      }
   }
}
