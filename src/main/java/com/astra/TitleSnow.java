package com.astra;

import com.astra.compat.Gui;
import com.mojang.blaze3d.platform.NativeImage;
import java.util.List;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;

/**
 * Winter on the title screen: snow lying on the buttons and slowly falling crystal snowflakes
 * (three depths: small and faint far away, big and bright up close), plus the fade-in when the
 * title screen opens. Flakes are pre-drawn (anti-aliased, in every turn of their 60° symmetry)
 * into one atlas at the real pixel size, so they stay sharp at any GUI scale.
 */
public final class TitleSnow {
   private static final Identifier ATLAS = Identifier.fromNamespaceAndPath("astra", "title_snowflakes");
   private static final int FRAMES = 24;
   private static final int CELL = 26;
   /** Flake size in real pixels per depth (far, middle, near) and shape (2 kinds). */
   private static final int[] SIZE = {9, 15, 23};
   private static final float[] FALL = {7.0F, 12.0F, 19.0F};
   private static final float[] ALPHA = {0.4F, 0.65F, 0.9F};
   private static final float[][] FLAKES = new float[30][7];
   /**
    * Real snow is mostly soft little clumps, not crystals: round, slightly blurred dots in three depths
    * (tiny and faint far away, out-of-focus bokeh up close). [x, y, depth, phase, speed, size]
    */
   private static final float[][] POWDER = new float[140][6];
   /** Soft dot sizes in the atlas' last row (radius in real pixels): far, middle, near (blurred). */
   private static final float[] DOT_R = {1.6F, 2.8F, 6.5F};
   private static DynamicTexture atlas;
   private static long openedAt = Long.MIN_VALUE;

   private static final com.astra.compat.QuadBatch BATCH = new com.astra.compat.QuadBatch();

   private TitleSnow() {
   }

   /** The title screen was laid out (opened, or came back from another screen). */
   public static void opened() {
      openedAt = Util.getMillis();
   }

   /** 0..1, eased: how far the title screen has faded in. */
   public static float fade() {
      if (openedAt == Long.MIN_VALUE) {
         return 1.0F;
      }
      float t = Math.min(1.0F, (Util.getMillis() - openedAt) / 700.0F);
      float u = 1.0F - t;
      return 1.0F - u * u * u;
   }

   /** Snow on top of every visible button, then the falling flakes over everything. */
   public static void render(Screen screen, GuiGraphics ctx, List<AbstractWidget> widgets) {
      // The winter look (snow on the buttons, frost, snowflakes) is gone since 2.1.9: only a picked menu decoration falls.
      if (MenuDeco.active()) {
         MenuDeco.draw(ctx, screen.width, screen.height, fade());
      }
   }

   private static void oldWinter(Screen screen, GuiGraphics ctx, List<AbstractWidget> widgets) {
      if (!Effects.winterSnow) {
         return;
      }
      float a = fade();
      for (AbstractWidget w : widgets) {
         if (w.visible && w.getWidth() > 30) {
            cap(ctx, w.getX(), w.getY(), w.getWidth(), a);
         }
      }
      if (!MenuDeco.active()) {
         frost(ctx, screen.width, screen.height, a);
      }
      flakes(ctx, screen.width, screen.height, a);
   }

   /** A cold blue haze at the top and a bright snowy mist along the bottom - like a winter evening. */
   private static void frost(GuiGraphics ctx, int w, int h, float a) {
      int band = Math.max(20, h / 5);
      ctx.fillGradient(0, 0, w, band, argb(0.22F * a, 0x9EC3FF), argb(0.0F, 0x9EC3FF));
      ctx.fillGradient(0, h - band, w, h, argb(0.0F, 0xEAF3FF), argb(0.20F * a, 0xEAF3FF));
   }

   /** The wind: slow gusts that push all the snow sideways (-1..1). */
   private static double wind(double t) {
      return Math.sin(t * 0.13) * 0.6 + Math.sin(t * 0.051 + 1.0) * 0.4;
   }

