package com.astra;

import com.astra.compat.Gui;
import com.mojang.blaze3d.platform.NativeImage;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;

/**
 * Animated title screen / server list background: northern lights over a snowy landscape.
 * Two scenes (calm night; lively with moon, purple lights and snowfall) that can rotate with a
 * cross-fade. The landscape is baked into a texture once per screen size. Shapes are laid out on a 640x300 canvas and scaled to the screen.
 */
public final class AuroraScene {
   public static final String[] NAMES = {"Rotate", "Calm night", "Lively", "Stars", "Astra"};
   private static final long SHOW_MS = 40000L;
   private static final long FADE_MS = 2500L;
   private static final float[][] STARS = new float[120][4];
   private static final float[][] TREES = new float[28][2];
   private static final float[][] SNOW = new float[140][4];
   /** Alpha multiplier for the whole scene (cross-fade). */
   private static float fade = 1.0F;
   private static float sx;
   private static float sy;
   private static final Identifier LAND = Identifier.fromNamespaceAndPath("astra", "title_landscape");
   private static DynamicTexture land;
   private static int landW;
   private static int landH;

   private AuroraScene() {
   }

   /** Draws the chosen background (MenuTheme.titleScene). */
   public static void render(GuiGraphics ctx, int w, int h) {
      int choice = MenuTheme.titleScene;
      if (choice == 3) {
         TitleBackground.render(ctx, w, h);
         return;
      }

      if (choice == 4) {
         // Astra's calm menu background (without the big watermark: the title screen has its own logo).
         AstraBackdrop.render(ctx, w, h, false);
         return;
      }

      double t = Util.getMillis() / 1000.0;
      if (choice >= 1) {
         scene(ctx, w, h, choice - 1, t);
         return;
      }

      long now = Util.getMillis();
      int cur = (int)(now / SHOW_MS % 2L);
      long into = now % SHOW_MS;
      scene(ctx, w, h, cur, t);
      if (into > SHOW_MS - FADE_MS) {
         fade = (float)(into - (SHOW_MS - FADE_MS)) / FADE_MS;
         scene(ctx, w, h, (cur + 1) % 2, t);
         fade = 1.0F;
      }
   }

   private static void scene(GuiGraphics ctx, int w, int h, int kind, double t) {
      sx = w / 640.0F;
      sy = h / 300.0F;
      ctx.fillGradient(0, 0, w, (int)(h * 0.6F), col(0xFF030614), col(0xFF0B1A33));
      ctx.fillGradient(0, (int)(h * 0.6F), w, h, col(0xFF0B1A33), col(0xFF12304A));

      for (float[] s : STARS) {
         float a = 0.35F + 0.65F * (float)(0.5 + 0.5 * Math.sin(t * 2.0 + s[2]));
         int x = (int)(s[0] * w);
         int y = (int)(s[1] * h * 0.6F);
         int size = s[3] > 0.85F ? 2 : 1;
         ctx.fill(x, y, x + size, y + size, col(argb(a, 0xE6F0FF)));
      }

      double sp = kind == 1 ? 0.6 : 0.35;
      if (kind == 1) {
         moon(ctx, w * 0.82F, h * 0.16F, 13.0F * sy);
      }

      aurora(ctx, w, t, 99.0F, 0x3CFFAA, 22.0F, sp, 110.0F, 0.55F);
      if (kind == 1) {
         aurora(ctx, w, t + 7.0, 72.0F, 0xAA5AFF, 16.0F, sp * 1.3, 80.0F, 0.4F);
      } else {
         aurora(ctx, w, t + 3.0, 81.0F, 0x5ADCFF, 14.0F, sp * 0.8, 70.0F, 0.25F);
      }

      landscape(ctx, w, h);

      if (kind == 1) {
         com.astra.compat.QuadBatch b = BATCH.clear();
         for (float[] s : SNOW) {
            float y = (float)((s[1] + t * s[2] * 60.0 / 300.0) % 1.0) * h;
            float x = s[0] * w + (float)Math.sin(t + s[3]) * 4.0F * sx;
            int size = s[2] > 0.8F ? 2 : 1;
            b.fill((int)x, (int)y, (int)x + size, (int)y + size, col(0xCCFFFFFF));
         }
         b.submit(ctx);
      }
   }

   /** One aurora band: a glowing edge at y with rays fading upwards (canvas units). */
   private static final com.astra.compat.QuadBatch BATCH = new com.astra.compat.QuadBatch();

