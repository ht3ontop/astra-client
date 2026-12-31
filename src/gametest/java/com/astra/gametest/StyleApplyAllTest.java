package com.astra.gametest;

import com.astra.Category;
import com.astra.Variant;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.GpuTexture;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicInteger;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.Identifier;

/**
 * ASTRA_ONLY=styleapplyall: every style of the Looks page (bundled, uploads, resource packs, public packs and the
 * Astra server's styles) is applied like the Apply button does, one after the other, and then checked in the game
 * itself: the pictures the style puts into Astra's pack are read back from the GPU (the atlas sprite, or the texture
 * of its own) and compared with the pack's file. A style passes when what the game draws is the style's picture.
 * Also: with a pack sky on and off, Apply pressed twice quickly, and Apply while a reload is already running.
 * The result goes to run/styleapply_result.txt. run/styleapply_n.txt (a number) tests only that many styles, spread
 * evenly over the list (0 or no file = all).
 */
final class StyleApplyAllTest {
   private static final Path RUN = Path.of("C:/Users/ht3ontop/Claude/medc/run");
   private static final StringBuilder REPORT = new StringBuilder();

   private StyleApplyAllTest() {
   }

   private static void log(String s) {
      System.out.println("[astra-test] styleapply: " + s);
      synchronized (REPORT) {
         REPORT.append(s).append('\n');
      }
   }

   private record Item(Category cat, Variant v, String where) {
   }

