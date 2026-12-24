package com.astra.studio;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.imageio.ImageIO;
import net.fabricmc.loader.api.FabricLoader;
import com.astra.studio.config.ModConfig;

public final class ButtonMaker {
   public static final List<ButtonMaker.Preset> PRESETS = List.of(
      new ButtonMaker.Preset("Astra", "Astra", d(1, 10181887, 5974968, 13215999, 1, true, false, 1.0F)),
      new ButtonMaker.Preset("Night", "Nacht", d(1, 2764100, 1447722, 4870008, 1, true, false, 0.95F)),
      new ButtonMaker.Preset("Glass", "Glas", d(1, 16777215, 13161727, 16777215, 1, true, false, 0.2F)),
      new ButtonMaker.Preset("Cherry", "Kirschblüte", d(2, 16762077, 15891370, 16771314, 1, true, false, 1.0F)),
      new ButtonMaker.Preset("Neon", "Neon", d(1, 922660, 527124, 3135976, 1, false, true, 0.92F)),
      new ButtonMaker.Preset("Gold", "Gold", d(3, 16767605, 12749338, 16774082, 1, true, false, 1.0F)),
      new ButtonMaker.Preset("Ocean", "Ozean", d(1, 5092095, 1987792, 11854079, 1, true, false, 1.0F)),
      new ButtonMaker.Preset("Lava", "Lava", d(3, 16747050, 12721951, 16765088, 1, true, true, 1.0F)),
      new ButtonMaker.Preset("Mint", "Minze", d(2, 9237956, 2864250, 14548974, 1, true, false, 1.0F)),
      new ButtonMaker.Preset("Dark", "Dunkel", d(0, 3815994, 2236962, 0, 1, true, false, 1.0F))
   );
   public static final int SCALE = 2;
   public static final int W = 400;
   public static final int H = 40;
   public static final int HANDLE_W = 16;
   private static final Pattern UNIFORM_BORDER = Pattern.compile("\"height\":(\\d+),\"border\":(\\d+)");
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

   private static ButtonMaker.Design d(int shape, int top, int bottom, int border, int bw, boolean shine, boolean glow, float opacity) {
      ButtonMaker.Design x = new ButtonMaker.Design();
      x.shape = shape;
      x.top = top;
      x.bottom = bottom;
      x.border = border;
      x.borderWidth = bw;
      x.shine = shine;
      x.glow = glow;
      x.opacity = opacity;
      return x;
   }

   public static int[] button(ButtonMaker.Design d, int state) {
      return paint(d, 400, 40, state, false);
   }

   public static int[] sliderTrack(ButtonMaker.Design d, boolean highlighted) {
      ButtonMaker.Design t = d.copy();
      t.top = mix(d.bottom, 0, 0.45F);
      t.bottom = mix(d.bottom, 0, 0.3F);
      t.shine = false;
      t.glow = false;
      return paint(t, 400, 40, highlighted ? 1 : 0, true);
   }

   public static int[] sliderHandle(ButtonMaker.Design d, boolean highlighted) {
      ButtonMaker.Design h = d.copy();
      if (h.shape == 2) {
         h.shape = 1;
      }

      return paint(h, 16, 40, highlighted ? 1 : 0, false);
   }

   private static float radius(ButtonMaker.Design d, int h) {
      return switch (d.shape) {
         case 1 -> 6.0F;
         case 2 -> h / 2.0F;
         case 3 -> 8.0F;
         default -> 0.0F;
      };
   }

   private static float inside(ButtonMaker.Design d, int w, int h, float x, float y) {
      float r = Math.min(radius(d, h), Math.min(w, h) / 2.0F);
      float dx = Math.min(x, w - x);
      float dy = Math.min(y, h - y);
      float edge = Math.min(dx, dy);
      if (d.shape == 3) {
         float diag = (dx + dy - r) / 1.4142135F;
         return Math.min(edge, diag);
      } else if (!(r <= 0.0F) && !(dx >= r) && !(dy >= r)) {
         float cx = r - dx;
         float cy = r - dy;
         return r - (float)Math.sqrt(cx * cx + cy * cy);
      } else {
         return edge;
      }
   }

