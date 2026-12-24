package com.astra;

import net.minecraft.client.gui.GuiGraphics;

/**
 * Animated styles for the Astra menu (Design › Styles): Rainy, Sakura and Polar Lights. Picking one
 * gives the menu its colours, and the effect plays inside the menu window behind the pages.
 */
public final class Ambience {
   public static final String[] NAMES = {"Off", "Rainy", "Sakura", "Polar Lights"};

   private Ambience() {
   }

   public static boolean on() {
      return Effects.menuFx > 0;
   }

   /** Picks an effect (0 = none) without touching the colours. */
   public static void pick(int mode) {
      Effects.menuFx = Math.floorMod(mode, NAMES.length);
      Effects.save();
   }

   /** Draws the picked effect into a w x h box at 0,0. */
   public static void draw(GuiGraphics c, int w, int h) {
      draw(c, w, h, Effects.menuFx);
   }

   /** Draws one effect into a w x h box at 0,0 (also the small previews on the style cards). */
   public static void draw(GuiGraphics c, int w, int h, int mode) {
      float t = (System.currentTimeMillis() % 3600000L) / 1000.0F;
      switch (mode) {
         case 1 -> rain(c, w, h, t);
         case 2 -> sakura(c, w, h, t);
         case 3 -> polar(c, w, h, t);
         default -> {
         }
      }
   }

   /** How many of something for this box: dense enough on a big menu, not crowded on a small card. */
   private static int count(int w, int h, float perTenThousand, int max) {
      return Math.max(6, Math.min(max, Math.round(w * h / 10000.0F * perTenThousand)));
   }

   // ----- Rainy: layered rain, drifting mist, drops on the glass and far lightning

   private static void rain(GuiGraphics c, int w, int h, float t) {
      c.fillGradient(0, 0, w, h, 0x34142236, 0x44080D18);
      float cyc = t % 12.0F;
      if (cyc > 10.4F && cyc < 11.2F) {
         float k = cyc - 10.4F;
         float f = k < 0.08F ? k / 0.08F : k < 0.16F ? 0.35F : k < 0.24F ? 1.0F : Math.max(0.0F, 1.0F - (k - 0.24F) / 0.5F);
         c.fillGradient(0, 0, w, h, argb(0.30F * f, 0xD8E4FF), argb(0.05F * f, 0xD8E4FF));
      }

      // mist: two soft bands drifting sideways
      int seg = Math.max(8, w / 12);
      for (int m = 0; m < 2; m++) {
         float my = h * (0.45F + m * 0.3F) + (float)Math.sin(t * 0.3F + m) * h * 0.04F;
         int bandH = Math.max(6, h / 6);
         float shift = (t * (6.0F + m * 4.0F)) % w;
         for (int x = -w; x < w; x += seg) {
            float xx = x + shift;
            float a = 0.05F + 0.04F * (float)Math.sin(xx * 0.03F + m * 2.0F);
            c.fillGradient((int)xx, (int)my - bandH, (int)xx + seg, (int)my, argb(0.0F, 0x9FB4D0), argb(a, 0x9FB4D0));
            c.fillGradient((int)xx, (int)my, (int)xx + seg, (int)my + bandH, argb(a, 0x9FB4D0), argb(0.0F, 0x9FB4D0));
         }
      }

      float slant = 0.16F;
      int drops = count(w, h, 9.0F, 300);
      for (int i = 0; i < drops; i++) {
         float depth = hash(i, 3);
         float speed = 220.0F + depth * 260.0F;
         float len = 6.0F + depth * 16.0F;
         float span = h + len + 20.0F;
         float y = (hash(i, 1) * span + t * speed) % span - len;
         float x = ((hash(i, 2) * (w + 60.0F) + y * slant) % (w + 60.0F)) - 30.0F;
         float a = 0.16F + depth * 0.34F;
         int col = depth > 0.7F ? 0xDCE8FF : 0x9FB6D8;
         for (float k = 0; k < len; k += 2.0F) {
            int px = (int)(x + k * slant);
            int py = (int)(y + k);
            c.fill(px, py, px + 1, py + 2, argb(a * (0.3F + 0.7F * k / len), col));
         }
      }

      // drops on the glass: still beads, now and then one slides down leaving a thin trail
      int beads = count(w, h, 2.2F, 70);
      for (int i = 0; i < beads; i++) {
         float bx = hash(i, 11) * w;
         float life = 6.0F + hash(i, 12) * 8.0F;
         float lt = (t + hash(i, 13) * life) % life;
         float by = hash(i, 14) * h * 0.8F;
         float slide = lt > life * 0.7F ? (lt - life * 0.7F) / (life * 0.3F) : 0.0F;
         float yy = by + slide * slide * h * 0.5F;
         float a = lt < 0.6F ? lt / 0.6F : 1.0F - slide;
         int s = hash(i, 15) > 0.7F ? 2 : 1;
         if (slide > 0.0F) {
            c.fill((int)bx, (int)by, (int)bx + 1, (int)yy, argb(0.10F * a, 0xDCE8FF));
         }

         c.fill((int)bx, (int)yy, (int)bx + s + 1, (int)yy + s + 1, argb(0.45F * a, 0xDCE8FF));
         c.fill((int)bx, (int)yy, (int)bx + 1, (int)yy + 1, argb(0.8F * a, 0xFFFFFF));
      }

      // splashes along the bottom edge
      int splashes = Math.max(3, w / 25);
      for (int i = 0; i < splashes; i++) {
         float per = 0.5F + hash(i, 21) * 0.6F;
         float cycle = (t + hash(i, 22) * per) / per;
         float st = cycle - (float)Math.floor(cycle);
         if (st < 0.5F) {
            float r = 1.0F + st * 12.0F;
            int sx = (int)(hash(i * 13 + (int)cycle, 23) * w);
            c.fill((int)(sx - r), h - 3, (int)(sx + r), h - 2, argb(0.45F * (1.0F - st * 2.0F), 0xDCE8FF));
            c.fill(sx, h - 4 - (int)(st * 8), sx + 1, h - 3 - (int)(st * 8), argb(0.5F * (1.0F - st * 2.0F), 0xDCE8FF));
         }
      }
   }

