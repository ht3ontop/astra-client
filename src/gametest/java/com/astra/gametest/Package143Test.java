package com.astra.gametest;

import com.astra.Effects;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;

/**
 * Astra 1.43: totem pops as a HUD list, Ping in F5 / tab list, /astra:ping, Always Sprint, diamond armour in
 * the InvSee summary, TNT / Snow styles, the worn-armour preview, profiles that save themselves.
 */
final class Package143Test {
   private Package143Test() {
   }

   private static void check(boolean ok, String what) {
      if (!ok) {
         throw new AssertionError(what);
      }
   }

   static void run(ClientGameTestContext context, TestSingleplayerContext sp) {
      // --- Totem pops: nametag and HUD list are two switches -------------------------------------------
      context.runOnClient(client -> {
         Effects.popCounter = true;
         Effects.popNametag = true;
         Effects.popHud = true;
         com.astra.CombatTracker.popsForTest(client.player.getUUID(), 51);
         com.astra.CombatTracker.popsForTest(java.util.UUID.randomUUID(), 8);
         client.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
         client.player.setXRot(15.0F);
         // Ping module: your ping over your head in F5
         Effects.pingDisplay = true;
         Effects.pingF5 = true;
         Effects.pingTab = true;
      });
      context.waitTicks(5);
      context.takeScreenshot("astra-143-pops-hud-and-ping-f5");
      context.runOnClient(client -> {
         check(com.astra.CombatTracker.allPops().size() == 2, "pops: " + com.astra.CombatTracker.allPops());
         Effects.popHud = false;
         client.options.keyPlayerList.setDown(true);
      });
      context.waitTicks(3);
      context.takeScreenshot("astra-143-ping-tab-list");
      context.runOnClient(client -> {
         client.options.keyPlayerList.setDown(false);
         com.astra.CombatTracker.resetPops();
         Effects.pingDisplay = false;
         client.options.setCameraType(CameraType.FIRST_PERSON);
      });

      // --- /astra:ping ------------------------------------------------------------------------------------
      context.runOnClient(client -> client.player.connection.sendCommand("astra:ping"));
      context.waitTicks(3);
      String chat = context.computeOnClient(client -> {
         var lines = ((com.astra.mixin.ChatComponentAccessor)client.gui.getChat()).astra$allMessages();
         return lines.isEmpty() ? "" : lines.get(0).content().getString();
      });
      check(chat.contains("[Astra]") && (chat.contains("ping") || chat.contains("Ping")), "/astra:ping said: " + chat);
      context.takeScreenshot("astra-143-astra-ping-command");

      // --- Always Sprint ----------------------------------------------------------------------------------
      context.runOnClient(client -> {
         Effects.sprintDisplay = true;
         Effects.sprintDisplayAlways = true;
      });
      context.waitTicks(3);
      context.runOnClient(client -> check(client.options.keySprint.isDown(), "Always Sprint doesn't hold sprint"));
      context.runOnClient(client -> client.options.keyUp.setDown(true));
      context.waitTicks(10);
      context.runOnClient(client -> {
         check(client.player.isSprinting(), "not sprinting with Always Sprint");
         check("Sprinting (Always)".equals(com.astra.SprintDisplay.text(client)), "display: " + com.astra.SprintDisplay.text(client));
      });
      context.takeScreenshot("astra-143-always-sprint");
      context.runOnClient(client -> {
         client.options.keyUp.setDown(false);
         Effects.sprintDisplayAlways = false;
      });
      context.waitTicks(3);
      context.runOnClient(client -> check(!client.options.keySprint.isDown(), "sprint key stays held after Always Sprint is off"));

      // --- Styles: TNT and Snow, worn-armour preview -------------------------------------------------------
      context.runOnClient(client -> {
         check(com.astra.Category.byId("tnt") == com.astra.Category.TNT && com.astra.Category.byId("snow") == com.astra.Category.SNOW, "TNT / Snow styles");
         check(com.astra.Group.TNT.categories().contains(com.astra.Category.TNT), "TNT group");
         var sheet = new com.mojang.blaze3d.platform.NativeImage(64, 32, true);
         sheet.setPixel(10, 10, 0xFF8800FF);
         var front = com.astra.gui.AstraScreen.wornFrontForTest(com.astra.Category.NETHERITE_HELMET, sheet);
         check(front.getWidth() == 8 && front.getHeight() == 8 && front.getPixel(2, 2) == 0xFF8800FF, "helmet front: " + front.getWidth() + "x" + front.getHeight());
         front.close();
      });

      // --- Profiles save themselves -----------------------------------------------------------------------
      context.runOnClient(client -> {
         var s = com.astra.Profiles.get("Clean Crystal PvP");
         com.astra.Profiles.save("Astra Test Autosave", s);
         com.astra.AstraConfig.setActiveConfig("Astra Test Autosave");
         boolean before = Effects.cpsCounter;
         Effects.cpsCounter = !before;
         com.astra.Profiles.autosaveModules();
         var saved = com.astra.Profiles.modules("Astra Test Autosave");
         check(saved != null && saved.get("cps_counter").getAsBoolean() == !before, "autosave didn't keep the change");
         Effects.cpsCounter = before;
         com.astra.Profiles.delete("Astra Test Autosave");
         com.astra.AstraConfig.setActiveConfig(null);
      });

      // --- InvSee summary: diamond armour counts too ------------------------------------------------------
      context.runOnClient(client -> {
         var menu = new net.minecraft.world.inventory.ChestMenu(net.minecraft.world.inventory.MenuType.GENERIC_9x1, 1, client.player.getInventory(), new net.minecraft.world.SimpleContainer(9), 1);
         var boots = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND_BOOTS);
         boots.setDamageValue(boots.getMaxDamage() / 2);
         menu.getSlot(0).set(boots);
         float left = com.astra.InvSee.durabilityForTest(menu, net.minecraft.world.item.Items.DIAMOND_BOOTS);
         check(Math.abs(left - 0.5F) < 0.02F, "diamond boots durability: " + left);
      });
      // --- Tiers (Tier Tagger + Tiers): chat, tab list, someone else's nametag, your own nametag in F5 ---
      context.runOnClient(client -> {
         var server = client.getSingleplayerServer();
         var src = server.createCommandSourceStack().withSuppressedOutput();
         var you = server.getPlayerList().getPlayers().get(0);
         String at = (you.getX() + 1.5) + " " + you.getY() + " " + (you.getZ() + 2.5);
         server.getCommands().performPrefixedCommand(src.withPosition(you.position()), "playerspawn TierSteve at " + at + " in survival");
      });
      context.waitTicks(30);
      context.runOnClient(client -> {
         Effects.tierTagger = true;
         Effects.tierTaggerMode = "vanilla";
         Effects.tierTaggerList = 0;
         Effects.tiers = true;
         Effects.tiersMode = "crystal";
         Effects.tiersDisplay = 1;
         Effects.ownNametag = true;
         var ranked = com.astra.TierLists.parseForTest("{\"rankings\":{\"vanilla\":{\"tier\":1,\"pos\":0},\"crystal\":{\"tier\":2,\"pos\":1}}}");
         java.util.UUID me = client.player.getUUID();
         com.astra.TierLists.MCTIERS.putForTest(me, ranked);
         com.astra.TierLists.PVPTIERS.putForTest(me, ranked);
         var steve = client.getConnection().getPlayerInfo("TierSteve");
         check(steve != null, "TierSteve isn't in the tab list");
         java.util.UUID other = steve.getProfile().id();
         com.astra.TierLists.MCTIERS.putForTest(other, ranked);
         com.astra.TierLists.PVPTIERS.putForTest(other, ranked);
         String name = client.player.getDisplayName().getString();
         check(name.contains("HT1") && name.contains("LT2"), "own name without tiers: " + name);
         // PvPTiers answers 400 to UUIDs with dashes
         check(!com.astra.TierLists.profileUrlForTest(com.astra.TierLists.PVPTIERS, me).substring(30).contains("-"), "PvPTiers URL has dashes");
         client.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
         client.player.setYRot(client.player.getYRot());
      });
      // a chat line from you: the tiers in front of it
      context.runOnClient(client -> client.gui.getChat().addMessage(net.minecraft.network.chat.Component.literal("<" + client.player.getGameProfile().name() + "> gg")));
      context.waitTicks(5);
      String chatLine = context.computeOnClient(client -> ((com.astra.mixin.ChatComponentAccessor)client.gui.getChat()).astra$allMessages().get(0).content().getString());
      check(chatLine.contains("HT1") && chatLine.contains("LT2"), "chat line without tiers: " + chatLine);
      context.takeScreenshot("astra-143-tiers-own-f5-and-chat");
      context.runOnClient(client -> client.options.setCameraType(CameraType.FIRST_PERSON));
      context.runOnClient(client -> {
         var steve = client.level.players().stream().filter(p -> p.getGameProfile().name().equals("TierSteve")).findFirst().orElse(null);
         check(steve != null, "TierSteve not in the world");
         String tag = steve.getDisplayName().getString();
         check(tag.contains("HT1") && tag.contains("LT2"), "other player's name without tiers: " + tag);
         client.player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, steve.getEyePosition());
      });
      context.waitTicks(5);
      context.takeScreenshot("astra-143-tiers-other-nametag");
      context.runOnClient(client -> client.options.keyPlayerList.setDown(true));
      context.waitTicks(3);
      context.takeScreenshot("astra-143-tiers-tab-list");
      context.runOnClient(client -> {
         client.options.keyPlayerList.setDown(false);
         var server = client.getSingleplayerServer();
         server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(), "player TierSteve kill");
         Effects.tierTagger = false;
         Effects.tiers = false;
         Effects.ownNametag = false;
      });
      context.waitTicks(5);
      // --- Slow disks: nothing on the game thread touches files on ticks or clicks ---------------------------
      context.runOnClient(client -> {
         Effects.screenshotPreview = true;
         for (int i = 0; i < 40; i++) {
            com.astra.ScreenshotTool.tick(client);
            check(com.astra.ScreenshotTool.lastTickNanos < 2_000_000L, "screenshot tick took " + com.astra.ScreenshotTool.lastTickNanos / 1000 + " µs");
         }

         long t0 = System.nanoTime();
         for (int i = 0; i < 20; i++) {
            Effects.save();
         }

         long saveNs = System.nanoTime() - t0;
         check(saveNs < 100_000_000L, "20 settings saves on the game thread took " + saveNs / 1_000_000 + " ms");
         Effects.flush();
      });
      sp.getServer().runCommand("item replace entity @a hotbar.4 with minecraft:totem_of_undying");
      context.waitTicks(3);
      context.runOnClient(client -> client.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(client.player)));
      context.waitTicks(5);
      long[] worst = new long[1];
      for (int i = 0; i < 6; i++) {
         context.runOnClient(client -> {
            var menu = client.player.inventoryMenu;
            long t0 = System.nanoTime();
            // slot 40 = hotbar 5 in the player menu: pick the totem up / put it back
            client.gameMode.handleInventoryMouseClick(menu.containerId, 40, 0, net.minecraft.world.inventory.ClickType.PICKUP, client.player);
            worst[0] = Math.max(worst[0], System.nanoTime() - t0);
         });
         context.waitTicks(2);
      }

      context.takeScreenshot("astra-143-totem-clicks");
      context.setScreen(() -> null);
      check(worst[0] < 50_000_000L, "a slot click took " + worst[0] / 1_000_000 + " ms");
      System.out.println("[astra-test] slot click worst " + worst[0] / 1000 + " µs");
      System.out.println("[astra-test] package 1.43 ok");
   }
}