   static void run(ClientGameTestContext context) {
      context.waitFor(c -> c.getOverlay() == null, 20 * 300);
      // The Astra server's styles: checked and downloaded like when the menu opens.
      context.runOnClient(c -> com.astra.AstraStyles.refresh(true));
      context.waitTicks(5);
      context.waitFor(c -> !com.astra.AstraStyles.syncing(), 20 * 1200);
      CompletableFuture<Map<Category, List<Variant>>> scan = CompletableFuture.supplyAsync(com.astra.VariantRegistry::reloadNow);
      context.waitFor(c -> scan.isDone(), 20 * 600);
      Map<Category, List<Variant>> vars = scan.join();
      CompletableFuture<?> skies = CompletableFuture.runAsync(() -> {
         while (com.astra.PackSky.skies() == null) {
            try {
               Thread.sleep(200L);
            } catch (InterruptedException e) {
               return;
            }
         }
      });
      context.waitFor(c -> skies.isDone(), 20 * 600);

      List<Item> all = new ArrayList<>();
      Set<String> seen = new LinkedHashSet<>();
      for (Category c : Category.values()) {
         if (c == Category.SKY || c == Category.TOTEM_SIZE || vars.get(c) == null) {
            continue;
         }

         for (Variant v : vars.get(c)) {
            if (v instanceof Variant.PackVariant pv) {
               String key = pv.pack.path() == null ? pv.id : pv.pack.path().toString();
               if (seen.add(key)) {
                  all.add(new Item(c, v, where(pv)));
               }
            }
         }
      }

      int n = 0;
      try {
         Path f = RUN.resolve("styleapply_n.txt");
         n = Files.isRegularFile(f) ? Integer.parseInt(Files.readString(f).trim()) : 0;
      } catch (Exception ignored) {
      }

      // run/styleapply_only.txt (category names, comma separated) tests only those categories
      try {
         Path f = RUN.resolve("styleapply_only.txt");
         String want = Files.isRegularFile(f) ? Files.readString(f).trim() : "";
         if (!want.isEmpty()) {
            java.util.Set<String> keep = new java.util.HashSet<>(java.util.Arrays.asList(want.toUpperCase().split("\\s*,\\s*")));
            all.removeIf(it -> !keep.contains(String.valueOf(it.cat())));
         }
      } catch (Exception ignored) {
      }

      List<Item> items = new ArrayList<>();
      if (n <= 0 || n >= all.size()) {
         items.addAll(all);
      } else {
         for (int i = 0; i < n; i++) {
            items.add(all.get((int)((long)i * all.size() / n)));
         }
      }

      String skyBefore = com.astra.PackSky.selected();
      List<com.astra.PackSky.Sky> skyList = com.astra.PackSky.skies();
      String sky = skyBefore != null && !skyBefore.equals("none") ? skyBefore : skyList == null || skyList.isEmpty() ? null : skyList.get(0).key();
      log("styles on the Looks page: " + all.size() + " (testing " + items.size() + "), pack skies " + (skyList == null ? 0 : skyList.size()) + ", sky used " + sky);

      try (var sp = context.worldBuilder().create()) {
         sp.getClientWorld().waitForChunksRender();
         sp.getServer().runCommand("time set noon");
         context.runOnClient(c -> com.astra.Effects.screenshotPreview = false);
         context.waitTicks(10);

         Map<Category, String> sel = new EnumMap<>(Category.class);
         for (Category c : Category.values()) {
            sel.put(c, "vanilla");
         }

         // 1. Every style (or the sample) with a pack sky on (as most players have it).
         setSky(context, sky);
         List<String> fails = new ArrayList<>();
         AtomicInteger pass = new AtomicInteger();
         int skipped = 0;
         int i = 0;
         for (Item it : items) {
            i++;
            String r = applyAndCheck(context, sel, vars, it.cat, it.v);
            String line = (i + "/" + items.size()) + " " + it.where + " | " + it.v.name + " [" + it.cat + "] " + r;
            if (r.startsWith("PASS")) {
               pass.incrementAndGet();
            } else if (r.startsWith("SKIP")) {
               skipped++;
            } else {
               fails.add(line);
            }

            log(line);
         }

         log("SWEEP with pack sky: " + pass.get() + " passed, " + fails.size() + " failed, " + skipped + " not checkable, of " + items.size());

         // 2. Without a pack sky: a smaller spread.
         setSky(context, "none");
         int noSkyFails = 0;
         int step = Math.max(1, items.size() / 40);
         for (int k = 0; k < items.size(); k += step) {
            Item it = items.get(k);
            String r = applyAndCheck(context, sel, vars, it.cat, it.v);
            log("nosky " + it.where + " | " + it.v.name + " [" + it.cat + "] " + r);
            noSkyFails += r.startsWith("FAIL") ? 1 : 0;
         }

         log("SWEEP without pack sky: " + noSkyFails + " failed");
         setSky(context, sky);

         // 3. Apply twice quickly, 4. Apply while a reload runs, 5. Apply again right after a full reload started.
         List<Item> pick = new ArrayList<>();
         for (int k = 0; k < items.size() && pick.size() < 24; k += Math.max(1, items.size() / 24)) {
            pick.add(items.get(k));
         }

         int quickFails = 0;
         for (int k = 0; k + 1 < pick.size(); k += 2) {
            Item a = pick.get(k);
            Item b = pick.get(k + 1);
            String r = twice(context, sel, vars, a, b);
            log("twice " + a.v.name + " then " + b.v.name + ": " + r);
            quickFails += r.startsWith("FAIL") ? 1 : 0;
         }

         int duringFails = 0;
         for (int k = 0; k < pick.size(); k += 2) {
            Item a = pick.get(k);
            String r = duringReload(context, sel, vars, a);
            log("during reload " + a.v.name + ": " + r);
            duringFails += r.startsWith("FAIL") ? 1 : 0;
         }

         log("QUICK: twice " + quickFails + " failed, during a reload " + duringFails + " failed");
         log("FAILED STYLES:");
         fails.forEach(StyleApplyAllTest::log);

         // Back to the player's own looks.
         setSky(context, skyBefore == null ? null : skyBefore);
         context.runOnClient(c -> com.astra.PackBuilder.applyAsync(com.astra.AstraConfig.all(), vars, com.astra.AstraConfig.toggles(), com.astra.AstraConfig.shieldColor(),
            com.astra.AstraConfig.disabledShieldColor(), com.astra.AstraConfig.cobwebOpacity()));
         settle(context);
      } finally {
         try {
            Files.writeString(RUN.resolve("styleapply_result.txt"), REPORT.toString());
         } catch (Exception e) {
            System.out.println("[astra-test] styleapply: couldn't write the result: " + e);
         }
      }
   }