   // ----- Sakura: warm light, a blossoming branch in the top right corner, petals turning in the wind

   private static void sakura(GuiGraphics c, int w, int h, float t) {
      c.fillGradient(0, 0, w, h, 0x34FF9AC8, 0x0CFF8FC7);
      for (int r = 4; r >= 1; r--) {
         int rw = w * r / 6;
         int rh = h * r / 5;
         c.fillGradient(0, 0, rw, rh, argb(0.035F, 0xFFE6F2), argb(0.0F, 0xFFE6F2));
      }

      branch(c, w, h, t);
      int petals = count(w, h, 2.6F, 110);
      float gust = (float)Math.max(0.0, Math.sin(t * 0.35F)) * 30.0F;
      for (int i = 0; i < petals; i++) {
         float depth = hash(i, 3);
         float fall = 12.0F + depth * 24.0F;
         float drift = 16.0F + depth * 30.0F;
         float spanY = h + 40.0F;
         float spanX = w + 80.0F;
         float y = (hash(i, 1) * spanY + t * fall) % spanY - 20.0F;
         float sway = (float)Math.sin(t * (0.9F + hash(i, 5)) + i) * (8.0F + depth * 14.0F);
         float x = ((hash(i, 2) * spanX + t * drift + sway + gust * depth) % spanX + spanX) % spanX - 40.0F;
         float turn = (float)Math.cos(t * (1.4F + hash(i, 6) * 2.0F) + i * 1.7F);
         int size = depth > 0.8F ? 3 : depth > 0.4F ? 2 : 1;
         float a = 0.35F + depth * 0.55F;
         int col = hash(i, 7) > 0.6F ? 0xFFDCEB : hash(i, 7) > 0.25F ? 0xFFB3D4 : 0xFF94C2;
         petal(c, x, y, size, turn, a, col);
      }
   }

   private static void branch(GuiGraphics c, int w, int h, float t) {
      float sway = (float)Math.sin(t * 0.6F) * 2.0F;
      int len = Math.max(30, w / 3);
      for (int i = 0; i < len; i += 2) {
         float u = i / (float)len;
         float x = w + 2 - i;
         float y = h * 0.08F + u * u * h * 0.10F + (float)Math.sin(u * 5.0F) * 3.0F + sway * u;
         int th = Math.max(1, Math.round(3.0F * (1.0F - u)) + 1);
         c.fill((int)x, (int)y, (int)x + 2, (int)y + th, argb(0.75F, 0x4A2A30));
         if (i % 14 == 6) {
            int bx = (int)x;
            int by = (int)y - 2;
            int bc = hash(i, 31) > 0.5F ? 0xFFC4DD : 0xFFA3CC;
            c.fill(bx - 2, by, bx + 3, by + 2, argb(0.85F, bc));
            c.fill(bx - 1, by - 1, bx + 2, by + 3, argb(0.85F, bc));
            c.fill(bx, by, bx + 1, by + 1, argb(0.9F, 0xFFF0A0));
         }
      }
   }

   private static void petal(GuiGraphics c, float x, float y, int p, float turn, float a, int col) {
      // a soft oval with a notch at the top; its width follows the turn so it seems to flip in the air
      float[] rows = {0.45F, 0.85F, 1.0F, 1.0F, 0.8F, 0.4F};
      float full = (3.0F + p * 1.6F) * Math.max(0.25F, Math.abs(turn));
      int py = (int)y;
      int hh = Math.max(1, Math.round(p * 0.7F));
      if (p >= 3) {
         c.fill((int)(x - full / 2 - 1), py - 1, (int)(x + full / 2 + 1), py + hh * rows.length + 1, argb(a * 0.12F, col));
      }

      for (int r = 0; r < rows.length; r++) {
         int wd = Math.max(1, Math.round(full * rows[r]));
         int px = Math.round(x - wd / 2.0F);
         int shade = r == 0 ? mix(col, 0xFFFFFF, 0.4F) : r >= 4 ? mix(col, 0xC0507A, 0.3F) : col;
         if (r == 0 && wd >= 3) {
            c.fill(px, py, px + wd / 2, py + hh, argb(a, shade));
            c.fill(px + wd / 2 + 1, py, px + wd, py + hh, argb(a, shade));
         } else {
            c.fill(px, py, px + wd, py + hh, argb(a, shade));
         }

         py += hh;
      }
   }

