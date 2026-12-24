package com.astra;

import com.astra.compat.Gui;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;

/**
 * Design › Menu decoration: what falls in the menus instead of snow - relaxed rain, blossoms, autumn leaves,
 * hearts, stars or confetti. Shapes are drawn once into a small atlas (anti-aliased, white) and tinted per piece,
 * all pieces go out as one draw.
 */
public final class MenuDeco {
   public static final String[] NAMES = {"Off", "Rain", "Blossoms", "Leaves", "Hearts", "Stars", "Confetti"};
   private static final Identifier ATLAS = Identifier.fromNamespaceAndPath("astra", "menu_deco");
   private static final int CELL = 24;
   private static final int SHAPES = 6; // rain, petal, leaf, heart, star, square
   private static final float[][] P = new float[90][6];
   private static DynamicTexture atlas;
   private static final com.astra.compat.QuadBatch BATCH = new com.astra.compat.QuadBatch();

   static {
      java.util.Random r = new java.util.Random(7);
      for (float[] p : P) {
         p[0] = r.nextFloat(); // x
         p[1] = r.nextFloat(); // y
         p[2] = r.nextInt(3);  // depth
         p[3] = r.nextFloat() * 6.28F; // phase
         p[4] = r.nextFloat(); // speed
         p[5] = r.nextFloat(); // colour pick
      }
   }

   private MenuDeco() {
   }

   /** 0 = off (the winter snow was removed in 2.1.9). */
   public static boolean active() {
      return Effects.menuDeco > 0 && Effects.menuDeco < NAMES.length;
   }

   private static int colour(int kind, float pick) {
      int[] c = switch (kind) {
         case 1 -> new int[]{0xAFC8FF, 0x9CB8F0, 0xC8DAFF};
         case 2 -> new int[]{0xFFC4DD, 0xFFB0CF, 0xFFE0EC};
         case 3 -> new int[]{0xE8862E, 0xD9531E, 0xF2B33D, 0xB5651D};
         case 4 -> new int[]{0xFF5C8A, 0xFF85A6, 0xE0446E};
         case 5 -> new int[]{0xFFF2A8, 0xFFFFFF, 0xFFE070};
         default -> new int[]{0xFF5C8A, 0x5CC8FF, 0xFFE070, 0x7CE38B, 0xB28CFF};
      };
      return c[Math.min(c.length - 1, (int)(pick * c.length))];
   }

   private static int shape(int kind) {
      return switch (kind) {
         case 1 -> 0;
         case 2 -> 1;
         case 3 -> 2;
         case 4 -> 3;
         case 5 -> 4;
         default -> 5;
      };
   }

   public static void draw(GuiGraphics ctx, int w, int h, float fadeIn) {
      int kind = Effects.menuDeco;
      ensureAtlas();
      double scale = Minecraft.getInstance().getWindow().getGuiScale();
      int rw = (int)Math.round(w * scale);
      int rh = (int)Math.round(h * scale);
      double t = Util.getMillis() / 1000.0;
      Gui.push(ctx);
      Gui.scale(ctx, (float)(1.0 / scale), (float)(1.0 / scale));
      com.astra.compat.QuadBatch batch = BATCH.clear();
      int sh = shape(kind);
      boolean rain = kind == 1;
      boolean stars = kind == 5;
      for (float[] p : P) {
         int depth = (int)p[2];
         float size = (0.45F + depth * 0.28F) * (float)scale / 2.0F;
         int s = Math.max(6, Math.round(CELL * size));
         double fall = (rain ? 160.0 : stars ? 6.0 : 14.0 + depth * 7.0) * scale * (0.8 + p[4] * 0.4);
         double span = rh + s * 2;
         double y = (p[1] * span + t * fall) % span - s;
         double sway = rain ? t * 18.0 * scale : Math.sin(t * (0.5 + p[4] * 0.5) + p[3]) * (8.0 + depth * 6.0) * scale;
         double x = ((p[0] * rw + sway) % rw + rw) % rw;
         float alpha = (0.45F + depth * 0.2F) * fadeIn;
         if (stars) {
            alpha *= 0.55F + 0.45F * (float)Math.sin(t * (1.5 + p[4] * 2.0) + p[3]);
         }
         int tint = ((int)(Math.max(0.0F, Math.min(1.0F, alpha)) * 255.0F) << 24) | colour(kind, p[5]);
         batch.region((int)x - s / 2, (int)y - s / 2, s, s, sh * CELL, 0, CELL, CELL, SHAPES * CELL, CELL, tint);
      }
      batch.submit(ctx, ATLAS);
      Gui.pop(ctx);
   }