   /** A soft, uneven layer of snow along the top edge, thinning out at the round corners, with a few lumps hanging over. */
   public static void cap(GuiGraphics ctx, int x, int y, int w, float a) {
      if (!Effects.winterSnow || MenuDeco.active() || true) {
         return;
      }
      if (w > 4 && a > 0.0F) {
         // Baked once per button (see Baked): one draw instead of two fills per pixel column.
         net.minecraft.resources.Identifier tex = Baked.cap(x, y, w, argb(0.96F, 0xF4F8FF), argb(0.55F, 0xC9D6EA));
         com.astra.compat.Gui.texture(ctx, tex, x, y - 6, w, 12, w, 12, argb(a, 0xFFFFFF));
         // a few glints twinkling in the snow, like light catching ice crystals
         long ms = Util.getMillis();
         for (int k = 0; k < 4; k++) {
            int gx = x + 6 + Math.floorMod((x * 31 + y * 17 + k * 97), Math.max(1, w - 12));
            int gy = y - 1 - Math.floorMod(x + k * 3, 2);
            float tw = (float)Math.sin(ms / 420.0 + k * 1.7 + x * 0.3);
            if (tw > 0.55F) {
               int c = argb(a * (tw - 0.55F) / 0.45F, 0xFFFFFF);
               ctx.fill(gx, gy, gx + 1, gy + 1, c);
               ctx.fill(gx - 1, gy, gx + 2, gy + 1, argb(a * (tw - 0.55F) / 0.9F, 0xDDEBFF));
               ctx.fill(gx, gy - 1, gx + 1, gy + 2, argb(a * (tw - 0.55F) / 0.9F, 0xDDEBFF));
            }
         }

         return;
      }

      int snow = argb(0.96F * a, 0xF4F8FF);
      int shade = argb(0.55F * a, 0xC9D6EA);
      for (int i = 2; i < w - 2; i++) {
         double px = x + i;
         double h = 2.3 + Math.sin(px * 0.11) * 1.0 + Math.sin(px * 0.37 + 1.3) * 0.6;
         double edge = Math.min(i - 2, w - 3 - i);
         if (edge < 6) {
            h *= edge / 6.0;
         }
         int top = (int)Math.round(y + 1 - h);
         if (top < y + 1) {
            ctx.fill(x + i, top, x + i + 1, y + 1, snow);
            ctx.fill(x + i, y + 1, x + i + 1, y + 2, shade);
         }
      }

      // Lumps over the edge at fixed places along each button.
      for (int k = 0; k < 3; k++) {
         int lx = x + (int)(w * (0.18 + 0.31 * k + 0.05 * Math.sin(x + k)));
         int lh = 2 + (Math.abs(x / 7 + y / 3 + k) % 2);
         ctx.fill(lx - 1, y + 1, lx + 2, y + 1 + lh, snow);
         ctx.fill(lx, y + 1 + lh, lx + 1, y + 2 + lh, snow);
      }
   }

