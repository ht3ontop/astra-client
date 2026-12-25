package com.astra.gametest;

import com.astra.DropGuard;
import com.astra.Effects;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.CameraType;
import net.minecraft.server.level.ParticleStatus;

/**
 * ASTRA_ONLY=styleupdate: 3D crystals, the own Blast Prot / Prot glint, Drop Guard's Alt + click lock (and the drop
 * refused), a kill read from a duel server's chat line with particles on Minimal, the kill chat parser and the
 * Looks command.
 */
final class StyleUpdateTest {
   private StyleUpdateTest() {
   }

   private static void log(String s) {
      System.out.println("[astra-test] styleupdate: " + s);
   }

   static void run(ClientGameTestContext context) {
      chatParser();
      try (var sp = context.worldBuilder().create()) {
         sp.getClientWorld().waitForChunksRender();
         sp.getServer().runCommand("time set noon");
         sp.getServer().runCommand("tp @a 0 -60 0 0 10");
         context.runOnClient(client -> com.astra.Effects.screenshotPreview = false);
         context.waitTicks(10);
         crystals(context, sp);
         glint(context, sp);
         dropLock(context, sp);
         kill(context, sp);
         command(context);
      }
   }

   private static void chatParser() {
      String[][] cases = {
         {"[Duels] » Bob was slain by Me", "Bob/false"},
         {"DUELPRAC » Me hat Bob getötet!", "Bob/false"},
         {"Bob wurde von Me mit Netherite Sword getötet", "Bob/false"},
         {"Me killed Bob (9.5 hearts)", "Bob/false"},
         {"Bob has killed Me", "Bob/true"},
         {"Me won the round!", "/false"},
         {"<Bob> Me killed Bob lol", "null"},
         {"Alice was slain by Bob", "null"}
      };
      for (String[] c : cases) {
         com.astra.KillChat.Result r = com.astra.KillChat.read(c[0], "Me");
         String got = r == null ? "null" : r.victim() + "/" + r.lost();
         log("chat '" + c[0] + "' -> " + got + (got.equals(c[1]) ? " OK" : " FAIL want " + c[1]));
      }
   }

   private static void crystals(ClientGameTestContext context, net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext sp) {
      sp.getServer().runCommand("item replace entity @a weapon.mainhand with end_crystal");
      sp.getServer().runCommand("item replace entity @a weapon.offhand with end_crystal");
      sp.getServer().runCommand("summon item 0.5 -60 3 {Item:{id:\"minecraft:end_crystal\",count:1},PickupDelay:32767,NoGravity:1b}");
      sp.getServer().runCommand("summon item_frame 1 -59 4 {Facing:2,Item:{id:\"minecraft:end_crystal\",count:1},Fixed:1b}");
      for (boolean on : new boolean[]{false, true}) {
         context.runOnClient(client -> {
            Effects.crystal3d = on;
            client.player.setXRot(25.0F);
            client.options.setCameraType(CameraType.FIRST_PERSON);
         });
         context.waitTicks(15);
         context.takeScreenshot("styleupdate-crystal3d-" + (on ? "on" : "off") + "-firstperson");
         context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
         context.waitTicks(10);
         context.takeScreenshot("styleupdate-crystal3d-" + (on ? "on" : "off") + "-thirdperson");
      }

      context.runOnClient(client -> {
         client.options.setCameraType(CameraType.FIRST_PERSON);
         client.player.setXRot(10.0F);
      });
      sp.getServer().runCommand("kill @e[type=item]");
      sp.getServer().runCommand("kill @e[type=item_frame]");
      sp.getServer().runCommand("item replace entity @a weapon.offhand with air");
   }

