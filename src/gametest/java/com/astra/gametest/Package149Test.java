package com.astra.gametest;

import com.astra.Category;
import com.astra.CustomLooks;
import com.astra.Group;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

/** Astra 1.49: no Item Shop left, Auto Reconnect target, rank check on open, Shulker lock, new looks, Add Item. */
final class Package149Test {
   private Package149Test() {
   }

   private static void check(boolean ok, String what) {
      if (!ok) {
         throw new AssertionError(what);
      }
   }

   static void run(ClientGameTestContext context, TestSingleplayerContext sp) {
      // Item Shop: gone, everything can be bought any time
      context.runOnClient(client -> {
         check(com.astra.Shop.inShop("hat", 9196) && com.astra.Shop.inShop("emote", "floss"), "something is still locked");
         check(java.util.Arrays.stream(Group.values()).noneMatch(g -> g.name().equals("ITEM_SHOP")), "Item Shop page still there");
      });

      // Auto Reconnect: connecting to B after playing on A goes back to B, not A
      context.runOnClient(client -> {
         var type = net.minecraft.client.multiplayer.ServerData.Type.OTHER;
         com.astra.Reconnect.connecting(new net.minecraft.client.multiplayer.ServerData("A", "a.example.net", type));
         check("a.example.net".equals(com.astra.Reconnect.targetForTest()), "server A not remembered");
         com.astra.Reconnect.connecting(new net.minecraft.client.multiplayer.ServerData("B", "b.example.net", type));
         check("b.example.net".equals(com.astra.Reconnect.targetForTest()), "reconnect would go to " + com.astra.Reconnect.targetForTest() + " instead of B");
      });

      // Right Shift opens the menu and checks the rank right away
      context.setScreen(() -> null);
      context.waitTicks(5);
      int before = context.computeOnClient(client -> com.astra.Vip.checksForTest);
      context.getInput().pressKey(com.astra.compat.Keys.of(344));
      context.waitTicks(10);
      context.runOnClient(client -> {
         check(client.screen instanceof com.astra.gui.AstraScreen, "Right Shift didn't open the menu");
         check(com.astra.Vip.checksForTest > before, "rank not checked when the menu opened");
      });
      context.setScreen(() -> null);

      // New looks from packs (fonts get no colour styles: they would tint every letter)
      context.runOnClient(client -> {
         for (String id : new String[]{"spears", "wind_charge", "xp_bottle", "tnt_minecart", "rails", "elytra", "font"}) {
            check(Category.byId(id) != null, "look missing: " + id);
         }

         var fonts = com.astra.VariantRegistry.get().get(Category.FONT);
         check(fonts != null && fonts.stream().noneMatch(v -> v instanceof com.astra.Variant.StyleVariant), "fonts got colour styles");
      });
      for (Group g : new Group[]{Group.SPEARS, Group.RAILS, Group.FONTS}) {
         context.runOnClient(client -> {
            com.astra.gui.AstraScreen menu = new com.astra.gui.AstraScreen(null);
            client.setScreen(menu);
            menu.openGroup(g);
         });
         context.waitTicks(8);
         context.takeScreenshot("astra-149-look-" + g.name().toLowerCase());
      }

      // Add Item: pick any item, it joins the Looks list and gets its own page
      context.runOnClient(client -> {
         CustomLooks.resetForTest();
         com.astra.gui.AstraScreen menu = (com.astra.gui.AstraScreen)client.screen;
         menu.openGroup(Group.CUSTOM_LOOK);
      });
      context.waitTicks(8);
      context.takeScreenshot("astra-149-add-item-list");
      context.runOnClient(client -> {
         CustomLooks.add("minecraft:bow");
         CustomLooks.opened = "minecraft:bow";
         ((com.astra.gui.AstraScreen)client.screen).openGroup(Group.FONTS);
         ((com.astra.gui.AstraScreen)client.screen).openGroup(Group.CUSTOM_LOOK);
      });
      context.waitTicks(10);
      context.takeScreenshot("astra-149-add-item-bow");
      context.runOnClient(client -> {
         var looks = CustomLooks.variants("minecraft:bow");
         check(looks.size() > 2, "bow has no looks: " + looks.size());
         var style = looks.stream().filter(v -> v instanceof com.astra.Variant.StyleVariant).findFirst().orElseThrow();
         CustomLooks.select("minecraft:bow", style.id);
         try {
            java.nio.file.Path tmp = java.nio.file.Files.createTempDirectory("astra-look");
            java.lang.reflect.Method w = CustomLooks.class.getDeclaredMethod("writeInto", java.nio.file.Path.class);
            w.setAccessible(true);
            int n = (int)w.invoke(null, tmp);
            check(n >= 1 && java.nio.file.Files.exists(tmp.resolve("item/bow.png")), "bow look not written: " + n);
         } catch (ReflectiveOperationException | java.io.IOException e) {
            throw new AssertionError(e);
         }

         CustomLooks.remove("minecraft:bow");
         CustomLooks.opened = null;
      });
      context.setScreen(() -> null);

      // Shulker Box Tooltip: Ctrl locks it, the item under the mouse shows its tooltip (enchantments too)
      context.runOnClient(client -> {
         var reg = client.level.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT);
         var sword = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND_SWORD);
         sword.enchant(reg.getOrThrow(net.minecraft.world.item.enchantment.Enchantments.SHARPNESS), 5);
         var box = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.PURPLE_SHULKER_BOX);
         box.set(net.minecraft.core.component.DataComponents.CONTAINER, net.minecraft.world.item.component.ItemContainerContents.fromItems(
            java.util.List.of(sword, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.GOLDEN_APPLE, 12))));
         var inv = client.player.getInventory();
         var chest = new net.minecraft.world.SimpleContainer(27);
         chest.setItem(4, box);
         client.setScreen(new net.minecraft.client.gui.screens.inventory.ContainerScreen(
            net.minecraft.world.inventory.ChestMenu.threeRows(0, inv, chest), inv, net.minecraft.network.chat.Component.literal("Chest")));
         com.astra.ShulkerTooltip.testKeys = 2;
         com.astra.ShulkerTooltip.testCtrl = true;
         com.astra.ShulkerTooltip.lockForTest(box, 40, 30);
      });
      context.waitTicks(5);
      context.runOnClient(client -> {
         int[] at = com.astra.ShulkerTooltip.drawnForTest();
         com.astra.ShulkerTooltip.testMouse = new int[]{at[0] + 7 + 6, at[1] + 7 + 6};
      });
      context.waitTicks(5);
      context.runOnClient(client -> {
         var inner = com.astra.ShulkerTooltip.innerForTest();
         check(com.astra.ShulkerTooltip.lockedForTest() && inner.is(net.minecraft.world.item.Items.DIAMOND_SWORD), "no tooltip for the item in the box: " + inner);
         check(net.minecraft.client.gui.screens.Screen.getTooltipFromItem(client, inner).stream().anyMatch(l -> l.getString().contains("Sharpness")), "no enchantments in its tooltip");
      });
      context.takeScreenshot("astra-149-shulker-lock");
      context.runOnClient(client -> {
         com.astra.ShulkerTooltip.testKeys = 0;
         com.astra.ShulkerTooltip.testCtrl = false;
         com.astra.ShulkerTooltip.testMouse = null;
      });
      context.setScreen(() -> null);
      System.out.println("[astra-test] package 1.49 ok");
   }
}
