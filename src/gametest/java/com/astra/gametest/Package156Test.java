package com.astra.gametest;

import com.astra.Cosmetics;
import com.astra.Effects;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;

/** Astra 1.56: crosshair size in style combos, totem counter under the chat, 30 new GeckoLib cosmetics and square crowns. */
final class Package156Test {
   private Package156Test() {
   }

   private static float swapHeight(net.minecraft.client.Minecraft client) {
      try {
         java.lang.reflect.Field f = net.minecraft.client.renderer.ItemInHandRenderer.class.getDeclaredField("mainHandHeight");
         f.setAccessible(true);
         return f.getFloat(client.gameRenderer.itemInHandRenderer);
      } catch (ReflectiveOperationException e) {
         throw new AssertionError(e);
      }
   }

   private static void check(boolean ok, String what) {
      if (!ok) {
         throw new AssertionError(what);
      }
   }

   static void run(ClientGameTestContext context, TestSingleplayerContext sp) {
      String me = context.computeOnClient(client -> client.player.getGameProfile().name());

      // 00) the totem counter also counts what servers make of other items (death protection / the totem's model)
      context.runOnClient(client -> {
         net.minecraft.world.item.ItemStack plain = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.STICK);
         net.minecraft.world.item.ItemStack model = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.PAPER);
         model.set(net.minecraft.core.component.DataComponents.ITEM_MODEL, net.minecraft.resources.Identifier.withDefaultNamespace("totem_of_undying"));
         net.minecraft.world.item.ItemStack saver = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.GOLD_NUGGET);
         saver.set(net.minecraft.core.component.DataComponents.DEATH_PROTECTION, new net.minecraft.world.item.component.DeathProtection(java.util.List.of()));
         check(com.astra.HudExtras.isTotem(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.TOTEM_OF_UNDYING)), "the real totem is not counted");
         check(com.astra.HudExtras.isTotem(model), "a paper with the totem model is not counted");
         check(com.astra.HudExtras.isTotem(saver), "an item with death protection is not counted");
         check(!com.astra.HudExtras.isTotem(plain), "a plain stick counts as a totem");
      });

      // 0) tier spoofs from the admin panel are laid over the real list, only for the spoofed mode
      context.runOnClient(client -> {
         java.util.UUID id = client.getUser().getProfileId();
         String name = client.getUser().getName();
         com.astra.TierLists.PVPTIERS.putForTest(id, new com.astra.TierLists.Profile(
            java.util.Map.of("sword", new com.astra.TierLists.Ranking(4, 1, null, null, false)), "EU", 12, 9000));
         com.astra.TierSpoofs.setForTest("{\"players\":{\"" + name.toLowerCase() + "\":{\"pvptiers\":{\"overall\":512,\"rankings\":{\"crystal\":{\"tier\":3,\"pos\":0}}}}}}");
         com.astra.TierLists.Profile p = com.astra.TierLists.profile(com.astra.TierLists.PVPTIERS, id);
         check(p != null && p.rankings().containsKey("crystal") && p.rankings().get("crystal").tier() == 3 && p.rankings().get("crystal").pos() == 0, "tier spoof not shown: " + p);
         check(p.rankings().containsKey("sword") && p.rankings().get("sword").tier() == 4, "the real modes must stay: " + p);
         check(p.overall() == 512 && "EU".equals(p.region()), "spoofed rank #512 / real region lost: " + p);
         com.astra.TierSpoofs.setForTest("{\"players\":{}}");
         check(com.astra.TierLists.profile(com.astra.TierLists.PVPTIERS, id).rankings().get("crystal") == null, "spoof still there after it was removed");
      });

      // 0b) No Item Swap Animation: switching items doesn't dip the hand
      sp.getServer().runCommand("item replace entity " + me + " hotbar.0 with diamond_sword");
      sp.getServer().runCommand("item replace entity " + me + " hotbar.1 with golden_apple");
      context.waitTicks(3);
      context.runOnClient(client -> {
         Effects.noSwapAnim = true;
         Effects.noSwapMain = true;
         client.player.getInventory().setSelectedSlot(0);
      });
      context.waitTicks(25);
      context.runOnClient(client -> client.player.getInventory().setSelectedSlot(1));
      context.waitTicks(1);
      float[] heights = new float[2];
      context.runOnClient(client -> heights[0] = swapHeight(client));
      context.waitTicks(2);
      context.runOnClient(client -> {
         heights[1] = swapHeight(client);
         check(heights[0] > 0.99F && heights[1] > 0.99F, "the hand dipped on an item switch with the module on: " + heights[0] + " " + heights[1]);
         Effects.noSwapAnim = false;
         client.player.getInventory().setSelectedSlot(0);
      });
      context.waitTicks(25);
      context.runOnClient(client -> client.player.getInventory().setSelectedSlot(1));
      context.waitTicks(1);
      context.runOnClient(client -> check(swapHeight(client) < 0.99F, "the hand did not dip on a switch with the module off (test not meaningful): " + swapHeight(client)));
      context.runOnClient(client -> client.player.getInventory().setSelectedSlot(0));
      context.waitTicks(25);

      // 1) a combo keeps its crosshair size; an old combo (no size) leaves yours alone
      context.runOnClient(client -> {
         com.astra.gui.AstraScreen menu = new com.astra.gui.AstraScreen(null);
         client.setScreen(menu);
         menu.openGroup(com.astra.Group.STYLE_COMBOS);
      });
      context.waitTicks(5);
      context.runOnClient(client -> {
         com.astra.gui.AstraScreen menu = (com.astra.gui.AstraScreen)client.screen;
         com.astra.Profiles.Setup now = menu.comboSetup();
         com.astra.StyleCombos.save("Size Four", new com.astra.Profiles.Setup(now.selections(), now.toggles(), now.shieldColor(), 4, now.disabledShieldColor(), now.cobwebOpacity()));
         com.astra.StyleCombos.reloadForTest();
         com.astra.AstraConfig.setCrosshairSize(1);
         check(menu.applyCombo(com.astra.StyleCombos.get("Size Four")) >= 0, "combo failed");
         check(com.astra.AstraConfig.crosshairSize() == 4, "combo didn't bring GUI 4 back: " + com.astra.AstraConfig.crosshairSize());
         // a combo from before 1.56: no crosshair_size_set in the file
         try {
            java.nio.file.Path f = net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("astra_style_combos.json");
            com.google.gson.JsonObject root = com.google.gson.JsonParser.parseString(java.nio.file.Files.readString(f)).getAsJsonObject();
            com.google.gson.JsonObject old = root.getAsJsonObject("Size Four").deepCopy();
            old.remove("crosshair_size_set");
            old.remove("crosshair_size");
            old.remove("crosshair_look");
            root.add("Old Combo", old);
            java.nio.file.Files.writeString(f, root.toString());
         } catch (Exception e) {
            throw new AssertionError(e);
         }
         com.astra.StyleCombos.reloadForTest();
         com.astra.AstraConfig.setCrosshairSize(2);
         check(menu.applyCombo(com.astra.StyleCombos.get("Old Combo")) >= 0, "old combo failed");
         check(com.astra.AstraConfig.crosshairSize() == 2, "old combo changed the crosshair size: " + com.astra.AstraConfig.crosshairSize());
         // the drawn crosshair (GUI Tweaks › Crosshair) comes back with a combo, an old combo leaves it alone
         Effects.xhairStyle = 4;
         Effects.xhairColor = 0x12AB34;
         Effects.xhairLength = 9;
         Effects.xhairThickness = 3;
         Effects.xhairGap = 5;
         Effects.xhairOutline = false;
         com.astra.StyleCombos.save("Look Combo", menu.comboSetup());
         com.astra.StyleCombos.reloadForTest();
         Effects.xhairStyle = 1;
         Effects.xhairColor = 0xFFFFFF;
         Effects.xhairLength = 6;
         Effects.xhairThickness = 2;
         Effects.xhairGap = 3;
         Effects.xhairOutline = true;
         check(com.astra.StyleCombos.applyCrosshairLook("Look Combo"), "combo has no crosshair look");
         check(Effects.xhairStyle == 4 && Effects.xhairColor == 0x12AB34 && Effects.xhairLength == 9 && Effects.xhairThickness == 3 && Effects.xhairGap == 5 && !Effects.xhairOutline,
            "combo didn't bring the crosshair settings back: " + Effects.xhairStyle + " " + Effects.xhairColor + " " + Effects.xhairLength + " " + Effects.xhairThickness + " " + Effects.xhairGap + " " + Effects.xhairOutline);
         check(!com.astra.StyleCombos.applyCrosshairLook("Old Combo"), "an old combo changed the crosshair look");
         com.astra.StyleCombos.delete("Look Combo");
         Effects.xhairStyle = 0;
         Effects.xhairColor = 0xFFFFFF;
         Effects.xhairLength = 6;
         Effects.xhairThickness = 2;
         Effects.xhairGap = 3;
         Effects.xhairOutline = true;
         com.astra.StyleCombos.delete("Size Four");
         com.astra.StyleCombos.delete("Old Combo");
         com.astra.AstraConfig.setCrosshairSize(0);
         client.setScreen(null);
      });
      context.waitTicks(10);

      // 2) the totem counter lies under the chat: chat lines go over it
      sp.getServer().runCommand("give " + me + " totem_of_undying 5");
      context.runOnClient(client -> {
         Effects.totemHud = true;
         client.options.hideGui = false;
         client.options.setCameraType(CameraType.FIRST_PERSON);
         for (int i = 0; i < 18; i++) {
            client.gui.getChat().addMessage(net.minecraft.network.chat.Component.literal("A long chat line number " + i + " that runs right across the totem counter on the left side"));
         }
      });
      context.waitTicks(5);
      context.takeScreenshot("astra-156-totems-under-chat");
      context.runOnClient(client -> client.gui.getChat().clearMessages(true));

      // 3) the new cosmetics: all GeckoLib, on the player
      context.runOnClient(client -> {
         for (int id : new int[]{9151, 9165, 9180, 9191, 9204, 9207, 9208, 9209, 9210, 9211, 9185, 9186, 9187, 9189, 9193, 9195, 9170,
            9761, 9762, 9763, 9764, 9765, 9766, 9612, 9613, 9614, 9615, 9616, 9617, 9802, 9803, 9804, 9249, 9250, 9251}) {
            check(com.astra.geo.GeoCosmetics.has(Cosmetics.byId(id)), "not GeckoLib: " + id);
         }

         for (String k : new String[]{"cape", "wings", "aura", "trail", "hat", "back", "face", "mini", "pet", "waist", "costume"}) {
            Cosmetics.pick(k, 0);
         }

         client.options.hideGui = true;
         client.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
         client.player.setXRot(18.0F);
      });
      sp.getServer().runCommand("tp " + me + " 60 -60 60 0 0");
      context.waitTicks(15);
      int[][] fronts = {{9151, 9761}, {9180, 9764}, {9207, 9765}, {9208, 9762}, {9209, 9766}, {9210, 9763}, {9211, 0}, {9185, 0},
         {9186, 0}, {9187, 0}, {9189, 0}, {9193, 0}, {9195, 0}, {9170, 0}, {9165, 0}, {9204, 0}};
      for (int[] f : fronts) {
         context.runOnClient(client -> {
            Cosmetics.pick("hat", f[0]);
            Cosmetics.pick("face", f[1]);
         });
         context.waitTicks(f == fronts[0] ? 25 : 8);
         context.takeScreenshot("astra-156-front-" + f[0] + "-" + f[1]);
      }

      // a crown over a helmet: sits round it, nothing pokes through
      sp.getServer().runCommand("item replace entity " + me + " armor.head with netherite_helmet");
      context.runOnClient(client -> Cosmetics.pick("hat", 9209));
      context.waitTicks(10);
      context.takeScreenshot("astra-156-crown-helmet");
      sp.getServer().runCommand("item replace entity " + me + " armor.head with air");
      context.runOnClient(client -> {
         Cosmetics.pick("hat", 0);
         Cosmetics.pick("face", 0);
         client.options.setCameraType(CameraType.THIRD_PERSON_BACK);
      });
      for (int back : new int[]{9612, 9613, 9614, 9615, 9616, 9617}) {
         context.runOnClient(client -> Cosmetics.pick("back", back));
         context.waitTicks(8);
         context.takeScreenshot("astra-156-back-" + back);
      }

      context.runOnClient(client -> {
         Cosmetics.pick("back", 0);
         client.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
         client.player.setXRot(28.0F);
      });
      for (int[] wa : new int[][]{{9802, 9249}, {9803, 9250}, {9804, 9251}}) {
         context.runOnClient(client -> {
            Cosmetics.pick("waist", wa[0]);
            Cosmetics.pick("aura", wa[1]);
         });
         context.waitTicks(10);
         context.takeScreenshot("astra-156-waist-aura-" + wa[0]);
      }

      // the preview on the hats page
      context.runOnClient(client -> {
         Cosmetics.pick("waist", 0);
         Cosmetics.pick("aura", 0);
         Cosmetics.pick("hat", 9210);
         client.options.hideGui = false;
         client.options.setCameraType(CameraType.FIRST_PERSON);
         client.player.setXRot(0.0F);
         com.astra.gui.AstraScreen menu = new com.astra.gui.AstraScreen(null);
         client.setScreen(menu);
         menu.openGroup(com.astra.Group.COSMETIC_HATS);
      });
      context.waitTicks(15);
      context.takeScreenshot("astra-156-page-hats");
      context.runOnClient(client -> {
         Cosmetics.pick("hat", 0);
         client.setScreen(null);
         client.player.getInventory().clearContent();
      });
      context.waitTicks(3);
      System.out.println("[astra-test] package 1.56 ok");
   }
}
