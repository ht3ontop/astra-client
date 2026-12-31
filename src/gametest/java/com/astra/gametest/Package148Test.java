package com.astra.gametest;

import com.astra.Cosmetics;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;

/** Astra 1.48: the older 3D hats, bandanas and back items remade with GeckoLib. */
final class Package148Test {
   private Package148Test() {
   }

   private static void check(boolean ok, String what) {
      if (!ok) {
         throw new AssertionError(what);
      }
   }

   static void run(ClientGameTestContext context, TestSingleplayerContext sp) {
      // The remade 1.48 hats (9151-9195, bandanas 9170-9179) and backs 9600-9602 were taken out of the catalog:
      // every built-in geo hat and the built-in 3D back items instead.
      int[] hats = {9196, 9198, 9199, 9200, 9203, 9204, 9205, 9206, 9207, 9208, 9209, 9210, 9211, 9219, 9220, 9221};
      int[] backs = {9915, 9916, 9917};
      context.runOnClient(client -> {
         for (Cosmetics.Cosmetic c : Cosmetics.all()) {
            check(c.id() >= 9900 || !c.data().has("model3d"), "still an old drawn model: " + c.id());
         }

         for (int id : hats) {
            check(com.astra.geo.GeoCosmetics.has(Cosmetics.byId(id)), "hat not a geo model: " + id);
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
         client.player.setXRot(10.0F);
      });
      for (int i = 0; i < hats.length; i++) {
         int hat = hats[i];
         int before = context.computeOnClient(client -> com.astra.geo.GeoCosmetics.drawnForTest);
         context.runOnClient(client -> Cosmetics.pick("hat", hat));
         context.waitTicks(i == 0 ? 30 : 10);
         check(context.computeOnClient(client -> com.astra.geo.GeoCosmetics.drawnForTest) > before, "hat not drawn: " + hat);
         context.takeScreenshot("astra-148-hat-" + hat);
      }

      context.runOnClient(client -> {
         Cosmetics.pick("hat", 0);
         client.options.setCameraType(CameraType.THIRD_PERSON_BACK);
      });
      for (int back : backs) {
         context.runOnClient(client -> Cosmetics.pick("back", back));
         context.waitTicks(12);
         context.takeScreenshot("astra-148-back-" + back);
      }

      context.runOnClient(client -> {
         Cosmetics.pick("back", 0);
         client.options.hideGui = false;
         client.options.setCameraType(CameraType.FIRST_PERSON);
         client.player.setXRot(0.0F);
      });
      System.out.println("[astra-test] package 1.48 ok");
   }
}
