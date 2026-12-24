package com.astra;

import com.mojang.blaze3d.platform.NativeImage;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Auto match: pick a crystal style and the anchor and fire in the closest colour are picked with it
 * (one click = a whole set, still waiting for Apply). The colour of a style is the average of its bright,
 * coloured pixels, worked out in the background once.
 */
public final class AutoMatch {
   public static final List<Category> TARGETS = List.of(Category.RESPAWN_ANCHOR, Category.FIRE);
   private static final Map<String, Integer> COLOURS = new ConcurrentHashMap<>();

   private AutoMatch() {
   }

   public static boolean on() {
      return MenuTheme.autoMatch;
   }

   /** 0 = no clear colour (grey or not readable). */
   public static int colour(Category c, Variant v) {
      return COLOURS.computeIfAbsent(c.name() + "|" + v.id, k -> compute(c, v));
   }

   private static int compute(Category c, Variant v) {
      if (c.targets.isEmpty()) {
         return 0;
      }
      try (NativeImage img = v.loadImage(c.targets.get(0))) {
         if (img == null) {
            return 0;
         }
         int w = img.getWidth();
         int h = Math.min(img.getHeight(), w); // first animation frame
         double r = 0, g = 0, b = 0, sum = 0;
         for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
               int p = img.getPixel(x, y); // ARGB
               int a = p >>> 24 & 255;
               if (a < 128) {
                  continue;
               }
               int pr = p >> 16 & 255, pg = p >> 8 & 255, pb = p & 255;
               int max = Math.max(pr, Math.max(pg, pb)), min = Math.min(pr, Math.min(pg, pb));
               double sat = max == 0 ? 0 : (max - min) / (double)max;
               double wgt = sat * sat * (max / 255.0); // bright, colourful pixels count most
               r += pr * wgt;
               g += pg * wgt;
               b += pb * wgt;
               sum += wgt;
            }
         }
         if (sum < 0.5) {
            return 0;
         }
         return 0xFF000000 | (int)(r / sum) << 16 | (int)(g / sum) << 8 | (int)(b / sum);
      } catch (Exception e) {
         return 0;
      }
   }

   private static double distance(int a, int b) {
      float[] ha = java.awt.Color.RGBtoHSB(a >> 16 & 255, a >> 8 & 255, a & 255, null);
      float[] hb = java.awt.Color.RGBtoHSB(b >> 16 & 255, b >> 8 & 255, b & 255, null);
      double dh = Math.abs(ha[0] - hb[0]);
      dh = Math.min(dh, 1.0 - dh);
      return dh * 4.0 + Math.abs(ha[1] - hb[1]) + Math.abs(ha[2] - hb[2]) * 0.5;
   }

   /** The best anchor and fire for this crystal (in the background). */
   public static CompletableFuture<Map<Category, Variant>> suggest(Variant crystal) {
      Map<Category, List<Variant>> all = VariantRegistry.get();
      return CompletableFuture.supplyAsync(() -> {
         Map<Category, Variant> out = new EnumMap<>(Category.class);
         int col = colour(Category.END_CRYSTAL, crystal);
         if (col == 0) {
            return out;
         }
         String pack = crystal instanceof Variant.PackVariant pv ? pv.pack.fileName : null;
         for (Category c : TARGETS) {
            List<Variant> list = all.get(c);
            if (list == null) {
               continue;
            }
            Variant best = null;
            double bestD = Double.MAX_VALUE;
            for (Variant v : list) {
               if (v.isVanilla() || !StyleArchive.canArchive(v) || StyleArchive.isArchived(c, v)) {
                  continue;
               }
               int vc = colour(c, v);
               if (vc == 0) {
                  continue;
               }
               double d = distance(col, vc);
               if (pack != null && v instanceof Variant.PackVariant pv && pack.equals(pv.pack.fileName)) {
                  d -= 0.3; // the same pack's own anchor / fire wins when it is close
               }
               if (d < bestD) {
                  bestD = d;
                  best = v;
               }
            }
            if (best != null && bestD < 0.9) {
               out.put(c, best);
            }
         }
         return out;
      });
   }
}
