package com.astra.studio.perf;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Stream;
import com.astra.studio.StudioClient;
import com.astra.studio.StyleArchive;
import com.astra.studio.StyleCatalog;
import com.astra.studio.access.Vault;
import com.astra.studio.config.ModConfig;
import com.astra.studio.fun.StyleColors;
import com.astra.studio.preview.PreviewTextures;
import com.astra.studio.ui.Lang;
import com.astra.studio.view.SkyPacks;
import net.minecraft.client.Minecraft;

public final class FpsCheck {
   private static final Map<String, FpsCheck.Cost> CACHE = new ConcurrentHashMap<>();
   private static final Set<String> QUEUED = ConcurrentHashMap.newKeySet();
   private static double avgFps = -1.0;
   private static int samples;

   public static boolean active() {
      return ModConfig.get().fpsCheckOn;
   }

   public static FpsCheck.Cost get(StyleCatalog.Style style) {
      FpsCheck.Cost c = CACHE.get(style.packName());
      if (c == null && QUEUED.add(style.packName())) {
         StyleColors.WORKER.execute(() -> CACHE.put(style.packName(), compute(style)));
      }

      return c;
   }

   public static FpsCheck.Cost now(StyleCatalog.Style style) {
      return CACHE.computeIfAbsent(style.packName(), k -> compute(style));
   }

   private static FpsCheck.Cost compute(StyleCatalog.Style style) {
      Path root = StyleColors.root(style);
      long bytes = 0L;
      int sky = 0;
      int animated = 0;
      if (root != null) {
         try (Stream<Path> files = Files.walk(root)) {
            for (Path p : (Iterable<Path>)files::iterator) {
               String n = p.toString().replace('\\', '/');
               if ((n.endsWith(".png") || n.endsWith(".jpg")) && !n.endsWith("/astra_preview.png")) {
                  int[] wh = imageSize(p);
                  if (wh != null) {
                     bytes += (long)wh[0] * wh[1] * 4L;
                  }

                  Path meta = p.resolveSibling(p.getFileName() + ".mcmeta");
                  if (Files.isRegularFile(meta) && Vault.readString(meta).contains("animation")) {
                     animated++;
                  }
               } else if (n.endsWith(".png.link") || n.endsWith(".jpg.link")) {
                  Path real = SkyPacks.linked(p.resolveSibling(p.getFileName().toString().replaceFirst("\\.link$", "")));
                  int[] whx = real != null && Files.isRegularFile(real) ? imageSize(real) : null;
                  if (whx != null) {
                     bytes += (long)whx[0] * whx[1] * 4L;
                  }
               } else if (isSkyLayer(n)) {
                  sky++;
               }
            }
         } catch (Exception var14) {
         }
      }

      double mb = bytes / 1048576.0;
      FpsCheck.Level level;
      if (style.category() == StyleCatalog.Category.SKY) {
         level = sky >= 5 || mb >= 40.0 ? FpsCheck.Level.HEAVY : (sky < 2 && !(mb >= 8.0) ? FpsCheck.Level.LIGHT : FpsCheck.Level.MEDIUM);
      } else {
         level = !(mb >= 24.0) && (animated < 6 || !(mb >= 4.0))
            ? (!(mb >= 4.0) && animated < 3 ? FpsCheck.Level.LIGHT : FpsCheck.Level.MEDIUM)
            : FpsCheck.Level.HEAVY;
      }

      return new FpsCheck.Cost(level, mb, sky, animated);
   }

   private static boolean isSkyLayer(String n) {
      if (!n.endsWith(".properties") || !n.contains("/optifine/sky/") && !n.contains("/mcpatcher/sky/")) {
         return n.endsWith(".json")
            && (n.contains("/fabricskyboxes/sky/") || n.contains("/skybox/sky/") || n.contains("/celestial/sky/") || n.contains("/celestial/objects/"));
      } else {
         String f = n.substring(n.lastIndexOf(47) + 1);
         return f.startsWith("sky");
      }
   }

   private static int[] imageSize(Path p) {
      try {
         int[] var3;
         try (InputStream in = Vault.open(p)) {
            int[] wh = PreviewTextures.imageSize(in.readNBytes(8192));
            var3 = wh != null && wh[0] > 0 && wh[1] > 0 && wh[0] <= 16384 && wh[1] <= 16384 ? wh : null;
         }

         return var3;
      } catch (Exception var6) {
         return null;
      }
   }

