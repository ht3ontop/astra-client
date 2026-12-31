package com.astra.gametest;

import com.astra.Category;
import com.astra.Variant;
import com.mojang.blaze3d.platform.NativeImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.repository.PackRepository;

/**
 * ASTRA_ONLY=styleedge: Apply of the inventory (GUI) style in situations styleapplyall doesn't cover:
 * 1. another resource pack with its own inventory picture lies ABOVE Astra's pack (a PvP pack enabled later),
 * 2. the player switched Astra's pack off in the vanilla pack screen,
 * 3. a picked style that isn't there (not downloaded yet / no connection): Apply must say so.
 * After each Apply a full reload runs (like a restart or joining a server) and the pack that gives the game its
 * inventory picture must be Astra's. Result: run/styleedge_result.txt
 */
final class StyleEdgeTest {
   private static final Path RUN = Path.of("C:/Users/ht3ontop/Claude/medc/run");
   private static final String COVER = "zz_astra_edge_cover";
   private static final String INV = "textures/gui/container/inventory.png";
   private static final StringBuilder REPORT = new StringBuilder();

   private StyleEdgeTest() {
   }

   private static void log(String s) {
      System.out.println("[astra-test] styleedge: " + s);
      REPORT.append(s).append('\n');
   }

   static void run(ClientGameTestContext context) {
      context.waitFor(c -> c.getOverlay() == null, 20 * 300);
      CompletableFuture<Map<Category, List<Variant>>> scan = CompletableFuture.supplyAsync(com.astra.VariantRegistry::reloadNow);
      context.waitFor(c -> scan.isDone(), 20 * 600);
      Map<Category, List<Variant>> vars = scan.join();
      Path cover = null;
      try (var sp = context.worldBuilder().create()) {
         sp.getClientWorld().waitForChunksRender();
         context.runOnClient(c -> com.astra.Effects.screenshotPreview = false);
         Map<Category, String> sel = new EnumMap<>(Category.class);
         for (Category c : Category.values()) {
            sel.put(c, "vanilla");
         }

         // 1. A pack with its own (magenta) inventory above Astra's.
         cover = context.computeOnClient(c -> c.getResourcePackDirectory().resolve(COVER));
         writeCoverPack(cover);
         context.runOnClient(c -> {
            PackRepository m = c.getResourcePackRepository();
            m.reload();
            List<String> ids = new ArrayList<>(m.getSelectedIds());
            ids.remove("file/" + COVER);
            ids.add("file/" + COVER);
            m.setSelected(ids);
            c.options.updateResourcePacks(m);
         });
         settle(context);
         log("before: order " + order(context) + ", inventory from " + invSource(context));
         String r1 = applyCheck(context, sel, vars, "style:gui_dark", "pack above Astra's");
         context.setScreen(() -> new net.minecraft.client.gui.screens.inventory.InventoryScreen(Minecraft.getInstance().player));
         context.waitTicks(10);
         context.takeScreenshot("styleedge_inventory_over_pack");
         context.setScreen(() -> null);

         // 2. Astra's pack switched off by the player.
         context.runOnClient(c -> {
            PackRepository m = c.getResourcePackRepository();
            List<String> ids = new ArrayList<>(m.getSelectedIds());
            ids.remove("file/astra");
            m.setSelected(ids);
            c.options.updateResourcePacks(m);
         });
         settle(context);
         log("astra switched off: order " + order(context) + ", inventory from " + invSource(context));
         String r2 = applyCheck(context, sel, vars, "style:gui_clear", "astra pack switched off");

         // 3. A picked style that isn't there.
         sel.put(Category.GUI, "pack:astra_edge_missing_style");
         CompletableFuture<?>[] f = new CompletableFuture[1];
         context.runOnClient(c -> f[0] = apply(sel, vars));
         context.waitFor(c -> f[0].isDone(), 20 * 300);
         settle(context);
         String notice = com.astra.PackBuilder.lastNotice;
         String r3 = (notice != null && notice.contains("not found") || notice != null && notice.contains("Style not found") ? "PASS" : "FAIL") + " notice: " + notice;
         log("missing style: " + r3);
         log("RESULT: above=" + r1.split(" ")[0] + " off=" + r2.split(" ")[0] + " missing=" + r3.split(" ")[0]);
      } catch (Exception e) {
         log("FAIL exception " + e);
      } finally {
         // Back to the player's own looks, the test pack gone.
         Path cv = cover;
         context.runOnClient(c -> {
            PackRepository m = c.getResourcePackRepository();
            List<String> ids = new ArrayList<>(m.getSelectedIds());
            ids.remove("file/" + COVER);
            m.setSelected(ids);
            c.options.updateResourcePacks(m);
            com.astra.PackBuilder.applyAsync(com.astra.AstraConfig.all(), vars, com.astra.AstraConfig.toggles(), com.astra.AstraConfig.shieldColor(),
               com.astra.AstraConfig.disabledShieldColor(), com.astra.AstraConfig.cobwebOpacity());
         });
         settle(context);
         try {
            if (cv != null) {
               try (var w = Files.walk(cv)) {
                  for (Path p : w.sorted(java.util.Comparator.reverseOrder()).toList()) {
                     Files.deleteIfExists(p);
                  }
               }
            }
         } catch (Exception ignored) {
         }

         try {
            Files.writeString(RUN.resolve("styleedge_result.txt"), REPORT.toString());
         } catch (Exception ignored) {
         }
      }
   }