   private static int[] paint(ButtonMaker.Design d, int w, int h, int state, boolean track) {
      int[] out = new int[w * h];
      float bw = d.borderWidth * 2;
      int top = d.top;
      int bottom = d.bottom;
      int border = d.border;
      float opacity = Math.max(0.05F, Math.min(1.0F, d.opacity));
      float borderAlpha = 1.0F;
      if (state == 1) {
         top = mix(top, 16777215, 0.18F);
         bottom = mix(bottom, 16777215, 0.14F);
         border = d.hoverBorder >= 0 ? d.hoverBorder : mix(border, 16777215, 0.55F);
         if (bw < 2.0F) {
            bw = 2.0F;
         }

         opacity = Math.min(1.0F, opacity + 0.12F);
      } else if (state == 2) {
         top = grey(mix(top, 0, 0.35F));
         bottom = grey(mix(bottom, 0, 0.35F));
         border = grey(mix(border, 0, 0.45F));
         opacity *= 0.75F;
         borderAlpha = 0.7F;
      }

      for (int y = 0; y < h; y++) {
         for (int x = 0; x < w; x++) {
            float cover = 0.0F;
            float borderCover = 0.0F;
            float dist = 0.0F;

            for (int s = 0; s < 4; s++) {
               float sx = x + 0.25F + 0.5F * (s & 1);
               float sy = y + 0.25F + 0.5F * (s >> 1);
               float in = inside(d, w, h, sx, sy);
               if (!(in < 0.0F)) {
                  cover += 0.25F;
                  if (in < bw) {
                     borderCover += 0.25F;
                  }

                  dist += in * 0.25F;
               }
            }

            if (!(cover <= 0.0F)) {
               float t = (float)y / (h - 1);
               int fill = mix(top, bottom, t);
               float a = opacity;
               if (d.shine && !track) {
                  if (t < 0.48F) {
                     fill = mix(fill, 16777215, 0.16F * (1.0F - t / 0.48F));
                  }

                  if (y >= bw && y < bw + 2.0F) {
                     fill = mix(fill, 16777215, 0.28F);
                  }
               }

               if (d.glow && !track) {
                  float inner = dist / cover;
                  float g = Math.max(0.0F, 1.0F - (inner - bw) / 10.0F);
                  fill = mix(fill, border, 0.55F * g);
                  a = Math.min(1.0F, opacity + 0.35F * g);
               }

               int color = fill;
               if (borderCover > 0.0F && bw > 0.0F) {
                  float k = borderCover / cover;
                  color = mix(fill, border, k);
                  a += (borderAlpha - a) * k;
               }

               int alpha = Math.round(Math.max(0.0F, Math.min(1.0F, a * cover)) * 255.0F);
               out[y * w + x] = alpha << 24 | color & 16777215;
            }
         }
      }

      return out;
   }

   static int mix(int a, int b, float t) {
      t = Math.max(0.0F, Math.min(1.0F, t));
      int r = Math.round((a >> 16 & 0xFF) * (1.0F - t) + (b >> 16 & 0xFF) * t);
      int g = Math.round((a >> 8 & 0xFF) * (1.0F - t) + (b >> 8 & 0xFF) * t);
      int bl = Math.round((a & 0xFF) * (1.0F - t) + (b & 0xFF) * t);
      return r << 16 | g << 8 | bl;
   }

   private static int grey(int c) {
      int l = Math.round((c >> 16 & 0xFF) * 0.3F + (c >> 8 & 0xFF) * 0.59F + (c & 0xFF) * 0.11F);
      return mix(c, l << 16 | l << 8 | l, 0.75F);
   }

   public static int border(ButtonMaker.Design d) {
      int r = (int)Math.ceil(radius(d, 40) / 2.0F);
      return Math.max(3, Math.min(9, Math.max(r, d.borderWidth + 2) + (d.glow ? 2 : 0)));
   }

   public static String fixBorder(String meta) {
      Matcher m = UNIFORM_BORDER.matcher(meta);
      StringBuilder out = new StringBuilder();

      while (m.find()) {
         int h = Integer.parseInt(m.group(1));
         int b = Integer.parseInt(m.group(2));
         if (b * 2 >= h) {
            b = Math.max(1, (h - 1) / 2);
         }

         m.appendReplacement(out, "\"height\":" + h + ",\"border\":" + b);
      }

      m.appendTail(out);
      return out.toString();
   }

