package com.astra;

import com.astra.compat.Gui;
import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntUnaryOperator;
import net.minecraft.client.Minecraft;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.VanillaPackResources;

public final class GuiThemes {
   public static final Styles.Style DARK = new Styles.Style("gui_dark", "Dark", c -> dark(c));
   public static final Styles.Style CLEAR = new Styles.Style("gui_clear", "Clear", c -> clear(c, c));
   public static final Styles.Style CLEAR_DARK = new Styles.Style("gui_clear_dark", "Clear Dark", c -> clear(dark(c), c));
   // Dark in a colour: the dark GUI tinted blue, red, green, purple, gold, pink or teal.
   public static final Styles.Style DARK_BLUE = tinted("gui_dark_blue", "Dark Blue", 220.0F, 0.75F);
   public static final Styles.Style DARK_RED = tinted("gui_dark_red", "Dark Red", 0.0F, 0.75F);
   public static final Styles.Style DARK_GREEN = tinted("gui_dark_green", "Dark Green", 130.0F, 0.7F);
   public static final Styles.Style DARK_PURPLE = tinted("gui_dark_purple", "Dark Purple", 275.0F, 0.7F);
   public static final Styles.Style DARK_GOLD = tinted("gui_dark_gold", "Dark Gold", 45.0F, 0.75F);
   public static final Styles.Style DARK_PINK = tinted("gui_dark_pink", "Dark Pink", 330.0F, 0.6F);
   public static final Styles.Style DARK_TEAL = tinted("gui_dark_teal", "Dark Teal", 180.0F, 0.7F);
   public static final List<Styles.Style> THEMES = List.of(DARK, CLEAR, CLEAR_DARK, DARK_BLUE, DARK_RED, DARK_GREEN, DARK_PURPLE, DARK_GOLD, DARK_PINK, DARK_TEAL);

   private static Styles.Style tinted(String id, String name, float hue, float sat) {
      java.util.function.IntUnaryOperator tint = Styles.colorize(hue, sat, 1.0F);
      return new Styles.Style(id, name, c -> tint.applyAsInt(dark(c)));
   }

   private GuiThemes() {
   }

   public static boolean lightText() {
      String id = AstraConfig.get(Category.GUI);
      if (id != null && id.startsWith("guigrad:")) {
         Variant.GuiGradientVariant gg = Variant.GuiGradientVariant.of(id);
         if (gg != null) {
            int c = mix(gg.a, gg.b, 0.5F);
            return ((c >> 16 & 0xFF) * 299 + (c >> 8 & 0xFF) * 587 + (c & 0xFF) * 114) / 1000 < 110;
         }
      }

      if (id != null && id.startsWith("recolour:")) {
         Variant.RecolourVariant rv = Variant.RecolourVariant.of(id);
         if (rv != null) {
            int c = rv.color;
            return ((c >> 16 & 0xFF) * 299 + (c >> 8 & 0xFF) * 587 + (c & 0xFF) * 114) / 1000 < 110;
         }
      }

      for (Styles.Style t : THEMES) {
         if (t != CLEAR && ("style:" + t.id()).equals(id)) {
            return true;
         }
      }

      return false;
   }

   private static int dark(int argb) {
      int r = argb >> 16 & 0xFF;
      int g = argb >> 8 & 0xFF;
      int b = argb & 0xFF;
      float max = Math.max(r, Math.max(g, b)) / 255.0F;
      if (max <= 0.0F) {
         return argb;
      }

      float f = (0.05F + 0.32F * max) / max;
      return argb & 0xFF000000 | clamp(r * f) << 16 | clamp(g * f) << 8 | clamp(b * f);
   }

   private static int clear(int argb, int original) {
      int r = original >> 16 & 0xFF;
      int g = original >> 8 & 0xFF;
      int b = original & 0xFF;
      int max = Math.max(r, Math.max(g, b));
      int min = Math.min(r, Math.min(g, b));
      boolean grey = max - min < 24;
      int a = argb >>> 24;
      if (grey && max > 150) {
         a = a * 35 / 100;
      } else if (grey && max > 60) {
         a = a * 60 / 100;
      }

      return a << 24 | argb & 16777215;
   }

   private static int clamp(float v) {
      return Math.max(0, Math.min(255, Math.round(v)));
   }

   /**
    * A pack's GUI as the GUI style: every container / widget / recipe book picture the pack has
    * (the hotbar, hearts and hunger keep their own choice).
    */
   static int writeFromPack(java.nio.file.Path textures, ExternalPack pack) {
      int n = 0;
      for (String tex : textures()) {
         if (tex.startsWith("gui/sprites/hud/")) {
            continue;
         }

         try {
            if (pack.find(List.of(tex)) == null) {
               continue;
            }

            byte[] png = pack.readTexture(tex);
            if (png == null) {
               continue;
            }

            java.nio.file.Path dest = textures.resolve(tex);
            java.nio.file.Files.createDirectories(dest.getParent());
            com.astra.AtomicIo.write(dest, png);
            byte[] meta = pack.readTextureMeta(tex);
            if (meta != null) {
               com.astra.AtomicIo.write(dest.resolveSibling(dest.getFileName() + ".mcmeta"), meta);
            }

            n++;
         } catch (java.io.IOException e) {
            AstraClient.LOGGER.warn("Couldn't copy {} from {}: {}", tex, pack.displayName, e.toString());
         }
      }

      return n;
   }