   // ----- Polar Lights: stars, curtains of light with rays, a glowing horizon, a shooting star

   private static void polar(GuiGraphics c, int w, int h, float t) {
      c.fillGradient(0, 0, w, h, 0x40020814, 0x28041A1E);
      int stars = count(w, h, 2.0F, 90);
      for (int i = 0; i < stars; i++) {
         float tw = 0.25F + 0.55F * (0.5F + 0.5F * (float)Math.sin(t * (0.7F + hash(i, 4) * 1.5F) + i));
         int sx = (int)(hash(i, 1) * w);
         int sy = (int)(hash(i, 2) * h * 0.75F);
         c.fill(sx, sy, sx + 1, sy + 1, argb(tw * 0.7F, 0xFFFFFF));
         if (hash(i, 5) > 0.92F) {
            c.fill(sx - 1, sy, sx + 2, sy + 1, argb(tw * 0.25F, 0xFFFFFF));
            c.fill(sx, sy - 1, sx + 1, sy + 2, argb(tw * 0.25F, 0xFFFFFF));
         }
      }

      float sc = t % 7.0F;
      if (sc < 0.7F) {
         int seed = (int)(t / 7.0F);
         float sx = (0.2F + hash(seed, 41) * 0.6F) * w + sc * w * 0.4F;
         float sy = hash(seed, 42) * h * 0.3F + sc * h * 0.15F;
         for (int k = 0; k < 14; k++) {
            c.fill((int)(sx - k * 2.6F), (int)(sy - k * 1.0F), (int)(sx - k * 2.6F) + 2, (int)(sy - k * 1.0F) + 1, argb((1.0F - k / 14.0F) * (1.0F - sc / 0.7F) * 0.8F, 0xFFFFFF));
         }
      }

      int step = 2;
      for (int band = 0; band < 3; band++) {
         float base = h * (0.24F + band * 0.11F);
         float amp = h * (0.06F + band * 0.02F);
         int col = band == 0 ? 0x4DFFB0 : band == 1 ? 0x2EE6D0 : 0xA07BFF;
         int tip = band == 2 ? 0xFF7BD5 : 0x8A7BFF;
         for (int x = 0; x < w; x += step) {
            float u = x / (float)w;
            float yy = base + (float)(Math.sin(u * 5.0F + t * 0.45F + band) * amp + Math.sin(u * 13.0F - t * 0.8F + band * 2) * amp * 0.35F);
            float glow = 0.5F + 0.5F * (float)Math.sin(u * 9.0F - t * 1.3F + band * 1.7F);
            glow *= 0.5F + 0.5F * (float)Math.sin(u * 2.3F + t * 0.3F + band);
            float ray = 0.85F + 0.15F * (float)Math.sin(x * 0.35F + t * 2.0F + band * 3.0F);
            float a = (0.10F + 0.30F * glow) * ray;
            int height = (int)(h * (0.14F + 0.16F * glow));
            c.fillGradient(x, (int)yy - height, x + step, (int)yy - height / 2, argb(0.0F, tip), argb(a * 0.5F, tip));
            c.fillGradient(x, (int)yy - height / 2, x + step, (int)yy, argb(a * 0.5F, col), argb(a, col));
            c.fill(x, (int)yy, x + step, (int)yy + 1, argb(Math.min(1.0F, a * 1.6F), mix(col, 0xFFFFFF, 0.55F)));
            c.fillGradient(x, (int)yy + 1, x + step, (int)yy + 1 + height / 5, argb(a * 0.5F, col), argb(0.0F, col));
         }
      }

      c.fillGradient(0, h - h / 5, w, h, argb(0.0F, 0x2EE6A8), argb(0.10F, 0x2EE6A8));
   }

   // ----- helpers

   private static int argb(float a, int rgb) {
      return (int)(Math.max(0.0F, Math.min(1.0F, a)) * 255.0F) << 24 | rgb & 0xFFFFFF;
   }

   private static int mix(int a, int b, float k) {
      int r = (int)((a >> 16 & 255) + ((b >> 16 & 255) - (a >> 16 & 255)) * k);
      int g = (int)((a >> 8 & 255) + ((b >> 8 & 255) - (a >> 8 & 255)) * k);
      int bl = (int)((a & 255) + ((b & 255) - (a & 255)) * k);
      return r << 16 | g << 8 | bl;
   }

   private static float hash(int i, int salt) {
      int h = i * 374761393 + salt * 668265263;
      h = (h ^ h >>> 13) * 1274126177;
      h ^= h >>> 16;
      return (h & 0xFFFFFF) / (float)0x1000000;
   }
}