   public static void tick(Minecraft mc) {
      if (mc.level != null && mc.player != null && mc.screen == null) {
         int fps = mc.getFps();
         if (fps > 0) {
            avgFps = avgFps < 0.0 ? fps : avgFps * 0.995 + fps * 0.005;
            samples++;
         }
      }
   }

   public static boolean weakPc() {
      String mode = ModConfig.get().fpsCheckPc;
      if ("weak".equals(mode)) {
         return true;
      } else {
         return "strong".equals(mode) ? false : autoWeak();
      }
   }

   public static boolean autoWeak() {
      long mem = Runtime.getRuntime().maxMemory();
      int cores = Runtime.getRuntime().availableProcessors();
      return mem < 2621440000L || cores <= 4 || samples > 2400 && avgFps < 50.0;
   }

   public static String pcInfo() {
      long mb = Runtime.getRuntime().maxMemory() / 1048576L;
      String fps = samples > 200 ? Math.round(avgFps) + " FPS" : Lang.t("FPS: still measuring", "FPS: wird gemessen");
      return mb + " MB RAM · " + Runtime.getRuntime().availableProcessors() + Lang.t(" cores · ", " Kerne · ") + fps;
   }

   public static CompletableFuture<StyleCatalog.Style> lighter(StyleCatalog.Style style) {
      return CompletableFuture.supplyAsync(() -> lighterNow(style), StyleColors.WORKER);
   }

   public static StyleCatalog.Style lighterNow(StyleCatalog.Style style) {
      FpsCheck.Cost own = now(style);
      int color = StyleColors.ofAny(style);
      StyleCatalog.Style best = null;
      double bestScore = Double.MAX_VALUE;

      for (StyleCatalog.Style s : StyleCatalog.of(style.category())) {
         if (!s.packName().equals(style.packName()) && StudioClient.isAvailable(s) && !StyleArchive.isArchived(s)) {
            FpsCheck.Cost c = now(s);
            if (c.level().ordinal() < own.level().ordinal()) {
               int sc = StyleColors.ofAny(s);
               double d = color != 0 && sc != 0 ? StyleColors.distance(sc, color) : 1.5;
               double score = d + c.level().ordinal() * 0.15 + c.textureMb() * 0.002;
               if (score < bestScore) {
                  bestScore = score;
                  best = s;
               }
            }
         }
      }

      return best;
   }

   private FpsCheck() {
   }

   public record Cost(FpsCheck.Level level, double textureMb, int skyLayers, int animated) {
      public String label() {
         return switch (this.level) {
            case LIGHT -> Lang.t("Light", "Leicht");
            case MEDIUM -> Lang.t("Medium", "Mittel");
            case HEAVY -> Lang.t("Heavy", "Schwer");
         };
      }

      public String details() {
         StringBuilder sb = new StringBuilder();
         sb.append(String.format(Locale.ROOT, "%.1f", this.textureMb).replace('.', (char)(Lang.german() ? ',' : '.')))
            .append(" MB")
            .append(Lang.t(" images", " Bilder"));
         if (this.skyLayers > 0) {
            sb.append(" · ")
               .append(this.skyLayers)
               .append(Lang.t(this.skyLayers == 1 ? " sky layer" : " sky layers", this.skyLayers == 1 ? " Himmel-Ebene" : " Himmel-Ebenen"));
         }

         if (this.animated > 0) {
            sb.append(" · ").append(this.animated).append(Lang.t(" animated", " bewegt"));
         }

         return sb.toString();
      }

      public String effect() {
         return switch (this.level) {
            case LIGHT -> Lang.t("hardly noticeable", "kaum spürbar");
            case MEDIUM -> Lang.t("a little on weak PCs", "etwas, auf schwachen PCs");
            case HEAVY -> Lang.t("clearly on weak PCs", "deutlich, auf schwachen PCs");
         };
      }

      public int color() {
         return switch (this.level) {
            case LIGHT -> -11870592;
            case MEDIUM -> -340971;
            case HEAVY -> -495247;
         };
      }
   }

   public static enum Level {
      LIGHT,
      MEDIUM,
      HEAVY;
   }
}
