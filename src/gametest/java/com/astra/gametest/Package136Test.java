package com.astra.gametest;

import com.astra.Effects;
import com.astra.MiniMods;
import com.astra.gui.AstraScreen;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.network.chat.Component;

/** Astra 1.36.0: server search + tags, pack folders, ranks, the new modules, menu changes. */
final class Package136Test {
   private Package136Test() {
   }

   private static void check(boolean ok, String what) {
      if (!ok) {
         throw new AssertionError(what);
      }
   }

   static void run(ClientGameTestContext context, net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext sp) {
      // --- Chat Tools + Chat Heads ---------------------------------------------------------------
      context.runOnClient(client -> {
         Effects.chatTools = true;
         Effects.chatHeads = true;
         MiniMods.resetChatForTest();
         var chat = client.gui.getChat();
         var acc = (com.astra.mixin.ChatComponentAccessor)chat;
         int before = acc.astra$allMessages().size();
         String me = client.player.getGameProfile().name();
         client.gui.getChat().addMessage(Component.literal("<" + me + "> stack me"));
         client.gui.getChat().addMessage(Component.literal("<" + me + "> stack me"));
         client.gui.getChat().addMessage(Component.literal("<" + me + "> stack me"));
         check(acc.astra$allMessages().size() == before + 1, "chat stacking: " + (acc.astra$allMessages().size() - before) + " lines");
         String top = acc.astra$allMessages().get(0).content().getString();
         check(top.contains("(3)") && top.matches("(?s)^\\[\\d\\d:\\d\\d:\\d\\d\\].*"), "chat (3) + time: " + top);
         for (int i = 0; i < 150; i++) {
            client.gui.getChat().addMessage(Component.literal("filler " + i));
         }

         check(acc.astra$allMessages().size() > 100, "longer history: " + acc.astra$allMessages().size());
         client.gui.getChat().addMessage(Component.literal("copy me please"));
         MiniMods.searchChat("stack me");
         int found = acc.astra$trimmedMessages().size();
         MiniMods.searchChat("");
         check(found >= 1 && found < acc.astra$trimmedMessages().size(), "chat search: " + found + " of " + acc.astra$trimmedMessages().size());
         client.options.chatVisibility().set(net.minecraft.world.entity.player.ChatVisiblity.FULL);
      });
      context.runOnClient(client -> {
         var acc = (com.astra.mixin.ChatComponentAccessor)client.gui.getChat();
         double scale = acc.astra$scale();
         int h = client.getWindow().getGuiScaledHeight();
         boolean copied = MiniMods.copyAt(4, (h - 40) - acc.astra$lineHeight() * scale / 2.0);
         check(copied && MiniMods.lastCopied.contains("copy me please"), "right-click copy: " + MiniMods.lastCopied);
      });
      context.setScreen(() -> new net.minecraft.client.gui.screens.ChatScreen("", false));
      context.waitTicks(3);
      context.takeScreenshot("astra-136-chat-tools");
      context.setScreen(() -> null);

      // --- AppleSkin (in survival, hurt and hungry), Status Effect Timer ---------------------------
      sp.getServer().runCommand("gamemode survival @a");
      sp.getServer().runOnServer(server -> server.getPlayerList().getPlayers().forEach(p -> {
         p.setHealth(9.0F);
         p.getFoodData().setFoodLevel(13);
         p.getFoodData().setSaturation(1.0F);
         p.getFoodData().addExhaustion(2.5F);
         p.getInventory().setItem(p.getInventory().getSelectedSlot(), new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.COOKED_BEEF));
      }));
      context.waitTicks(5);
      context.runOnClient(client -> {
         Effects.foodInfo = true;
         Effects.foodTooltipAlways = true;
         Effects.effectTimer = true;
         var beef = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.COOKED_BEEF);
         java.util.List<Component> lines = new java.util.ArrayList<>();
         com.astra.AppleSkinTooltip.onTooltip(beef, net.minecraft.world.item.TooltipFlag.NORMAL, lines);
         // Cooked beef: the AppleSkin image line (8 hunger = 4 drumsticks, 12.8 saturation = 7 icons).
         check(!lines.isEmpty() && lines.get(lines.size() - 1) instanceof com.astra.AppleSkinTooltip.Line, "appleskin tooltip line: " + lines);
         var food = com.astra.AppleSkin.food(beef);
         float heal = com.astra.AppleSkin.estimatedHealthIncrement(client.player, food, net.minecraft.world.item.component.Consumables.DEFAULT_FOOD);
         check(heal >= 1.0F, "appleskin estimated health: " + heal);
         var speed = new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.SPEED, 1800, 1);
         client.player.addEffect(speed);
         check(MiniMods.duration(speed).equals("1:30") && MiniMods.roman(2).equals("II"), "effect timer text: " + MiniMods.duration(speed));
      });
      context.waitTicks(3);
      context.takeScreenshot("astra-136-food-effects");
      // AppleSkin tooltip: cooked beef and rotten flesh (hunger icons).
      context.setScreen(() -> new TooltipTestScreen(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.COOKED_BEEF)));
      context.waitTicks(3);
      context.takeScreenshot("astra-137-appleskin-tooltip-beef");
      context.setScreen(() -> new TooltipTestScreen(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.ROTTEN_FLESH)));
      context.waitTicks(3);
      context.takeScreenshot("astra-137-appleskin-tooltip-rotten");
      context.setScreen(() -> null);
      sp.getServer().runCommand("gamemode creative @a");
      sp.getServer().runOnServer(server -> server.getPlayerList().getPlayers().forEach(p -> p.setHealth(20.0F)));

      // --- Clear Water & Lava, No Pack Warnings, replaced mods ----------------------------------
      context.runOnClient(client -> {
         Effects.clearFluids = true;
         var fog = new net.minecraft.client.renderer.fog.FogData();
         new net.minecraft.client.renderer.fog.environment.WaterFogEnvironment().setupFog(fog, client.gameRenderer.getMainCamera(), client.level, 96.0F, net.minecraft.client.DeltaTracker.ONE);
         check(fog.environmentalEnd >= 96.0F, "clear water: fog end " + fog.environmentalEnd);
         Effects.clearFluids = false;
         Effects.noPackWarnings = true;
         // Like the original mod: only the pack list and loading skip the check, the game's own answer stays (1.44)
         check(com.astra.MiniMods.noPackWarnings() && !net.minecraft.server.packs.repository.PackCompatibility.TOO_OLD.isCompatible(), "no pack warnings");
         Effects.noPackWarnings = false;
         check(!net.minecraft.server.packs.repository.PackCompatibility.TOO_OLD.isCompatible(), "pack warnings back");
         System.setProperty("astra.testReplaced", "appleskin,chattools");
         check(!MiniMods.foodInfo() && MiniMods.found().size() == 2, "replaced mods: " + MiniMods.found());
      });
      // The mandatory window before the game starts (Swing): drawn into a picture, and the modules get switched on.
      context.runOnClient(client -> {
         java.util.Map<String, String> found = new java.util.LinkedHashMap<>();
         found.put("appleskin", "AppleSkin");
         found.put("tiers", "Tiers");
         found.put("shulkerboxtooltip", "ShulkerBoxTooltip");
         try {
            java.nio.file.Path cfg = java.nio.file.Files.createTempFile("astra-gate", ".json");
            java.nio.file.Files.writeString(cfg, "{\"food_info\": false, \"hitbox_width\": 2}");
            com.astra.ReplacedModsGate.enableModulesForTest(cfg, found.keySet());
            com.astra.AtomicIo.flush(); // Lag Spike Guard (on in the copied config) writes later
            String json = java.nio.file.Files.readString(cfg);
            check(json.contains("\"food_info\": true") && json.contains("\"tiers\": true") && json.contains("\"shulker_tooltip\": true") && json.contains("hitbox_width"), "gate config: " + json);
            // Minecraft runs headless: no window, the panel is laid out and painted straight into a picture.
            javax.swing.JPanel panel = com.astra.ReplacedModsGate.panel(found, () -> {}, () -> {});
            panel.setSize(panel.getPreferredSize());
            layoutAll(panel);
            java.awt.image.BufferedImage img = new java.awt.image.BufferedImage(panel.getWidth(), panel.getHeight(), java.awt.image.BufferedImage.TYPE_INT_RGB);
            java.awt.Graphics2D g = img.createGraphics();
            g.setColor(new java.awt.Color(0x2A2A30));
            g.fillRect(0, 0, img.getWidth(), img.getHeight());
            panel.printAll(g);
            g.dispose();
            java.nio.file.Path out = client.gameDirectory.toPath().resolve("screenshots/astra-138-replaced-mods-dialog.png");
            java.nio.file.Files.createDirectories(out.getParent());
            javax.imageio.ImageIO.write(img, "png", out.toFile());
            System.out.println("[astra-test] replaced mods gate ok");
         } catch (java.io.IOException e) {
            throw new RuntimeException(e);
         }
      });
      context.runOnClient(client -> {
         System.clearProperty("astra.testReplaced");
         client.player.removeAllEffects();
         Effects.foodInfo = false;
         Effects.effectTimer = false;
         Effects.chatTools = false;
         Effects.chatHeads = false;
      });

      // --- Ranks + rank colours ------------------------------------------------------------------
      context.runOnClient(client -> {
         System.setProperty("astra.testRank", "owner,bug_hunter");
         Effects.rankTheme = true;
         check(com.astra.PlayerRanks.mine() == com.astra.PlayerRanks.Rank.OWNER, "rank: " + com.astra.PlayerRanks.mine());
      });
      context.waitTicks(25);
      // The Owner colour is the rank's own (PlayerRanks.Rank.OWNER, red since 2.2.x), not the old purple B228FF.
      context.runOnClient(client -> check((com.astra.MenuTheme.accent() & 0xFFFFFF) == com.astra.PlayerRanks.Rank.OWNER.colour, "rank colour: " + Integer.toHexString(com.astra.MenuTheme.accent())));

      // --- Modules as a slim list with the module open on the right ----------------------------
      context.setScreen(() -> new AstraScreen(null));
      context.waitTicks(3);
      boolean drawer = context.computeOnClient(client -> ((AstraScreen)client.screen).goNavForTest("MODULES"));
      // Glass / Graphite (the new menus, Lab) open a module as a full page by design, no drawer on the right; only
      // the Classic menu still has it.
      boolean lab = context.computeOnClient(client -> com.astra.gui.lab.Lab.on());
      check(drawer || lab, "modules: no settings on the right");
      context.waitTicks(10);
      context.takeScreenshot("astra-136-modules-list-rank");
      // Apply keeps the menu open.
      context.runOnClient(client -> {
         try {
            java.lang.reflect.Method apply = AstraScreen.class.getDeclaredMethod("apply");
            apply.setAccessible(true);
            apply.invoke(client.screen);
         } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
         }

         check(client.screen instanceof AstraScreen, "Apply closed the menu");
      });
      context.setScreen(() -> null);
      context.runOnClient(client -> {
         Effects.rankTheme = false;
         System.clearProperty("astra.testRank");
      });

      // --- Pause menu in the normal GUI: buttons in the middle -----------------------------------
      context.runOnClient(client -> Effects.customTitle = false);
      context.setScreen(() -> new PauseScreen(true));
      context.waitTicks(3);
      context.runOnClient(client -> {
         int top = Integer.MAX_VALUE;
         int bottom = 0;
         int title = -1;
         for (var w : net.fabricmc.fabric.api.client.screen.v1.Screens.getButtons(client.screen)) {
            if (w instanceof net.minecraft.client.gui.components.StringWidget s && s.getY() >= 30) {
               title = s.getY();
            } else if (w instanceof net.minecraft.client.gui.components.AbstractWidget a && a.visible && a.getY() >= 30) {
               top = Math.min(top, a.getY());
               bottom = Math.max(bottom, a.getY() + a.getHeight());
            }
         }

         // Title + buttons together in the middle, the title right above the buttons.
         int blockTop = title >= 0 ? title : top;
         int mid = (blockTop + bottom) / 2;
         check(Math.abs(mid - client.screen.height / 2) <= 6, "pause menu not centred: " + blockTop + ".." + bottom + " of " + client.screen.height);
         check(title < 0 || top - title <= 24, "big gap under the pause title: title " + title + ", buttons " + top);
      });
      context.takeScreenshot("astra-136-pause-normal-centred");
      context.setScreen(() -> null);
      context.runOnClient(client -> Effects.customTitle = true);

      // --- Server list: search + tag -------------------------------------------------------------
      context.setScreen(() -> new net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen(null));
      context.waitTicks(3);
      context.runOnClient(client -> {
         var screen = (net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen)client.screen;
         var list = screen.getServers();
         list.add(new net.minecraft.client.multiplayer.ServerData("Hugo SMP", "127.0.0.1:1", net.minecraft.client.multiplayer.ServerData.Type.OTHER), false);
         list.add(new net.minecraft.client.multiplayer.ServerData("Practice", "127.0.0.1:2", net.minecraft.client.multiplayer.ServerData.Type.OTHER), false);
         list.add(new net.minecraft.client.multiplayer.ServerData("Skyblock", "127.0.0.1:3", net.minecraft.client.multiplayer.ServerData.Type.OTHER), false);
         list.save();
         com.astra.ServerTags.set(list.get(1), new com.astra.ServerTags.Tag("PvP", com.astra.ServerTags.COLOURS[0]));
      });
      context.setScreen(() -> new net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen(null));
      context.waitTicks(3);
      context.takeScreenshot("astra-136-server-tags");
      context.runOnClient(client -> {
         try {
            var box = (net.minecraft.client.gui.components.EditBox)client.screen.getClass().getMethod("astra$searchBox").invoke(client.screen);
            box.setValue("pvp");
         } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
         }
      });
      context.waitTicks(2);
      context.runOnClient(client -> {
         var screen = (net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen)client.screen;
         long shown = 0;
         try {
            var f = net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen.class.getDeclaredField("serverSelectionList");
            f.setAccessible(true);
            var l = (net.minecraft.client.gui.screens.multiplayer.ServerSelectionList)f.get(screen);
            shown = l.children().stream().filter(e -> e instanceof net.minecraft.client.gui.screens.multiplayer.ServerSelectionList.OnlineServerEntry).count();
         } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
         }

         check(shown == 1, "server search 'pvp' shows " + shown);
      });
      context.takeScreenshot("astra-136-server-search");
      context.setScreen(() -> null);

      // --- Resource pack folders (like the Pack folder mod): two levels deep, in and out --------
      context.runOnClient(client -> {
         try {
            Path dir = client.getResourcePackDirectory();
            Path pack = dir.resolve("PvP Packs").resolve("Blue").resolve("astra-test-pack");
            Files.createDirectories(pack);
            Files.writeString(pack.resolve("pack.mcmeta"), "{\"pack\":{\"description\":\"Astra test\",\"pack_format\":46}}", StandardCharsets.UTF_8);
            Path old = dir.resolve("PvP Packs").resolve("astra-test-pack");
            if (Files.exists(old.resolve("pack.mcmeta"))) {
               Files.delete(old.resolve("pack.mcmeta"));
               Files.delete(old);
            }
         } catch (java.io.IOException e) {
            throw new AssertionError(e);
         }

         client.getResourcePackRepository().reload();
      });
      context.setScreen(() -> new net.minecraft.client.gui.screens.packs.PackSelectionScreen(
         net.minecraft.client.Minecraft.getInstance().getResourcePackRepository(), r -> {
         }, net.minecraft.client.Minecraft.getInstance().getResourcePackDirectory(), Component.literal("Resource Packs")));
      context.waitTicks(3);
      context.runOnClient(client -> {
         var host = (com.astra.PackFolders.Host)client.screen;
         check(com.astra.PackFolders.active(host), "pack folders not active");
         check(client.getResourcePackRepository().getAvailableIds().contains("file/PvP Packs/Blue/astra-test-pack"),
            "nested pack not found: " + client.getResourcePackRepository().getAvailableIds());
         java.util.List<String> ids = packIds(host.astra$available());
         check(ids.contains("astra:folder/PvP Packs") && !ids.contains("file/PvP Packs/Blue/astra-test-pack"), "top level: " + ids);
      });
      context.waitTicks(2);
      context.takeScreenshot("astra-138-pack-folders-top");
      context.runOnClient(client -> ((com.astra.PackFolders.Host)client.screen).astra$open("PvP Packs"));
      context.waitTicks(2);
      context.runOnClient(client -> {
         java.util.List<String> ids = packIds(((com.astra.PackFolders.Host)client.screen).astra$available());
         check(ids.size() >= 2 && ids.get(0).startsWith("astra:folder/up/") && ids.contains("astra:folder/PvP Packs/Blue"), "inside PvP Packs: " + ids);
         ((com.astra.PackFolders.Host)client.screen).astra$open("PvP Packs/Blue");
      });
      context.waitTicks(2);
      context.runOnClient(client -> {
         java.util.List<String> ids = packIds(((com.astra.PackFolders.Host)client.screen).astra$available());
         check(ids.contains("file/PvP Packs/Blue/astra-test-pack"), "inside Blue: " + ids);
      });
      context.takeScreenshot("astra-138-pack-folders-inside");
      context.setScreen(() -> null);

      // --- No Reload Screen: a pack reload runs behind the game ----------------------------------
      context.runOnClient(client -> {
         Effects.noReloadScreen = true;
         client.reloadResourcePacks();
      });
      context.waitTicks(2);
      context.takeScreenshot("astra-136-no-reload-screen");
      context.waitFor(client -> client.getOverlay() == null, 1200);
      context.runOnClient(client -> Effects.noReloadScreen = false);
      System.out.println("[astra-test] package 1.36 ok");
   }

   private static java.util.List<String> packIds(net.minecraft.client.gui.screens.packs.TransferableSelectionList list) {
      return list.children().stream()
         .filter(e -> e instanceof net.minecraft.client.gui.screens.packs.TransferableSelectionList.PackEntry)
         .map(e -> ((net.minecraft.client.gui.screens.packs.TransferableSelectionList.PackEntry)e).getPackId())
         .toList();
   }

   private static void layoutAll(java.awt.Component c) {
      if (c instanceof java.awt.Container k) {
         k.doLayout();
         for (java.awt.Component child : k.getComponents()) {
            layoutAll(child);
         }
      }
   }
}
