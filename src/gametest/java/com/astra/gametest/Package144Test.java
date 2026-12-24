package com.astra.gametest;

import com.astra.Effects;
import com.astra.disguise.Disguises;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;
import net.minecraft.network.chat.Component;

/** Astra 1.44: Name & Skin Changer module, the PvPTiers icon style. */
final class Package144Test {
   private Package144Test() {
   }

   private static void check(boolean ok, String what) {
      if (!ok) {
         throw new AssertionError(what);
      }
   }

   static void run(ClientGameTestContext context, TestSingleplayerContext sp) {
      context.runOnClient(client -> {
         var server = client.getSingleplayerServer();
         var src = server.createCommandSourceStack().withSuppressedOutput();
         var you = server.getPlayerList().getPlayers().get(0);
         String at = (you.getX() + 1.5) + " " + you.getY() + " " + (you.getZ() + 2.5);
         server.getCommands().performPrefixedCommand(src.withPosition(you.position()), "playerspawn NameSteve at " + at + " in survival");
      });
      sp.getServer().runCommand("item replace entity NameSteve armor.chest with minecraft:diamond_chestplate");
      context.waitTicks(30);
      context.runOnClient(client -> {
         Effects.nameSkinChanger = true;
         check(Disguises.enabled(), "module off");
         Disguises.Profile p = new Disguises.Profile();
         p.saveName = "Robot test";
         p.name = "&dRobot";
         p.tier = "HT1";
         p.mode = "vanilla";
         p.trimPattern = "minecraft:sentry";
         p.trimMaterial = "minecraft:gold";
         Disguises.profiles().add(p);
         var steve = Disguises.nearestOther(client);
         check(steve != null && steve.getGameProfile().name().equals("NameSteve"), "nearest player: " + (steve == null ? null : steve.getGameProfile().name()));
         Disguises.apply(steve.getUUID(), p);
         String shown = steve.getDisplayName().getString();
         check(shown.contains("Robot") && shown.contains("HT1") && !shown.contains("NameSteve"), "disguised name: " + shown);
         // chat: the real name is swapped (styles kept)
         Component line = Disguises.rewrite(Component.literal("NameSteve was slain by Zombie"));
         check(line.getString().equals("Robot was slain by Zombie"), "chat rewrite: " + line.getString());
         client.player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, steve.getEyePosition());
      });
      context.waitTicks(5);
      context.takeScreenshot("astra-144-name-skin-other");
      // on yourself, seen in F5
      context.runOnClient(client -> {
         Disguises.Profile me = new Disguises.Profile();
         me.name = "&bAstraFan";
         me.tier = "LT2";
         me.mode = "crystal";
         me.colourStyle = 1;
         me.divider = 1;
         Disguises.apply(client.player.getUUID(), me);
         Effects.ownNametag = true;
         client.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
         check(client.player.getDisplayName().getString().contains("AstraFan"), "own disguise: " + client.player.getDisplayName().getString());
      });
      context.waitTicks(5);
      context.takeScreenshot("astra-144-name-skin-self-f5");
      // the editor
      context.runOnClient(client -> client.setScreen(new com.astra.disguise.NameSkinScreen(null)));
      context.waitTicks(5);
      context.takeScreenshot("astra-144-name-skin-editor");
      context.setScreen(() -> null);
      // turning the module off brings everyone back
      context.runOnClient(client -> {
         Effects.nameSkinChanger = false;
         check(!client.player.getDisplayName().getString().contains("AstraFan"), "still disguised with the module off");
         Disguises.clearAll();
         Disguises.profiles().removeIf(x -> x.saveName.equals("Robot test"));
         Effects.ownNametag = false;
         client.options.setCameraType(CameraType.FIRST_PERSON);
      });

      // --- tier icon styles: Classic, MCTiers, Minecraft, PvPTiers ----------------------------------------
      for (int style = 0; style < 4; style++) {
         int s = style;
         context.runOnClient(client -> {
            Effects.tierIconStyle = s;
            var line = Component.literal(com.astra.TierLists.ICON_STYLES[s] + ": ");
            for (var m : com.astra.TierLists.PVPTIERS_MODES) {
               line.append(m.iconText()).append(" ");
            }

            client.gui.getChat().addMessage(line);
         });
      }

