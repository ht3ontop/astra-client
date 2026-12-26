package com.astra.gametest;

import com.astra.Effects;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;

/**
 * The eight Lunar-style modules (Direction HUD, Inventory Tools, Item Physics, Item Counter, Item Highlighter,
 * Clear Background, TNT Timer, Bad Optimizations). ASTRA_ONLY=dirhud|invtools|itemphysics|itemcounter|itemhl|clearbg|tnt|badopt|displayborder.
 */
final class LunarModulesTest {
   private LunarModulesTest() {
   }

   /** True when the current ASTRA_ONLY mode was one of ours (and has run). */
   static boolean run(ClientGameTestContext context) {
      String mode = System.getenv("ASTRA_ONLY");
      if (mode == null) {
         return false;
      }

      switch (mode) {
         case "dirhud" -> dirHud(context);
         case "invtools" -> invTools(context);
         case "itemphysics" -> itemPhysics(context);
         case "itemcounter" -> itemCounter(context);
         case "itemhl" -> itemHl(context);
         case "clearbg" -> clearBg(context);
         case "tnt" -> tnt(context);
         case "badopt" -> badOpt(context);
         case "displayborder" -> displayBorder(context);
         default -> {
            return false;
         }
      }

      context.setScreen(() -> new net.minecraft.client.gui.screens.TitleScreen());
      return true;
   }

   private static void dirHud(ClientGameTestContext context) {
      try (var sp = context.worldBuilder().create()) {
         sp.getClientWorld().waitForChunksRender();
         context.runOnClient(client -> {
            Effects.directionHud = true;
            Effects.waypoints = true;
            com.astra.Waypoints.add("Home");
         });
         sp.getServer().runCommand("tp @p ~ ~ ~30");
         context.waitTicks(15);
         context.runOnClient(client -> client.player.setYRot(160.0F));
         context.waitTicks(5);
         context.takeScreenshot("lunar-dirhud-north");
         context.runOnClient(client -> client.player.setYRot(-60.0F));
         context.waitTicks(5);
         context.takeScreenshot("lunar-dirhud-east");
         context.runOnClient(client -> Effects.directionHud = false);
      }
   }

   private static void invTools(ClientGameTestContext context) {
      try (var sp = context.worldBuilder().create()) {
         sp.getClientWorld().waitForChunksRender();
         sp.getServer().runCommand("give @p minecraft:golden_apple 5");
         sp.getServer().runCommand("give @p minecraft:diamond_sword 1");
         sp.getServer().runCommand("give @p minecraft:apple 3");
         sp.getServer().runCommand("give @p minecraft:oak_log 20");
         context.runOnClient(client -> {
            Effects.invTools = true;
            Effects.invToolsSearch = true;
            Effects.invToolsLocks = true;
            Effects.invLockedSlots.clear();
            Effects.invLockedSlots.add(1);
            Effects.invLockedSlots.add(10);
         });
         context.waitTicks(10);
         context.runOnClient(client -> client.setScreen(new InventoryScreen(client.player)));
         context.waitTicks(5);
         context.takeScreenshot("lunar-invtools-empty");
         context.runOnClient(client -> com.astra.InvTools.box.setValue("apple"));
         context.waitTicks(5);
         context.takeScreenshot("lunar-invtools-apple");
         // a click on the locked slot must change nothing
         context.runOnClient(client -> {
            var menu = client.player.containerMenu;
            int slotId = -1;
            for (var s : menu.slots) {
               if (s.container == client.player.getInventory() && s.getContainerSlot() == 1) {
                  slotId = s.index;
               }
            }

            var before = client.player.getInventory().getItem(1).copy();
            try {
               var m = net.minecraft.client.gui.screens.inventory.AbstractContainerScreen.class.getDeclaredMethod("slotClicked",
                  net.minecraft.world.inventory.Slot.class, int.class, int.class, net.minecraft.world.inventory.ClickType.class);
               m.setAccessible(true);
               m.invoke(client.screen, menu.slots.get(slotId), slotId, 0, net.minecraft.world.inventory.ClickType.PICKUP);
            } catch (ReflectiveOperationException e) {
               throw new AssertionError(e);
            }

            System.out.println("[astra-test] locked slot item before " + before + " after " + client.player.getInventory().getItem(1) + " carried " + menu.getCarried());
            if (!menu.getCarried().isEmpty()) {
               throw new AssertionError("a locked slot could be picked up");
            }
         });
         context.runOnClient(client -> {
            client.setScreen(null);
            Effects.invTools = false;
            Effects.invLockedSlots.clear();
            com.astra.InvTools.setQuery("");
         });
      }
   }

