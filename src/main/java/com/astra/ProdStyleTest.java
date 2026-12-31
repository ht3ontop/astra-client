package com.astra;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * prodClient with ASTRA_PRODTEST_STYLES=1 (the 26.x ports have no runnable game test): in the prod test world a few
 * inventory (GUI) styles are applied like the Apply button does, one after the other. Each time it logs whether Apply
 * finished, how it went on (live / full reload), what the game loads for the inventory picture, and takes a
 * screenshot of the open inventory into run/styletest/.
 */
final class ProdStyleTest {
   private static final Logger LOGGER = LoggerFactory.getLogger("Astra");
   private static final String INV = "textures/gui/container/inventory.png";

   private ProdStyleTest() {
   }

   static boolean wanted() {
      return System.getenv("ASTRA_PRODTEST_STYLES") != null;
   }

   static void run(Minecraft mc) throws Exception {
      Map<Category, List<Variant>> vars = VariantRegistry.reloadNow();
      List<Variant> gui = vars.getOrDefault(Category.GUI, List.of());
      List<Variant> pick = new ArrayList<>();
      int packs = 0;
      for (Variant v : gui) {
         if (v instanceof Variant.PackVariant && packs < 3) {
            pick.add(v);
            packs++;
         }
      }

      for (Variant v : gui) {
         if (v instanceof Variant.StyleVariant && pick.size() < packs + 1) {
            pick.add(v);
         }
      }

      for (Variant v : gui) {
         if (v instanceof Variant.Vanilla) {
            pick.add(v);
            break;
         }
      }

      if (!pick.isEmpty() && pick.get(0) instanceof Variant.PackVariant) {
         pick.add(pick.get(0)); // the first pack again, after the others
      }

      LOGGER.info("Astra prod style test: Lag Spike Guard {}, {} GUI styles, testing {}", Effects.lagSpikeGuard, gui.size(), pick.stream().map(v -> v.id).toList());
      Path out = mc.gameDirectory.toPath().resolve("styletest");
      Files.createDirectories(out);
      // Survival: the inventory screen draws gui/container/inventory.png (creative has its own pictures).
      onMain(mc, () -> {
         mc.player.connection.sendCommand("gamemode survival");
         return null;
      });
      Thread.sleep(1500L);
      int i = 0;
      for (Variant v : pick) {
         i++;
         int live0 = LiveStyles.liveCount;
         int full0 = LiveStyles.hiddenReloads;
         Map<Category, String> sel = new EnumMap<>(Category.class);
         sel.putAll(AstraConfig.all());
         sel.put(Category.GUI, v.id);
         long t0 = System.currentTimeMillis();
         CompletableFuture<Integer> f = onMain(mc, () -> PackBuilder.applyAsync(sel, vars, AstraConfig.toggles(), AstraConfig.shieldColor(),
            AstraConfig.disabledShieldColor(), AstraConfig.cobwebOpacity()));
         while (!f.isDone() && System.currentTimeMillis() - t0 < 60_000L) {
            Thread.sleep(100L);
         }

         String done = f.isDone() ? (f.isCompletedExceptionally() ? "FAILED " + f.handle((x, e) -> String.valueOf(e)).join() : f.join() + " files")
            : "NOT DONE after 60 s (overlay " + onMain(mc, () -> String.valueOf(mc.getOverlay())) + ", reloadRunning " + onMain(mc, () -> LiveStyles.reloadRunning(mc)) + ")";
         // Settle: no reload running for a while.
         int quiet = 0;
         while (quiet < 6 && System.currentTimeMillis() - t0 < 120_000L) {
            quiet = onMain(mc, () -> LiveStyles.reloadRunning(mc)) ? 0 : quiet + 1;
            Thread.sleep(250L);
         }

         Path file = mc.getResourcePackDirectory().resolve("astra/assets/minecraft/" + INV);
         String info = onMain(mc, () -> {
            var id = net.minecraft.resources.Identifier.withDefaultNamespace(INV);
            var res = mc.getResourceManager().getResource(id);
            Object tex = mc.getTextureManager().getTexture(id);
            String px = "";
            try {
               Object pixels = tex == null ? null : tex.getClass().getMethod("getPixels").invoke(tex);
               if (pixels instanceof com.mojang.blaze3d.platform.NativeImage img && Files.isRegularFile(file)) {
                  try (com.mojang.blaze3d.platform.NativeImage want = com.mojang.blaze3d.platform.NativeImage.read(Files.readAllBytes(file))) {
                     int same = 0;
                     int n = 0;
                     for (int y = 0; y < Math.min(166, want.getHeight()); y += 7) {
                        for (int x = 0; x < Math.min(176, want.getWidth()); x += 7) {
                           n++;
                           same += com.astra.compat.Gui.px(img, x * img.getWidth() / want.getWidth(), y * img.getHeight() / want.getHeight()) == com.astra.compat.Gui.px(want, x, y) ? 1 : 0;
                        }
                     }
                     px = ", texture pixels = pack file " + same + "/" + n;
                  }
               }
            } catch (Exception e) {
               px = ", pixels " + e;
            }
            return "pack file " + Files.isRegularFile(file) + ", top pack " + res.map(r -> r.sourcePackId()).orElse("none") + ", texture "
               + (tex == null ? "null" : tex.getClass().getSimpleName() + "@" + Integer.toHexString(System.identityHashCode(tex))) + px;
         });
         LOGGER.info("Astra prod style test: {}/{} {} [{}] apply {} in {} ms, live {}, full reload {} ({}), {}", i, pick.size(), v.name, v.id, done,
            System.currentTimeMillis() - t0, LiveStyles.liveCount - live0, LiveStyles.hiddenReloads - full0, LiveStyles.lastRefusal, info);
         String name = i + "_" + v.id.replaceAll("[^A-Za-z0-9_.-]", "_");
         onMain(mc, () -> {
            mc.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player));
            return null;
         });
         Thread.sleep(3000L);
         CompletableFuture<Boolean> shot = new CompletableFuture<>();
         onMain(mc, () -> {
            net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget(), img -> {
               try (img) {
                  img.writeToFile(out.resolve(name + ".png"));
                  shot.complete(true);
               } catch (Exception e) {
                  LOGGER.warn("Astra prod style test: screenshot failed: {}", e.toString());
                  shot.complete(false);
               }
            });
            return null;
         });
         shot.get(20, TimeUnit.SECONDS);
         onMain(mc, () -> {
            ScreenGuard.input();
            mc.setScreen(null);
            return null;
         });
         Thread.sleep(300L);
      }

      onMain(mc, () -> {
         mc.player.connection.sendCommand("gamemode creative");
         return null;
      });

      // Back to the player's own looks.
      onMain(mc, () -> PackBuilder.applyAsync(AstraConfig.all(), vars, AstraConfig.toggles(), AstraConfig.shieldColor(), AstraConfig.disabledShieldColor(),
         AstraConfig.cobwebOpacity()));
      Thread.sleep(3000L);
      LOGGER.info("Astra prod style test: done");
   }

   private static <T> T onMain(Minecraft mc, Supplier<T> s) {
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
