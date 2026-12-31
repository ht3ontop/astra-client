package com.astra;

import com.mojang.blaze3d.platform.NativeImage;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.renderer.texture.DynamicTexture;

/**
 * Makes every cape (and wing) picture move, without extra frames in the jar: the texture is redrawn
 * from its original pixels a few times a second while someone wears it — a shine sweeping across,
 * bright parts (lightning, glow, stars) pulsing and a few pixels sparkling. Capes whose data has
 * "anim": "scroll" also flow slowly downwards (water, galaxy, rainbow, lava...); "petals" lets
 * cherry blossom petals drift down and sway across the picture (sakura capes and wings).
 * 1.37.0: "embers" (glowing leaves fall), "runes" (green runes glow, motes rise), "chimes" (wind
 * chimes swing from the top beam) and "grin" (the face's eyes and mouth pulse).
 */
public final class CapeAnimator {
   private static final class Anim {
      final DynamicTexture tex;
      final int[] base;
      final int w;
      final int h;
      final String mode;
      long lastUsed;
      long lastDrawn;
      /** "petals" mode: each petal's start, speed, sway and colour. */
      float[] px;
      float[] py;
      float[] pv;
      float[] pp;
      int[] pc;
      /** "stars" mode: the picture without its stars, and the stars as moving points. */
      int[] sky;
      float[] sx;
      float[] sy;
      float[] sv;
      int[] sc;

      Anim(DynamicTexture tex, int[] base, int w, int h, String mode) {
         this.tex = tex;
         this.base = base;
         this.w = w;
         this.h = h;
         this.mode = mode;
         if (mode.equals("stars")) {
            this.findStars();
         } else if (mode.equals("petals") || mode.equals("embers") || mode.equals("runes")) {
            java.util.Random r = new java.util.Random(w * 977L + h);
            int k = Math.max(1, w / 64);
            int n = this.square() ? 22 : 16 + 4 * k;
            int[] cols = switch (mode) {
               case "embers" -> new int[]{0xFFFF9A2E, 0xFFE8481E, 0xFFFFD25C, 0xFFB0261A, 0xFFFF6A1A};
               case "runes" -> new int[]{0xFFA8FF7A, 0xFF7FDC5A, 0xFFE0FFD0};
               default -> new int[]{0xFFFFB7CF, 0xFFFF8FB7, 0xFFFFD6E6, 0xFFFFFFFF, 0xFFF77AA6};
            };
            if (mode.equals("runes")) {
               n /= 2;
            }

            this.px = new float[n];
            this.py = new float[n];
            this.pv = new float[n];
            this.pp = new float[n];
            this.pc = new int[n];
            for (int i = 0; i < n; i++) {
               this.px[i] = r.nextFloat();
               this.py[i] = r.nextFloat();
               this.pv[i] = 0.05F + r.nextFloat() * 0.07F;
               this.pp[i] = r.nextFloat() * 6.28F;
               this.pc[i] = cols[r.nextInt(cols.length)];
            }
         }
      }

      /** Wings are one square picture; capes are a 64x32 sheet with the faces in the top left. */
      boolean square() {
         return this.w == this.h;
      }

      /** Lifts the bright little dots out of the picture (filled in from around them) to move them. */
      void findStars() {
         this.sky = this.base.clone();
         java.util.List<float[]> stars = new java.util.ArrayList<>();
         int k = Math.max(1, this.w / 64);
         for (int y = k + 1; y < 17 * k - 1 && y < this.h - 1; y++) {
            for (int x = k + 1; x < 22 * k - 1 && x < this.w - 1; x++) {
               float l = lum(this.base[y * this.w + x]);
               float around = (lum(this.base[y * this.w + x - 1]) + lum(this.base[y * this.w + x + 1]) + lum(this.base[(y - 1) * this.w + x]) + lum(this.base[(y + 1) * this.w + x])) / 4;
               if (l > 0.55F && l - around > 0.12F) {
                  this.sky[y * this.w + x] = avg(this.base[y * this.w + x - 2 >= 0 ? y * this.w + x - 2 : y * this.w + x], this.base[(y + 2 < this.h ? y + 2 : y) * this.w + x]);
                  stars.add(new float[]{x, y, this.base[y * this.w + x]});
               }
            }
         }

         java.util.Random r = new java.util.Random(this.w * 31L + stars.size());
         int n = Math.max(stars.size(), 18 * k);
         this.sx = new float[n];
         this.sy = new float[n];
         this.sv = new float[n];
         this.sc = new int[n];
         for (int i = 0; i < n; i++) {
            float[] st = i < stars.size() ? stars.get(i) : new float[]{k + r.nextFloat() * 21 * k, k + r.nextFloat() * 16 * k, 0xFFFFFFFF};
            this.sx[i] = st[0];
            this.sy[i] = st[1];
            this.sv[i] = 0.3F + r.nextFloat() * 1.2F;
            this.sc[i] = (int)st[2];
         }
      }
   }

