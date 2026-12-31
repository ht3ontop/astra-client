package com.astra.gametest;

import com.astra.Effects;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Astra 1.40: ranks, Chat Tools, friend cards, old potions, Item Highlighter / Scale, pause menu, sidekicks. */
final class Package140Test {
   private Package140Test() {
   }

   private static void check(boolean ok, String what) {
      if (!ok) {
         throw new AssertionError(what);
      }
   }

   static void run(ClientGameTestContext context, TestSingleplayerContext sp) {
      context.runOnClient(client -> {
         // Rank colours were redone on 2026-12-22 (Owner red, Administrator blue).
         check(com.astra.PlayerRanks.Rank.OWNER.colour == 0xFF5A64 && com.astra.PlayerRanks.Rank.ADMIN.colour == 0x4CC3FF, "rank colours");
         System.out.println("[astra-test] mouse tweaks allowed: " + com.astra.Ranks.mouseTweaks());
      });

      // --- medc -> Astra: old settings move over -------------------------------------------------------
      context.runOnClient(client -> {
         try {
            java.nio.file.Path tmp = java.nio.file.Files.createTempDirectory("astra-migrate");
            java.nio.file.Path cfg = java.nio.file.Files.createDirectories(tmp.resolve("config"));
            java.nio.file.Files.createDirectories(cfg.resolve("medc"));
            java.nio.file.Files.writeString(cfg.resolve("medc_effects.json"), "{\"theme\": \"medc\", \"x\": \"medc:custom/totem\"}");
            java.nio.file.Files.writeString(cfg.resolve("medc").resolve("menu.json"), "{\"theme\":\"medc\"}");
            java.nio.file.Path oldPack = java.nio.file.Files.createDirectories(tmp.resolve("resourcepacks").resolve("medc").resolve("assets").resolve("medc").resolve("models").resolve("item"));
            java.nio.file.Files.writeString(oldPack.resolve("hat_1.json"), "{\"textures\":{\"0\":\"medc:item/hat_1\"}}");
            java.nio.file.Files.writeString(tmp.resolve("options.txt"), "resourcePacks:[\"vanilla\",\"file/medc\"]\nkey_key.medc.menu:key.keyboard.o\n");
            com.astra.Migration.run(cfg, tmp, tmp.resolve("home"));
            com.astra.AtomicIo.flush(); // in the game it runs before Minecraft (writes straight away); here Lag Spike Guard defers them
            String eff = java.nio.file.Files.readString(cfg.resolve("astra_effects.json"));
            String opt = java.nio.file.Files.readString(tmp.resolve("options.txt"));
            check(eff.contains("astra:custom/totem") && eff.contains("\"theme\": \"astra\"")
               && java.nio.file.Files.isRegularFile(cfg.resolve("astra").resolve("menu.json"))
               && java.nio.file.Files.readString(tmp.resolve("resourcepacks/astra/assets/astra/models/item/hat_1.json")).contains("astra:item/hat_1")
               && opt.contains("file/astra") && opt.contains("key_key.astra.menu"), "migration: " + eff + " / " + opt);
            System.out.println("[astra-test] medc -> astra migration ok");
         } catch (java.io.IOException e) {
            throw new RuntimeException(e);
         }
      });

      // --- Chat Tools: time stamp, notifier, stacking, copy menu --------------------------------------
      context.runOnClient(client -> {
         Effects.chatTools = true;
         Effects.chatTime = true;
         Effects.chatStack = true;
         Effects.chatNotify = true;
         String me = client.player.getGameProfile().name();
         client.gui.getChat().addMessage(Component.literal("<Steve> hey " + me + ", ready?"));
         client.gui.getChat().addMessage(Component.literal("Server restarting soon"));
         client.gui.getChat().addMessage(Component.literal("Server restarting soon"));
         var all = ((com.astra.mixin.ChatComponentAccessor)client.gui.getChat()).astra$allMessages();
         String newest = all.get(0).content().getString();
         String ping = all.get(1).content().getString();
         check(newest.matches("^\\[\\d\\d:\\d\\d:\\d\\d\\] Server restarting soon \\(2\\)$"), "chat stack: " + newest);
         check(ping.contains("[!]") && ping.contains("<Steve> hey"), "chat notifier: " + ping);
      });
      context.setScreen(() -> new net.minecraft.client.gui.screens.ChatScreen("", false));
      context.waitTicks(3);
      context.takeScreenshot("astra-140-chat-tools");
      context.setScreen(() -> new com.astra.gui.CopyMenuScreen(new com.astra.ChatToolsX.Stored(Component.literal("Hello §cworld"), System.currentTimeMillis())));
      context.waitTicks(3);
      context.takeScreenshot("astra-140-copy-menu");
      context.setScreen(() -> null);

      // --- Friend online card ---------------------------------------------------------------------------
      context.runOnClient(client -> client.getToastManager().addToast(new com.astra.gui.FriendToast("Notch", "is online now")));
      context.waitTicks(20);
      context.takeScreenshot("astra-140-friend-toast");

      // --- Item Highlighter + old potions in the inventory -----------------------------------------------
      context.runOnClient(client -> {
         Effects.itemHighlight = true;
         Effects.itemHighlightCommon = false;
         com.astra.OldPotions.set(true);
      });
      sp.getServer().runCommand("give @a minecraft:enchanted_golden_apple 3");
      sp.getServer().runCommand("give @a minecraft:totem_of_undying");
      sp.getServer().runCommand("give @a minecraft:potion[potion_contents={potion:\"minecraft:strong_healing\"}]");
      sp.getServer().runCommand("give @a minecraft:splash_potion[potion_contents={potion:\"minecraft:swiftness\"}]");
      sp.getServer().runCommand("give @a minecraft:potion[potion_contents={potion:\"minecraft:fire_resistance\"}]");
      sp.getServer().runCommand("give @a minecraft:netherite_sword[enchantments={sharpness:5}]");
      context.waitTicks(120);
      context.setScreen(() -> new net.minecraft.client.gui.screens.inventory.InventoryScreen(net.minecraft.client.Minecraft.getInstance().player));
      context.waitTicks(5);
      context.takeScreenshot("astra-140-inventory-highlight-potions");
      context.setScreen(() -> null);
      context.runOnClient(client -> check(com.astra.ItemHighlighter.on(), "highlighter on"));

      // --- Item Scale ----------------------------------------------------------------------------------
      context.runOnClient(client -> {
         Effects.itemScale = true;
         Effects.itemScaleGlobal = 1.0F;
         com.astra.ItemScale.set(Items.TOTEM_OF_UNDYING, 3.0F);
         client.player.setXRot(35.0F);
         client.options.setCameraType(CameraType.FIRST_PERSON);
      });
      sp.getServer().runCommand("execute as @a at @s run summon item ^1 ^ ^3 {Item:{id:\"minecraft:totem_of_undying\",count:1},PickupDelay:32767}");
      sp.getServer().runCommand("execute as @a at @s run summon item ^-1 ^ ^3 {Item:{id:\"minecraft:ender_pearl\",count:1},PickupDelay:32767}");
      context.waitTicks(20);
      context.takeScreenshot("astra-140-item-scale-world");
      context.setScreen(() -> new com.astra.gui.ItemScaleScreen(null));
      context.waitTicks(3);
      context.takeScreenshot("astra-140-item-scale-list");
      context.setScreen(() -> null);
      context.runOnClient(client -> client.player.setXRot(0.0F));

      // --- Pause menu like the picture ------------------------------------------------------------------
      context.setScreen(() -> new net.minecraft.client.gui.screens.PauseScreen(true));
      context.waitTicks(5);
      context.takeScreenshot("astra-140-pause-menu");
      context.setScreen(() -> null);

      // --- Sidekick with a name -------------------------------------------------------------------------
      context.runOnClient(client -> {
         com.astra.Extras.setSidekick("copper_golem");
         com.astra.Extras.setSidekickName("Bolt");
         client.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
      });
      context.waitTicks(40);
      context.takeScreenshot("astra-140-sidekick-named");
      context.runOnClient(client -> {
         String name = com.astra.Sidekicks.nameForTest(client.player.getUUID());
         check("Bolt".equals(name), "sidekick name: " + name);
         com.astra.Extras.setSidekick("ghastling");
      });
      context.waitTicks(30);
      context.takeScreenshot("astra-140-sidekick-ghastling");
      context.runOnClient(client -> {
         com.astra.Extras.setSidekick("");
         com.astra.Extras.setSidekickName("");
         com.astra.OldPotions.set(false);
         Effects.itemScale = false;
         Effects.itemHighlight = false;
         client.options.setCameraType(CameraType.FIRST_PERSON);
      });
      context.waitTicks(40);
      // Old Potions: the pre-1.19.4 colours; the wheel has 10 pages.
      context.runOnClient(client -> {
         com.astra.Effects.oldPotionColours = true;
         int speed = net.minecraft.world.effect.MobEffects.SPEED.value().getColor();
         com.astra.Effects.oldPotionColours = false;
         int now = net.minecraft.world.effect.MobEffects.SPEED.value().getColor();
         check(speed == 0x7CAFC6 && now != 0x7CAFC6, "old potion colour: " + Integer.toHexString(speed) + " / " + Integer.toHexString(now));
         check(com.astra.Emotes.PAGES == 10 && com.astra.Emotes.pages() >= 10, "emote pages");
         System.out.println("[astra-test] old potions + 10 emote pages ok");
      });
      System.out.println("[astra-test] package 1.40 ok");
   }
}