   private static String applyCheck(ClientGameTestContext context, Map<Category, String> sel, Map<Category, List<Variant>> vars, String style, String what) {
      sel.put(Category.GUI, style);
      CompletableFuture<?>[] f = new CompletableFuture[1];
      context.runOnClient(c -> f[0] = apply(sel, vars));
      context.waitFor(c -> f[0].isDone(), 20 * 300);
      settle(context);
      String afterApply = invSource(context);
      boolean live = astraInventoryShown(context);
      // Like a restart / joining a server: everything loads from the packs again.
      context.runOnClient(Minecraft::reloadResourcePacks);
      settle(context);
      String afterReload = invSource(context);
      boolean shown = astraInventoryShown(context);
      boolean ok = "file/astra".equals(afterReload) && shown;
      String r = (ok ? "PASS" : "FAIL") + " " + what + ": after Apply from " + afterApply + " (drawn=" + live + "), after reload from " + afterReload
         + " (drawn=" + shown + "), order " + order(context) + ", notice " + com.astra.PackBuilder.lastNotice;
      log(r);
      return r;
   }

   private static CompletableFuture<Integer> apply(Map<Category, String> sel, Map<Category, List<Variant>> vars) {
      return com.astra.PackBuilder.applyAsync(sel, vars, com.astra.AstraConfig.toggles(), com.astra.AstraConfig.shieldColor(), com.astra.AstraConfig.disabledShieldColor(),
         com.astra.AstraConfig.cobwebOpacity());
   }

   /** The pack the game reads the inventory picture from (topmost). */
   private static String invSource(ClientGameTestContext context) {
      return context.computeOnClient(c -> {
         var stack = c.getResourceManager().getResourceStack(Identifier.withDefaultNamespace(INV));
         return stack.isEmpty() ? "none" : stack.get(stack.size() - 1).sourcePackId();
      });
   }

   /** The texture the inventory screen draws is not the magenta of the cover pack (read from the loaded texture's pixels if kept). */
   private static boolean astraInventoryShown(ClientGameTestContext context) {
      return context.computeOnClient(c -> {
         var tex = c.getTextureManager().getTexture(Identifier.withDefaultNamespace(INV));
         if (tex instanceof net.minecraft.client.renderer.texture.DynamicTexture d && d.getPixels() != null) {
            return com.astra.compat.Gui.px(d.getPixels(), 100, 40) != 0xFFFF00FF;
         }

         // Loaded from the packs: what the game loads is the topmost pack's file.
         var stack = c.getResourceManager().getResourceStack(Identifier.withDefaultNamespace(INV));
         return !stack.isEmpty() && !stack.get(stack.size() - 1).sourcePackId().equals("file/" + COVER);
      });
   }

   private static String order(ClientGameTestContext context) {
      return context.computeOnClient(c -> {
         List<String> ids = new ArrayList<>(c.getResourcePackRepository().getSelectedIds());
         ids.removeIf(id -> !id.startsWith("file/"));
         return ids.toString();
      });
   }

   private static void writeCoverPack(Path dir) throws Exception {
      Path tex = dir.resolve("assets/minecraft/" + INV);
      Files.createDirectories(tex.getParent());
      Files.writeString(dir.resolve("pack.mcmeta"),
         "{\"pack\":{\"description\":\"Astra edge test\",\"pack_format\":75,\"min_format\":75,\"max_format\":75}}");
      try (NativeImage img = new NativeImage(256, 256, true)) {
         for (int y = 0; y < 256; y++) {
            for (int x = 0; x < 256; x++) {
               com.astra.compat.Gui.setPx(img, x, y, 0xFFFF00FF);
            }
         }

         img.writeToFile(tex);
      }
   }

   private static void settle(ClientGameTestContext context) {
      for (int k = 0; k < 3; k++) {
         context.waitFor(c -> c.getOverlay() == null, 20 * 180);
         context.waitTicks(4);
      }
   }
}
