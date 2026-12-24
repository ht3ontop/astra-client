package com.astra.studio.view;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;
import javax.imageio.ImageIO;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public final class CustomSkyBaker {
   private static final Matrix4f[] FACES = new Matrix4f[]{
      new Matrix4f().rotateY((float)Math.toRadians(90.0)),
      new Matrix4f().rotateX((float)Math.toRadians(180.0)).rotateY((float)Math.toRadians(-90.0)),
      new Matrix4f().rotateX((float)Math.toRadians(90.0)).rotateZ((float)Math.toRadians(90.0)),
      new Matrix4f().rotateX((float)Math.toRadians(90.0)).rotateZ((float)Math.toRadians(180.0)),
      new Matrix4f().rotateX((float)Math.toRadians(90.0)).rotateZ((float)Math.toRadians(-90.0)),
      new Matrix4f().rotateX((float)Math.toRadians(90.0))
   };
   private static final double SEAM = 0.18;
   public static final String SETTINGS_FILE = "astra_custom.properties";

   private static double smooth(double a, double b, double x) {
      if (b <= a) {
         return x >= b ? 1.0 : 0.0;
      } else {
         double t = Math.max(0.0, Math.min(1.0, (x - a) / (b - a)));
         return t * t * (3.0 - 2.0 * t);
      }
   }

   private static double frac(double x) {
      return x - Math.floor(x);
   }

   private static void sample(CustomSkyBaker.Src s, double u, double v, float[] out) {
      double fx = Math.max(0.0, Math.min(s.w - 1.0, u * s.w - 0.5));
      double fy = Math.max(0.0, Math.min(s.h - 1.0, v * s.h - 0.5));
      int x0 = (int)fx;
      int y0 = (int)fy;
      int x1 = Math.min(s.w - 1, x0 + 1);
      int y1 = Math.min(s.h - 1, y0 + 1);
      float tx = (float)(fx - x0);
      float ty = (float)(fy - y0);
      int c00 = s.px[y0 * s.w + x0];
      int c10 = s.px[y0 * s.w + x1];
      int c01 = s.px[y1 * s.w + x0];
      int c11 = s.px[y1 * s.w + x1];

      for (int k = 0; k < 4; k++) {
         int sh = k == 3 ? 24 : 16 - 8 * k;
         float a = (c00 >>> sh & 0xFF) * (1.0F - tx) + (c10 >>> sh & 0xFF) * tx;
         float b = (c01 >>> sh & 0xFF) * (1.0F - tx) + (c11 >>> sh & 0xFF) * tx;
         out[k] = (a * (1.0F - ty) + b * ty) / 255.0F;
      }
   }

   public static void image(CustomSkies.Layer l, CustomSkyBaker.Src s, double lon01, double e, float[] out) {
      image(l, s, lon01, e, out, new float[4]);
   }

   public static void image(CustomSkies.Layer l, CustomSkyBaker.Src s, double lon01, double e, float[] out, float[] tmp) {
      if (l.pano) {
         sample(s, frac(lon01 - l.center / 360.0), Math.max(0.001, Math.min(0.999, 0.5 - e / Math.PI)), out);
      } else {
         double rel = frac(lon01 - l.center / 360.0 + 0.5) - 0.5;
         double sp = 1.0 / Math.max(1, l.copies);
         double k = Math.floor((rel + 0.5 * sp) / sp);
         double x = (rel - k * sp) / (l.width / 360.0) + 0.5;
         double hz = l.horizon > 0.05F && l.horizon < 0.999F ? l.horizon : 1.0;
         double height = Math.min(Math.PI, Math.toRadians(l.width) * l.aspect * hz * l.stretch);
         double y = (e - Math.toRadians(l.bottom)) / height;
         if (!(x < 0.0) && !(x > 1.0) && !(y < 0.0) && !(y > 1.0)) {
            double v = (1.0 - y) * hz;
            if (l.seamless) {
               double u = x * 0.8200000000000001;
               sample(s, u, v, out);
               if (u < 0.18) {
                  sample(s, 0.8200000000000001 + u, v, tmp);
                  float t = (float)smooth(0.0, 0.18, u);

                  for (int i = 0; i < 4; i++) {
                     out[i] = tmp[i] + (out[i] - tmp[i]) * t;
                  }
               }
            } else {
               if (l.mirror && ((long)k % 2L + 2L) % 2L == 1L) {
                  x = 1.0 - x;
               }

               sample(s, x, v, out);
            }

            double ax = 1.0;
            double ay = 1.0;
            if (l.feather > 0.0F) {
               ax = smooth(0.0, l.feather, x) * smooth(0.0, l.feather, 1.0 - x);
               ay = smooth(0.0, l.feather, y);
            }

            if (hz < 1.0) {
               ay *= smooth(0.0, 0.05, y);
            }

            double top = Math.max(l.feather, l.topFade);
            if (top > 0.0) {
               ay *= smooth(0.0, top, 1.0 - y);
            }

            out[3] *= (float)(ax * ay);
         } else {
            out[0] = out[1] = out[2] = out[3] = 0.0F;
         }
      }
   }

   private static void fill(CustomSkies.Layer l, double e, float[] out) {
      if (e >= 0.0) {
         float t = (float)Math.pow(Math.min(1.0, e / (Math.PI / 2)), 0.6);

         for (int i = 0; i < 3; i++) {
            out[i] = l.fh[i] + (l.fz[i] - l.fh[i]) * t;
         }
      } else {
         float t = (float)smooth(0.0, 0.5, -e);

         for (int i = 0; i < 3; i++) {
            out[i] = l.fh[i] + (l.fg[i] - l.fh[i]) * t;
         }
      }
   }

   public static int texel(CustomSkies.Sky sky, CustomSkies.Layer l, CustomSkyBaker.Src s, Vector3f d, float[] tmp, float[] fill) {
      return texel(sky, l, s, d, tmp, fill, new float[4]);
   }

   static int texel(CustomSkies.Sky sky, CustomSkies.Layer l, CustomSkyBaker.Src s, Vector3f d, float[] tmp, float[] fill, float[] tmp2) {
      double rot = Math.toRadians(sky.rot);
      double c = Math.cos(rot);
      double sn = Math.sin(rot);
      double len = Math.sqrt(d.x * d.x + d.y * d.y + d.z * d.z);
      double x = d.x / len;
      double y = d.y / len;
      double z = d.z / len;
      double rx = x * c - z * sn;
      double rz = x * sn + z * c;
      double lon01 = Math.atan2(-rx, rz) / (Math.PI * 2) + 0.5;
      double e = Math.asin(Math.max(-1.0, Math.min(1.0, y)));
      image(l, s, lon01, e, tmp, tmp2);
      float r = tmp[0] * l.bright;
      float g = tmp[1] * l.bright;
      float b = tmp[2] * l.bright;
      float a;
      if (l.blend == 0) {
         fill(l, e, fill);
         r = fill[0] * l.bright + (r - fill[0] * l.bright) * tmp[3];
         g = fill[1] * l.bright + (g - fill[1] * l.bright) * tmp[3];
         b = fill[2] * l.bright + (b - fill[2] * l.bright) * tmp[3];
         a = l.opacity;
      } else if (l.blend == 1) {
         a = tmp[3] * l.opacity;
      } else {
         float k = tmp[3] * l.opacity;
         r *= k;
         g *= k;
         b *= k;
         a = 1.0F;
      }

      float lum = 0.299F * r + 0.587F * g + 0.114F * b;
      r = (lum + (r - lum) * sky.sat) * sky.bright;
      g = (lum + (g - lum) * sky.sat) * sky.bright;
      b = (lum + (b - lum) * sky.sat) * sky.bright;
      return to255(a) << 24 | to255(r) << 16 | to255(g) << 8 | to255(b);
   }

   private static int to255(float v) {
      return Math.max(0, Math.min(255, Math.round(v * 255.0F)));
   }

   static float sunAngleAt(float hours) {
      long ticks = Math.floorMod(Math.round((hours - 6.0F) * 1000.0F), 24000);
      return RealSky.sunAngle(ticks);
   }

   static float middle(CustomSkies.Layer l) {
      if ("always".equals(l.role)) {
         return 12.0F;
      } else {
         float len = ((l.to - l.from) % 24.0F + 24.0F) % 24.0F;
         return l.from + len / 2.0F;
      }
   }

   static int gutter(int face) {
      return Math.max(1, face / 256);
   }

   public static BufferedImage bake(CustomSkies.Sky sky, CustomSkies.Layer l, CustomSkyBaker.Src s, int face) {
      BufferedImage out = new BufferedImage(face * 3, face * 2, 2);
      int[] row = new int[face];
      int g = gutter(face);
      float inner = face - 2.0F * g;
      float[] tmp = new float[4];
      float[] fill = new float[3];
      float[] tmp2 = new float[4];
      Vector3f d = new Vector3f();

      for (int i = 0; i < 6; i++) {
         Matrix4f m = new Matrix4f().rotateY((float)Math.toRadians(-90.0));
         if (l.motion == 1) {
            m.rotateX(sunAngleAt(middle(l)));
         }

         m.mul(FACES[i]);
         int ox = i % 3 * face;
         int oy = i / 3 * face;

         for (int y = 0; y < face; y++) {
            float v = Math.max(0.0F, Math.min(1.0F, (y - g + 0.5F) / inner));

            for (int x = 0; x < face; x++) {
               float u = Math.max(0.0F, Math.min(1.0F, (x - g + 0.5F) / inner));
               d.set(-1.0F + 2.0F * u, -1.0F, -1.0F + 2.0F * v);
               m.transformDirection(d);
               row[x] = texel(sky, l, s, d, tmp, fill, tmp2);
            }

            out.setRGB(ox, oy + y, face, 1, row, 0, face);
         }
      }

      return out;
   }

   private static String hhmm(float hours) {
      int m = Math.floorMod(Math.round(hours * 60.0F), 1440);
      return String.format(Locale.ROOT, "%02d:%02d", m / 60, m % 60);
   }

   static String properties(CustomSkies.Layer l, int n) {
      StringBuilder p = new StringBuilder();
      p.append("# Astra - eigener Himmel (Sky-Maker). Kopieren ist unter keinen Umstaenden erlaubt.\n");
      p.append("source=./sky").append(n).append(".png\n");

      p.append("blend=").append(switch (l.blend) {
         case 2 -> "add";
         case 3 -> "screen";
         default -> "alpha";
      }).append('\n');
      if (!"always".equals(l.role)) {
         float h = l.trans / 60.0F / 2.0F;
         p.append("startFadeIn=").append(hhmm(l.from - h)).append('\n');
         p.append("endFadeIn=").append(hhmm(l.from + h)).append('\n');
         p.append("startFadeOut=").append(hhmm(l.to - h)).append('\n');
         p.append("endFadeOut=").append(hhmm(l.to + h)).append('\n');
      }

      if (l.motion == 1) {
         p.append("rotate=true\n");
      } else if (l.motion == 2) {
         p.append("rotate=true\naxis=0.0 1.0 0.0\nspeed=").append(String.format(Locale.ROOT, "%.2f", l.speed)).append('\n');
      } else {
         p.append("rotate=false\n");
      }

      p.append("weather=clear rain thunder\n");
      return p.toString();
   }

   public static void write(Path dir, CustomSkies.Sky sky, List<BufferedImage> images, int face) throws IOException {
      Path out = dir.resolve("assets/minecraft/optifine/sky/world0");
      Files.createDirectories(out);

      try (Stream<Path> s = Files.list(out)) {
         for (Path p : s.toList()) {
            Files.deleteIfExists(p);
         }
      }

      Files.writeString(
         dir.resolve("astra_custom.properties"),
         "# Astra - eigener Himmel. Kopieren ist unter keinen Umstaenden erlaubt.\nsun=" + sky.showSun + "\nmoon=" + sky.showMoon + "\n",
         StandardCharsets.UTF_8
      );
      int n = 0;

      for (int i = 0; i < sky.layers.size(); i++) {
         CustomSkies.Layer l = sky.layers.get(i);
         if (l.visible && i < images.size() && images.get(i) != null) {
            n++;
            BufferedImage cube = bake(sky, l, new CustomSkyBaker.Src(images.get(i)), face);
            ImageIO.write(cube, "png", out.resolve("sky" + n + ".png").toFile());
            Files.writeString(out.resolve("sky" + n + ".properties"), properties(l, n), StandardCharsets.UTF_8);
         }
      }
   }

   public static int faceFor(CustomSkies.Sky sky, List<BufferedImage> images) {
      long visible = sky.layers.stream().filter(lx -> lx.visible).count();
      int max = visible <= 2L ? 2048 : 1024;
      int best = 256;

      for (int i = 0; i < sky.layers.size() && i < images.size(); i++) {
         CustomSkies.Layer l = sky.layers.get(i);
         BufferedImage img = images.get(i);
         if (img != null) {
            float seam = l.seamless ? 0.82F : 1.0F;
            int f = l.pano ? img.getWidth() / 4 : Math.round(img.getWidth() * seam * 90.0F / Math.max(10.0F, l.width));
            best = Math.max(best, f);
         }
      }

      int p = 256;

      while (p < best && p < max) {
         p *= 2;
      }

      return p;
   }

   public static int[] flat(CustomSkies.Sky sky, CustomSkies.Layer l, CustomSkyBaker.Src s, int w, int h) {
      int[] px = new int[w * h];
      float[] tmp = new float[4];
      float[] fill = new float[3];
      float[] tmp2 = new float[4];

      for (int y = 0; y < h; y++) {
         double e = (0.5 - (y + 0.5) / h) * Math.PI;

         for (int x = 0; x < w; x++) {
            double lon01 = (x + 0.5) / w;
            image(l, s, lon01, e, tmp, tmp2);
            float r = tmp[0] * l.bright;
            float g = tmp[1] * l.bright;
            float b = tmp[2] * l.bright;
            float a = tmp[3];
            float br = 0.06F;
            float bg = 0.065F;
            float bb = 0.08F;
            if (l.blend == 0) {
               fill(l, e, fill);
               br = fill[0] * l.bright;
               bg = fill[1] * l.bright;
               bb = fill[2] * l.bright;
            }

            if (l.blend >= 2) {
               r = br + r * a;
               g = bg + g * a;
               b = bb + b * a;
            } else {
               r = br + (r - br) * a;
               g = bg + (g - bg) * a;
               b = bb + (b - bb) * a;
            }

            px[y * w + x] = 0xFF000000 | to255(r) << 16 | to255(g) << 8 | to255(b);
         }
      }

      return px;
   }

   private CustomSkyBaker() {
   }

   public static final class Src {
      final int w;
      final int h;
      final int[] px;

      public Src(BufferedImage img) {
         this.w = img.getWidth();
         this.h = img.getHeight();
         this.px = img.getRGB(0, 0, this.w, this.h, null, 0, this.w);
      }
   }
}