   private static void itemPhysics(ClientGameTestContext context) {
      try (var sp = context.worldBuilder().create()) {
         sp.getClientWorld().waitForChunksRender();
         context.runOnClient(client -> {
            Effects.itemPhysics = true;
            client.player.setXRot(35.0F);
            client.player.setYRot(0.0F);
         });
         sp.getServer().runCommand("execute as @p at @p run summon item ^ ^ ^2 {Item:{id:\"minecraft:diamond_sword\",count:1},Motion:[0.0,0.0,0.0]}");
         sp.getServer().runCommand("execute as @p at @p run summon item ^1 ^ ^2.5 {Item:{id:\"minecraft:apple\",count:1}}");
         sp.getServer().runCommand("execute as @p at @p run summon item ^-1 ^ ^2.5 {Item:{id:\"minecraft:oak_log\",count:3}}");
         sp.getServer().runCommand("execute as @p at @p run summon item ^ ^ ^3.3 {Item:{id:\"minecraft:iron_pickaxe\",count:1}}");
         sp.getServer().runCommand("execute as @p at @p run summon item ^-1.5 ^2 ^2 {Item:{id:\"minecraft:stick\",count:1},Motion:[0.0,0.35,0.0]}");
         context.runOnClient(client -> client.player.setXRot(0.0F));
         sp.getServer().runCommand("execute as @p at @p run summon item ^ ^1 ^2.5 {Item:{id:\"minecraft:diamond_axe\",count:1},Motion:[0.0,0.5,0.0]}");
         sp.getServer().runCommand("execute as @p at @p run summon item ^0.7 ^1 ^2.5 {Item:{id:\"minecraft:golden_carrot\",count:1},Motion:[0.0,0.5,0.0]}");
         context.waitTicks(7);
         context.takeScreenshot("lunar-itemphysics-air");
         context.runOnClient(client -> client.player.setXRot(35.0F));
         context.waitTicks(50);
         context.takeScreenshot("lunar-itemphysics-ground");
         context.runOnClient(client -> Effects.itemPhysics = false);
         context.waitTicks(4);
         context.takeScreenshot("lunar-itemphysics-off");
      }
   }

   private static void itemCounter(ClientGameTestContext context) {
      try (var sp = context.worldBuilder().create()) {
         sp.getClientWorld().waitForChunksRender();
         sp.getServer().runCommand("give @p minecraft:totem_of_undying 3");
         sp.getServer().runCommand("give @p minecraft:golden_apple 12");
         context.runOnClient(client -> {
            Effects.itemCounter = true;
            Effects.itemCounterBg = true;
         });
         context.waitTicks(15);
         context.takeScreenshot("lunar-itemcounter");
         context.runOnClient(client -> Effects.itemCounter = false);
      }
   }

   private static void itemHl(ClientGameTestContext context) {
      try (var sp = context.worldBuilder().create()) {
         sp.getClientWorld().waitForChunksRender();
         sp.getServer().runCommand("give @p minecraft:diamond_sword 1");
         sp.getServer().runCommand("give @p minecraft:golden_apple 4");
         sp.getServer().runCommand("give @p minecraft:apple 4");
         context.runOnClient(client -> {
            Effects.itemHighlight = true;
            Effects.itemHighlightList = true;
            Effects.itemHighlightGround = true;
            Effects.itemHighlightItems.clear();
            Effects.itemHighlightItems.add("minecraft:diamond_sword");
            Effects.itemHighlightItems.add("minecraft:golden_apple");
            client.player.setXRot(35.0F);
            client.player.setYRot(0.0F);
         });
         sp.getServer().runCommand("execute as @p at @p run summon item ^ ^ ^2.5 {Item:{id:\"minecraft:diamond_sword\",count:1}}");
         sp.getServer().runCommand("execute as @p at @p run summon item ^1 ^ ^2.5 {Item:{id:\"minecraft:apple\",count:1}}");
         context.waitTicks(40);
         context.takeScreenshot("lunar-itemhl-world");
         context.runOnClient(client -> client.setScreen(new InventoryScreen(client.player)));
         context.waitTicks(5);
         context.takeScreenshot("lunar-itemhl-inventory");
         context.runOnClient(client -> {
            client.setScreen(null);
            Effects.itemHighlight = false;
            Effects.itemHighlightItems.clear();
         });
      }
   }

   private static void clearBg(ClientGameTestContext context) {
      try (var sp = context.worldBuilder().create()) {
         sp.getClientWorld().waitForChunksRender();
         context.runOnClient(client -> Effects.clearBg = false);
         context.runOnClient(client -> client.setScreen(new InventoryScreen(client.player)));
         context.waitTicks(5);
         context.takeScreenshot("lunar-clearbg-off");
         context.runOnClient(client -> {
            Effects.clearBg = true;
            Effects.clearBgContainers = true;
            Effects.clearBgBlur = true;
         });
         context.waitTicks(3);
         context.takeScreenshot("lunar-clearbg-on");
         context.runOnClient(client -> client.setScreen(new net.minecraft.client.gui.screens.PauseScreen(true)));
         context.waitTicks(5);
         context.takeScreenshot("lunar-clearbg-pause");
         context.runOnClient(client -> {
            client.setScreen(null);
            Effects.clearBg = false;
         });
      }
   }