   private static final Map<Object, Anim> ANIMS = new ConcurrentHashMap<>();
   public static volatile boolean enabled = true;

   private CapeAnimator() {
   }

   /** Registers a freshly loaded cape texture for animation. */
   public static void track(Object key, DynamicTexture tex, String mode) {
      NativeImage img = tex.getPixels();
      if (img == null) {
         return;
      }

      int w = img.getWidth();
      int h = img.getHeight();
      int[] base = new int[w * h];
      for (int y = 0; y < h; y++) {
         for (int x = 0; x < w; x++) {
            base[y * w + x] = com.astra.compat.Gui.px(img, x, y);
         }
      }

      ANIMS.put(key, new Anim(tex, base, w, h, mode == null ? "shine" : mode));
   }

   /** Someone is drawing this cape right now: keep it moving. */
   public static void used(Object key) {
      Anim a = ANIMS.get(key);
      if (a != null) {
         a.lastUsed = System.currentTimeMillis();
      }
   }

   /** Client tick: redraw the capes that were on screen lately (about 12 times a second). */
   public static void tick() {
      if (!enabled) {
         return;
      }

      long now = System.currentTimeMillis();
      for (Anim a : ANIMS.values()) {
         if (now - a.lastUsed > 3000L || now - a.lastDrawn < 80L) {
            continue;
         }

         a.lastDrawn = now;
         NativeImage img = a.tex.getPixels();
         if (img == null) {
            continue;
         }

         draw(a, img, now / 1000.0);
         upload(a, img);
      }
   }

   /**
    * Capes (64x32 sheets) only ever change inside the faces (x 1..22, y 1..17 in 64x32 units, see draw): only that
    * part goes to the GPU, not the whole sheet (an HD cape is up to 8 MB, about 12 times a second). Wings (square
    * pictures) can change anywhere: those are uploaded whole as before.
    */
   private static void upload(Anim a, NativeImage img) {
      int k = Math.max(1, a.w / 64);
      int x0 = k;
      int y0 = k;
      int x1 = Math.min(Math.min(a.w, img.getWidth()), 22 * k);
      int y1 = Math.min(Math.min(a.h, img.getHeight()), 17 * k);
      com.mojang.blaze3d.textures.GpuTexture gpu = a.tex.getTexture();
      if (a.square() || gpu == null || x1 <= x0 || y1 <= y0 || gpu.getWidth(0) != img.getWidth() || gpu.getHeight(0) != img.getHeight()) {
         a.tex.upload();
         return;
      }

      try {
         //#if MC >= 26.4
         //$$ a.tex.upload(); // 26.4 changed the upload API: whole texture as before
         //#elseif MC >= 26.1
         //$$ var enc = com.mojang.blaze3d.systems.RenderSystem.getDevice().createCommandEncoder();
         //$$ try (NativeImage part = new NativeImage(img.format(), x1 - x0, y1 - y0, false)) {
         //$$    img.copyRect(part, x0, y0, 0, 0, x1 - x0, y1 - y0, false, false);
         //$$    enc.writeToTexture(gpu, part, 0, 0, x0, y0);
         //$$ }
         //#else
         var enc = com.mojang.blaze3d.systems.RenderSystem.getDevice().createCommandEncoder();
         enc.writeToTexture(gpu, img, 0, 0, x0, y0, x1 - x0, y1 - y0, x0, y0);
         //#endif
      } catch (RuntimeException e) {
         a.tex.upload();
      }
   }

   private static float lum(int c) {
      return (Math.max(c >> 16 & 255, Math.max(c >> 8 & 255, c & 255)) + Math.min(c >> 16 & 255, Math.min(c >> 8 & 255, c & 255))) / 510.0F;
   }

   private static int avg(int a, int b) {
      return 0xFF000000 | ((a >> 16 & 255) + (b >> 16 & 255)) / 2 << 16 | ((a >> 8 & 255) + (b >> 8 & 255)) / 2 << 8 | ((a & 255) + (b & 255)) / 2;
   }

