package com.astra.studio.view;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;
import javax.imageio.ImageIO;
import net.fabricmc.loader.api.FabricLoader;
import com.astra.studio.StyleCatalog;
import com.astra.studio.config.ModConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class CustomSkies {
   private static final Logger LOGGER = LoggerFactory.getLogger("Astra");
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   public static final String PREFIX = "sky_custom_";
   public static final String PREVIEW_ID = "_preview";
   private static volatile List<CustomSkies.Sky> cache;

   public static float[] roleTimes(String role) {
      return switch (role) {
         case "day" -> new float[]{4.5F, 20.5F, 60.0F};
         case "sunset" -> new float[]{17.75F, 19.25F, 40.0F};
         case "night" -> new float[]{18.5F, 6.0F, 60.0F};
         case "sunrise" -> new float[]{4.75F, 6.5F, 40.0F};
         default -> null;
      };
   }

   public static void setRole(CustomSkies.Layer l, String role) {
      l.role = role;
      float[] t = roleTimes(role);
      if (t != null) {
         l.from = t[0];
         l.to = t[1];
         l.trans = t[2];
      }
   }

   public static Path root() {
      return FabricLoader.getInstance().getConfigDir().resolve("astrax").resolve("skies");
   }

   public static Path dir(String id) {
      return root().resolve(id);
   }

   public static boolean isCustom(String packName) {
      return packName != null && packName.startsWith("sky_custom_");
   }

   public static Path dirOfPack(String packName) {
      return dir(packName.substring("sky_custom_".length()));
   }

   public static List<CustomSkies.Sky> list() {
      List<CustomSkies.Sky> c = cache;
      if (c != null) {
         return c;
      } else {
         List<CustomSkies.Sky> out = new ArrayList<>();
         Path root = root();
         if (Files.isDirectory(root)) {
            try (Stream<Path> s = Files.list(root)) {
               for (Path d : s.filter(x$0 -> Files.isDirectory(x$0)).toList()) {
                  String id = d.getFileName().toString();
                  if (!id.startsWith("_")) {
                     CustomSkies.Sky sky = load(id);
                     if (sky != null) {
                        out.add(sky);
                     }
                  }
               }
            } catch (IOException var10) {
               LOGGER.warn("Eigene Himmel konnten nicht gelesen werden: {}", var10.toString());
            }
         }

         out.sort(Comparator.<CustomSkies.Sky>comparingLong(s -> -s.created).thenComparing(s -> s.name));
         cache = List.copyOf(out);
         return cache;
      }
   }

   public static void invalidate() {
      cache = null;
   }

   public static List<StyleCatalog.Style> styles(StyleCatalog.Category category) {
      if (category != StyleCatalog.Category.SKY) {
         return List.of();
      } else {
         List<StyleCatalog.Style> out = new ArrayList<>();

         for (CustomSkies.Sky s : list()) {
            out.add(new StyleCatalog.Style(StyleCatalog.Category.SKY, "custom_" + s.id, s.name, false));
         }

         return out;
      }
   }

   public static CustomSkies.Sky load(String id) {
      Path f = dir(id).resolve("sky.json");
      if (!Files.isRegularFile(f)) {
         return null;
      } else {
         try {
            CustomSkies.Sky var4;
            try (Reader r = Files.newBufferedReader(f, StandardCharsets.UTF_8)) {
               CustomSkies.Sky s = (CustomSkies.Sky)GSON.fromJson(r, CustomSkies.Sky.class);
               if (s == null) {
                  return null;
               }

               s.id = id;
               if (s.layers == null) {
                  s.layers = new ArrayList<>();
               }

               if (s.name == null || s.name.isBlank()) {
                  s.name = "Himmel";
               }

               var4 = s;
            }

            return var4;
         } catch (Exception var7) {
            LOGGER.warn("Eigener Himmel {} nicht lesbar: {}", id, var7.toString());
            return null;
         }
      }
   }

   public static String newId() {
      String base = Long.toString(System.currentTimeMillis(), 36).toLowerCase(Locale.ROOT);
      String id = base;

      for (int i = 2; Files.exists(dir(id)); i++) {
         id = base + i;
      }

      return id;
   }

   public static String nextName(String base) {
      int i = 1;

      while (true) {
         String n = base + " " + i;
         if (list().stream().noneMatch(s -> s.name.equalsIgnoreCase(n))) {
            return n;
         }

         i++;
      }
   }

   public static void save(CustomSkies.Sky sky, List<BufferedImage> images, int face) throws IOException {
      Path dir = dir(sky.id);
      Files.createDirectories(dir.resolve("images"));

      for (int i = 0; i < sky.layers.size(); i++) {
         CustomSkies.Layer l = sky.layers.get(i);
         l.image = i + 1 + ".png";
         ImageIO.write(images.get(i), "png", dir.resolve("images").resolve(l.image).toFile());
      }

      try (Stream<Path> s = Files.list(dir.resolve("images"))) {
         for (Path p : s.toList()) {
            String n = p.getFileName().toString();
            if (sky.layers.stream().noneMatch(lx -> lx.image.equals(n))) {
               Files.deleteIfExists(p);
            }
         }
      }

      if (sky.created == 0L) {
         sky.created = System.currentTimeMillis();
      }

      CustomSkyBaker.write(dir, sky, images, face);
      ModConfig.writeSafely(dir.resolve("sky.json"), GSON.toJson(sky));
      invalidate();
   }

   public static List<BufferedImage> images(CustomSkies.Sky sky) {
      List<BufferedImage> out = new ArrayList<>();

      for (CustomSkies.Layer l : sky.layers) {
         BufferedImage img = null;

         try {
            img = ImageIO.read(dir(sky.id).resolve("images").resolve(l.image).toFile());
         } catch (Exception var6) {
            LOGGER.warn("Bild {} von Himmel {} fehlt: {}", new Object[]{l.image, sky.id, var6.toString()});
         }

         out.add(img == null ? new BufferedImage(2, 2, 2) : toArgb(img));
      }

      return out;
   }

   public static void delete(String id) throws IOException {
      if (id != null && !id.isBlank() && !id.contains("/") && !id.contains("\\") && !id.contains("..")) {
         Path dir = dir(id).toAbsolutePath().normalize();
         if (dir.startsWith(root().toAbsolutePath().normalize()) && Files.isDirectory(dir)) {
            try (Stream<Path> s = Files.walk(dir)) {
               for (Path p : s.sorted(Comparator.reverseOrder()).toList()) {
                  Files.deleteIfExists(p);
               }
            }

            invalidate();
         }
      }
   }

   public static BufferedImage prepare(BufferedImage img, int max) {
      int w = img.getWidth();
      int h = img.getHeight();
      double f = Math.min(1.0, (double)max / Math.max(w, h));
      int nw = Math.max(2, (int)Math.round(w * f));
      int nh = Math.max(2, (int)Math.round(h * f));
      BufferedImage out = new BufferedImage(nw, nh, 2);
      Graphics2D g = out.createGraphics();
      g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
      g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
      g.drawImage(img, 0, 0, nw, nh, null);
      g.dispose();
      return out;
   }

   static BufferedImage toArgb(BufferedImage img) {
      return img.getType() == 2 ? img : prepare(img, Math.max(img.getWidth(), img.getHeight()));
   }

   public static int roleOrder(String role) {
      return switch (role) {
         case "always" -> 0;
         case "day" -> 1;
         case "night" -> 2;
         case "sunrise" -> 3;
         case "sunset" -> 4;
         default -> 5;
      };
   }

   public static CustomSkies.Analysis auto(CustomSkies.Layer l, BufferedImage img) {
      int w = img.getWidth();
      int h = img.getHeight();
      BufferedImage small = prepare(img, 256);
      int sw = small.getWidth();
      int sh = small.getHeight();
      int[] px = small.getRGB(0, 0, sw, sh, null, 0, sw);
      float ratio = (float)w / h;
      boolean pano = ratio > 1.85F && ratio < 2.15F;
      float horizon = pano ? 1.0F : findHorizon(px, sw, sh);
      int skyRows = Math.max(2, Math.round(sh * horizon));
      double lum = 0.0;
      double r = 0.0;
      double g = 0.0;
      double b = 0.0;
      int n = 0;

      for (int y = 0; y < skyRows; y++) {
         for (int x = 0; x < sw; x++) {
            int c = px[y * sw + x];
            double cr = (c >> 16 & 0xFF) / 255.0;
            double cg = (c >> 8 & 0xFF) / 255.0;
            double cb = (c & 0xFF) / 255.0;
            r += cr;
            g += cg;
            b += cb;
            lum += 0.299 * cr + 0.587 * cg + 0.114 * cb;
            n++;
         }
      }

      lum /= n;
      r /= n;
      g /= n;
      b /= n;
      String kind = lum < 0.2 ? "night" : (r > b * 1.12 && r > g * 1.05 ? "sunset" : "day");
      l.aspect = (float)h / w;
      l.pano = pano;
      l.horizon = horizon;
      l.feather = 0.0F;
      l.opacity = 1.0F;
      l.bright = 1.0F;
      l.blend = 0;
      l.motion = 0;
      if (pano) {
         l.center = 0.0F;
      } else {
         double skyAspect = w / ((double)h * horizon);
         int best = 1;
         double bestErr = Double.MAX_VALUE;

         for (int copies = 1; copies <= 4; copies++) {
            double natural = 360.0 / copies / skyAspect;
            double err = Math.abs(Math.log(natural / 55.0));
            if (err < bestErr) {
               bestErr = err;
               best = copies;
            }
         }

         double natural = 360.0 / best / skyAspect;
         l.copies = best;
         l.width = 360.0F / best;
         l.center = 0.0F;
         l.stretch = (float)Math.max(0.5, Math.min(2.0, 55.0 / natural));
         l.mirror = false;
         l.seamless = true;
         l.bottom = horizon < 0.99F ? -2.0F : -6.0F;
         l.topFade = 0.4F;
      }

      int top = Math.max(1, Math.round(sh * 0.05F));
      float[] z = avgRows(small, 0, top);
      l.fz = new float[]{z[0] * 0.9F, z[1] * 0.9F, z[2] * 0.95F};
      int hy = Math.round(sh * horizon);
      l.fh = avgRows(small, Math.max(0, hy - Math.max(2, Math.round(sh * 0.08F))), Math.max(1, hy));
      l.fg = new float[]{l.fh[0] * 0.5F, l.fh[1] * 0.5F, l.fh[2] * 0.5F};
      return new CustomSkies.Analysis(kind, horizon, pano);
   }

   static float findHorizon(int[] px, int w, int h) {
      double[] lum = new double[h];
      double[] grad = new double[h];
      double[][] col = new double[h][3];
      double[] vals = new double[w];
      double[] row = new double[w];

      for (int y = 0; y < h; y++) {
         double sr = 0.0;
         double sg = 0.0;
         double sb = 0.0;

         for (int x = 0; x < w; x++) {
            int c = px[y * w + x];
            double l = luminance(c);
            double dx = Math.abs(l - luminance(px[y * w + Math.min(w - 1, x + 1)]));
            double dy = y + 1 < h ? Math.abs(l - luminance(px[(y + 1) * w + x])) : 0.0;
            vals[x] = dx + dy;
            row[x] = l;
            sr += (c >> 16 & 0xFF) / 255.0;
            sg += (c >> 8 & 0xFF) / 255.0;
            sb += (c & 0xFF) / 255.0;
         }

         Arrays.sort(vals);
         Arrays.sort(row);
         grad[y] = vals[w / 2];
         lum[y] = row[w / 2];
         col[y] = new double[]{sr / w, sg / w, sb / w};
      }

      int a = Math.max(0, Math.round(h * 0.05F));
      int b = Math.max(a + 1, Math.round(h * 0.25F));
      double skyLum = median(lum, a, b);
      double skyGrad = median(grad, a, b);
      double[] skyCol = new double[3];

      for (int y = a; y < b; y++) {
         for (int k = 0; k < 3; k++) {
            skyCol[k] += col[y][k] / (b - a);
         }
      }

      int need = Math.max(2, Math.round(h * 0.04F));
      int run = 0;

      for (int y = Math.round(h * 0.3F); y < h; y++) {
         double dc = Math.abs(col[y][0] - skyCol[0]) + Math.abs(col[y][1] - skyCol[1]) + Math.abs(col[y][2] - skyCol[2]);
         boolean ground = grad[y] > Math.max(0.02, skyGrad * 3.0) || lum[y] < skyLum * 0.45 || dc > 0.45 && grad[y] > skyGrad * 1.5;
         run = ground ? run + 1 : 0;
         if (run >= need) {
            float hz = (float)(y - run + 1) / h;
            return hz < 0.35F ? 1.0F : hz;
         }
      }

      return 1.0F;
   }

   private static double luminance(int c) {
      return (0.299 * (c >> 16 & 0xFF) + 0.587 * (c >> 8 & 0xFF) + 0.114 * (c & 0xFF)) / 255.0;
   }

   private static double median(double[] v, int from, int to) {
      double[] part = Arrays.copyOfRange(v, from, to);
      Arrays.sort(part);
      return part[part.length / 2];
   }

   public static CustomSkies.Layer layerFor(BufferedImage img) {
      CustomSkies.Layer l = new CustomSkies.Layer();
      int w = img.getWidth();
      int h = img.getHeight();
      l.aspect = (float)h / w;
      float ratio = (float)w / h;
      l.pano = ratio > 1.85F && ratio < 2.15F;
      int rows = Math.max(1, Math.round(h * 0.04F));
      l.fz = avgRows(img, 0, rows);
      l.fh = avgRows(img, Math.round(h * 0.72F), Math.round(h * 0.8F));
      float[] g = avgRows(img, h - rows, h);
      l.fg = new float[]{g[0] * 0.45F, g[1] * 0.45F, g[2] * 0.45F};
      return l;
   }

   private static float[] avgRows(BufferedImage img, int y0, int y1) {
      long r = 0L;
      long g = 0L;
      long b = 0L;
      long n = 0L;
      int w = img.getWidth();

      for (int y = Math.max(0, y0); y < Math.min(img.getHeight(), y1); y++) {
         for (int x = 0; x < w; x += 2) {
            int c = img.getRGB(x, y);
            if (c >>> 24 >= 20) {
               r += c >> 16 & 0xFF;
               g += c >> 8 & 0xFF;
               b += c & 0xFF;
               n++;
            }
         }
      }

      return n == 0L
         ? new float[]{0.0F, 0.0F, 0.0F}
         : new float[]{(float)r / (255.0F * (float)n), (float)g / (255.0F * (float)n), (float)b / (255.0F * (float)n)};
   }

   private CustomSkies() {
   }

   public record Analysis(String kind, float horizon, boolean pano) {
   }

   public static final class Layer {
      public String image = "";
      public float aspect = 0.5625F;
      public boolean pano;
      public float center = 0.0F;
      public float width = 90.0F;
      public float bottom = -6.0F;
      public float stretch = 1.0F;
      public int copies = 4;
      public boolean mirror = true;
      public boolean seamless = false;
      public float horizon = 1.0F;
      public String kind = "day";
      public float feather = 0.0F;
      public float topFade = 0.25F;
      public float opacity = 1.0F;
      public float bright = 1.0F;
      public boolean visible = true;
      public String role = "always";
      public float from = 6.0F;
      public float to = 18.0F;
      public float trans = 60.0F;
      public int blend;
      public int motion;
      public float speed = 1.0F;
      public float[] fz = new float[]{0.3F, 0.5F, 0.85F};
      public float[] fh = new float[]{0.75F, 0.8F, 0.9F};
      public float[] fg = new float[]{0.1F, 0.1F, 0.12F};

      public CustomSkies.Layer copy() {
         CustomSkies.Layer l = (CustomSkies.Layer)CustomSkies.GSON.fromJson(CustomSkies.GSON.toJson(this), CustomSkies.Layer.class);
         return l == null ? new CustomSkies.Layer() : l;
      }
   }

   public static final class Sky {
      public String id = "";
      public String name = "";
      public float rot = 0.0F;
      public float bright = 1.0F;
      public float sat = 1.0F;
      public boolean showSun = true;
      public boolean showMoon = true;
      public List<CustomSkies.Layer> layers = new ArrayList<>();
      public long created;

      public String packName() {
         return "sky_custom_" + this.id;
      }
   }
}