   private static String where(Variant.PackVariant pv) {
      if (pv.pack.bundled) {
         return "bundled";
      }

      Path p = pv.pack.path();
      if (p == null) {
         return "?";
      }

      Path styles = com.astra.AstraStyles.dir();
      if (p.startsWith(styles)) {
         return "server/" + styles.relativize(p).getName(0);
      }

      if (p.startsWith(com.astra.PublicPacks.dir())) {
         return "public";
      }

      if (p.startsWith(com.astra.styles.CloudLooks.looksDir())) {
         return "cloud";
      }

      return pv.pack.userAdded ? "upload" : "resourcepacks";
   }

   private static void setSky(ClientGameTestContext context, String key) {
      context.runOnClient(c -> {
         if (key == null) {
            com.astra.PackSky.auto();
         } else {
            com.astra.PackSky.select(key.equals("none") ? null : key);
         }
      });
      // select() rebuilds the pack itself.
      context.waitTicks(10);
      settle(context);
   }

   /** Until no reload runs and none is waiting (a queued one starts on the next tick after the running one). */
   private static void settle(ClientGameTestContext context) {
      for (int k = 0; k < 3; k++) {
         context.waitFor(c -> c.getOverlay() == null, 20 * 180);
         context.waitTicks(4);
      }
   }

   private static CompletableFuture<Integer> apply(Minecraft c, Map<Category, String> sel, Map<Category, List<Variant>> vars) {
      return com.astra.PackBuilder.applyAsync(sel, vars, com.astra.AstraConfig.toggles(), com.astra.AstraConfig.shieldColor(), com.astra.AstraConfig.disabledShieldColor(),
         com.astra.AstraConfig.cobwebOpacity());
   }

   private static String applyAndCheck(ClientGameTestContext context, Map<Category, String> sel, Map<Category, List<Variant>> vars, Category cat, Variant v) {
      int[] before = new int[3];
      @SuppressWarnings("unchecked")
      CompletableFuture<Integer>[] f = new CompletableFuture[1];
      @SuppressWarnings("unchecked")
      Map<String, Object[]>[] was = new Map[1];
      context.runOnClient(c -> {
         before[0] = com.astra.LiveStyles.liveCount;
         before[1] = com.astra.LiveStyles.hiddenReloads;
         was[0] = before(c, cat);
         sel.put(cat, v.id);
         f[0] = apply(c, sel, vars);
      });
      context.waitFor(c -> f[0].isDone(), 20 * 300);
      settle(context);
      String how = (com.astra.LiveStyles.liveCount > before[0] ? "live" : "") + (com.astra.LiveStyles.hiddenReloads > before[1] ? "full(" + com.astra.LiveStyles.lastRefusal + ")" : "");
      if (f[0].isCompletedExceptionally()) {
         return "FAIL build failed: " + f[0].handle((x, e) -> String.valueOf(e)).join();
      }

      return check(context, cat, v, was[0], com.astra.LiveStyles.hiddenReloads > before[1]) + " via " + (how.isEmpty() ? "nothing" : how) + ", " + f[0].join() + " files";
   }

   private static String twice(ClientGameTestContext context, Map<Category, String> sel, Map<Category, List<Variant>> vars, Item a, Item b) {
      @SuppressWarnings("unchecked")
      CompletableFuture<Integer>[] f = new CompletableFuture[2];
      context.runOnClient(c -> {
         sel.put(a.cat, a.v.id);
         f[0] = apply(c, sel, vars);
         sel.put(b.cat, b.v.id);
         f[1] = apply(c, sel, vars);
      });
      context.waitFor(c -> f[0].isDone() && f[1].isDone(), 20 * 300);
      settle(context);
      String ra = check(context, a.cat, a.v);
      String rb = check(context, b.cat, b.v);
      // a and b can share a category: then only b has to show.
      boolean ok = rb.startsWith("PASS") && (a.cat == b.cat || !ra.startsWith("FAIL"));
      return (ok ? "PASS" : "FAIL") + " (first " + ra + "; second " + rb + ")";
   }

