package com.astra.studio.fun;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.Stream;
import javax.imageio.ImageIO;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import com.astra.studio.StyleCatalog;
import com.astra.studio.access.Vault;
import com.astra.studio.importer.PackImporter;

public final class StyleColors {
   private static final Map<String, Object[]> SOURCES = Map.ofEntries(
      Map.entry("crystal", new Object[]{"assets/minecraft/textures/entity/end_crystal/end_crystal.png", new float[]{0.5F, 0.0F, 1.0F, 0.5F}}),
      Map.entry("anchor", new Object[]{"assets/minecraft/textures/block/respawn_anchor_side4.png", new float[]{0.0F, 0.0F, 1.0F, 1.0F}}),
      Map.entry("fire", new Object[]{"assets/minecraft/textures/block/fire_0.png", new float[]{0.0F, 0.0F, 1.0F, 1.0F}}),
      Map.entry("totem", new Object[]{"assets/minecraft/textures/item/totem_of_undying.png", new float[]{0.0F, 0.0F, 1.0F, 1.0F}}),
      Map.entry("pearl", new Object[]{"assets/minecraft/textures/item/ender_pearl.png", new float[]{0.0F, 0.0F, 1.0F, 1.0F}}),
      Map.entry("obsidian", new Object[]{"assets/minecraft/textures/block/obsidian.png", new float[]{0.0F, 0.0F, 1.0F, 1.0F}}),
      Map.entry("glowstone", new Object[]{"assets/minecraft/textures/block/glowstone.png", new float[]{0.0F, 0.0F, 1.0F, 1.0F}}),
      Map.entry("tnt", new Object[]{"assets/minecraft/textures/block/tnt_side.png", new float[]{0.0F, 0.0F, 1.0F, 1.0F}}),
      Map.entry("lever", new Object[]{"assets/minecraft/textures/block/lever.png", new float[]{0.0F, 0.0F, 1.0F, 1.0F}}),
      Map.entry("netheritesword", new Object[]{"assets/minecraft/textures/item/netherite_sword.png", new float[]{0.0F, 0.0F, 1.0F, 1.0F}}),
      Map.entry("diamondsword", new Object[]{"assets/minecraft/textures/item/diamond_sword.png", new float[]{0.0F, 0.0F, 1.0F, 1.0F}}),
      Map.entry("xpbottle", new Object[]{"assets/minecraft/textures/item/experience_bottle.png", new float[]{0.0F, 0.0F, 1.0F, 1.0F}}),
      Map.entry("gapple", new Object[]{"assets/minecraft/textures/item/astra_gapple.png", new float[]{0.0F, 0.0F, 1.0F, 1.0F}}),
      Map.entry("egapple", new Object[]{"assets/minecraft/textures/item/astra_egapple.png", new float[]{0.0F, 0.0F, 1.0F, 1.0F}}),
      Map.entry("shield", new Object[]{"assets/minecraft/textures/entity/shield_base_nopattern.png", new float[]{0.0F, 0.0F, 1.0F, 1.0F}}),
      Map.entry("netheritearmor", new Object[]{"assets/minecraft/textures/entity/equipment/humanoid/netherite.png", new float[]{0.0F, 0.0F, 1.0F, 1.0F}}),
      Map.entry("diamondarmor", new Object[]{"assets/minecraft/textures/entity/equipment/humanoid/diamond.png", new float[]{0.0F, 0.0F, 1.0F, 1.0F}}),
      Map.entry("firework", new Object[]{"assets/minecraft/textures/item/firework_rocket.png", new float[]{0.0F, 0.0F, 1.0F, 1.0F}}),
      Map.entry("elytra", new Object[]{"assets/minecraft/textures/entity/equipment/wings/elytra.png", new float[]{0.34F, 0.0F, 0.72F, 0.7F}}),
      Map.entry("cobweb", new Object[]{"assets/minecraft/textures/block/cobweb.png", new float[]{0.0F, 0.0F, 1.0F, 1.0F}}),
      Map.entry("hearts", new Object[]{"assets/minecraft/textures/gui/sprites/hud/heart/full.png", new float[]{0.0F, 0.0F, 1.0F, 1.0F}})
   );
   private static final Map<String, Integer> CACHE = new ConcurrentHashMap<>();
   private static final Map<String, Integer> ANY_CACHE = new ConcurrentHashMap<>();
   public static final ExecutorService WORKER = Executors.newSingleThreadExecutor(r -> {
      Thread t = new Thread(r, "Astra worker");
      t.setDaemon(true);
      return t;
   });

   public static boolean colored(StyleCatalog.Category category) {
      return SOURCES.containsKey(category.id);
   }

   public static int of(StyleCatalog.Style style) {
      return CACHE.computeIfAbsent(style.packName(), k -> compute(style));
   }

