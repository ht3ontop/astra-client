package com.astra.gametest;

import com.astra.QuickStart;
import com.astra.gui.AstraScreen;
import com.astra.gui.GetStartedScreen;
import com.astra.gui.QuickTour;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.screens.TitleScreen;

/**
 * ASTRA_ONLY=quickstart: the quick start guide (every card) and the guided tour (its steps) in Glass, Graphite and
 * Classic at 1280x720 and 854x480, plus the checks that an existing player never gets the guide and that a new
 * player gets the colour pick and then the guide on the title screen.
 */
final class QuickStartTest {
   private static final String[] LOOKS = {"glass", "graphite", "classic"};

   private QuickStartTest() {
   }

   private static void log(String s) {
      System.out.println("[astra-test] quickstart: " + s);
   }

   private static void size(ClientGameTestContext context, int w, int h) {
      context.runOnClient(client -> {
         client.getWindow().setWindowed(w, h);
         client.options.guiScale().set(0);
         client.resizeDisplay();
      });
      context.waitTicks(5);
   }

   static void run(ClientGameTestContext context) {
      context.waitFor(client -> client.getOverlay() == null);
      int lookBefore = context.computeOnClient(c -> com.astra.MenuTheme.menuLook);
      // No "copied to the clipboard" preview card over the shots.
      context.runOnClient(c -> com.astra.Effects.screenshotPreview = false);
      checks(context);

      int[][] sizes = {{1280, 720}, {854, 480}};
      for (int[] sz : sizes) {
         size(context, sz[0], sz[1]);
         for (int look = 0; look < 3; look++) {
            int lk = look;
            context.runOnClient(client -> com.astra.MenuTheme.menuLook = lk);
            // Every card of the guide.
            for (int p = 0; p < 5; p++) {
               int page = p;
               context.runOnClient(client -> client.setScreen(new GetStartedScreen(new TitleScreen(), page)));
               context.waitTicks(14);
               context.takeScreenshot("qs-guide-" + sz[0] + "-" + LOOKS[lk] + "-" + (page + 1));
            }

            // The tour: all steps at 1280x720, a few at 854x480.
            int[] steps = sz[0] == 1280 ? new int[]{0, 1, 2, 3, 4, 5, 6, 7, 8} : new int[]{0, 1, 2, 4, 6, 8};
            context.runOnClient(client -> QuickTour.start(new TitleScreen()));
            context.waitTicks(10);
            for (int st : steps) {
               context.runOnClient(client -> QuickTour.goForTest(st));
               context.waitTicks(16);
               context.takeScreenshot("qs-tour-" + sz[0] + "-" + LOOKS[lk] + "-" + (st + 1));
            }

            // Esc through the real menu ends the tour; the menu stays open.
            context.runOnClient(client -> {
               client.screen.keyPressed(new net.minecraft.client.input.KeyEvent(256, 0, 0));
               log("esc " + sz[0] + " " + LOOKS[lk] + ": tour active=" + QuickTour.activeForTest() + " screen=" + client.screen.getClass().getSimpleName());
            });
         }
      }

      size(context, 1280, 720);
      context.runOnClient(client -> {
         com.astra.MenuTheme.menuLook = lookBefore;
         client.setScreen(new TitleScreen());
      });
      context.waitTicks(5);
   }

   /** Existing player: no guide. New player: colour pick, then the guide. Clicks through the guide into the tour. */
   private static void checks(ClientGameTestContext context) {
      context.runOnClient(client -> {
         Path cfg = FabricLoader.getInstance().getConfigDir();
         long start = QuickStart.gameStartForTest();
         log("game start " + start + " (now " + System.currentTimeMillis() + ")");
         // The test game starts with a fresh config folder: at its first title screen Astra decided "new player".
         log("decided at this game's first title screen: shown=" + QuickStart.savedShownForTest() + " (false = new player)");
         log("existing check on the test config now: " + QuickStart.existingReason(cfg, start));
         try {
            Path tmp = Files.createTempDirectory("astra-qs");
            log("existing check on an empty config: " + QuickStart.existingUser(tmp, start));
            Files.createDirectories(tmp.resolve("astra"));
            Files.writeString(tmp.resolve("astra").resolve("hud.json"), "{}");
            log("existing check on a config made during this start: " + QuickStart.existingUser(tmp, start));
            Files.writeString(tmp.resolve("astra").resolve("tour_done.txt"), "1");
            log("existing check with the old tour file: " + QuickStart.existingUser(tmp, start));
            try (var s = Files.walk(tmp)) {
               s.sorted(java.util.Comparator.reverseOrder()).forEach(p -> p.toFile().delete());
            }
         } catch (Exception e) {
            log("temp check failed: " + e);
         }

         // An existing player: a config file from an earlier start (a day old), no quick start state yet.
         try {
            Files.deleteIfExists(cfg.resolve("astra").resolve("quickstart.json"));
            Path old = cfg.resolve("astra_effects.json");
            if (!Files.exists(old)) {
               Files.writeString(old, "{}");
            }

            Files.setLastModifiedTime(old, java.nio.file.attribute.FileTime.fromMillis(System.currentTimeMillis() - 86_400_000L));
         } catch (Exception e) {
            log("could not make the old config: " + e);
         }

         QuickStart.resetForTest();
         QuickStart.forceForTest = true;
         log("existing player: reason=" + QuickStart.existingReason(cfg, start) + " due=" + QuickStart.due() + " saved shown=" + QuickStart.savedShownForTest());
         client.setScreen(new TitleScreen());
      });
      context.waitTicks(120);
      context.runOnClient(client -> log("existing player, title after 6 s: " + client.screen.getClass().getSimpleName()));
      context.takeScreenshot("qs-existing-title");

      // A new player: the colour pick opens by itself on the title screen, its Skip leads into the guide.
      context.runOnClient(client -> {
         QuickStart.dueForTest(true);
         client.setScreen(new TitleScreen());
      });
      context.waitTicks(40);
      context.runOnClient(client -> log("new player, title after 2 s: " + client.screen.getClass().getSimpleName() + " due now=" + QuickStart.due()));
      context.takeScreenshot("qs-new-colour");
      context.runOnClient(client -> client.screen.onClose());
      context.waitTicks(14);
      context.runOnClient(client -> log("after the colour pick: " + client.screen.getClass().getSimpleName()));
      context.takeScreenshot("qs-new-guide");
      // Next x4 with the keyboard, then the tour from the last card.
      context.runOnClient(client -> {
         for (int i = 0; i < 4; i++) {
            client.screen.keyPressed(new net.minecraft.client.input.KeyEvent(262, 0, 0));
         }

         log("guide card after 4x Right: " + (client.screen instanceof GetStartedScreen g ? g.pageForTest() + 1 : -1));
         client.screen.keyPressed(new net.minecraft.client.input.KeyEvent(257, 0, 0));
      });
      context.waitTicks(10);
      context.runOnClient(client -> log("after Take the tour: screen=" + client.screen.getClass().getSimpleName() + " tour=" + QuickTour.activeForTest()));
      context.runOnClient(client -> {
         client.screen.keyPressed(new net.minecraft.client.input.KeyEvent(256, 0, 0));
         log("after Esc: screen=" + client.screen.getClass().getSimpleName() + " tour=" + QuickTour.activeForTest()
            + " (menu " + (client.screen instanceof AstraScreen) + ")");
         client.setScreen(new TitleScreen());
      });
      context.waitTicks(40);
      context.runOnClient(client -> log("title again after the guide: " + client.screen.getClass().getSimpleName()));
   }
}
