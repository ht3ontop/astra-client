package com.astra.gametest;

import com.astra.Emotes;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;

/** Astra 1.46: six new prop emotes, props for Pray / Zen Float / Headbang, no Item Shop rotation. */
final class Package146Test {
   private Package146Test() {
   }

   private static void check(boolean ok, String what) {
      if (!ok) {
         throw new AssertionError(what);
      }
   }

   static void run(ClientGameTestContext context, TestSingleplayerContext sp) {
      // no Item Shop: everything can be bought at any time
      context.runOnClient(client -> {
         check(com.astra.Shop.inShop("emote", "kart") && com.astra.Shop.inShop("cape", "anything"), "still locked by the Item Shop");
         // the remade dances come from files and replace the old ones (one of each in the list)
         check(Emotes.ALL.stream().filter(e -> e.id().equals("floss")).count() == 1 && com.astra.EmoteFiles.get("floss") != null, "floss not remade");
         check(Emotes.byId("griddy") != null && com.astra.EmoteFiles.get("griddy") != null, "griddy missing");
      });

      // a clear spot, away from the fake players of earlier tests
      String me = context.computeOnClient(client -> client.player.getGameProfile().name());
      sp.getServer().runCommand("tp " + me + " 60 -60 60 0 0");
      context.waitTicks(20);
      context.runOnClient(client -> client.options.hideGui = true);
      String[][] shots = {
         {"kart", "1", "20"}, {"plushy", "1", "30"}, {"animedash", "0", "12"}, {"chair", "1", "30"}, {"levitate", "0", "50"}, {"sakura", "2", "40"},
         {"pray", "1", "30"}, {"zen", "1", "40"}, {"headbang", "1", "20"},
         {"floss", "0", "14"}, {"takethel", "0", "10"}, {"griddy", "0", "16"}
      };
      context.runOnClient(client -> {
         client.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
         client.player.setXRot(18.0F);
      });
      for (String[] shot : shots) {
         String id = shot[0];
         int props = Integer.parseInt(shot[1]);
         context.runOnClient(client -> {
            check(Emotes.byId(id) != null, "emote missing: " + id);
            Emotes.play(Emotes.byId(id));
         });
         context.waitTicks(Integer.parseInt(shot[2]));
         int n = context.computeOnClient(client -> com.astra.geo.EmoteProps.countForTest());
         check(n == props, id + ": " + n + " props instead of " + props);
         context.takeScreenshot("astra-146-emote-" + id);
         context.runOnClient(client -> Emotes.stop());
         context.waitTicks(10);
      }

      context.runOnClient(client -> {
         client.options.hideGui = false;
         client.options.setCameraType(CameraType.FIRST_PERSON);
         client.player.setXRot(0.0F);
         // the emote page (cards with the moving previews)
         com.astra.gui.AstraScreen menu = new com.astra.gui.AstraScreen(null);
         client.setScreen(menu);
         menu.openGroup(com.astra.Group.EMOTES);
      });
      context.waitTicks(10);
      context.takeScreenshot("astra-146-emote-page");
      context.setScreen(() -> null);
      // hover sounds: moving onto another card plays one sound, staying on it doesn't
      context.runOnClient(client -> {
         com.astra.Effects.hoverSound = 1;
         int before = com.astra.gui.HoverSound.playedForTest;
         com.astra.gui.HoverSound.hover("module:A");
         com.astra.gui.HoverSound.endFrame();
         com.astra.gui.HoverSound.hover("module:A");
         com.astra.gui.HoverSound.endFrame();
         check(com.astra.gui.HoverSound.playedForTest == before + 1, "hover sound: " + (com.astra.gui.HoverSound.playedForTest - before));
      });
      System.out.println("[astra-test] package 1.46 ok");
   }
}