   /** Galaxy capes: the night sky stays, the stars drift slowly across and twinkle. */
   private static void drawStars(Anim a, NativeImage img, double t) {
      int w = a.w;
      int k = Math.max(1, w / 64);
      int fx0 = k;
      int fx1 = 22 * k;
      int fy0 = k;
      int fy1 = 17 * k;
      for (int y = fy0; y < Math.min(a.h, fy1); y++) {
         for (int x = fx0; x < Math.min(w, fx1); x++) {
            int c = a.sky[y * w + x];
            if (c >>> 24 != 0) {
               com.astra.compat.Gui.setPx(img, x, y, c);
            }
         }
      }

      for (int i = 0; i < a.sx.length; i++) {
         // Each star drifts down and a little sideways, wrapping round inside the face area.
         float x = fx0 + (float)Math.floorMod((long)Math.floor((a.sx[i] - fx0 + t * a.sv[i] * k * 0.6) * 4), (long)(fx1 - fx0) * 4) / 4.0F;
         float y = fy0 + (float)Math.floorMod((long)Math.floor((a.sy[i] - fy0 + t * a.sv[i] * k * 1.1) * 4), (long)(fy1 - fy0) * 4) / 4.0F;
         int px = (int)x;
         int py = (int)y;
         if (px < 0 || py < 0 || px >= w || py >= a.h || a.base[py * w + px] >>> 24 == 0) {
            continue;
         }

         float tw = 0.55F + 0.45F * (float)Math.sin(t * (2.0 + a.sv[i] * 2) + i * 1.7);
         int sc = a.sc[i];
         int bg = a.sky[py * w + px];
         int r = (int)((bg >> 16 & 255) + ((sc >> 16 & 255) - (bg >> 16 & 255)) * tw);
         int g = (int)((bg >> 8 & 255) + ((sc >> 8 & 255) - (bg >> 8 & 255)) * tw);
         int b = (int)((bg & 255) + ((sc & 255) - (bg & 255)) * tw);
         com.astra.compat.Gui.setPx(img, px, py, 0xFF000000 | r << 16 | g << 8 | b);
         if (tw > 0.9F && k > 1) {
            for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
               int qx = px + d[0];
               int qy = py + d[1];
               if (qx >= fx0 && qy >= fy0 && qx < fx1 && qy < fy1 && a.base[qy * w + qx] >>> 24 != 0) {
                  int q = a.sky[qy * w + qx];
                  com.astra.compat.Gui.setPx(img, qx, qy, avg(q, sc));
               }
            }
         }
      }
   }

   /** Sakura: the picture stays (with its shine), cherry blossom petals fall and sway over it. */
   private static void drawPetals(Anim a, NativeImage img, double t) {
      int w = a.w;
      int k = Math.max(1, w / 64);
      boolean wing = a.square();
      int fx0 = wing ? 0 : k;
      int fx1 = wing ? w : 22 * k;
      int fy0 = wing ? 0 : k;
      int fy1 = wing ? a.h : 17 * k;
      int s = wing ? Math.max(2, w / 48) : Math.max(1, k);
      boolean motes = a.mode.equals("runes");
      for (int i = 0; i < a.px.length; i++) {
         double fall = (a.py[i] + t * a.pv[i]) % 1.0;
         if (motes) {
            // Little green lights rising slowly, flickering.
            int mx = fx0 + (int)(Math.floorMod((long)((a.px[i] + Math.sin(t * 0.8 + a.pp[i]) * 0.03) * 10000), 10000L) / 10000.0 * (fx1 - fx0));
            int my = fy1 - 1 - (int)(fall * (fy1 - fy0) * 0.8);
            float fl = 0.5F + 0.5F * (float)Math.sin(t * 5.0 + a.pp[i] * 4);
            int sz = Math.max(1, k / 2);
            for (int dy = 0; dy < sz; dy++) {
               for (int dx = 0; dx < sz; dx++) {
                  int x = mx + dx;
                  int y = my + dy;
                  if (x >= fx0 && y >= fy0 && x < fx1 && y < fy1 && a.base[y * w + x] >>> 24 != 0 && fl > 0.25F) {
                     int bg = a.base[y * w + x];
                     com.astra.compat.Gui.setPx(img, x, y, blend(bg, a.pc[i], fl));
                  }
               }
            }

            continue;
         }

         double sway = Math.sin(t * 1.6 + a.pp[i]) * 0.06 + Math.sin(t * 0.7 + a.pp[i] * 2) * 0.03;
         int cx = fx0 + (int)(Math.floorMod((long)((a.px[i] + sway + t * 0.02) * 10000), 10000L) / 10000.0 * (fx1 - fx0));
         int cy = fy0 + (int)(fall * (fy1 - fy0));
         // Petal: a little 5-pixel blossom shape (bigger on HD pictures), turning as it falls.
         boolean flip = Math.sin(t * 3.0 + a.pp[i] * 3) > 0;
         int edge = darker(a.pc[i]);
         for (int dy = -s; dy <= s; dy++) {
            for (int dx = -s; dx <= s; dx++) {
               int ax = Math.abs(dx);
               int ay = Math.abs(dy);
               boolean in = flip ? ax + ay * 2 <= s * 2 : ax * 2 + ay <= s * 2;
               if (!in) {
                  continue;
               }

               int x = cx + dx;
               int y = cy + dy;
               if (x < fx0 || y < fy0 || x >= fx1 || y >= fy1 || a.base[y * w + x] >>> 24 == 0) {
                  continue;
               }

               boolean rim = flip ? ax + ay * 2 >= s * 2 - 1 : ax * 2 + ay >= s * 2 - 1;
               com.astra.compat.Gui.setPx(img, x, y, rim && s > 1 ? edge : a.pc[i]);
            }
         }
      }
   }

   private static int darker(int c) {
      return 0xFF000000 | (int)((c >> 16 & 255) * 0.82F) << 16 | (int)((c >> 8 & 255) * 0.7F) << 8 | (int)((c & 255) * 0.78F);
   }

   private static void draw(Anim a, NativeImage img, double t) {
      if (a.mode.equals("stars") && a.sky != null) {
         drawStars(a, img, t);
         return;
      }

      if (a.mode.equals("petals") && a.square()) {
         // Wings: the whole picture again, then the petals.
         for (int y = 0; y < a.h; y++) {
            for (int x = 0; x < a.w; x++) {
               int c = a.base[y * a.w + x];
               if (c >>> 24 != 0) {
                  com.astra.compat.Gui.setPx(img, x, y, c);
               }
            }
         }

         drawPetals(a, img, t);
         return;
      }

      int w = a.w;
      int h = a.h;
      int k = Math.max(1, w / 64);
      // The cape's faces sit in x 1..22, y 1..17 (in 64x32 units); keep the rest untouched.
      int fx0 = k;
      int fx1 = 22 * k;
      int fy0 = k;
      int fy1 = 17 * k;
      double sweep = (t * 0.45) % 1.8 - 0.4;
      boolean scroll = a.mode.equals("scroll");
      boolean runes = a.mode.equals("runes");
      boolean grin = a.mode.equals("grin");
      int shift = scroll ? (int)((long)(t * 6.0 * k) % (16L * k)) : 0;
      long frame = (long)(t * 10.0);
      for (int y = fy0; y < Math.min(h, fy1); y++) {
         for (int x = fx0; x < Math.min(w, fx1); x++) {
            int sy = y;
            if (scroll) {
               // Flow down inside each face (rows 1..17 wrap round).
               sy = fy0 + Math.floorMod(y - fy0 - shift, fy1 - fy0);
            }

            int c = a.base[sy * w + x];
            int al = c >>> 24;
            if (al == 0) {
               continue;
            }

            int r = c >> 16 & 255;
            int g = c >> 8 & 255;
            int b = c & 255;
            float u = (x - fx0) / (float)(fx1 - fx0);
            float v = (y - fy0) / (float)(fy1 - fy0);
            float lum = (Math.max(r, Math.max(g, b)) + Math.min(r, Math.min(g, b))) / 510.0F;
            // Bright parts breathe.
            float boost = 1.0F;
            if (lum > 0.62F) {
               boost += 0.22F * (float)Math.sin(t * 3.2 + x * 0.05 + y * 0.03) * (lum - 0.62F) / 0.38F;
            }

            if (runes && g > r + 25 && g > b + 10 && lum > 0.4F) {
               // Rune glow: slow, strong pulse.
               boost += 0.45F * (float)Math.sin(t * 2.2);
            } else if (grin && lum > 0.4F) {
               // The grin's eyes and mouth pulse, now and then a quick flicker.
               float flick = (frame % 37 == 0) ? -0.4F : 0.0F;
               boost += 0.4F * (float)Math.sin(t * 1.8) + flick;
            }

            // A soft diagonal shine moving across.
            float d = (float)Math.abs(u * 0.55 + v * 0.45 - sweep);
            float shine = Math.max(0.0F, 1.0F - d / 0.09F) * 0.32F;
            r = (int)Math.min(255, r * boost + (255 - r) * shine);
            g = (int)Math.min(255, g * boost + (255 - g) * shine);
            b = (int)Math.min(255, b * boost + (255 - b) * shine);
            // A few sparkles.
            long hsh = (x * 73856093L) ^ (y * 19349663L) ^ (frame * 83492791L);
            if ((hsh & 1023) == 7 && lum > 0.25F) {
               r = g = b = 255;
            }

            com.astra.compat.Gui.setPx(img, x, y, al << 24 | r << 16 | g << 8 | b);
         }
      }

      if (a.px != null) {
         drawPetals(a, img, t);
      }

      if (a.mode.equals("chimes")) {
         drawChimes(a, img, t);
      }
   }

   private static int blend(int bg, int fg, float f) {
      f = Math.max(0.0F, Math.min(1.0F, f));
      int r = (int)((bg >> 16 & 255) + ((fg >> 16 & 255) - (bg >> 16 & 255)) * f);
      int g = (int)((bg >> 8 & 255) + ((fg >> 8 & 255) - (bg >> 8 & 255)) * f);
      int b = (int)((bg & 255) + ((fg & 255) - (bg & 255)) * f);
      return 0xFF000000 | r << 16 | g << 8 | b;
   }

   /** Wind chimes: three bells on strings hang from the balcony beam and swing in the wind (both faces). */
   private static void drawChimes(Anim a, NativeImage img, double t) {
      int w = a.w;
      int k = Math.max(1, w / 64);
      int[] bells = {0xFFE0B040, 0xFFD0423A, 0xFF4AA3C7};
      for (int face : new int[]{k, 12 * k}) {
         int top = k + (int)(1.5F * k);
         for (int i = 0; i < 3; i++) {
            double ax = face + (0.25 + i * 0.25) * 10 * k;
            double ang = Math.sin(t * 1.4 + i * 1.3) * 0.28 + Math.sin(t * 0.6 + i * 2.1) * 0.12;
            int len = (int)((2.0 + (i % 2) * 1.0) * k);
            double ex = ax;
            double ey = top;
            for (int step = 0; step <= len; step++) {
               ex = ax + Math.sin(ang) * step;
               ey = top + Math.cos(ang) * step;
               put(a, img, (int)Math.round(ex), (int)Math.round(ey), 0xFF2A1A14);
            }

            // The bell: a little dome, wider at the bottom.
            int bw = Math.max(2, k);
            int bh = Math.max(2, k);
            int col = bells[i];
            for (int dy = 0; dy < bh; dy++) {
               int half = Math.max(1, bw * (dy + 1) / bh);
               for (int dx = -half; dx <= half; dx++) {
                  int px = (int)Math.round(ex + dx + Math.sin(ang) * dy);
                  int py = (int)Math.round(ey + 1 + dy);
                  put(a, img, px, py, dx == -half ? darker(col) : col);
               }
            }

            // A paper strip under it, swinging a bit more.
            double ang2 = ang * 1.6;
            double sx0 = ex + Math.sin(ang) * (bh + 1);
            double sy0 = ey + bh + 1;
            for (int step = 0; step < (int)(2.2 * k); step++) {
               int px = (int)Math.round(sx0 + Math.sin(ang2) * step);
               int py = (int)Math.round(sy0 + Math.cos(ang2) * step);
               put(a, img, px, py, step < k / 2 ? 0xFF2A1A14 : 0xFFF6F1E6);
               if (step >= k / 2 && k > 2) {
                  put(a, img, px + 1, py, 0xFFE4DCC8);
               }
            }
         }
      }
   }

   private static void put(Anim a, NativeImage img, int x, int y, int c) {
      int k = Math.max(1, a.w / 64);
      if (x < k || y < k || x >= 22 * k || y >= 17 * k || x >= a.w || y >= a.h || a.base[y * a.w + x] >>> 24 == 0) {
         return;
      }

      com.astra.compat.Gui.setPx(img, x, y, c);
   }
}
