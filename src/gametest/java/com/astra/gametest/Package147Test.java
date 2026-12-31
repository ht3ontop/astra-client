package com.astra.gametest;

import com.astra.Cosmetics;
import com.astra.Group;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;

/** Astra 1.47: GeckoLib cosmetics (hats, the new Face slot, back items, auras). */
final class Package147Test {
   private Package147Test() {
   }

   private static void check(boolean ok, String what) {
      if (!ok) {
         throw new AssertionError(what);
      }
   }

   static void run(ClientGameTestContext context, TestSingleplayerContext sp) {
      // The 1.47 geo glasses (faces 9750-9753), back items 9603-9605 and hat 9151 were taken out of the catalog
      // (they are in neither the built-in list nor the backend's any more): built-in hats, the Kintsugi Mask as the
      // face and the built-in 3D back items instead; only hats and auras are geo models now.
      int[] hats = {9196, 9203, 9198, 9199};
      int[] faces = {9935, 0, 9935, 0};
      int[] backs = {9913, 9914, 9933};
      int[] auras = {9240, 9241, 9242, 9243};
      context.runOnClient(client -> {
         check(Cosmetics.KINDS.contains("face") && Group.COSMETIC_FACE.cosmeticKind().equals("face"), "no face kind");
         for (int id : backs) {
            check(Cosmetics.byId(id) != null, "back cosmetic missing: " + id);
         }
         for (int[] list : new int[][]{hats, auras}) {
            for (int id : list) {
               Cosmetics.Cosmetic c = Cosmetics.byId(id);
               check(c != null && com.astra.geo.GeoCosmetics.has(c), "geo cosmetic missing: " + id);
            }
         }

         check(Cosmetics.byId(9935).kind().equals("face"), "Kintsugi Mask not a face cosmetic");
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

      // hats with glasses (the Face slot is worn together with a hat)
      for (int i = 0; i < hats.length; i++) {
         int hat = hats[i];
         int face = faces[i];
         int before = context.computeOnClient(client -> com.astra.geo.GeoCosmetics.drawnForTest);
         context.runOnClient(client -> {
            Cosmetics.pick("hat", hat);
            Cosmetics.pick("face", face);
         });
         context.waitTicks(i == 0 ? 40 : 15);
         int after = context.computeOnClient(client -> com.astra.geo.GeoCosmetics.drawnForTest);
         check(after > before, "hat " + hat + " / face " + face + " not drawn");
         context.takeScreenshot("astra-147-hat-" + hat + "-face-" + face);
      }

      // the propeller spins: two pictures a moment apart
      context.runOnClient(client -> {
         Cosmetics.pick("hat", 9196);
         Cosmetics.pick("face", 0);
      });
      context.waitTicks(10);
      context.takeScreenshot("astra-147-propeller-a");
      context.waitTicks(3);
      context.takeScreenshot("astra-147-propeller-b");

      context.runOnClient(client -> {
         Cosmetics.pick("hat", 0);
         client.options.setCameraType(CameraType.THIRD_PERSON_BACK);
      });
      for (int back : backs) {
         context.runOnClient(client -> Cosmetics.pick("back", back));
         context.waitTicks(15);
         context.takeScreenshot("astra-147-back-" + back);
      }

      context.runOnClient(client -> {
         Cosmetics.pick("back", 0);
         client.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
         client.player.setXRot(30.0F);
      });
      for (int aura : auras) {
         context.runOnClient(client -> Cosmetics.pick("aura", aura));
         context.waitTicks(20);
         context.takeScreenshot("astra-147-aura-" + aura);
      }

      context.runOnClient(client -> {
         Cosmetics.pick("aura", 0);
         client.options.hideGui = false;
         client.options.setCameraType(CameraType.FIRST_PERSON);
         client.player.setXRot(0.0F);
      });
      // the menu pages: cards with the stand-ins wearing them
      for (Group g : new Group[]{Group.COSMETIC_HATS, Group.COSMETIC_FACE, Group.COSMETIC_BACK, Group.COSMETIC_AURAS}) {
         context.runOnClient(client -> {
            com.astra.gui.AstraScreen menu = new com.astra.gui.AstraScreen(null);
            client.setScreen(menu);
            menu.openGroup(g);
         });
         context.waitTicks(15);
         context.takeScreenshot("astra-147-page-" + g.name().toLowerCase());
      }

      // Style combos: save the looks, change them, put the combo back on
      context.runOnClient(client -> {
         com.astra.gui.AstraScreen menu = new com.astra.gui.AstraScreen(null);
         client.setScreen(menu);
         menu.openGroup(Group.STYLE_COMBOS);
      });
      context.waitTicks(5);
      context.runOnClient(client -> {
         com.astra.gui.AstraScreen menu = (com.astra.gui.AstraScreen)client.screen;
         com.astra.Profiles.Setup before = menu.comboSetup();
         java.util.Map<com.astra.Toggle, Boolean> tg = new java.util.EnumMap<>(before.toggles());
         tg.put(com.astra.Toggle.LOW_FIRE, true);
         com.astra.StyleCombos.save("Test Combo", new com.astra.Profiles.Setup(before.selections(), tg, before.shieldColor(), 0, before.disabledShieldColor(), 40));
         com.astra.StyleCombos.save("Before Test", before);
         com.astra.StyleCombos.reloadForTest();
         check(com.astra.StyleCombos.names().contains("Test Combo"), "combo not saved to the file");
         int missing = menu.applyCombo(com.astra.StyleCombos.get("Test Combo"));
         check(missing >= 0 && com.astra.AstraConfig.cobwebOpacity() == 40 && com.astra.AstraConfig.get(com.astra.Toggle.LOW_FIRE), "combo not applied: " + missing);
      });
      context.waitTicks(20);
      context.takeScreenshot("astra-147-style-combos");
      context.runOnClient(client -> {
         com.astra.gui.AstraScreen menu = (com.astra.gui.AstraScreen)client.screen;
         check(menu.applyCombo(com.astra.StyleCombos.get("Before Test")) >= 0, "couldn't go back");
         check(com.astra.AstraConfig.cobwebOpacity() != 40 || com.astra.StyleCombos.get("Before Test").cobwebOpacity() == 40, "old looks not back");
         com.astra.StyleCombos.delete("Test Combo");
         com.astra.StyleCombos.delete("Before Test");
      });
      context.waitTicks(20);
      context.setScreen(() -> null);
      System.out.println("[astra-test] package 1.47 ok");
   }
}