   private static String duringReload(ClientGameTestContext context, Map<Category, String> sel, Map<Category, List<Variant>> vars, Item a) {
      @SuppressWarnings("unchecked")
      CompletableFuture<Integer>[] f = new CompletableFuture[1];
      context.runOnClient(c -> {
         c.reloadResourcePacks();
         sel.put(a.cat, a.v.id);
         f[0] = apply(c, sel, vars);
      });
      context.waitFor(c -> f[0].isDone(), 20 * 300);
      settle(context);
      return check(context, a.cat, a.v);
   }

   // --- what the game draws --------------------------------------------------------------------------

   private static final class Probe {
      String path;
      List<int[]> expected = new ArrayList<>();
      int[] vanilla;
      int w;
      int h;
      GpuTexture tex;
      int x;
      int y;
      volatile int[] got;
      volatile String error;
      int[] cpu;
      boolean stale;
   }

   private static Long crc(Path f) {
      try {
         if (!Files.isRegularFile(f)) {
            return null;
         }

         java.util.zip.CRC32 c = new java.util.zip.CRC32();
         c.update(Files.readAllBytes(f));
         return c.getValue();
      } catch (Exception e) {
         return null;
      }
   }

   /** Before Apply: each picture's loaded texture (not loading it) and its file in Astra's pack. */
   private static Map<String, Object[]> before(Minecraft c, Category cat) {
      Map<String, Object[]> out = new java.util.HashMap<>();
      Path textures = c.getResourcePackDirectory().resolve("astra/assets/minecraft/textures");
      Map<Identifier, AbstractTexture> all = ((com.astra.mixin.TextureManagerAccessor)c.getTextureManager()).astra$byPath();
      for (Category.Target t : cat.targets) {
         if (t.region() == null && !t.path().startsWith("font/")) {
            out.put(t.path(), new Object[]{all.get(Identifier.withDefaultNamespace("textures/" + t.path())), crc(textures.resolve(t.path()))});
         }
      }

      return out;
   }

   /** PASS when every picture of this style in Astra's pack is what the game has on the GPU. */
   static String check(ClientGameTestContext context, Category cat, Variant v) {
      return check(context, cat, v, null, false);
   }

