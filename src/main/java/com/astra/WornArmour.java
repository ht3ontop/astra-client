package com.astra;

import com.astra.compat.Gui;
import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class WornArmour {
   private static final int[] HELMET = new int[]{0, 0, 64, 16};
   private static final int[] CHESTPLATE = new int[]{16, 16, 40, 16};
   private static final int[] BOOTS = new int[]{0, 16, 16, 16};
   private static final int[] WHOLE = new int[]{0, 0, 64, 32};
   private static final Map<String, Optional<Category.Target>> CACHE = new HashMap<>();

   private WornArmour() {
   }

   public static Category.Target wornTarget(String itemId) {
      return CACHE.computeIfAbsent(itemId, k -> Optional.ofNullable(findWornTarget(k))).orElse(null);
   }

   private static Category.Target findWornTarget(String itemId) {
      int us = itemId.lastIndexOf(95);
      if (us < 0) {
         return null;
      }

      String material = switch (itemId.substring(0, us)) {
         case "golden" -> "gold";
         case "turtle" -> "turtle_scute";
         default -> itemId.substring(0, us);
      };
      String humanoid = "entity/equipment/humanoid/" + material + ".png";

      Category.Target t = switch (itemId.substring(us + 1)) {
         case "helmet" -> new Category.Target(humanoid, List.of(), HELMET);
         case "chestplate" -> new Category.Target(humanoid, List.of(), CHESTPLATE);
         case "boots" -> new Category.Target(humanoid, List.of(), BOOTS);
         case "leggings" -> new Category.Target("entity/equipment/humanoid_leggings/" + material + ".png", List.of(), WHOLE);
         default -> null;
      };

      try {
         return t != null && Variant.readVanilla(t.path()) != null ? t : null;
      } catch (IOException e) {
         return null;
      }
   }

   public static List<WornArmour.Face> faces(Category.Target worn) {
      int[] r = worn.region() != null ? worn.region() : WHOLE;
      if (Arrays.equals(r, HELMET)) {
         return List.of(
            new WornArmour.Face("Whole", null),
            new WornArmour.Face("Top", new int[]{8, 0, 8, 8}),
            new WornArmour.Face("Front", new int[]{8, 8, 8, 8}),
            new WornArmour.Face("Back", new int[]{24, 8, 8, 8}),
            new WornArmour.Face("Right", new int[]{0, 8, 8, 8}),
            new WornArmour.Face("Left", new int[]{16, 8, 8, 8}),
            new WornArmour.Face("Bottom", new int[]{16, 0, 8, 8})
         );
      } else if (Arrays.equals(r, CHESTPLATE)) {
         return List.of(
            new WornArmour.Face("Whole", null),
            new WornArmour.Face("Front", new int[]{4, 4, 8, 12}),
            new WornArmour.Face("Back", new int[]{16, 4, 8, 12}),
            new WornArmour.Face("Top", new int[]{4, 0, 8, 4}),
            new WornArmour.Face("Arm top", new int[]{28, 0, 4, 4}),
            new WornArmour.Face("Arm", new int[]{28, 4, 4, 12}),
            new WornArmour.Face("Arm out", new int[]{24, 4, 4, 12})
         );
      } else {
         return Arrays.equals(r, BOOTS)
            ? List.of(
               new WornArmour.Face("Whole", null),
               new WornArmour.Face("Front", new int[]{4, 4, 4, 12}),
               new WornArmour.Face("Back", new int[]{12, 4, 4, 12}),
               new WornArmour.Face("Side", new int[]{0, 4, 4, 12}),
               new WornArmour.Face("Sole", new int[]{8, 0, 4, 4})
            )
            : List.of(
               new WornArmour.Face("Whole", null),
               new WornArmour.Face("Front", new int[]{20, 20, 8, 12}),
               new WornArmour.Face("Back", new int[]{32, 20, 8, 12}),
               new WornArmour.Face("Leg", new int[]{4, 20, 4, 12}),
               new WornArmour.Face("Leg out", new int[]{0, 20, 4, 12}),
               new WornArmour.Face("Leg back", new int[]{12, 20, 4, 12})
            );
      }
   }

   public static NativeImage vanillaPart(Category.Target worn) throws IOException {
      byte[] b = Variant.readVanilla(worn.path());
      if (b == null) {
         return null;
      }

      try (NativeImage full = NativeImage.read(b)) {
         int[] r = worn.region() != null ? worn.region() : WHOLE;
         int fw = full.getWidth();
         int fh = full.getHeight();
         int x0 = r[0] * fw / 64;
         int y0 = r[1] * fh / 32;
         int w = r[2] * fw / 64;
         int h = r[3] * fh / 32;
         NativeImage out = new NativeImage(w, h, true);

         for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
               Gui.setPx(out, x, y, Gui.px(full, x0 + x, y0 + y));
            }
         }

         return out;
      }
   }

   public static NativeImage wornImage(Category.Target worn, NativeImage part, NativeImage icon) throws IOException {
      try {
         if (part == null && icon != null) {
            part = autoPart(worn, icon);
         }
      } finally {
         if (icon != null) {
            icon.close();
         }
      }

      if (part == null) {
         return null;
      }

      int[] r = worn.region();
      if (r == null) {
         return part;
      }

      int fw = part.getWidth() * 64 / r[2];
      int fh = fw / 2;
      NativeImage out = new NativeImage(fw, fh, true);
      out.fillRect(0, 0, fw, fh, 0);
      int x0 = r[0] * fw / 64;
      int y0 = r[1] * fh / 32;

      for (int y = 0; y < part.getHeight() && y0 + y < fh; y++) {
         for (int x = 0; x < part.getWidth() && x0 + x < fw; x++) {
            Gui.setPx(out, x0 + x, y0 + y, Gui.px(part, x, y));
         }
      }

      part.close();
      return out;
   }

   public static NativeImage autoPart(Category.Target worn, NativeImage icon) throws IOException {
      NativeImage base = vanillaPart(worn);
      if (base == null) {
         return null;
      }

      int[] px = matchColours(pixels(base), pixels(icon));
      NativeImage out = toImage(px, base.getWidth(), base.getHeight());
      base.close();
      return out;
   }

   public static int[] matchColours(int[] base, int[] icon) {
      List<Integer> all = new ArrayList<>();

      for (int c : icon) {
         if (c >>> 24 > 64) {
            all.add(c);
         }
      }

      List<Integer> cols = new ArrayList<>(all.stream().filter(c -> luminance(c) >= 30.0F).toList());
      if (cols.size() < 2) {
         cols = all;
      }

      if (cols.size() < 2) {
         return (int[])base.clone();
      }

      cols.sort(Comparator.comparingDouble(WornArmour::luminance));
      float min = Float.MAX_VALUE;
      float max = -1.0F;

      for (int c : base) {
         if (c >>> 24 != 0) {
            float l = luminance(c);
            min = Math.min(min, l);
            max = Math.max(max, l);
         }
      }

      int[] out = (int[])base.clone();

      for (int i = 0; i < out.length; i++) {
         int c = base[i];
         if (c >>> 24 != 0) {
            float t = max > min ? (luminance(c) - min) / (max - min) : 0.5F;
            int pick = cols.get(Math.round(t * (cols.size() - 1)));
            out[i] = c & 0xFF000000 | pick & 16777215;
         }
      }

      return out;
   }

   public static int[] pixels(NativeImage img) {
      int w = img.getWidth();
      int h = img.getHeight();
      int[] px = new int[w * h];

      for (int y = 0; y < h; y++) {
         for (int x = 0; x < w; x++) {
            px[y * w + x] = Gui.px(img, x, y);
         }
      }

      return px;
   }

   public static NativeImage toImage(int[] px, int w, int h) {
      NativeImage img = new NativeImage(w, h, true);

      for (int y = 0; y < h; y++) {
         for (int x = 0; x < w; x++) {
            Gui.setPx(img, x, y, px[y * w + x]);
         }
      }

      return img;
   }

   private static float luminance(int c) {
      return (float)((c >> 16 & 0xFF) * 0.299F + (c >> 8 & 0xFF) * 0.587F + (c & 0xFF) * 0.114F);
   }

   public record Face(String label, int[] box) {
   }
}