   public static void flakes(GuiGraphics ctx, int w, int h, float fadeIn) {
      if (MenuDeco.active()) {
         MenuDeco.draw(ctx, w, h, fadeIn);
      }
      if (MenuDeco.active() || !Effects.winterSnow || true) {
         return;
      }
      ensureAtlas();
      double scale = Minecraft.getInstance().getWindow().getGuiScale();
      int rw = (int)Math.round(w * scale);
      int rh = (int)Math.round(h * scale);
      double t = Util.getMillis() / 1000.0;
      Gui.push(ctx);
      Gui.scale(ctx, (float)(1.0 / scale), (float)(1.0 / scale));
      com.astra.compat.QuadBatch batch = BATCH.clear();
      double gust = wind(t);
      // the soft powder first (behind the crystals)
      for (float[] p : POWDER) {
         int depth = (int)p[2];
         double fall = FALL[depth] * 0.8 * scale * (0.8 + p[4] * 0.4);
         double span = rh + CELL * 2;
         double y = (p[1] * span + t * fall) % span - CELL;
         // the wind pushes near snow more; each clump flutters a little on its own
         double drift = t * (3.0 + depth * 2.0) * scale + gust * (10.0 + depth * 14.0) * scale;
         double flutter = Math.sin(t * (0.8 + p[4]) + p[3]) * (2.0 + depth * 3.0) * scale;
         double x = ((p[0] * rw + drift + flutter) % rw + rw) % rw;
         float alpha = (depth == 2 ? 0.30F : depth == 1 ? 0.55F : 0.45F) * (0.7F + 0.3F * p[5]) * fadeIn;
         int tint = argb(alpha, depth == 0 ? 0xDCE8FF : 0xFFFFFF);
         batch.region((int)x - CELL / 2, (int)y - CELL / 2, CELL, CELL, depth * CELL, 6 * CELL, CELL, CELL, FRAMES * CELL, 7 * CELL, tint);
      }

      for (float[] f : FLAKES) {
         int depth = (int)f[2];
         int size = SIZE[depth];
         double fall = FALL[depth] * scale * (0.85 + f[4] * 0.3);
         double span = rh + CELL * 2;
         double y = (f[1] * span + t * fall) % span - CELL;
         double sway = Math.sin(t * (0.35 + f[4] * 0.3) + f[3]) * (6.0 + depth * 5.0) * scale;
         double x = ((f[0] * rw + t * 4.0 * scale + gust * (10.0 + depth * 14.0) * scale + sway) % rw + rw) % rw;
         double turn = t * (0.15 + f[5] * 0.35) * (f[6] > 0.5F ? 1 : -1) + f[3];
         int frame = (int)Math.floor(((turn / (Math.PI / 3.0)) % 1.0 + 1.0) % 1.0 * FRAMES) % FRAMES;
         int row = depth * 2 + (f[6] > 0.75F || f[6] < 0.25F ? 1 : 0);
         int tint = argb(ALPHA[depth] * fadeIn, 0xFFFFFF);
         int dx = (int)x - CELL / 2;
         int dy = (int)y - CELL / 2;
         batch.region(dx, dy, CELL, CELL, frame * CELL, row * CELL, CELL, CELL, FRAMES * CELL, 7 * CELL, tint);
      }
      batch.submit(ctx, ATLAS); // all 170 flakes as one draw
      Gui.pop(ctx);
   }

   private static void ensureAtlas() {
      if (atlas != null) {
         return;
      }
      NativeImage img = new NativeImage(FRAMES * CELL, 7 * CELL, true);
      // last row: soft round dots (powder snow), blurrier the nearer they are
      for (int d = 0; d < 3; d++) {
         float r = DOT_R[d];
         float soft = d == 2 ? 3.5F : 1.0F;
         float c = CELL / 2.0F;
         for (int py = 0; py < CELL; py++) {
            for (int px = 0; px < CELL; px++) {
               float dx = px + 0.5F - c;
               float dy = py + 0.5F - c;
               float dist = (float)Math.sqrt(dx * dx + dy * dy);
               float al = Math.max(0.0F, Math.min(1.0F, (r + soft * 0.5F - dist) / soft));
               if (d == 2) {
                  // bokeh: a slightly brighter rim
                  al *= 0.75F + 0.25F * Math.max(0.0F, 1.0F - Math.abs(dist - r * 0.85F) / 2.0F);
               }

               if (al > 0.0F) {
                  Gui.setPx(img, d * CELL + px, 6 * CELL + py, argb(al, 0xFFFFFF));
               }
            }
         }
      }

      for (int row = 0; row < 6; row++) {
         int depth = row / 2;
         boolean plate = row % 2 == 1;
         float r = SIZE[depth] / 2.0F - 0.5F;
         for (int fr = 0; fr < FRAMES; fr++) {
            double rot = fr / (double)FRAMES * Math.PI / 3.0;
            drawFlake(img, fr * CELL, row * CELL, r, rot, plate, depth);
         }
      }
      atlas = Gui.dynamicTexture("Astra snowflakes", img);
      Minecraft.getInstance().getTextureManager().register(ATLAS, atlas);
   }

