package com.astra.studio.cosmetic;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;
import javax.imageio.ImageIO;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class CustomCapes {
   private static final Logger LOGGER = LoggerFactory.getLogger("Astra");
   public static final String PREFIX = "custom_cape_";
   private static final int MAX_SIDE = 1024;

   public static Path dir() {
      return FabricLoader.getInstance().getConfigDir().resolve("astrax").resolve("capes");
   }

   public static boolean isCustom(Cosmetics.Def def) {
      return def != null && def.id().startsWith("custom_cape_");
   }

   public static List<Cosmetics.Def> all() {
      List<Cosmetics.Def> out = new ArrayList<>();

      for (Cosmetics.Def d : Cosmetics.ALL) {
         if (isCustom(d)) {
            out.add(d);
         }
      }

      return out.reversed();
   }

   static void registerAll() {
      Path dir = dir();
      if (Files.isDirectory(dir)) {
         try (Stream<Path> s = Files.list(dir)) {
            for (Path p : s.filter(CustomCapes::isImage).sorted(Comparator.comparing(CustomCapes::modified)).toList()) {
               register(p);
            }
         } catch (IOException var6) {
            LOGGER.warn("Eigene Capes konnten nicht gelesen werden: {}", var6.toString());
         }
      }
   }

   private static long modified(Path p) {
      try {
         return Files.getLastModifiedTime(p).toMillis();
      } catch (IOException var2) {
         return 0L;
      }
   }

   private static boolean isImage(Path p) {
      String n = p.getFileName().toString().toLowerCase(Locale.ROOT);
      return Files.isRegularFile(p) && (n.endsWith(".png") || n.endsWith(".jpg") || n.endsWith(".jpeg"));
   }

   private static String idOf(Path file) {
      return "custom_cape_" + slug(file.getFileName().toString());
   }

   private static String slug(String name) {
      String s = name.toLowerCase(Locale.ROOT).replaceAll("\\.(png|jpe?g)$", "").replaceAll("[^a-z0-9]+", "_").replaceAll("^_+|_+$", "");
      return s.isEmpty() ? "cape" : (s.length() > 40 ? s.substring(0, 40) : s);
   }

   private static String nameOf(Path file) {
      String n = file.getFileName().toString().replaceAll("(?i)\\.(png|jpe?g)$", "").replaceAll("[_\\-]+", " ").trim();
      if (n.isEmpty()) {
         n = "Cape";
      }

      n = Character.toUpperCase(n.charAt(0)) + n.substring(1);
      return n.length() > 28 ? n.substring(0, 28).trim() : n;
   }

   private static Cosmetics.Def register(Path file) {
      String id = idOf(file);
      if (Cosmetics.byId(id) != null) {
         return Cosmetics.byId(id);
      } else {
         BufferedImage img;
         try {
            img = ImageIO.read(file.toFile());
         } catch (IOException var6) {
            img = null;
         }

         if (img == null) {
            LOGGER.warn("Eigenes Cape {} ist kein lesbares Bild", file.getFileName());
            return null;
         } else {
            BufferedImage front = front(img);
            int inner = average(front);
            String name = nameOf(file);
            Cosmetics.artCape(id, name, name, ArtCapes.mix(inner, -16777216, 0.35), c -> paint(c, front, inner), false);
            return Cosmetics.byId(id);
         }
      }
   }

   private static BufferedImage front(BufferedImage img) {
      int w = img.getWidth();
      int h = img.getHeight();
      if (w == h * 2 && w >= 64 && w % 64 == 0) {
         int u = w / 64;
         return img.getSubimage(u, u, 10 * u, 16 * u);
      } else {
         return img;
      }
   }

   private static void paint(ArtCapes.Canvas c, BufferedImage src, int base) {
      double target = (double)c.w / c.h;
      int sw = src.getWidth();
      int sh = src.getHeight();
      int cw = sw;
      int ch = sh;
      if ((double)sw / sh > target) {
         cw = Math.max(1, (int)Math.round(sh * target));
      } else {
         ch = Math.max(1, (int)Math.round(sw / target));
      }

      int cx = (sw - cw) / 2;
      int cy = (sh - ch) / 2;
      BufferedImage scaled = new BufferedImage(c.w, c.h, 2);
      Graphics2D g = scaled.createGraphics();
      boolean pixelArt = cw < 100;
      g.setRenderingHint(
         RenderingHints.KEY_INTERPOLATION, pixelArt ? RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR : RenderingHints.VALUE_INTERPOLATION_BICUBIC
      );
      g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
      g.drawImage(src, 0, 0, c.w, c.h, cx, cy, cx + cw, cy + ch, null);
      g.dispose();
      int[] data = scaled.getRGB(0, 0, c.w, c.h, null, 0, c.w);

      for (int i = 0; i < data.length; i++) {
         int a = data[i] >>> 24;
         c.px[i] = a >= 250 ? data[i] | 0xFF000000 : ArtCapes.mix(base, data[i] | 0xFF000000, a / 255.0);
      }
   }

   private static int average(BufferedImage img) {
      long r = 0L;
      long g = 0L;
      long b = 0L;
      long n = 0L;
      int step = Math.max(1, Math.max(img.getWidth(), img.getHeight()) / 64);

      for (int y = 0; y < img.getHeight(); y += step) {
         for (int x = 0; x < img.getWidth(); x += step) {
            int p = img.getRGB(x, y);
            if (p >>> 24 >= 128) {
               r += p >> 16 & 0xFF;
               g += p >> 8 & 0xFF;
               b += p & 0xFF;
               n++;
            }
         }
      }

      return n == 0L ? -13619152 : 0xFF000000 | (int)(r / n) << 16 | (int)(g / n) << 8 | (int)(b / n);
   }

   public static List<Cosmetics.Def> importFiles(List<Path> files) {
      List<Cosmetics.Def> added = new ArrayList<>();

      for (Path src : files) {
         String n = src.getFileName().toString().toLowerCase(Locale.ROOT);
         if (n.endsWith(".png") || n.endsWith(".jpg") || n.endsWith(".jpeg")) {
            try {
               BufferedImage img = ImageIO.read(src.toFile());
               if (img != null) {
                  img = shrink(img);
                  Files.createDirectories(dir());
                  String base = slug(src.getFileName().toString());
                  Path target = dir().resolve(base + ".png");

                  for (int i = 2; Files.exists(target); i++) {
                     target = dir().resolve(base + "_" + i + ".png");
                  }

                  ImageIO.write(img, "png", target.toFile());
                  Cosmetics.Def def = register(target);
                  if (def != null) {
                     added.add(def);
                  }
               }
            } catch (IOException var9) {
               LOGGER.warn("Cape-Bild {} konnte nicht importiert werden: {}", src.getFileName(), var9.toString());
            }
         }
      }

      return added;
   }

   private static BufferedImage shrink(BufferedImage img) {
      int w = img.getWidth();
      int h = img.getHeight();
      int max = Math.max(w, h);
      BufferedImage out;
      if (max <= 1024) {
         out = new BufferedImage(w, h, 2);
      } else {
         double f = 1024.0 / max;
         w = Math.max(1, (int)Math.round(w * f));
         h = Math.max(1, (int)Math.round(h * f));
         out = new BufferedImage(w, h, 2);
      }

      Graphics2D g = out.createGraphics();
      g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
      g.drawImage(img, 0, 0, w, h, null);
      g.dispose();
      return out;
   }

   public static void delete(Cosmetics.Def def) {
      if (isCustom(def)) {
         try (Stream<Path> s = Files.list(dir())) {
            for (Path p : s.filter(CustomCapes::isImage).toList()) {
               if (idOf(p).equals(def.id())) {
                  Files.deleteIfExists(p);
               }
            }
         } catch (IOException var6) {
            LOGGER.warn("Cape konnte nicht geloescht werden: {}", var6.toString());
         }

         Cosmetics.unregister(def.id());
      }
   }

   private CustomCapes() {
   }
}
