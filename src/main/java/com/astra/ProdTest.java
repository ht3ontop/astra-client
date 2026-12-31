package com.astra;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * ./gradlew prodClient: the finished jar in a normal client. It creates and enters a fresh flat creative world,
 * walks through the Astra menu in it, stays a while, leaves to the title screen and quits. "client started fine"
 * is only logged when the player really was in the world; otherwise "world join FAILED" plus the cause.
 */
final class ProdTest {
   private static final Logger LOGGER = LoggerFactory.getLogger("Astra");
   static final String WORLD = "astra_prodtest";
   private static final long JOIN_TIMEOUT_MS = 60_000L;
   /** Set once the test passed or logged its failure; the game exiting before that (a crash) is a failure too. */
   private static volatile boolean finished;

   private ProdTest() {
   }

   static void register() {
      String secs = System.getProperty("astra.prodtest.seconds");
      if (secs == null) {
         return;
      }

      long seconds = Long.parseLong(secs);
      Runtime.getRuntime().addShutdownHook(new Thread(() -> {
         if (!finished) {
            // The logger may already be shut down here: straight to the console (the prodClient log).
            System.out.println("Astra prod test: world join FAILED: the game exited (crashed?) before the test finished");
         }
      }, "Astra prod test exit check"));
      // The longest gap between two client ticks in a world: a freeze or a long hitch shows up here.
      long[] tick = {0L, 0L};
      ClientTickEvents.END_CLIENT_TICK.register(mc -> {
         long now = System.nanoTime();
         if (tick[0] != 0L && mc.level != null) {
            tick[1] = Math.max(tick[1], now - tick[0]);
         }

         tick[0] = mc.level != null ? now : 0L;
      });
      ClientLifecycleEvents.CLIENT_STARTED.register(mc -> {
         Thread t = new Thread(() -> {
            try {
               run(mc, seconds, tick);
            } catch (Throwable e) {
               fail(mc, "test thread: " + e);
               LOGGER.error("Astra prod test: test thread failed", e);
            }
         }, "Astra prod test");
         t.setDaemon(true);
         t.start();
      });
   }