   public static int ofAny(StyleCatalog.Style style) {
      return colored(style.category())
         ? of(style)
         : ANY_CACHE.computeIfAbsent(
            style.packName(),
            k -> {
               Path root = root(style);
               if (root == null) {
                  return 0;
               } else {
                  try {
                     Integer x2;
                     try (Stream<Path> files = Files.walk(root)) {
                        Path biggest = files.filter(p -> p.toString().endsWith(".png"))
                           .max(Comparator.comparingLong(StyleColors::pixelArea).thenComparing(Path::toString))
                           .orElse(null);
                        if (biggest == null) {
                           return 0;
                        }

                        try (InputStream in = Vault.open(biggest)) {
                           BufferedImage img = ImageIO.read(in);
                           x2 = img == null ? 0 : average(img, 0, 0, img.getWidth(), img.getHeight());
                        }
                     }

                     return x2;
                  } catch (Exception var12) {
                     return 0;
                  }
               }
            }
         );
   }

   private static long pixelArea(Path p) {
      try {
         long w;
         try (InputStream in = Vault.open(p)) {
            byte[] h = in.readNBytes(24);
            if (h.length >= 24 && h[1] == 80 && h[2] == 78 && h[3] == 71) {
               w = (h[16] & 255L) << 24 | (h[17] & 255) << 16 | (h[18] & 255) << 8 | h[19] & 255;
               long ht = (h[20] & 255L) << 24 | (h[21] & 255) << 16 | (h[22] & 255) << 8 | h[23] & 255;
               return w * ht;
            }

            w = 0L;
         }

         return w;
      } catch (Exception var11) {
         return 0L;
      }
   }

   public static Path root(StyleCatalog.Style style) {
      if (!style.imported()) {
         return ((ModContainer)FabricLoader.getInstance().getModContainer("astra").orElseThrow())
            .findPath("resourcepacks/" + style.packName())
            .filter(x$0 -> Files.isDirectory(x$0))
            .orElse(null);
      } else {
         Path p = PackImporter.folderOf(style.packName());
         return p != null && Files.isDirectory(p) ? p : null;
      }
   }

   private static int average(BufferedImage img, int x1, int y1, int x2, int y2) {
      double sr = 0.0;
      double sg = 0.0;
      double sb = 0.0;
      double total = 0.0;
      int step = Math.max(1, (int)Math.sqrt((double)(x2 - x1) * (y2 - y1) / 65536.0));

      for (int y = y1; y < y2; y += step) {
         for (int x = x1; x < x2; x += step) {
            int p = img.getRGB(x, y);
            if (p >>> 24 >= 128) {
               int pr = p >> 16 & 0xFF;
               int pg = p >> 8 & 0xFF;
               int pb = p & 0xFF;
               float[] hsb = Color.RGBtoHSB(pr, pg, pb, null);
               double wgt = 0.15 + hsb[1] * hsb[2] * 2.0F + hsb[2] * 0.3;
               sr += pr * wgt;
               sg += pg * wgt;
               sb += pb * wgt;
               total += wgt;
            }
         }
      }

      return total <= 0.0 ? 0 : 0xFF000000 | (int)(sr / total) << 16 | (int)(sg / total) << 8 | (int)(sb / total);
   }

   private static int compute(StyleCatalog.Style style) {
      Object[] src = SOURCES.get(style.category().id);
      if (src == null) {
         return 0;
      } else {
         try {
            int var11;
            try (InputStream in = open(style, (String)src[0])) {
               if (in == null) {
                  return 0;
               }

               BufferedImage img = ImageIO.read(in);
               if (img == null) {
                  return 0;
               }

               float[] r = (float[])src[1];
               int w = img.getWidth();
               int h = Math.min(img.getHeight(), style.category().id.equals("crystal") ? img.getHeight() : img.getWidth());
               int x1 = (int)(r[0] * w);
               int y1 = (int)(r[1] * h);
               int x2 = Math.max(x1 + 1, (int)(r[2] * w));
               int y2 = Math.max(y1 + 1, (int)(r[3] * h));
               var11 = average(img, x1, y1, x2, y2);
            }

            return var11;
         } catch (Exception var14) {
            return 0;
         }
      }
   }

   private static InputStream open(StyleCatalog.Style style, String path) throws IOException {
      if (style.imported()) {
         Path p = PackImporter.folderOf(style.packName()).resolve(path);
         return Files.isRegularFile(p) ? Vault.open(p) : null;
      } else {
         Optional<Path> p = ((ModContainer)FabricLoader.getInstance().getModContainer("astra").orElseThrow())
            .findPath("resourcepacks/" + style.packName() + "/" + path);
         return p.isPresent() && Files.isRegularFile(p.get()) ? Vault.open(p.get()) : null;
      }
   }

   public static double distance(int a, int b) {
      float[] ha = Color.RGBtoHSB(a >> 16 & 0xFF, a >> 8 & 0xFF, a & 0xFF, null);
      float[] hb = Color.RGBtoHSB(b >> 16 & 0xFF, b >> 8 & 0xFF, b & 0xFF, null);
      double dh = Math.abs(ha[0] - hb[0]);
      dh = Math.min(dh, 1.0 - dh) * 2.0;
      double sat = Math.min(ha[1], hb[1]);
      return dh * (0.3 + sat * 2.2) + Math.abs(ha[1] - hb[1]) * 0.8 + Math.abs(ha[2] - hb[2]) * 0.9;
   }

   private StyleColors() {
   }
}