   static List<String> textures() {
      List<String> out = new ArrayList<>();
      VanillaPackResources pack = Minecraft.getInstance().getVanillaPackResources();

      for (String dir : List.of(
         "textures/gui/container",
         "textures/gui/sprites/container",
         "textures/gui/sprites/widget",
         "textures/gui/sprites/hud",
         "textures/gui/sprites/recipe_book"
      )) {
         pack.listResources(PackType.CLIENT_RESOURCES, "minecraft", dir, (id, supplier) -> {
            String p = id.getPath();
            if (p.endsWith(".png")) {
               if (!p.startsWith("textures/gui/sprites/hud/") || p.startsWith("textures/gui/sprites/hud/hotbar")) {
                  out.add(p.substring("textures/".length()));
               }
            }
         });
      }

      return out;
   }

   public static void applyGradient(NativeImage img, int a, int b, char dir) {
      int w = img.getWidth();
      int h = img.getHeight();
      int x0 = w;
      int y0 = h;
      int x1 = -1;
      int y1 = -1;

      for (int y = 0; y < h; y++) {
         for (int x = 0; x < w; x++) {
            if (Gui.px(img, x, y) >>> 24 != 0) {
               x0 = Math.min(x0, x);
               y0 = Math.min(y0, y);
               x1 = Math.max(x1, x);
               y1 = Math.max(y1, y);
            }
         }
      }

      if (x1 >= 0) {
         float bw = Math.max(1, x1 - x0);
         float bh = Math.max(1, y1 - y0);

         for (int y = y0; y <= y1; y++) {
            for (int x = x0; x <= x1; x++) {
               int c = Gui.px(img, x, y);
               if (c >>> 24 != 0) {
                  float t = dir == 'h' ? (x - x0) / bw : (dir == 'd' ? ((x - x0) / bw + (y - y0) / bh) / 2.0F : (y - y0) / bh);
                  Gui.setPx(img, x, y, Variant.RecolourVariant.recolour(c, mix(a, b, t)));
               }
            }
         }
      }
   }

   public static int mix(int a, int b, float t) {
      int r = Math.round((a >> 16 & 0xFF) * (1.0F - t) + (b >> 16 & 0xFF) * t);
      int g = Math.round((a >> 8 & 0xFF) * (1.0F - t) + (b >> 8 & 0xFF) * t);
      int bl = Math.round((a & 0xFF) * (1.0F - t) + (b & 0xFF) * t);
      return r << 16 | g << 8 | bl;
   }

   public static int writeGradient(Path textures, int a, int b, char dir) {
      int n = 0;

      for (String path : textures()) {
         try {
            byte[] png = Variant.readVanilla(path);
            if (png != null) {
               try (NativeImage img = NativeImage.read(png)) {
                  applyGradient(img, a, b, dir);
                  Path dest = textures.resolve(path);
                  Files.createDirectories(dest.getParent());
                  img.writeToFile(dest);
               }

               byte[] meta = Variant.readVanilla(path + ".mcmeta");
               if (meta != null) {
                  com.astra.AtomicIo.write(textures.resolve(path + ".mcmeta"), meta);
               }

               n++;
            }
         } catch (IOException e) {
            AstraClient.LOGGER.warn("Couldn't colour {}: {}", path, e.toString());
         }
      }

      return n;
   }

   public static int write(Path textures, IntUnaryOperator op) {
      int n = 0;

      for (String path : textures()) {
         try {
            byte[] png = Variant.readVanilla(path);
            if (png != null) {
               try (NativeImage img = NativeImage.read(png)) {
                  for (int y = 0; y < img.getHeight(); y++) {
                     for (int x = 0; x < img.getWidth(); x++) {
                        int c = Gui.px(img, x, y);
                        if (c >>> 24 != 0) {
                           Gui.setPx(img, x, y, op.applyAsInt(c));
                        }
                     }
                  }

                  Path dest = textures.resolve(path);
                  Files.createDirectories(dest.getParent());
                  img.writeToFile(dest);
               }

               byte[] meta = Variant.readVanilla(path + ".mcmeta");
               if (meta != null) {
                  com.astra.AtomicIo.write(textures.resolve(path + ".mcmeta"), meta);
               }

               n++;
            }
         } catch (IOException e) {
            AstraClient.LOGGER.warn("Couldn't theme {}: {}", path, e.toString());
         }
      }

      return n;
   }
}
