package com.astra.gametest;

import com.astra.Cosmetics;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;

/** Astra 1.51: Yin-Yang Wings drawn like the other wings (one picture per side), square swim rings. */
final class Package151Test {
   private Package151Test() {
   }

   private static void check(boolean ok, String what) {
      if (!ok) {
         throw new AssertionError(what);
      }
   }

   static void run(ClientGameTestContext context, TestSingleplayerContext sp) {
      context.runOnClient(client -> {
         Cosmetics.Cosmetic w = Cosmetics.byId(9430);
         check(w != null && !com.astra.geo.GeoCosmetics.has(w) && w.data().get("split").getAsBoolean() && Cosmetics.hasImage(w), "yin-yang wings not real wings");
         for (String k : new String[]{"cape", "wings", "aura", "trail", "hat", "back", "face", "mini", "pet", "waist", "costume"}) {
            Cosmetics.pick(k, 0);
         }
      });
      String me = context.computeOnClient(client -> client.player.getGameProfile().name());
      sp.getServer().runCommand("tp " + me + " 60 -60 60 0 0");
      context.waitTicks(20);
      context.runOnClient(client -> {
         client.options.hideGui = true;
         client.options.setCameraType(CameraType.THIRD_PERSON_BACK);
         client.player.setXRot(10.0F);
         Cosmetics.pick("wings", 9430);
      });
      context.waitTicks(40);
      context.takeScreenshot("astra-151-wings-back");
      context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
      context.waitTicks(10);
      context.takeScreenshot("astra-151-wings-front");
      for (int ring : new int[]{9800, 9801}) {
         context.runOnClient(client -> {
            Cosmetics.pick("wings", 0);
            Cosmetics.pick("waist", ring);
            client.player.setXRot(25.0F);
         });
         context.waitTicks(12);
         context.takeScreenshot("astra-151-ring-" + ring);
      }

      context.runOnClient(client -> {
         Cosmetics.pick("waist", 0);
         client.options.hideGui = false;
         client.options.setCameraType(CameraType.FIRST_PERSON);
         client.player.setXRot(0.0F);
      });
      System.out.println("[astra-test] package 1.51 ok");
   }
}