   private static void glint(ClientGameTestContext context, net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext sp) {
      sp.getServer().runCommand("item replace entity @a armor.chest with diamond_chestplate[enchantments={\"minecraft:blast_protection\":4}]");
      sp.getServer().runCommand("item replace entity @a armor.legs with diamond_leggings[enchantments={\"minecraft:blast_protection\":4}]");
      sp.getServer().runCommand("item replace entity @a armor.head with diamond_helmet[enchantments={\"minecraft:protection\":4}]");
      sp.getServer().runCommand("item replace entity @a armor.feet with diamond_boots[enchantments={\"minecraft:protection\":4}]");
      sp.getServer().runCommand("item replace entity @a weapon.mainhand with diamond_chestplate[enchantments={\"minecraft:blast_protection\":4}]");
      sp.getServer().runCommand("item replace entity @a hotbar.1 with diamond_helmet[enchantments={\"minecraft:protection\":4}]");
      sp.getServer().runCommand("item replace entity @a hotbar.2 with diamond_sword[enchantments={\"minecraft:sharpness\":5}]");
      for (boolean on : new boolean[]{false, true}) {
         context.runOnClient(client -> {
            { com.astra.ScreenGuard.input(); client.setScreen(null); };
            Effects.armorGlintBlast = on;
            Effects.armorGlintProt = on;
            client.options.setCameraType(CameraType.FIRST_PERSON);
            client.player.setXRot(10.0F);
         });
         context.waitTicks(20);
         context.takeScreenshot("styleupdate-glint-" + (on ? "on" : "off") + "-firstperson");
         context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
         context.waitTicks(10);
         context.takeScreenshot("styleupdate-glint-" + (on ? "on" : "off") + "-thirdfront");
         context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_BACK));
         context.waitTicks(10);
         context.takeScreenshot("styleupdate-glint-" + (on ? "on" : "off") + "-thirdback");
         context.runOnClient(client -> {
            client.options.setCameraType(CameraType.FIRST_PERSON);
            client.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(client.player));
         });
         context.waitTicks(5);
         context.takeScreenshot("styleupdate-glint-" + (on ? "on" : "off") + "-inventory");
         context.runOnClient(client -> { com.astra.ScreenGuard.input(); client.setScreen(null); });
         context.waitTicks(5);
         context.runOnClient(client -> log("glint " + on + ": screen after close=" + client.screen));
      }

      context.runOnClient(client -> {
         var screen = new com.astra.gui.AstraScreen(null);
         client.setScreen(screen);
      });
      context.waitTicks(5);
      context.runOnClient(client -> log("glint menu: listed=" + com.astra.gui.AstraScreen.moduleNamesForTest().contains("Armor Glint")
         + " opened=" + ((com.astra.gui.AstraScreen)client.screen).openModuleForTest("Armor Glint")));
      context.waitTicks(10);
      context.takeScreenshot("styleupdate-glint-menu");
      context.runOnClient(client -> { com.astra.ScreenGuard.input(); client.setScreen(null); });
      context.waitTicks(5);
      context.runOnClient(client -> log("glint: mainhand foil=" + client.player.getMainHandItem().hasFoil() + " kind=" + com.astra.studio.glow.BlastGlint.kind(client.player.getMainHandItem())
         + " enchants=" + client.player.getMainHandItem().getEnchantments()));
      context.runOnClient(client -> log("glint copies: " + com.astra.studio.glow.BlastGlint.copiesForTest() + " active=" + com.astra.studio.glow.BlastGlint.active() + " glintOff=" + com.astra.AstraConfig.get(com.astra.Toggle.NO_GLINT)));
      context.runOnClient(client -> {
         Effects.armorGlintBlast = false;
         Effects.armorGlintProt = false;
         client.options.setCameraType(CameraType.FIRST_PERSON);
      });
      sp.getServer().runCommand("clear @a");
   }

   private static void dropLock(ClientGameTestContext context, net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext sp) {
      sp.getServer().runCommand("item replace entity @a hotbar.0 with totem_of_undying");
      java.util.List<String> keepServers = new java.util.ArrayList<>();
      context.runOnClient(client -> {
         keepServers.addAll(DropGuard.DEFAULT.servers);
         DropGuard.DEFAULT.servers.clear();
         DropGuard.DEFAULT.items.remove("minecraft:totem_of_undying");
         Effects.dropGuard = true;
         Effects.invTools = false; // its own slot locks would own Alt + click
         Effects.dropGuardIcon = true;
         client.player.getInventory().setSelectedSlot(0);
         client.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(client.player));
      });
      context.waitTicks(5);
      // Alt + left click on hotbar slot 1 inside the inventory (slot 36 of the menu). The test input sends no
      // modifier keys, so the click goes to the screen the way GLFW delivers it (with the Alt modifier).
      double[] at = new double[3];
      context.runOnClient(client -> {
         var screen = (net.minecraft.client.gui.screens.inventory.InventoryScreen)client.screen;
         var slot = screen.getMenu().slots.get(36);
         at[0] = (screen.width - 176) / 2 + slot.x + 8;
         at[1] = (screen.height - 166) / 2 + slot.y + 8;
         at[2] = client.getWindow().getGuiScale();
      });
      // the real cursor over the slot too, so the screen's hovered slot is this one
      context.getInput().setCursorPos(at[0] * at[2], at[1] * at[2]);
      context.runOnClient(client -> client.screen.mouseMoved(at[0], at[1]));
      context.waitTicks(2);
      context.runOnClient(client -> client.screen.mouseClicked(new net.minecraft.client.input.MouseButtonEvent(at[0], at[1],
         new net.minecraft.client.input.MouseButtonInfo(0, org.lwjgl.glfw.GLFW.GLFW_MOD_ALT)), false));
      context.waitTicks(3);
      context.runOnClient(client -> log("lock after Alt+click: " + DropGuard.isLocked(client.player.getInventory().getItem(0)) + " carried=" + client.player.containerMenu.getCarried()));
      context.takeScreenshot("styleupdate-droplock-mark");
      // Q over the slot in the inventory, then Q in the world: nothing may leave
      context.getInput().pressKey(o -> o.keyDrop);
      context.waitTicks(3);
      context.setScreen(() -> null);
      context.waitTicks(2);
      context.getInput().pressKey(o -> o.keyDrop);
      context.waitTicks(10);
      context.takeScreenshot("styleupdate-droplock-refused");
      context.runOnClient(client -> {
         var item = client.player.getInventory().getItem(0);
         long dropped = client.level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, client.player.getBoundingBox().inflate(8.0)).size();
         log("after Q: slot0=" + item + " item entities near=" + dropped + (item.isEmpty() || dropped > 0 ? " FAIL" : " OK"));
         // Alt + click again unlocks
         DropGuard.altClick(item);
         log("unlocked again: " + !DropGuard.isLocked(item));
         DropGuard.DEFAULT.servers.addAll(keepServers);
         Effects.save();
      });
   }

   private static void kill(ClientGameTestContext context, net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext sp) {
      context.runOnClient(client -> {
         var server = client.getSingleplayerServer();
         var you = server.getPlayerList().getPlayers().get(0);
         var src = server.createCommandSourceStack().withSuppressedOutput();
         server.getCommands().performPrefixedCommand(src.withPosition(you.position()), "playerspawn Bob at 0.5 -60 3.5 in survival");
      });
      context.waitTicks(40);
      for (int i = 0; i < 20 && !context.computeOnClient(client -> client.level.players().stream().anyMatch(p -> p.getName().getString().equals("Bob"))); i++) {
         context.waitTicks(10);
      }
      context.runOnClient(client -> {
         client.options.particles().set(ParticleStatus.MINIMAL);
         client.options.setCameraType(CameraType.FIRST_PERSON);
         client.player.setXRot(15.0F);
         client.player.setYRot(0.0F);
         com.astra.styles.StyleFx.load();
         com.astra.styles.StyleFx.killEffect = "off";
         Effects.killEffect = Effects.KillEffect.LIGHT_PILLAR;
         Effects.vanillaFx = true; // the particle version of the effect
         var bob = client.level.players().stream().filter(p -> p.getName().getString().equals("Bob")).findFirst().orElse(null);
         log("Bob here: " + (bob != null));
         if (bob != null) {
            client.gameMode.attack(client.player, bob);
         }
      });
      context.waitTicks(5);
      context.runOnClient(client -> client.getSingleplayerServer().getCommands().performPrefixedCommand(
         client.getSingleplayerServer().createCommandSourceStack().withSuppressedOutput(),
         "tellraw @a \"[Duels] » Bob was slain by " + client.player.getName().getString() + "\""));
      context.waitTicks(6);
      context.runOnClient(client -> log("particles on Minimal: " + client.particleEngine.countParticles()));
      context.takeScreenshot("styleupdate-kill-minimal");
      context.waitTicks(40);
      context.runOnClient(client -> {
         client.options.particles().set(ParticleStatus.ALL);
         Effects.killEffect = Effects.KillEffect.OFF;
         Effects.vanillaFx = false;
      });
   }

   private static void command(ClientGameTestContext context) {
      context.runOnClient(client -> client.player.connection.sendCommand("astra looks"));
      context.waitTicks(10);
      context.runOnClient(client -> log("after /astra looks: screen=" + (client.screen == null ? "none" : client.screen.getClass().getSimpleName()) + " nav=" + com.astra.gui.MenuShell.navName()));
      context.takeScreenshot("styleupdate-command-looks");
      context.setScreen(() -> null);
   }
}
