package com.astra.gametest;

import com.astra.kits.ClientKits;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Astra 1.55: Client Kits as a module (takes over the mod's kits, save / load / codes, creative switch, ender chest). */
final class Package155Test {
   private Package155Test() {
   }

   private static void check(boolean ok, String what) {
      if (!ok) {
         throw new AssertionError(what);
      }
   }

   /** A Client Kits mod config like the real one: kit "hugosmp" with armour, a totem and an arrow with components. */
   private static final String OLD = """
      {"format":2,"categories":{"Kits":{"groups":{
       "General":{"expanded":true,"options":{"Auto Switch To Creative":true}},
       "Inventory Kits":{"expanded":true,"options":{"Kits":{"value":["hugosmp","k1"],"pages":{
        "hugosmp":{"Items":{"slots":{
          "0":{"id":"minecraft:netherite_sword","count":1},
          "1":{"id":"minecraft:tipped_arrow","count":64,"nbt":"{\\n \\"minecraft:potion_contents\\": {\\n potion: \\"minecraft:strong_harming\\"\\n }\\n}"},
          "36":{"id":"minecraft:diamond_boots","count":1},"37":{"id":"minecraft:diamond_leggings","count":1},
          "38":{"id":"minecraft:diamond_chestplate","count":1},"39":{"id":"minecraft:diamond_helmet","count":1},
          "40":{"id":"minecraft:totem_of_undying","count":1}}},"Keybind":{"type":"KEYSYM","value":-1}},
        "k1":{"Items":{"slots":{"5":{"id":"minecraft:end_crystal","count":64}}},"Keybind":{"type":"KEYSYM","value":75}}}}}},
       "Ender Chest Kits":{"expanded":true,"options":{"Liquid Glass Buttons":false,"Kits":{"value":["EnderKit1"],"pages":{
        "EnderKit1":{"Items":{"slots":{"9":{"id":"minecraft:obsidian","count":64},"10":{"id":"minecraft:end_crystal","count":64}}}}}}}}
      }}}}""";

   static void run(ClientGameTestContext context, TestSingleplayerContext sp) {
      String me = context.computeOnClient(client -> client.player.getGameProfile().name());
      Path cfg = FabricLoader.getInstance().getConfigDir();
      // 1) the mod's kits are taken over once
      context.runOnClient(client -> {
         try {
            Files.deleteIfExists(cfg.resolve("astra_client_kits.json"));
            Files.writeString(cfg.resolve("clientkits.json"), OLD);
         } catch (java.io.IOException e) {
            throw new AssertionError(e);
         }

         ClientKits.reloadForTest();
         check(ClientKits.names(ClientKits.Kind.INVENTORY).equals(java.util.List.of("hugosmp", "k1")), "kits not taken over: " + ClientKits.names(ClientKits.Kind.INVENTORY));
         check(ClientKits.names(ClientKits.Kind.ENDER).equals(java.util.List.of("EnderKit1")), "ender kits not taken over");
         check(ClientKits.get(ClientKits.Kind.INVENTORY, "k1").key == 75, "kit key not taken over");
         ItemStack arrow = ClientKits.stackAt(ClientKits.get(ClientKits.Kind.INVENTORY, "hugosmp"), 1);
         check(arrow.is(Items.TIPPED_ARROW) && arrow.getCount() == 64 && arrow.getHoverName().getString().toLowerCase().contains("harming"), "arrow components lost: " + arrow.getHoverName().getString());
      });

      // 2) put the kit on (creative): armour, offhand, hotbar
      sp.getServer().runCommand("gamemode creative " + me);
      context.waitTicks(5);
      context.runOnClient(client -> {
         client.player.getInventory().clearContent();
         check(ClientKits.loadKit("hugosmp") == null, "kit didn't load");
      });
      context.waitTicks(10);
      sp.getServer().runOnServer(server -> {
         var p = server.getPlayerList().getPlayerByName(me);
         check(p.getInventory().getItem(0).is(Items.NETHERITE_SWORD), "server: no sword in slot 1");
         check(p.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD).is(Items.DIAMOND_HELMET), "server: no helmet");
         check(p.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.OFFHAND).is(Items.TOTEM_OF_UNDYING), "server: no totem in the offhand");
      });

      // 3) save what you have, share it as a code and paste it back
      context.runOnClient(client -> {
         client.player.getInventory().setItem(8, new ItemStack(Items.GOLDEN_APPLE, 12));
         check(ClientKits.saveInventory("mine") == null, "save failed");
         check(ClientKits.stackAt(ClientKits.get(ClientKits.Kind.INVENTORY, "mine"), 8).getCount() == 12, "saved kit wrong");
         // The Windows clipboard is shared with the whole PC: another program may hold it for a moment, so try a few times.
         boolean onClipboard = false;
         for (int i = 0; i < 5 && !onClipboard; i++) {
            check(ClientKits.copy(ClientKits.Kind.INVENTORY, "mine") == null, "copy failed");
            onClipboard = client.keyboardHandler.getClipboard().startsWith("clientkits:");
         }
         check(onClipboard, "no code on the clipboard");
         String pasted = ClientKits.paste();
         check(pasted.equals("mine2"), "paste gave " + pasted);
         check(ClientKits.stackAt(ClientKits.get(ClientKits.Kind.INVENTORY, "mine2"), 39).is(Items.DIAMOND_HELMET), "pasted kit wrong");
      });

      // 4) survival: Astra goes into creative for a moment and back
      // cheats on, like a world with "Allow commands" (the kit switch needs /gamemode)
      sp.getServer().runOnServer(server -> {
         server.getPlayerList().setAllowCommandsForAllPlayers(true);
         var p = server.getPlayerList().getPlayerByName(me);
         server.getPlayerList().sendPlayerPermissionLevel(p);
      });
      sp.getServer().runCommand("gamemode survival " + me);
      context.waitTicks(10);
      context.runOnClient(client -> {
         client.player.getInventory().clearContent();
         String err = ClientKits.loadKit("k1");
         check(err == null, "survival load refused: " + err);
      });
      for (int i = 0; i < 120 && context.computeOnClient(client -> ClientKits.busyForTest()); i++) {
         context.waitTicks(1);
      }
      context.waitTicks(10);
      context.runOnClient(client -> {
         check(client.player.getInventory().getItem(5).is(Items.END_CRYSTAL), "k1 not on after the creative switch");
         check(!client.player.getAbilities().instabuild, "not back in survival");
      });

      // 5) ender chest: Load / Save bar, a kit fills it
      sp.getServer().runCommand("gamemode creative " + me);
      context.waitTicks(5);
      sp.getServer().runOnServer(server -> {
         var p = server.getPlayerList().getPlayerByName(me);
         p.getEnderChestInventory().clearContent();
         p.openMenu(new net.minecraft.world.SimpleMenuProvider((id, inv, pl) -> net.minecraft.world.inventory.ChestMenu.threeRows(id, inv, pl.getEnderChestInventory()),
            net.minecraft.network.chat.Component.translatable("container.enderchest")));
      });
      context.waitTicks(10);
      context.runOnClient(client -> check(com.astra.kits.EnderChest.openMenu() != null, "ender chest not seen: " + client.screen));
      context.runOnClient(client -> check(ClientKits.loadEnder("EnderKit1") == null, "ender kit didn't load"));
      context.waitTicks(15);
      context.takeScreenshot("astra-155-ender-chest");
      sp.getServer().runOnServer(server -> {
         var p = server.getPlayerList().getPlayerByName(me);
         check(p.getEnderChestInventory().getItem(0).is(Items.OBSIDIAN) && p.getEnderChestInventory().getItem(1).is(Items.END_CRYSTAL), "ender chest not filled: " + p.getEnderChestInventory().getItem(0));
      });
      context.runOnClient(client -> client.setScreen(null));
      context.waitTicks(5);

      // 6) the page
      context.runOnClient(client -> com.astra.gui.ClientKitsPanel.open("hugosmp"));
      context.waitTicks(10);
      context.takeScreenshot("astra-155-client-kits-page");
      context.runOnClient(client -> {
         client.setScreen(null);
         client.player.getInventory().clearContent();
         try {
            Files.deleteIfExists(cfg.resolve("clientkits.json"));
            Files.deleteIfExists(cfg.resolve("astra_client_kits.json"));
         } catch (java.io.IOException ignored) {
         }

         ClientKits.reloadForTest();
      });
      context.waitTicks(3);
      System.out.println("[astra-test] package 1.55 ok");
   }
}
