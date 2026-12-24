package com.astra;

import com.astra.compat.Gui;
import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public final class DrawnParts {
   private static final String H = "gui/sprites/hud/heart/";
   private static final List<DrawnParts.Part> HEARTS = List.of(
      new DrawnParts.Part(null, "Full", "gui/sprites/hud/heart/full.png", null),
      new DrawnParts.Part("half", "Half", "gui/sprites/hud/heart/half.png", null),
      new DrawnParts.Part("hardcore", "Hardcore", "gui/sprites/hud/heart/hardcore_full.png", null),
      new DrawnParts.Part("hardcore_half", "HC half", "gui/sprites/hud/heart/hardcore_half.png", null)
   );
   private static final List<DrawnParts.Part> HUNGER = List.of(
      new DrawnParts.Part(null, "Full", "gui/sprites/hud/food_full.png", null), new DrawnParts.Part("half", "Half", "gui/sprites/hud/food_half.png", null)
   );
   private static final List<DrawnParts.Part> GUI = List.of(
      new DrawnParts.Part(null, "Inventory", "gui/container/inventory.png", new int[]{0, 0, 176, 166}),
      new DrawnParts.Part("hotbar", "Hotbar", "gui/sprites/hud/hotbar.png", null),
      new DrawnParts.Part("selected", "Selected", "gui/sprites/hud/hotbar_selection.png", null),
      new DrawnParts.Part("button", "Button", "gui/sprites/widget/button.png", null),
      new DrawnParts.Part("button_hover", "Hover", "gui/sprites/widget/button_highlighted.png", null)
   );

   private DrawnParts() {
   }

   public static boolean has(Category c) {
      return c == Category.HEARTS || c == Category.HUNGER;
   }

   public static List<DrawnParts.Part> parts(Category c) {
      return switch (c) {
         case HEARTS -> HEARTS;
         case HUNGER -> HUNGER;
         case GUI -> GUI;
         default -> List.of();
      };
   }

   public static NativeImage vanillaPart(DrawnParts.Part p) throws IOException {
      byte[] b = Variant.readVanilla(p.path());
      if (b == null) {
         return null;
      }

      NativeImage full = NativeImage.read(b);
      if (p.region() == null) {
         return full;
      }

      try (full) {
         int[] r = p.region();
         NativeImage out = new NativeImage(r[2], r[3], true);

         for (int y = 0; y < r[3]; y++) {
            for (int x = 0; x < r[2]; x++) {
               Gui.setPx(out, x, y, Gui.px(full, r[0] + x, r[1] + y));
            }
         }

         return out;
      }
   }

   private static NativeImage drawn(Category c, String drawing, String key) throws IOException {
      return key == null ? Drawings.load(c, drawing) : Drawings.loadPart(c, drawing, key);
   }

   static NativeImage load(Category c, String drawing, String path) throws IOException {
      if (c == Category.GUI) {
         DrawnParts.Part main = GUI.get(0);
         if (!path.equals(main.path())) {
            return null;
         }

         try (NativeImage inv = Drawings.load(c, drawing)) {
            byte[] b = Variant.readVanilla(path);
            if (inv != null && b != null) {
               NativeImage full = NativeImage.read(b);
               int[] r = main.region();

               for (int y = 0; y < Math.min(r[3], inv.getHeight()); y++) {
                  for (int x = 0; x < Math.min(r[2], inv.getWidth()); x++) {
                     Gui.setPx(full, r[0] + x, r[1] + y, Gui.px(inv, x, y));
                  }
               }

               return full;
            } else {
               return null;
            }
         }
      } else {
         boolean blinking = path.contains("_blinking");
         String base = path.replace("_blinking", "");
         DrawnParts.Part part = null;

         for (DrawnParts.Part p : parts(c)) {
            if (p.path().equals(base)) {
               part = p;
            }
         }

         if (part == null) {
            return null;
         }

         NativeImage img = drawn(c, drawing, part.key());
         if (img == null && part.key() != null) {
            NativeImage from = "hardcore_half".equals(part.key()) ? drawn(c, drawing, "hardcore") : null;
            if (from == null) {
               from = drawn(c, drawing, null);
            }

            if (from == null) {
               return null;
            }

            if (part.key().endsWith("half")) {
               try (NativeImage full = from) {
                  img = cutTo(full, part.path());
               }
            } else {
               img = from;
            }
         }

         if (img != null && blinking) {
            lighten(img);
         }

         return img;
      }
   }

   private static NativeImage cutTo(NativeImage full, String shapePath) throws IOException {
      byte[] b = Variant.readVanilla(shapePath);
      int w = full.getWidth();
      int h = full.getHeight();
      NativeImage out = new NativeImage(w, h, true);
      if (b == null) {
         return out;
      }

      try (NativeImage shape = NativeImage.read(b)) {
         int sw = shape.getWidth();
         int sh = shape.getHeight();

         for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
               boolean in = Gui.px(shape, x * sw / w, y * sh / h) >>> 24 != 0;
               Gui.setPx(out, x, y, in ? Gui.px(full, x, y) : 0);
            }
         }
      }

      return out;
   }

   private static void lighten(NativeImage img) {
      for (int y = 0; y < img.getHeight(); y++) {
         for (int x = 0; x < img.getWidth(); x++) {
            int c = Gui.px(img, x, y);
            if (c >>> 24 != 0) {
               int r = c >> 16 & 0xFF;
               int g = c >> 8 & 0xFF;
               int b = c & 0xFF;
               r += (255 - r) * 45 / 100;
               g += (255 - g) * 45 / 100;
               b += (255 - b) * 45 / 100;
               Gui.setPx(img, x, y, c & 0xFF000000 | r << 16 | g << 8 | b);
            }
         }
      }
   }

   static int writeExtras(Path textures, Category c, String drawing) {
      int n = 0;

      for (DrawnParts.Part p : parts(c)) {
         if (p.key() != null && c == Category.GUI) {
            try (NativeImage img = Drawings.loadPart(c, drawing, p.key())) {
               if (img != null) {
                  Path dest = textures.resolve(p.path());
                  Files.createDirectories(dest.getParent());
                  img.writeToFile(dest);
                  byte[] meta = Variant.readVanilla(p.path() + ".mcmeta");
                  if (meta != null) {
                     com.astra.AtomicIo.write(textures.resolve(p.path() + ".mcmeta"), meta);
                  }

                  n++;
               }
            } catch (IOException e) {
               AstraClient.LOGGER.warn("Couldn't write the drawn {}: {}", p.label(), e.toString());
            }
         }
      }

      return n;
   }

   public record Part(String key, String label, String path, int[] region) {
   }
}
