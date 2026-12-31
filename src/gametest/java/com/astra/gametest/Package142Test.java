package com.astra.gametest;

import com.astra.Effects;
import com.astra.Emotes;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;

/** Astra 1.42: own GeckoLib sidekicks with petting, prop emotes (swing, hammock, campfire, guitar), shield modules. */
final class Package142Test {
   private Package142Test() {
   }

   private static void check(boolean ok, String what) {
      if (!ok) {
         throw new AssertionError(what);
      }
   }

   static void run(ClientGameTestContext context, TestSingleplayerContext sp) {
      // --- Chat Heads: only players in the tab list, never a Mojang lookup by name (429 = can't log in) ---
      context.runOnClient(client -> {
         check(com.astra.MiniMods.onlineProfile("NotOnline_x9") == null, "chat head for a player who isn't online");
         check(com.astra.MiniMods.onlineProfile(client.player.getGameProfile().name()) != null, "no chat head for an online player");
         boolean old = Effects.chatHeads;
         Effects.chatHeads = true;
         var line = com.astra.MiniMods.decorate(net.minecraft.network.chat.Component.literal("NotOnline_x9 was killed by Zombie"), new boolean[1]);
         check(!line.getString().contains("NotOnline_x9 head"), "kill message got a head: " + line.getString());
         Effects.chatHeads = old;
      });

      // --- Own sidekicks (GeckoLib) + petting ---------------------------------------------------------
      context.runOnClient(client -> {
         client.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
         client.player.setXRot(20.0F);
      });
      for (String kind : com.astra.geo.GeoPets.SIDEKICK_KINDS) {
         context.runOnClient(client -> com.astra.Extras.setSidekick(kind));
         context.waitTicks(40);
         context.takeScreenshot("astra-142-sidekick-" + kind);
         int before = context.computeOnClient(client -> com.astra.Sidekicks.patsForTest());
         context.runOnClient(client -> check(com.astra.Sidekicks.patForTest(client.player.getUUID()), "no sidekick to pet: " + kind));
         context.waitTicks(4);
         context.takeScreenshot("astra-142-sidekick-" + kind + "-pat");
         int after = context.computeOnClient(client -> com.astra.Sidekicks.patsForTest());
         check(after == before + 1, "pat didn't count for " + kind + ": " + before + " -> " + after);
      }

      context.runOnClient(client -> com.astra.Extras.setSidekick(""));
      context.waitTicks(5);

      // --- Prop emotes ----------------------------------------------------------------------------------
      // (The "guitar" prop emote is gone, replaced by Air Guitar without props; not in 2.3.3 either.)
      String[][] shots = {{"swing", "1", "20"}, {"hammock", "1", "30"}, {"campfire", "2", "30"}};
      context.runOnClient(client -> {
         client.options.setCameraType(CameraType.THIRD_PERSON_BACK);
         client.player.setXRot(25.0F);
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
         context.takeScreenshot("astra-142-emote-" + id);
         context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
         context.waitTicks(10);
         context.takeScreenshot("astra-142-emote-" + id + "-front");
         context.runOnClient(client -> {
            client.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            Emotes.stop();
         });
         context.waitTicks(10);
         int left = context.computeOnClient(client -> com.astra.geo.EmoteProps.countForTest());
         check(left == 0, id + ": props stay after the emote: " + left);
      }

      // --- Shield Status / Shield Fixes -----------------------------------------------------------------
      sp.getServer().runCommand("item replace entity @a weapon.offhand with minecraft:shield");
      context.runOnClient(client -> {
         Effects.shieldStatus = true;
         Effects.shieldFixes = true;
         client.options.setCameraType(CameraType.FIRST_PERSON);
         client.player.setXRot(10.0F);
      });
      context.waitTicks(10);
      context.takeScreenshot("astra-142-shield-status-first-person");
      context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
      context.waitTicks(5);
      context.takeScreenshot("astra-142-shield-status-front");
      context.runOnClient(client -> {
         Effects.shieldStatus = false;
         Effects.shieldFixes = false;
         client.options.setCameraType(CameraType.FIRST_PERSON);
         client.player.setXRot(0.0F);
      });
      sp.getServer().runCommand("item replace entity @a weapon.offhand with minecraft:air");
      System.out.println("[astra-test] package 1.42 ok");
   }
}