   private static void run(Minecraft mc, long seconds, long[] tick) throws Exception {
      // Wait for the resource load at start to end (the title screen is up then).
      long until = System.currentTimeMillis() + 120_000L;
      while (onMain(mc, () -> mc.getOverlay() != null || mc.screen == null)) {
         if (System.currentTimeMillis() > until) {
            fail(mc, "the title screen never came up (overlay " + onMain(mc, () -> String.valueOf(mc.getOverlay())) + ")");
            return;
         }

         Thread.sleep(250L);
      }

      Thread.sleep(2000L);
      Path dir = mc.getLevelSource().getBaseDir().resolve(WORLD);
      deleteWorld(dir);
      LOGGER.info("Astra prod test: creating world {}", WORLD);
      long start = System.currentTimeMillis();
      String[] createError = {null};
      mc.execute(() -> {
         try {
            createWorld(mc);
         } catch (Throwable e) {
            LOGGER.error("Astra prod test: world creation threw", e);
            createError[0] = e.toString();
         }
      });
      // In the world: a level and a player, the integrated server ticking and the loading screen gone.
      while (!onMain(mc, () -> inWorld(mc))) {
         if (createError[0] != null) {
            fail(mc, "world creation threw " + createError[0]);
            return;
         }

         if (System.currentTimeMillis() - start > JOIN_TIMEOUT_MS) {
            fail(mc, "not in the world after " + JOIN_TIMEOUT_MS / 1000L + " s (" + state(mc) + ")");
            return;
         }

         Thread.sleep(250L);
      }

      LOGGER.info("Astra prod test: world joined ({}) after {} ms", WORLD, System.currentTimeMillis() - start);
      if (ProdStyleTest.wanted()) {
         try {
            ProdStyleTest.run(mc);
         } catch (Throwable e) {
            LOGGER.error("Astra prod style test failed", e);
         }
      }
      // Halfway through, walk through every page of the Astra menu once (in the world).
      Thread.sleep(seconds * 500L);
      for (String nav : new String[]{"MODULES", "EFFECTS", "LOOKS", "DESIGN", "SETTINGS", "SOCIAL", "WARDROBE", "PROFILES"}) {
         mc.execute(() -> {
            try {
               if (!(mc.screen instanceof com.astra.gui.AstraScreen)) {
                  mc.setScreen(new com.astra.gui.AstraScreen(null));
               }

               ((com.astra.gui.AstraScreen)mc.screen).goNavForTest(nav);
            } catch (Throwable e) {
               LOGGER.error("Astra prod test: menu page {} failed", nav, e);
            }
         });
         Thread.sleep(1200L);
      }

      mc.execute(() -> mc.setScreen(null));
      Thread.sleep(1000L);
      resetKeysAndClose(mc);
      Thread.sleep(Math.max(2000L, seconds * 500L - 8 * 1200L));
      if (!onMain(mc, () -> mc.level != null && mc.player != null)) {
         fail(mc, "dropped out of the world (" + state(mc) + ")");
         return;
      }

      onMain(mc, () -> {
         // Loads every mixin target once, so a target that's missing in this Minecraft version shows up now.
         try {
            org.spongepowered.asm.mixin.MixinEnvironment.getCurrentEnvironment().audit();
         } catch (Throwable e) {
            LOGGER.error("Astra prod test: mixin audit failed", e);
         }

         LOGGER.info("Astra prod test: longest tick gap in a world {} ms, {} mods loaded", tick[1] / 1_000_000L, FabricLoader.getInstance().getAllMods().size());
         return null;
      });
      // Leave to the title screen first (a direct stop in a world hung the integrated server), let the
      // world finish saving (Fast Quit saves in the background), then quit.
      LOGGER.info("Astra prod test: leaving the world");
      onMain(mc, () -> {
         mc.disconnectFromWorld(net.minecraft.network.chat.Component.literal("Astra prod test"));
         return null;
      });
      long left = System.currentTimeMillis();
      while (onMain(mc, () -> mc.level != null || mc.getSingleplayerServer() != null) || !com.astra.fastquit.FastQuit.savingWorlds.isEmpty()) {
         if (System.currentTimeMillis() - left > 60_000L) {
            fail(mc, "leaving the world did not finish in 60 s (" + state(mc) + ", " + com.astra.fastquit.FastQuit.savingWorlds.size() + " saving)");
            return;
         }

         Thread.sleep(250L);
      }

      LOGGER.info("Astra prod test: left the world after {} ms", System.currentTimeMillis() - left);
      deleteWorld(dir);
      finished = true;
      LOGGER.info("Astra prod test: client started fine, quitting");
      quit(mc);
   }

   /**
    * Controls "Reset Keys" (every key back to its default), then a screen is opened and closed in the world: closing
    * grabs the mouse and runs KeyMapping.setAll, which crashed on 26.3 for keys whose default was -1. setAll is also
    * called directly (grabMouse skips it while the window is in the background). The player's keys are put back after.
    */
   private static void resetKeysAndClose(Minecraft mc) {
      onMain(mc, () -> {
         var keys = mc.options.keyMappings;
         var saved = new com.mojang.blaze3d.platform.InputConstants.Key[keys.length];
         int negative = 0;
         try {
            for (int i = 0; i < keys.length; i++) {
               saved[i] = net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper.getBoundKeyOf(keys[i]);
               keys[i].setKey(keys[i].getDefaultKey());
               if (keys[i].getDefaultKey().getValue() < 0) {
                  negative++;
               }
            }

            net.minecraft.client.KeyMapping.resetMapping();
            mc.setScreen(new com.astra.gui.AstraScreen(null));
            mc.setScreen(null);
            net.minecraft.client.KeyMapping.setAll();
            LOGGER.info("Astra prod test: keys reset to defaults and screen closed fine ({} keys, {} default below 0)", keys.length, negative);
         } catch (Throwable e) {
            LOGGER.error("Astra prod test: reset keys + close screen failed", e);
         } finally {
            for (int i = 0; i < keys.length; i++) {
               if (saved[i] != null) {
                  keys[i].setKey(saved[i]);
               }
            }

            net.minecraft.client.KeyMapping.resetMapping();
         }

         return null;
      });
   }