   private static String check(ClientGameTestContext context, Category cat, Variant v, Map<String, Object[]> before, boolean fullReload) {
      List<Probe> probes = new ArrayList<>();
      String[] early = new String[1];
      context.runOnClient(c -> {
         Path textures = c.getResourcePackDirectory().resolve("astra/assets/minecraft/textures");
         for (Category.Target t : cat.targets) {
            if (t.region() != null || t.path().startsWith("font/")) {
               continue;
            }

            Path file = textures.resolve(t.path());
            boolean styleHas;
            try (NativeImage img = v.loadImage(t)) {
               styleHas = img != null;
            } catch (Exception e) {
               styleHas = false;
            }

            if (!Files.isRegularFile(file)) {
               if (styleHas) {
                  early[0] = "FAIL not written into Astra's pack: " + t.path();
                  return;
               }

               continue;
            }

            try (NativeImage exp = NativeImage.read(Files.readAllBytes(file))) {
               Probe p = new Probe();
               p.path = t.path();
               Placed at = find(c, t.path());
               if (at != null) {
                  GpuTexture g = at.atlas.getTexture();
                  int aw = g.getWidth(0);
                  int ah = g.getHeight(0);
                  p.tex = g;
                  p.x = Math.round(at.sprite.getU0() * aw);
                  p.y = Math.round(at.sprite.getV0() * ah);
                  p.w = Math.max(1, Math.round((at.sprite.getU1() - at.sprite.getU0()) * aw));
                  p.h = Math.max(1, Math.round((at.sprite.getV1() - at.sprite.getV0()) * ah));
                  // An animated picture: any of its frames may be on screen.
                  int fh = Math.max(1, exp.getWidth() * p.h / p.w);
                  int frames = Math.max(1, exp.getHeight() / fh);
                  for (int k = 0; k < frames && k < 64; k++) {
                     p.expected.add(resize(exp, 0, k * fh, exp.getWidth(), frames == 1 ? exp.getHeight() : fh, p.w, p.h));
                  }
               } else {
                  Identifier id = Identifier.withDefaultNamespace("textures/" + t.path());
                  AbstractTexture tex = c.getTextureManager().getTexture(id);
                  GpuTexture g = tex.getTexture();
                  p.tex = g;
                  p.w = g.getWidth(0);
                  p.h = g.getHeight(0);
                  p.expected.add(resize(exp, 0, 0, exp.getWidth(), exp.getHeight(), p.w, p.h));
                  if (tex instanceof net.minecraft.client.renderer.texture.DynamicTexture d && d.getPixels() != null) {
                     // Swapped in live: its pixels are kept here.
                     NativeImage px = d.getPixels();
                     p.cpu = resize(px, 0, 0, px.getWidth(), px.getHeight(), p.w, p.h);
                  } else if (before != null && before.containsKey(t.path())) {
                     Object[] was = before.get(t.path());
                     long crcNow = crc(file);
                     // The picture changed in the pack, the game kept the same texture loaded from the old pack, and
                     // nothing reloaded everything: the old picture is still what is drawn.
                     p.stale = was[0] == tex && !java.util.Objects.equals(was[1], crcNow) && !fullReload;
                  }
               }

               byte[] van = com.astra.Variant.readVanilla(t.path());
               if (van != null) {
                  try (NativeImage vi = NativeImage.read(van)) {
                     int fh = Math.max(1, vi.getWidth() * p.h / p.w);
                     p.vanilla = resize(vi, 0, 0, vi.getWidth(), Math.min(vi.getHeight(), fh), p.w, p.h);
                  }
               }

               readBack(p);
               probes.add(p);
            } catch (Exception e) {
               early[0] = "FAIL couldn't check " + t.path() + ": " + e;
               return;
            }
         }
      });
      if (early[0] != null) {
         return early[0];
      }

      if (probes.isEmpty()) {
         return "SKIP nothing to compare (font, model or composite only)";
      }

      context.waitFor(c -> probes.stream().allMatch(p -> p.got != null || p.error != null), 20 * 30);
      StringBuilder bad = new StringBuilder();
      int same = 0;
      int unverified = 0;
      for (Probe p : probes) {
         if ("unreadable".equals(p.error)) {
            if (p.cpu != null) {
               p.got = p.cpu;
            } else if (p.stale) {
               bad.append(p.path).append(": the game kept the old texture; ");
               continue;
            } else {
               unverified++;
               continue;
            }
         } else if (p.error != null) {
            bad.append(p.path).append(": ").append(p.error).append("; ");
            continue;
         }

         double best = 0.0;
         for (int[] e : p.expected) {
            best = Math.max(best, match(e, p.got));
         }

         double van = p.vanilla == null ? -1.0 : match(p.vanilla, p.got);
         boolean styleIsVanilla = p.vanilla != null && p.expected.stream().anyMatch(e -> match(e, p.vanilla) > 0.97);
         if (styleIsVanilla) {
            same++;
            continue;
         }

         if (best < 0.9) {
            bad.append(p.path).append(String.format(" shows %.0f%% style, %.0f%% vanilla; ", best * 100.0, van * 100.0));
         }
      }

      if (bad.length() > 0) {
         return "FAIL " + bad;
      }

      if (same == probes.size()) {
         return "SKIP style looks like vanilla";
      }

      return unverified > 0 ? "PASS (" + unverified + " loaded from the pack, not readable)" : "PASS";
   }

   private record Placed(TextureAtlas atlas, TextureAtlasSprite sprite) {
   }

