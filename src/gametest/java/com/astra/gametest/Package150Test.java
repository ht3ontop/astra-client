package com.astra.gametest;

import com.astra.Cosmetics;
import com.astra.Emotes;
import com.astra.Group;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;

/** Astra 1.50: costumes, swim rings, yin-yang wings, cape over backpacks, own takes, DJ emote, bigger preview. */
final class Package150Test {
   private Package150Test() {
   }

   private static void check(boolean ok, String what) {
      if (!ok) {
         throw new AssertionError(what);
      }
   }

   private static void shot(ClientGameTestContext context, String name, int ticks) {
      context.waitTicks(ticks);
      context.takeScreenshot("astra-150-" + name);
   }

   static void run(ClientGameTestContext context, TestSingleplayerContext sp) {
      context.runOnClient(client -> {
         check(Cosmetics.KINDS.contains("waist") && Cosmetics.KINDS.contains("costume"), "new slots missing");
         for (int id : new int[]{9800, 9801, 9850, 9851, 9852, 9853, 9200, 9206, 9754, 9760, 9606, 9611, 9244, 9248}) {
            check(com.astra.geo.GeoCosmetics.has(Cosmetics.byId(id)), "cosmetic missing: " + id);
         }

         for (String k : new String[]{"cape", "wings", "aura", "trail", "hat", "back", "face", "mini", "pet", "waist", "costume"}) {
            Cosmetics.pick(k, 0);
         }
      });
      String me = context.computeOnClient(client -> client.player.getGameProfile().name());
      sp.getServer().runCommand("tp " + me + " 60 -60 60 0 0");
      context.waitTicks(20);
      context.runOnClient(client -> {
         client.options.hideGui = true;
         client.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
         client.player.setXRot(12.0F);
      });

      // costumes: each part on its body part
      for (int id : new int[]{9850, 9851, 9852, 9853}) {
         int before = context.computeOnClient(client -> com.astra.geo.GeoCosmetics.drawnForTest);
         context.runOnClient(client -> Cosmetics.pick("costume", id));
         context.waitTicks(id == 9850 ? 30 : 12);
         int drawn = context.computeOnClient(client -> com.astra.geo.GeoCosmetics.drawnForTest) - before;
         check(drawn >= 6, "costume " + id + " drew " + drawn + " parts");
         context.takeScreenshot("astra-150-costume-" + id);
      }

      context.runOnClient(client -> Cosmetics.pick("costume", 0));
      // swim rings and own hats + glasses
      int[][] pairs = {{9800, 9200, 9754}, {9801, 9205, 9758}, {0, 9206, 9760}, {0, 9151, 9756}};
      for (int[] p : pairs) {
         context.runOnClient(client -> {
            Cosmetics.pick("waist", p[0]);
            Cosmetics.pick("hat", p[1]);
            Cosmetics.pick("face", p[2]);
         });
         shot(context, "front-" + p[0] + "-" + p[1] + "-" + p[2], 12);
      }

      context.runOnClient(client -> {
         Cosmetics.pick("waist", 0);
         Cosmetics.pick("hat", 0);
         Cosmetics.pick("face", 0);
         client.options.setCameraType(CameraType.THIRD_PERSON_BACK);
      });
      // wings and back items; with a cape the cape hangs over the backpack
      context.runOnClient(client -> Cosmetics.pick("wings", 9430));
      shot(context, "wings-yinyang", 15);
      context.runOnClient(client -> Cosmetics.pick("wings", 0));
      for (int back : new int[]{9603, 9609, 9606, 9608, 9611}) {
         context.runOnClient(client -> {
            Cosmetics.pick("back", back);
            Cosmetics.pick("cape", back == 9603 || back == 9609 ? 9018 : 0);
         });
         shot(context, "back-" + back, 15);
      }

      context.runOnClient(client -> {
         var st = new net.minecraft.client.renderer.entity.state.AvatarRenderState();
         Emotes.STATE_OWNER.put(st, client.player.getUUID());
         check(com.astra.geo.GeoCosmetics.capeOffset(st) > 0.2F, "cape doesn't move out over the guitar");
         Cosmetics.pick("back", 0);
         Cosmetics.pick("cape", 0);
         client.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
         client.player.setXRot(30.0F);
      });
      for (int aura : new int[]{9244, 9245, 9247, 9248}) {
         context.runOnClient(client -> Cosmetics.pick("aura", aura));
         shot(context, "aura-" + aura, 15);
      }

      // DJ: the booth stands in front, notes fly
      context.runOnClient(client -> {
         Cosmetics.pick("aura", 0);
         client.player.setXRot(20.0F);
         check(Emotes.byId("dj") != null, "DJ emote missing");
         Emotes.play(Emotes.byId("dj"));
      });
      context.waitTicks(30);
      int props = context.computeOnClient(client -> com.astra.geo.EmoteProps.countForTest());
      check(props == 1, "DJ booth missing: " + props);
      context.takeScreenshot("astra-150-emote-dj");
      context.runOnClient(client -> Emotes.stop());
      context.waitTicks(10);

      // the bigger "You" preview on a cosmetic page, zoomed and turned
      context.runOnClient(client -> {
         client.options.hideGui = false;
         client.options.setCameraType(CameraType.FIRST_PERSON);
         client.player.setXRot(0.0F);
         Cosmetics.pick("waist", 9800);
         com.astra.gui.AstraScreen menu = new com.astra.gui.AstraScreen(null);
         client.setScreen(menu);
         menu.openGroup(Group.COSMETIC_WAIST);
      });
      context.waitTicks(10);
      context.takeScreenshot("astra-150-page-waist");
      context.runOnClient(client -> ((com.astra.gui.AstraScreen)client.screen).previewInputForTest(4, 60));
      context.waitTicks(5);
      context.takeScreenshot("astra-150-preview-zoomed");
      context.runOnClient(client -> ((com.astra.gui.AstraScreen)client.screen).openGroup(Group.COSMETIC_COSTUMES));
      context.waitTicks(15);
      context.takeScreenshot("astra-150-page-costumes");
      context.runOnClient(client -> {
         Cosmetics.pick("waist", 0);
         client.setScreen(null);
      });
      System.out.println("[astra-test] package 1.50 ok");
   }
}