   private static void createWorld(Minecraft mc) {
      net.minecraft.world.level.WorldDataConfiguration data = net.minecraft.world.level.WorldDataConfiguration.DEFAULT;
      //#if MC >= 26.2
      //$$ net.minecraft.world.level.LevelSettings settings = new net.minecraft.world.level.LevelSettings(WORLD, net.minecraft.world.level.GameType.CREATIVE,
      //$$    new net.minecraft.world.level.LevelSettings.DifficultySettings(net.minecraft.world.Difficulty.PEACEFUL, false, false), true, data);
      //#else
      net.minecraft.world.level.LevelSettings settings = new net.minecraft.world.level.LevelSettings(WORLD, net.minecraft.world.level.GameType.CREATIVE, false,
         net.minecraft.world.Difficulty.PEACEFUL, true, new net.minecraft.world.level.gamerules.GameRules(data.enabledFeatures()), data);
      //#endif
      mc.createWorldOpenFlows().createFreshLevel(WORLD, settings, new net.minecraft.world.level.levelgen.WorldOptions(0L, false, false),
         registries -> registries.lookupOrThrow(net.minecraft.core.registries.Registries.WORLD_PRESET)
            .getOrThrow(net.minecraft.world.level.levelgen.presets.WorldPresets.FLAT).value().createWorldDimensions(),
         new net.minecraft.client.gui.screens.TitleScreen());
   }

   private static boolean inWorld(Minecraft mc) {
      var server = mc.getSingleplayerServer();
      return mc.level != null && mc.player != null && server != null && server.getTickCount() > 20
         && !(mc.screen instanceof net.minecraft.client.gui.screens.LevelLoadingScreen);
   }

   private static String state(Minecraft mc) {
      return onMain(mc, () -> "screen " + (mc.screen == null ? "none" : mc.screen.getClass().getName())
         + ", level " + (mc.level != null) + ", player " + (mc.player != null) + ", server " + (mc.getSingleplayerServer() != null));
   }

   private static void fail(Minecraft mc, String cause) {
      finished = true;
      LOGGER.error("Astra prod test: world join FAILED: {}", cause);
      quit(mc);
   }

   private static void quit(Minecraft mc) {
      // A quit that hangs must not leave the test game running forever.
      Thread guard = new Thread(() -> {
         try {
            Thread.sleep(90_000L);
         } catch (InterruptedException e) {
            return;
         }

         LOGGER.error("Astra prod test: quitting hung for 90 s, halting");
         Runtime.getRuntime().halt(3);
      }, "Astra prod test quit guard");
      guard.setDaemon(true);
      guard.start();
      mc.execute(mc::stop);
   }

   private static void deleteWorld(Path dir) {
      if (!Files.exists(dir)) {
         return;
      }

      try (var files = Files.walk(dir)) {
         files.sorted(Comparator.reverseOrder()).forEach(p -> p.toFile().delete());
      } catch (Exception e) {
         LOGGER.warn("Astra prod test: could not delete {}: {}", dir, e.toString());
      }
   }

   /** Runs on the render thread and waits for the answer (up to 60 s). */
   private static <T> T onMain(Minecraft mc, Supplier<T> s) {
      if (mc.isSameThread()) {
         return s.get();
      }

      CompletableFuture<T> f = new CompletableFuture<>();
      mc.execute(() -> {
         try {
            f.complete(s.get());
         } catch (Throwable e) {
            f.completeExceptionally(e);
         }
      });
      try {
         return f.get(60, TimeUnit.SECONDS);
      } catch (Exception e) {
         throw new RuntimeException("render thread did not answer: " + e, e);
      }
   }
}