   private static Placed find(Minecraft mc, String tex) {
      String name = tex.substring(0, tex.length() - 4);
      if (name.startsWith("gui/sprites/")) {
         name = name.substring("gui/sprites/".length());
      }

      Identifier id = Identifier.withDefaultNamespace(name);
      Identifier bare = name.startsWith("particle/") ? Identifier.withDefaultNamespace(name.substring("particle/".length())) : null;
      Map<Identifier, AbstractTexture> all = ((com.astra.mixin.TextureManagerAccessor)mc.getTextureManager()).astra$byPath();
      for (AbstractTexture t : List.copyOf(all.values())) {
         if (t instanceof TextureAtlas atlas) {
            TextureAtlasSprite s = atlas.getSprite(id);
            if (s != null && s != atlas.missingSprite()) {
               return new Placed(atlas, s);
            }

            if (bare != null && atlas.location().equals(TextureAtlas.LOCATION_PARTICLES)) {
               s = atlas.getSprite(bare);
               if (s != null && s != atlas.missingSprite()) {
                  return new Placed(atlas, s);
               }
            }
         }
      }

      return null;
   }

   private static void readBack(Probe p) {
      if ((p.tex.usage() & 2) == 0) {
         // Not readable on the GPU (textures loaded from a pack): what was uploaded is the texture's own copy.
         p.error = "unreadable";
         return;
      }

      var dev = RenderSystem.getDevice();
      // The copy wants room for the whole level, even for a part of it (rows are packed at the part's width).
      var buf = dev.createBuffer(() -> "Astra style check", 9, (long)p.tex.getWidth(0) * p.tex.getHeight(0) * 4L);
      var enc = dev.createCommandEncoder();
      enc.copyTextureToBuffer(p.tex, buf, 0L, () -> {
         try (var view = enc.mapBuffer(buf, true, false)) {
            var data = view.data();
            int[] out = new int[p.w * p.h];
            for (int i = 0; i < out.length; i++) {
               int abgr = data.getInt(i * 4);
               out[i] = abgr & 0xFF00FF00 | (abgr & 0xFF) << 16 | abgr >> 16 & 0xFF;
            }

            p.got = out;
         } catch (Exception e) {
            p.error = e.toString();
         } finally {
            buf.close();
         }
      }, 0, p.x, p.y, p.w, p.h);
   }

   /** Share of pixels that look the same (both clear, or every channel within a small step). */
   private static double match(int[] a, int[] b) {
      if (a == null || b == null || a.length != b.length) {
         return 0.0;
      }

      int ok = 0;
      for (int i = 0; i < a.length; i++) {
         int x = a[i];
         int y = b[i];
         int ax = x >>> 24;
         int ay = y >>> 24;
         if (ax < 16 && ay < 16) {
            ok++;
         } else if (Math.abs(ax - ay) <= 24 && Math.abs((x >> 16 & 255) - (y >> 16 & 255)) <= 24 && Math.abs((x >> 8 & 255) - (y >> 8 & 255)) <= 24
            && Math.abs((x & 255) - (y & 255)) <= 24) {
            ok++;
         }
      }

      return ok / (double)a.length;
   }

   /** The part (sx, sy, sw, sh) of a picture, resized to w x h like LiveStyles does (alpha-weighted average). */
   private static int[] resize(NativeImage src, int sx, int sy, int sw, int sh, int w, int h) {
      int[] out = new int[w * h];
      for (int y = 0; y < h; y++) {
         for (int x = 0; x < w; x++) {
            int x0 = sx + x * sw / w;
            int x1 = Math.max(x0 + 1, sx + (x + 1) * sw / w);
            int y0 = sy + y * sh / h;
            int y1 = Math.max(y0 + 1, sy + (y + 1) * sh / h);
            long a = 0;
            long r = 0;
            long g = 0;
            long b = 0;
            int n = 0;
            for (int yy = y0; yy < y1 && yy < src.getHeight(); yy++) {
               for (int xx = x0; xx < x1 && xx < src.getWidth(); xx++) {
                  int c = com.astra.compat.Gui.px(src, xx, yy);
                  int ca = c >>> 24;
                  a += ca;
                  r += (c >> 16 & 255) * ca;
                  g += (c >> 8 & 255) * ca;
                  b += (c & 255) * ca;
                  n++;
               }
            }

            out[y * w + x] = a == 0 || n == 0 ? 0 : (int)(a / n) << 24 | (int)(r / a) << 16 | (int)(g / a) << 8 | (int)(b / a);
         }
      }

      return out;
   }
}