   public static Map<String, byte[]> files(ButtonMaker.Design d) throws IOException {
      Map<String, byte[]> files = new LinkedHashMap<>();
      String base = "assets/minecraft/textures/gui/sprites/widget/";
      int b = border(d);
      String buttonMeta = "{\"gui\":{\"scaling\":{\"type\":\"nine_slice\",\"width\":200,\"height\":20,\"border\":" + b + "}}}";
      String[] names = new String[]{"button", "button_highlighted", "button_disabled"};

      for (int s = 0; s < 3; s++) {
         files.put(base + names[s] + ".png", png(button(d, s), 400, 40));
         files.put(base + names[s] + ".png.mcmeta", buttonMeta.getBytes(StandardCharsets.UTF_8));
      }

      String trackMeta = "{\"gui\":{\"scaling\":{\"type\":\"nine_slice\",\"width\":200,\"height\":20,\"border\":" + b + "}}}";
      files.put(base + "slider.png", png(sliderTrack(d, false), 400, 40));
      files.put(base + "slider.png.mcmeta", trackMeta.getBytes(StandardCharsets.UTF_8));
      files.put(base + "slider_highlighted.png", png(sliderTrack(d, true), 400, 40));
      files.put(base + "slider_highlighted.png.mcmeta", trackMeta.getBytes(StandardCharsets.UTF_8));
      int hb = Math.min(3, Math.max(2, b));
      String handleMeta = "{\"gui\":{\"scaling\":{\"type\":\"nine_slice\",\"width\":8,\"height\":20,\"border\":{\"left\":"
         + Math.min(3, hb)
         + ",\"top\":"
         + hb
         + ",\"right\":"
         + Math.min(3, hb)
         + ",\"bottom\":"
         + hb
         + "}}}}";
      files.put(base + "slider_handle.png", png(sliderHandle(d, false), 16, 40));
      files.put(base + "slider_handle.png.mcmeta", handleMeta.getBytes(StandardCharsets.UTF_8));
      files.put(base + "slider_handle_highlighted.png", png(sliderHandle(d, true), 16, 40));
      files.put(base + "slider_handle_highlighted.png.mcmeta", handleMeta.getBytes(StandardCharsets.UTF_8));
      return files;
   }

   private static byte[] png(int[] argb, int w, int h) throws IOException {
      BufferedImage img = new BufferedImage(w, h, 2);
      img.setRGB(0, 0, w, h, argb, 0, w);
      ByteArrayOutputStream out = new ByteArrayOutputStream();
      ImageIO.write(img, "png", out);
      return out.toByteArray();
   }

   private static Path lastFile() {
      return FabricLoader.getInstance().getConfigDir().resolve("astrax").resolve("button_maker.json");
   }

   public static ButtonMaker.Design last() {
      try (Reader r = Files.newBufferedReader(lastFile(), StandardCharsets.UTF_8)) {
         ButtonMaker.Design d = (ButtonMaker.Design)GSON.fromJson(r, ButtonMaker.Design.class);
         return d != null ? d : PRESETS.get(0).design().copy();
      } catch (Exception var5) {
         return PRESETS.get(0).design().copy();
      }
   }

   public static void remember(ButtonMaker.Design d) {
      try {
         Files.createDirectories(lastFile().getParent());
         ModConfig.writeSafely(lastFile(), GSON.toJson(d));
      } catch (IOException var2) {
      }
   }

   private ButtonMaker() {
   }

   public static final class Design {
      public int shape = 1;
      public int top = 10181887;
      public int bottom = 5974968;
      public int border = 13215999;
      public int borderWidth = 1;
      public boolean shine = true;
      public boolean glow = false;
      public float opacity = 1.0F;
      public int hoverBorder = -1;

      public ButtonMaker.Design copy() {
         ButtonMaker.Design d = new ButtonMaker.Design();
         d.shape = this.shape;
         d.top = this.top;
         d.bottom = this.bottom;
         d.border = this.border;
         d.borderWidth = this.borderWidth;
         d.shine = this.shine;
         d.glow = this.glow;
         d.opacity = this.opacity;
         d.hoverBorder = this.hoverBorder;
         return d;
      }
   }

   public record Preset(String en, String de, ButtonMaker.Design design) {
   }
}