   private static void tnt(ClientGameTestContext context) {
      try (var sp = context.worldBuilder().create()) {
         sp.getClientWorld().waitForChunksRender();
         context.runOnClient(client -> {
            Effects.tntTimer = true;
            client.player.setXRot(10.0F);
            client.player.setYRot(0.0F);
         });
         sp.getServer().runCommand("execute as @p at @p run summon tnt ^ ^ ^4 {fuse:80}");
         context.waitTicks(10);
         context.takeScreenshot("lunar-tnt-early");
         context.waitTicks(45);
         context.takeScreenshot("lunar-tnt-mid");
         context.waitTicks(15);
         context.takeScreenshot("lunar-tnt-late");
         context.runOnClient(client -> Effects.tntTimer = false);
      }
   }

   /** A server border made of a wide block display whose origin is far away stays visible with the FPS savers on; a far cow is still hidden. */
   private static void displayBorder(ClientGameTestContext context) {
      try (var sp = context.worldBuilder().create()) {
         sp.getClientWorld().waitForChunksRender();
         sp.getServer().runCommand("gamerule spawn_mobs false");
         sp.getServer().runCommand("execute as @p at @p run tp @p ~ ~ ~ 0 0");
         sp.getServer().runCommand("execute as @p at @p run summon block_display ~-40 ~-2 ~12 {view_range:10f,brightness:{sky:15,block:15},block_state:{Name:\"minecraft:red_stained_glass\"},"
            + "transformation:{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],translation:[0f,0f,0f],scale:[80f,12f,0.1f]}}");
         sp.getServer().runCommand("execute as @p at @p run summon cow ~ ~ ~45 {NoAI:1b,NoGravity:1b}");
         context.waitTicks(40);
         context.takeScreenshot("display-border-savers-off");
         context.runOnClient(client -> {
            Effects.perfMobDistance = 32;
            Effects.perfEntityLimits = true;
            Effects.perfEntityCulling = true;
         });
         try {
            context.waitTicks(10);
            context.takeScreenshot("display-border-savers-on");
            context.runOnClient(client -> {
               var cam = client.gameRenderer.getMainCamera().position();
               int displays = 0;
               int cows = 0;
               for (var e : client.level.entitiesForRendering()) {
                  boolean culled = com.astra.PerfLimits.cullEntity(e, cam.x, cam.y, cam.z);
                  if (e instanceof net.minecraft.world.entity.Display) {
                     displays++;
                     if (culled) {
                        throw new AssertionError("The display border is hidden by Astra's FPS savers");
                     }
                  } else if (e.getType() == net.minecraft.world.entity.EntityType.COW) {
                     cows++;
                     if (!culled) {
                        throw new AssertionError("The far cow should be hidden");
                     }
                  }
               }

               if (displays != 1 || cows != 1) {
                  throw new AssertionError("Test entities missing: " + displays + " displays, " + cows + " cows");
               }
            });
         } finally {
            context.runOnClient(client -> {
               Effects.perfMobDistance = 64;
               Effects.perfEntityLimits = false;
               Effects.perfEntityCulling = false;
            });
         }
      }
   }

   private static void badOpt(ClientGameTestContext context) {
      try (var sp = context.worldBuilder().create()) {
         sp.getClientWorld().waitForChunksRender();
         context.runOnClient(client -> {
            Effects.badOpt = true;
            Effects.badFarParticles = true;
            Effects.badNoFarShadows = true;
            Effects.badFarEntityTicks = true;
            Effects.badSlowAnimTextures = true;
            Effects.badSlowLightmap = true;
         });
         sp.getServer().runCommand("execute as @p at @p run summon cow ^ ^ ^3");
         sp.getServer().runCommand("execute as @p at @p run summon cow ^ ^ ^40");
         sp.getServer().runCommand("execute as @p at @p run particle minecraft:flame ^ ^1 ^60 0.5 0.5 0.5 0 50");
         context.waitTicks(60);
         context.takeScreenshot("lunar-badopt-on");
         context.runOnClient(client -> {
            client.setScreen(new InventoryScreen(client.player));
         });
         context.waitTicks(10);
         context.runOnClient(client -> client.setScreen(null));
         context.waitTicks(10);
         context.runOnClient(client -> {
            Effects.badOpt = false;
            Effects.badFarParticles = false;
            Effects.badNoFarShadows = false;
            Effects.badFarEntityTicks = false;
            Effects.badSlowAnimTextures = false;
            Effects.badSlowLightmap = false;
         });
         context.waitTicks(10);
         context.takeScreenshot("lunar-badopt-off");
      }
   }
}