   private static void aurora(GuiGraphics ctx, int w, double t, float base, int rgb, float amp, double sp, float height, float alpha) {
      com.astra.compat.QuadBatch b = BATCH.clear();
      for (int x = 0; x < w; x += 3) {
         double cx = x / sx;
         double yc = base + Math.sin(cx * 0.009 + t * sp) * amp + Math.sin(cx * 0.021 - t * sp * 1.6) * amp * 0.45;
         double i = Math.max(0.0, 0.55 + 0.45 * Math.sin(cx * 0.05 + t * sp * 2.2) * Math.sin(cx * 0.013 - t * sp * 0.7));
         float a = (float)(alpha * i);
         int top = (int)((yc - height) * sy);
         int mid = (int)((yc - height * 0.25) * sy);
         int edge = (int)((yc - 2.0) * sy);
         int end = (int)((yc + 8.0) * sy);
         int c0 = col(argb(0.0F, rgb));
         int c1 = col(argb(a * 0.6F, rgb));
         int c2 = col(argb(a, rgb));
         b.gradient(x, top, x + 3, mid, c0, c1);
         b.gradient(x, mid, x + 3, edge, c1, c2);
         b.gradient(x, edge, x + 3, end, c2, c0);
      }
      b.submit(ctx); // one draw for the whole band
   }

   private static double hill(double cx, double base, double amp, double f, double p) {
      return base + Math.sin(cx * f + p) * amp + Math.sin(cx * f * 2.3 + p * 1.7) * amp * 0.4;
   }

   /** Snowy hills with pine trees, drawn once into a texture for this screen size. */
   private static void landscape(GuiGraphics ctx, int w, int h) {
      if (land == null || landW != w || landH != h) {
         if (land != null) {
            Minecraft.getInstance().getTextureManager().release(LAND);
         }
         NativeImage img = new NativeImage(w, h, true);
         for (int x = 0; x < w; x++) {
            int back = (int)(hill(x / sx, 204.0, 12.0, 0.008, 0.0) * sy);
            int front = (int)(hill(x / sx, 240.0, 10.0, 0.012, 3.0) * sy);
            for (int y = 0; y < h; y++) {
               Gui.setPx(img, x, y, y >= front ? 0xFFEEF4FC : y >= back ? 0xFFB9CBE2 : 0);
            }
         }

         for (float[] tr : TREES) {
            float cx = tr[0] * 640.0F;
            float by = (float)hill(cx, 210.0, 12.0, 0.008, 0.0) * sy;
            float th = 26.0F * tr[1] * sy;
            int x0 = (int)(cx * sx);
            for (int row = 0; row < (int)th; row++) {
               int half = (int)(row / th * 0.32F * th * sx / sy);
               int y = (int)(by - th + row);
               for (int x = Math.max(0, x0 - half); x <= Math.min(w - 1, x0 + half); x++) {
                  if (y >= 0 && y < h && Gui.px(img, x, y) != 0xFFEEF4FC) {
                     Gui.setPx(img, x, y, 0xFF0C1626);
                  }
               }
            }
         }

         land = Gui.dynamicTexture("Astra title landscape", img);
         Minecraft.getInstance().getTextureManager().register(LAND, land);
         landW = w;
         landH = h;
      }

      Gui.texture(ctx, LAND, 0, 0, w, h, w, h, col(0xFFFFFFFF));
   }

   private static void moon(GuiGraphics ctx, float cx, float cy, float r) {
      int lit = col(0xFFE8EEFC);
      float ox = r * 0.46F;
      float oy = -r * 0.23F;
      float r2 = r * 0.92F;
      for (int dy = (int)-r; dy <= (int)r; dy++) {
         int half = (int)Math.sqrt(Math.max(0.0F, r * r - dy * dy));
         int x0 = (int)(cx - half);
         int x1 = (int)(cx + half);
         // Crescent: skip the part covered by the offset dark disc.
         float ddy = dy - oy;
         if (Math.abs(ddy) < r2) {
            int dh = (int)Math.sqrt(r2 * r2 - ddy * ddy);
            int d0 = (int)(cx + ox - dh);
            int d1 = (int)(cx + ox + dh);
            if (d0 > x0) {
               ctx.fill(x0, (int)cy + dy, Math.min(d0, x1), (int)cy + dy + 1, lit);
            }
            if (d1 < x1) {
               ctx.fill(Math.max(d1, x0), (int)cy + dy, x1, (int)cy + dy + 1, lit);
            }
         } else {
            ctx.fill(x0, (int)cy + dy, x1, (int)cy + dy + 1, lit);
         }
      }
   }

   private static int argb(float a, int rgb) {
      return Math.round(Math.max(0.0F, Math.min(1.0F, a)) * 255.0F) << 24 | rgb & 0xFFFFFF;
   }

   private static int col(int argb) {
      if (fade >= 1.0F) {
         return argb;
      }
      int a = Math.round((argb >>> 24) * fade);
      return a << 24 | argb & 0xFFFFFF;
   }

   static {
      Random r = new Random(7L);
      for (float[] s : STARS) {
         s[0] = r.nextFloat();
         s[1] = r.nextFloat();
         s[2] = r.nextFloat() * 6.28F;
         s[3] = r.nextFloat();
      }
      for (float[] tr : TREES) {
         tr[0] = r.nextFloat();
         tr[1] = 0.6F + r.nextFloat() * 0.6F;
      }
      for (float[] s : SNOW) {
         s[0] = r.nextFloat();
         s[1] = r.nextFloat();
         s[2] = 0.3F + r.nextFloat() * 0.8F;
         s[3] = r.nextFloat() * 6.28F;
      }
   }
}