      context.waitTicks(3);
      context.takeScreenshot("astra-144-tier-icon-styles");
      context.runOnClient(client -> {
         Effects.tierIconStyle = 2;
         var server = client.getSingleplayerServer();
         server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(), "player NameSteve kill");
      });
      context.waitTicks(5);
      // --- Mouse Tweaks: only for the Owner and Administrators ---------------------------------------------
      context.runOnClient(client -> {
         com.astra.Ranks.ownerOrAdminForTest = false;
         Effects.mouseTweaks = true;
         check(!com.astra.Ranks.mouseTweaks() && !com.astra.mousetweaks.MouseTweaks.on(), "Mouse Tweaks works without a rank");
         com.astra.Vip.enforceRankModules();
         check(Effects.mouseTweaks && !com.astra.mousetweaks.MouseTweaks.on(), "without a rank Mouse Tweaks must be blocked but your switch must stay on");
         com.astra.Ranks.ownerOrAdminForTest = true;
         Effects.mouseTweaks = true;
         check(com.astra.Ranks.mouseTweaks(), "Mouse Tweaks not allowed for owner/admin");
         com.astra.Vip.enforceRankModules();
         check(Effects.mouseTweaks, "Mouse Tweaks switched off for owner/admin");
         com.astra.Ranks.ownerOrAdminForTest = null;
      });
      // --- Sprint module › Always Sprint works without the sprint display too ----------------------------
      context.runOnClient(client -> {
         Effects.sprintDisplay = false;
         Effects.sprintDisplayAlways = true;
      });
      context.waitTicks(3);
      context.runOnClient(client -> check(client.options.keySprint.isDown(), "Always Sprint (Sprint module) doesn't hold sprint"));
      context.runOnClient(client -> Effects.sprintDisplayAlways = false);
      context.waitTicks(3);
      context.runOnClient(client -> check(!client.options.keySprint.isDown(), "sprint key stays held"));
      // --- window icon: one see-through icon per rank -------------------------------------------------------
      context.runOnClient(client -> {
         for (String k : new String[]{"normal", "vip", "premium", "admin", "bughunter", "owner", "media"}) {
            check(com.astra.WindowIcon.class.getResource("/assets/astra/window/" + k + ".png") != null, "window icon missing: " + k);
         }

         String k = com.astra.WindowIcon.kind();
         System.out.println("[astra-test] window icon: " + k);
         com.astra.WindowIcon.apply();
      });
      // --- HUD editor: CPS counter, Keystrokes and Reach can be grabbed -----------------------------------
      context.runOnClient(client -> {
         Effects.cpsCounter = true;
         Effects.keyOverlay = true;
         Effects.reachDisplay = true;
         Effects.reachLive = true;
         client.setScreen(new com.astra.gui.HudEditorScreen(null));
      });
      context.waitTicks(5);
      context.takeScreenshot("astra-1441-hud-editor-cps-keys-reach");
      context.runOnClient(client -> {
         var seen = com.astra.HudLayout.SEEN.keySet();
         check(seen.contains("cps") && seen.contains("keyoverlay") && seen.contains("reach_live"), "not in the HUD editor: " + seen);
         client.setScreen(null);
         Effects.cpsCounter = false;
         Effects.keyOverlay = false;
         Effects.reachDisplay = false;
      });
      // --- InvSee Summary: more than 12 items (scrolls), armour durability of every material ---------------
      String oldItems = context.computeOnClient(client -> Effects.invseeItems);
      context.runOnClient(client -> {
         String[] ids = {"totem_of_undying", "end_crystal", "enchanted_golden_apple", "golden_apple", "obsidian", "respawn_anchor", "glowstone",
            "ender_pearl", "experience_bottle", "cobweb", "arrow", "firework_rocket", "tnt", "splash_potion", "cooked_beef"};
         Effects.invseeItems = String.join(",", java.util.Arrays.stream(ids).map(s -> "minecraft:" + s).toList());
         check(com.astra.InvSee.items().size() == 15 && com.astra.InvSee.MAX_ITEMS > 12, "more than 12 items: " + com.astra.InvSee.items().size());
         Effects.invseeSummary = true;
         Effects.invseeEveryChest = true;
         Effects.invseeArmor = true;
         var box = new net.minecraft.world.SimpleContainer(54);
         for (int i = 0; i < ids.length; i++) {
            box.setItem(i, new net.minecraft.world.item.ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.withDefaultNamespace(ids[i])), 1 + i));
         }

         var helmet = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_HELMET);
         helmet.setDamageValue(helmet.getMaxDamage() / 2);
         var boots = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.LEATHER_BOOTS);
         boots.setDamageValue(boots.getMaxDamage() * 4 / 5);
         var chest = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.NETHERITE_CHESTPLATE);
         box.setItem(45, helmet);
         box.setItem(46, chest);
         box.setItem(47, boots);
         var menu = net.minecraft.world.inventory.ChestMenu.sixRows(5, client.player.getInventory(), box);
         var armour = com.astra.InvSee.armourForTest(menu);
         check(armour.equals(java.util.List.of(net.minecraft.world.item.Items.IRON_HELMET, net.minecraft.world.item.Items.NETHERITE_CHESTPLATE, net.minecraft.world.item.Items.LEATHER_BOOTS)), "armour: " + armour);
         check(Math.abs(com.astra.InvSee.durabilityForTest(menu, net.minecraft.world.item.Items.LEATHER_BOOTS) - 0.2F) < 0.03F, "leather boots durability");
         client.setScreen(new net.minecraft.client.gui.screens.inventory.ContainerScreen(menu, client.player.getInventory(), Component.literal("Steve's inventory")));
      });
      context.waitTicks(5);
      context.takeScreenshot("astra-1442-invsee-armor-on");
      context.runOnClient(client -> Effects.invseeArmor = false);
      context.waitTicks(3);
      context.takeScreenshot("astra-1442-invsee-armor-off");
      context.runOnClient(client -> {
         Effects.invseeArmor = true;
         Effects.invseeEveryChest = false;
         Effects.invseeItems = oldItems;
         client.setScreen(null);
      });
      System.out.println("[astra-test] package 1.44 ok");
   }
}