   /** One six-armed crystal, anti-aliased from the distance to its line segments. */
   private static void drawFlake(NativeImage img, int ox, int oy, float r, double rot, boolean plate, int depth) {
      java.util.List<float[]> segs = new java.util.ArrayList<>();
      float c = CELL / 2.0F;
      for (int k = 0; k < 6; k++) {
         double a = rot + k * Math.PI / 3.0;
         float ex = (float)Math.cos(a);
         float ey = (float)Math.sin(a);
         segs.add(new float[]{c, c, c + ex * r, c + ey * r});
         if (depth == 0) {
            continue; // far flakes are too small for branches
         }
         float[] at = plate ? new float[]{0.55F} : new float[]{0.4F, 0.68F};
         for (float p : at) {
            float bx = c + ex * r * p;
            float by = c + ey * r * p;
            float len = r * (plate ? 0.32F : (p < 0.5F ? 0.34F : 0.24F));
            for (int s = -1; s <= 1; s += 2) {
               double b = a + s * Math.PI / 3.0;
               segs.add(new float[]{bx, by, bx + (float)Math.cos(b) * len, by + (float)Math.sin(b) * len});
            }
         }
         if (plate) {
            // A small hexagon round the middle.
            double a2 = a + Math.PI / 3.0;
            float hr = r * 0.28F;
            segs.add(new float[]{c + ex * hr, c + ey * hr, c + (float)Math.cos(a2) * hr, c + (float)Math.sin(a2) * hr});
         }
      }

      float width = depth == 0 ? 0.9F : 0.75F;
      for (int py = 0; py < CELL; py++) {
         for (int px = 0; px < CELL; px++) {
            float x = px + 0.5F;
            float y = py + 0.5F;
            float d = Float.MAX_VALUE;
            for (float[] s : segs) {
               d = Math.min(d, dist(x, y, s));
            }
            float cov = Math.max(0.0F, Math.min(1.0F, width + 0.5F - d));
            // A faint glow round the arms makes them read as ice, not wire.
            float glow = Math.max(0.0F, 0.18F * (1.0F - d / 2.5F));
            float alpha = Math.max(cov, glow);
            if (alpha > 0.0F) {
               Gui.setPx(img, ox + px, oy + py, argb(alpha, 0xFFFFFF));
            }
         }
      }
   }

   private static float dist(float x, float y, float[] s) {
      float vx = s[2] - s[0];
      float vy = s[3] - s[1];
      float l2 = vx * vx + vy * vy;
      float t = l2 == 0.0F ? 0.0F : Math.max(0.0F, Math.min(1.0F, ((x - s[0]) * vx + (y - s[1]) * vy) / l2));
      float dx = x - (s[0] + vx * t);
      float dy = y - (s[1] + vy * t);
      return (float)Math.sqrt(dx * dx + dy * dy);
   }

   private static int argb(float a, int rgb) {
      return Math.round(Math.max(0.0F, Math.min(1.0F, a)) * 255.0F) << 24 | rgb & 0xFFFFFF;
   }

   static {
      Random r = new Random(1234L);
      for (int i = 0; i < FLAKES.length; i++) {
         float[] f = FLAKES[i];
         f[0] = r.nextFloat();
         f[1] = r.nextFloat();
         // Mostly far and middle flakes, a few big ones up close.
         f[2] = i < 12 ? 0 : i < 24 ? 1 : 2;
         f[3] = r.nextFloat() * 6.28F;
         f[4] = r.nextFloat();
         f[5] = r.nextFloat();
         f[6] = r.nextFloat();
      }

      for (int i = 0; i < POWDER.length; i++) {
         float[] p = POWDER[i];
         p[0] = r.nextFloat();
         p[1] = r.nextFloat();
         p[2] = i < 80 ? 0 : i < 126 ? 1 : 2;
         p[3] = r.nextFloat() * 6.28F;
         p[4] = r.nextFloat();
         p[5] = r.nextFloat();
      }
   }
}