   private static void ensureAtlas() {
      if (atlas != null) {
         return;
      }
      NativeImage img = new NativeImage(SHAPES * CELL, CELL, true);
      for (int k = 0; k < SHAPES; k++) {
         for (int py = 0; py < CELL; py++) {
            for (int px = 0; px < CELL; px++) {
               float a = 0.0F;
               int ss = 3; // 3x3 supersampling
               for (int sy = 0; sy < ss; sy++) {
                  for (int sx = 0; sx < ss; sx++) {
                     float x = (px + (sx + 0.5F) / ss) / CELL * 2.0F - 1.0F;
                     float y = (py + (sy + 0.5F) / ss) / CELL * 2.0F - 1.0F;
                     if (inside(k, x, y)) {
                        a += 1.0F / (ss * ss);
                     }
                  }
               }
               if (a > 0.0F) {
                  Gui.setPx(img, k * CELL + px, py, ((int)(a * 255.0F) << 24) | 0xFFFFFF);
               }
            }
         }
      }
      atlas = Gui.dynamicTexture("Astra menu decoration", img);
      Minecraft.getInstance().getTextureManager().register(ATLAS, atlas);
   }

   /** x, y in -1..1. */
   private static boolean inside(int k, float x, float y) {
      switch (k) {
         case 0: { // rain streak, slightly slanted
            float lx = x + y * 0.18F;
            return Math.abs(lx) < 0.07F && Math.abs(y) < 0.9F;
         }
         case 1: { // blossom petal: a rounded drop
            float yy = y + 0.1F;
            float r = 0.55F * (1.0F - Math.max(0.0F, -yy) * 0.6F);
            return x * x / (r * r) + yy * yy / 0.6F < 1.0F && !(yy < -0.55F && Math.abs(x) < 0.12F);
         }
         case 2: { // leaf: two arcs with a stem
            float rx = (x - y) * 0.7071F, ry = (x + y) * 0.7071F;
            boolean blade = rx * rx / 0.18F + ry * ry / 0.7F < 1.0F;
            boolean stem = Math.abs(rx) < 0.05F && ry > 0.7F && ry < 0.95F;
            boolean vein = Math.abs(rx) < 0.03F && Math.abs(ry) < 0.7F;
            return (blade && !vein) || stem;
         }
         case 3: { // heart
            float hx = x * 1.15F, hy = -y * 1.15F + 0.25F;
            float q = hx * hx + hy * hy - 0.55F;
            return q * q * q - hx * hx * hy * hy * hy < 0.0F;
         }
         case 4: { // five-pointed star: point in the 10-corner polygon
            boolean in = false;
            for (int a = 0, b = 9; a < 10; b = a++) {
               double ra = a % 2 == 0 ? 0.95 : 0.4, rb = b % 2 == 0 ? 0.95 : 0.4;
               double ta = -Math.PI / 2.0 + a * Math.PI / 5.0, tb = -Math.PI / 2.0 + b * Math.PI / 5.0;
               double ax = Math.cos(ta) * ra, ay = Math.sin(ta) * ra + 0.05, bx = Math.cos(tb) * rb, by = Math.sin(tb) * rb + 0.05;
               if ((ay > y) != (by > y) && x < (bx - ax) * (y - ay) / (by - ay) + ax) {
                  in = !in;
               }
            }
            return in;
         }
         default: // confetti: a small tilted rectangle
            float cx = x * 0.866F - y * 0.5F, cy = x * 0.5F + y * 0.866F;
            return Math.abs(cx) < 0.55F && Math.abs(cy) < 0.3F;
      }
   }
}
