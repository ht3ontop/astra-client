package com.astra.gametest;

import com.astra.Effects;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.CameraType;

/** Renders looks. ASTRA_ONLY=renders (players, yourself in F5), rendershand (first-person hand), rendersmenu (page + live preview). */
final class RendersTest {
   private RendersTest() {
   }

   static boolean run(ClientGameTestContext context) {
      String mode = System.getenv("ASTRA_ONLY");
      if ("renders".equals(mode)) {
         players(context);
      } else if ("rendersarmor".equals(mode)) {
         armor(context);
      } else if ("armorhud".equals(mode)) {
         armorHud(context);
      } else if ("rendershand".equals(mode)) {
         hands(context);
      } else if ("rendersmenu".equals(mode)) {
         menu(context);
      } else {
         return false;
      }

      context.setScreen(() -> new net.minecraft.client.gui.screens.TitleScreen());
      return true;
   }

   private static void players(ClientGameTestContext context) {
      try (var sp = context.worldBuilder().create()) {
         sp.getClientWorld().waitForChunksRender();
         context.runOnClient(client -> {
            Effects.glowPlayers = true;
            Effects.glowSelf = true;
            Effects.glowSeeThrough = false;
            Effects.glowColor = 0xFF5AB4;
            Effects.glowColor2 = 0x55D6FF;
            client.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
         });
         for (int style = 0; style < com.astra.Looks.PLAYER_STYLES.length; style++) {
            int st = style;
            context.runOnClient(client -> Effects.glowStyle = st);
            context.waitTicks(8);
            context.takeScreenshot("renders-style" + st);
         }

         context.runOnClient(client -> {
            Effects.glowStyle = 6;
            Effects.glowSeeThrough = true;
         });
         context.waitTicks(6);
         context.takeScreenshot("renders-wire-xray");
         context.runOnClient(client -> {
            Effects.glowPlayers = false;
            Effects.glowSelf = false;
            client.options.setCameraType(CameraType.FIRST_PERSON);
         });
      }
   }

   /** Players in full armour: the look must hug the armour evenly (no part of the legs showing through). */
   private static void armor(ClientGameTestContext context) {
      try (var sp = context.worldBuilder().create()) {
         sp.getClientWorld().waitForChunksRender();
         context.runOnClient(client -> {
            Effects.glowPlayers = true;
            Effects.glowSelf = true;
            Effects.glowSeeThrough = false;
            Effects.glowColor = 0xFF5AB4;
            Effects.glowColor2 = 0x55D6FF;
            Effects.glowThickness = 3;
            var p = client.player;
            p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.NETHERITE_HELMET));
            p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.NETHERITE_CHESTPLATE));
            p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.LEGS, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.NETHERITE_LEGGINGS));
            p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.FEET, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.NETHERITE_BOOTS));
            client.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
         });
         for (int style : new int[]{2, 3, 5, 6}) {
            context.runOnClient(client -> Effects.glowStyle = style);
            context.waitTicks(8);
            context.takeScreenshot("renders-armor-style" + style);
         }

         context.runOnClient(client -> {
            Effects.glowPlayers = false;
            Effects.glowSelf = false;
            client.options.setCameraType(CameraType.FIRST_PERSON);
         });
      }
   }

   /** The Armor HUD (hotbar style) must stay put and single when the inventory is open. */
   private static void armorHud(ClientGameTestContext context) {
      try (var sp = context.worldBuilder().create()) {
         sp.getClientWorld().waitForChunksRender();
         context.runOnClient(client -> {
            Effects.armorHud = true;
            Effects.armorHudMode = 5;
            Effects.armorHudScale = 1.0;
            var p = client.player;
            p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.NETHERITE_HELMET));
            p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.NETHERITE_CHESTPLATE));
            p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.LEGS, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.NETHERITE_LEGGINGS));
            p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.FEET, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.NETHERITE_BOOTS));
         });
         context.waitTicks(6);
         context.takeScreenshot("armorhud-world");
         context.runOnClient(client -> client.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(client.player)));
         for (int i = 0; i < 4; i++) {
            context.waitTicks(3);
            context.takeScreenshot("armorhud-inv" + i);
         }

         context.runOnClient(client -> {
            client.setScreen(null);
            Effects.armorHud = false;
         });
      }
   }

   private static void hands(ClientGameTestContext context) {
      try (var sp = context.worldBuilder().create()) {
         sp.getClientWorld().waitForChunksRender();
         context.runOnClient(client -> {
            Effects.handChams = true;
            Effects.handChamsOpacity = 60;
            Effects.handChamsColor = 0x9D7BFF;
            Effects.handColor2 = 0x55D6FF;
         });
         for (int style = 0; style < 7; style++) {
            int st = style;
            context.runOnClient(client -> Effects.handStyle = st);
            context.waitTicks(8);
            context.takeScreenshot("renders-hand" + st);
         }

         context.runOnClient(client -> Effects.handChams = false);
      }
   }

   private static void menu(ClientGameTestContext context) {
      try (var sp = context.worldBuilder().create()) {
         sp.getClientWorld().waitForChunksRender();
         context.runOnClient(client -> {
            Effects.glowPlayers = true;
            Effects.handChams = true;
            Effects.glowStyle = 7;
            Effects.glowSeeThrough = true;
         });
         context.setScreen(() -> new com.astra.gui.AstraScreen(null));
         context.waitTicks(3);
         context.runOnClient(client -> ((com.astra.gui.AstraScreen)client.screen).showModuleForTest("Renders"));
         context.waitTicks(25);
         context.takeScreenshot("rendersmenu-rim");
         context.runOnClient(client -> Effects.glowStyle = 6);
         context.waitTicks(15);
         context.takeScreenshot("rendersmenu-wire");
         context.runOnClient(client -> {
            Effects.glowPlayers = false;
            Effects.handChams = false;
            Effects.killEffect = Effects.KillEffect.BLACK_HOLE;
            Effects.maceRing = true;
            Effects.maceStyle = 2;
            ((com.astra.gui.AstraScreen)client.screen).showModuleForTest("Kill Effects");
         });
         context.waitTicks(60);
         context.takeScreenshot("gallery-kill");
         context.runOnClient(client -> ((com.astra.gui.AstraScreen)client.screen).showModuleForTest("Mace Effects"));
         context.waitTicks(60);
         context.takeScreenshot("gallery-mace");
         context.runOnClient(client -> {
            Effects.popChams = true;
            Effects.popChamsDisperse = true;
            ((com.astra.gui.AstraScreen)client.screen).showModuleForTest("Pop Chams");
         });
         context.waitTicks(32);
         context.takeScreenshot("gallery-popchams-a");
         context.waitTicks(14);
         context.takeScreenshot("gallery-popchams-b");
         context.runOnClient(client -> {
            Effects.popChams = false;
            Effects.popChamsDisperse = false;
         });
         context.setScreen(() -> new net.minecraft.client.gui.screens.TitleScreen());
         context.runOnClient(client -> Effects.killEffect = Effects.KillEffect.OFF);
      }
   }
}
