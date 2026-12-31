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
         // The 1.50 waist / costume slots and their cosmetics (swim rings 98xx, costumes 985x, glasses 975x, backs
         // 960x) were taken out (not in 2.3.3 either): only the geo hats and auras of this package are left.
         for (int id : new int[]{9200, 9206, 9244, 9248}) {
            check(com.astra.geo.GeoCosmetics.has(Cosmetics.byId(id)), "cosmetic missing: " + id);
         }

         for (String k : new String[]{"cape", "wings", "aura", "trail", "hat", "back", "face", "mini", "pet"}) {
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

      // own hats + the face slot
      int[][] pairs = {{9200, 9935}, {9205, 0}, {9206, 9935}};
      for (int[] p : pairs) {
         context.runOnClient(client -> {
            Cosmetics.pick("hat", p[0]);
            Cosmetics.pick("face", p[1]);
         });
         shot(context, "front-" + p[0] + "-" + p[1], 12);
      }

      context.runOnClient(client -> {
         Cosmetics.pick("hat", 0);
         Cosmetics.pick("face", 0);
         client.options.setCameraType(CameraType.THIRD_PERSON_BACK);
      });
      // wings and back items; with a cape the cape hangs over the backpack
      context.runOnClient(client -> Cosmetics.pick("wings", 9430));
      shot(context, "wings-yinyang", 15);
      context.runOnClient(client -> Cosmetics.pick("wings", 0));
      for (int back : new int[]{9913, 9915, 9917}) {
         context.runOnClient(client -> {
            Cosmetics.pick("back", back);
            Cosmetics.pick("cape", back == 9913 ? 9048 : 0);
         });
         shot(context, "back-" + back, 15);
      }

      context.runOnClient(client -> {
         // The guitar (9611, cape_offset) is gone: a stand-in back item with a cape offset, tried on, checks that
         // the render state's owner (AstraRenderState) still finds what you wear.
         com.google.gson.JsonObject d = new com.google.gson.JsonObject();
         d.addProperty("cape_offset", 4);
         Cosmetics.tryOn = new Cosmetics.Cosmetic(99611, "back", "Test guitar", d, 0L);
         var st = new net.minecraft.client.renderer.entity.state.AvatarRenderState();
         com.astra.AstraRenderState.setOwner(st, client.player.getUUID());
         float off = com.astra.geo.GeoCosmetics.capeOffset(st);
         Cosmetics.tryOn = null;
         check(off > 0.2F, "cape doesn't move out over the guitar: " + off);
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
