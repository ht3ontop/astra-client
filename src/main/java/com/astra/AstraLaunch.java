package com.astra;

import com.astra.compat.Gui;
import net.minecraft.client.gui.GuiGraphics;

/**
 * The Astra start-up animation: drawn over Minecraft's loading screen while the game starts (and in the Design
 * preview). Everything is drawn with plain rectangles - at start-up no font or texture of ours is loaded yet - so it
 * has its own tiny pixel font. Time-driven: render(t) gives the picture at t seconds, so it can be tested.
 */
public final class AstraLaunch {
   private static final String[][] BIG = {
      {".###.", "#...#", "#...#", "#####", "#...#", "#...#", "#...#"}, // A
      {".####", "#....", "#....", ".###.", "....#", "....#", "####."}, // S
      {"#####", "..#..", "..#..", "..#..", "..#..", "..#..", "..#.."}, // T
      {"####.", "#...#", "#...#", "####.", "#.#..", "#..#.", "#...#"}, // R
      {".###.", "#...#", "#...#", "#####", "#...#", "#...#", "#...#"} // A
   };
   private static final String SMALL_CHARS = "CLIENT0123456789%ADGO.";
   private static final String[][] SMALL = {
      {"###", "#..", "#..", "#..", "###"}, {"#..", "#..", "#..", "#..", "###"}, {"###", ".#.", ".#.", ".#.", "###"},
      {"###", "#..", "##.", "#..", "###"}, {"#.#", "###", "###", "#.#", "#.#"}, {"###", ".#.", ".#.", ".#.", ".#."},
      {"###", "#.#", "#.#", "#.#", "###"}, {".#.", "##.", ".#.", ".#.", "###"}, {"###", "..#", "###", "#..", "###"},
      {"###", "..#", "###", "..#", "###"}, {"#.#", "#.#", "###", "..#", "..#"}, {"###", "#..", "###", "..#", "###"},
      {"###", "#..", "###", "#.#", "###"}, {"###", "..#", "..#", ".#.", ".#."}, {"###", "#.#", "###", "#.#", "###"},
      {"###", "#.#", "###", "..#", "###"}, {"##.", "##.", ".#.", ".##", ".##"},
      {".#.", "#.#", "###", "#.#", "#.#"}, {"##.", "#.#", "#.#", "#.#", "##."}, {"###", "#..", "#.#", "#.#", "###"},
      {"###", "#.#", "#.#", "#.#", "###"}, {"...", "...", "...", "...", ".#."}
   };
   private static final int VIOLET = 0x9D7BFF;
   private static final int CYAN = 0x4FE3FF;
   private static final int MINT = 0x3CFFAA;
   /** Seconds the letters take to come in, then the shine sweeps over them. */
   private static final double REVEAL = 0.28;
   private static final double LETTER_TIME = 0.4;

   private static long started = -1L;
   /** Game test: draw at this time instead of the real one (negative = real time). */
   public static double testTime = -1.0;

   private AstraLaunch() {
   }

   /** Seconds since the first picture (the real clock). */
   public static double elapsed() {
      long now = net.minecraft.util.Util.getMillis();
      if (started < 0L) {
         started = now;
      }

      return (now - started) / 1000.0;
   }

   private static int col(int rgb, double alpha) {
      return (int)Math.round(Math.max(0.0, Math.min(1.0, alpha)) * 255.0) << 24 | rgb & 0xFFFFFF;
   }

   private static int mix(int a, int b, double t) {
      t = Math.max(0.0, Math.min(1.0, t));
      int r = (int)((a >> 16 & 255) + ((b >> 16 & 255) - (a >> 16 & 255)) * t);
      int g = (int)((a >> 8 & 255) + ((b >> 8 & 255) - (a >> 8 & 255)) * t);
      int bl = (int)((a & 255) + ((b & 255) - (a & 255)) * t);
      return r << 16 | g << 8 | bl;
   }

   private static double ease(double t) {
      t = Math.max(0.0, Math.min(1.0, t));
      return 1.0 - Math.pow(1.0 - t, 3.0);
   }

   /** One picture. t = seconds, progress 0..1 (the loading), fade 1 = fully there, 0 = gone (the fade out). */
   public static void render(GuiGraphics ctx, int w, int h, double t, float progress, float fade) {
      render(ctx, w, h, t, progress, fade, progress >= 0.999F);
   }

   /** The start-up screen; done = loading finished. In the new menu look, else the older plain one. */
   public static void render(GuiGraphics ctx, int w, int h, double t, float progress, float fade, boolean done) {
      if (LaunchLook.ready()) {
         LaunchLook.draw(ctx, w, h, t, progress, fade, done, false);
         return;
      }

      renderPlain(ctx, w, h, t, progress, fade);
   }

   /** The resource pack reload screen in the new menu look (else the older one). */
   public static void renderReload(GuiGraphics ctx, int w, int h, double t, float progress, float fade, boolean done) {
      if (LaunchLook.ready()) {
         LaunchLook.draw(ctx, w, h, t, progress, fade, done, true);
         return;
      }

      renderReload(ctx, w, h, t, progress, fade);
   }

   /** What Minecraft paints its own loading screen with under ours: the same dark, so fading never shows its red. */
   public static int backdropColor() {
      return LaunchLook.ready() ? LaunchLook.backdrop() : 0xFF0B0820;
   }

   private static void renderPlain(GuiGraphics ctx, int w, int h, double t, float progress, float fade) {
      if (fade <= 0.001F) {
         return;
      }

      double f = fade;
      // Background: deep night, a little lighter at the bottom.
      ctx.fillGradient(0, 0, w, h, col(0x04050F, f), col(0x140B2E, f));
      glow(ctx, w, h, t, f);
      stars(ctx, w, h, t, f);
      aurora(ctx, w, h, t, f);

      int u = Math.max(2, Math.min(6, Math.round(h / 60.0F)));
      int logoW = (5 * 5 + 4) * u;
      int logoH = 7 * u;
      int cx = w / 2;
      int cy = h / 2 - u * 4;
      // The picture gets a little bigger while it fades out.
      float zoom = 1.0F + 0.10F * (1.0F - fade);
      Gui.push(ctx);
      Gui.translate(ctx, cx, cy);
      Gui.scale(ctx, zoom, zoom);
      Gui.translate(ctx, -cx, -cy);

      sparkle(ctx, cx, cy - logoH / 2 - u * 6, u, t, f);
      int x0 = cx - logoW / 2;
      int y0 = cy - logoH / 2;
      double shine = (t - (REVEAL * 5 + LETTER_TIME + 0.15)) / 0.9;
      for (int i = 0; i < 5; i++) {
         double a = ease((t - 0.25 - REVEAL * i) / LETTER_TIME);
         if (a <= 0.0) {
            continue;
         }

         int lx = x0 + i * 6 * u;
         int ly = y0 + Math.round((float)((1.0 - a) * u * 3));
         int base = mix(VIOLET, CYAN, i / 4.0);
         for (int ry = 0; ry < 7; ry++) {
            for (int rx = 0; rx < 5; rx++) {
               if (BIG[i][ry].charAt(rx) == '#') {
                  int px = lx + rx * u;
                  int py = ly + ry * u;
                  // a soft shadow, then the letter; the shine sweeps over it left to right
                  ctx.fill(px + u / 2, py + u / 2, px + u + u / 2, py + u + u / 2, col(0x000000, 0.45 * a * f));
                  double near = shine < 0.0 || shine > 1.4 ? 0.0 : Math.max(0.0, 1.0 - Math.abs((px - x0) / (double)logoW + (ry * 0.02) - (shine - 0.2)) * 7.0);
                  ctx.fill(px, py, px + u, py + u, col(mix(base, 0xFFFFFF, near * 0.85 + (ry == 0 ? 0.12 : 0.0)), a * f));
               }
            }
         }
      }

      // CLIENT in small letters under the logo
      double ta = ease((t - 1.5) / 0.6);
      if (ta > 0.0) {
         text(ctx, "CLIENT", cx, y0 + logoH + u * 3, Math.max(1, u / 2), 0xB4B0C4, ta * 0.85 * f, 2);
      }

      // the loading bar
      double ba = ease((t - 0.6) / 0.5);
      int bw = Math.min(w * 2 / 5, 40 * u);
      int bh = Math.max(2, u / 2 + 1);
      int bx = cx - bw / 2;
      int by = y0 + logoH + u * 12;
      ctx.fill(bx, by, bx + bw, by + bh, col(0xFFFFFF, 0.10 * ba * f));
      int fill = Math.round(bw * Math.max(0.0F, Math.min(1.0F, progress)));
      if (fill > 0) {
         for (int x = 0; x < fill; x++) {
            ctx.fill(bx + x, by, bx + x + 1, by + bh, col(mix(VIOLET, CYAN, x / (double)bw), ba * f));
         }

         // a glow on the head of the bar
         ctx.fill(bx + fill - 2, by - 1, bx + fill + 2, by + bh + 1, col(0xFFFFFF, 0.55 * ba * f));
         ctx.fill(bx + fill - 5, by - 2, bx + fill + 5, by + bh + 2, col(CYAN, 0.12 * ba * f));
      }

      text(ctx, Math.round(progress * 100.0F) + "%", cx, by + bh + u * 2, Math.max(1, u / 2), 0xB4B0C4, 0.8 * ba * f, 2);
      Gui.pop(ctx);
   }

   private static float reloadShown;

   /**
    * Resource pack reloads (not the start-up): the night sky, the logo floating gently letter by letter, two lights
    * circling it, a smooth bar with a shine running over it and what is loading. t = seconds since this reload began.
    */
   private static void renderReload(GuiGraphics ctx, int w, int h, double t, float progress, float fade) {
      if (fade <= 0.001F) {
         return;
      }

      if (t < 0.05) {
         reloadShown = 0.0F;
      }

      // the bar follows the real progress smoothly instead of jumping
      reloadShown += (Math.max(reloadShown, Math.max(0.0F, Math.min(1.0F, progress))) - reloadShown) * 0.12F;
      double f = fade * ease(t / 0.18);
      ctx.fillGradient(0, 0, w, h, col(0x04050F, f), col(0x140B2E, f));
      glow(ctx, w, h, t, f);
      stars(ctx, w, h, t, f);
      aurora(ctx, w, h, t, f);
      int u = Math.max(2, Math.min(5, Math.round(h / 70.0F)));
      int logoW = (5 * 5 + 4) * u;
      int logoH = 7 * u;
      int cx = w / 2;
      int cy = h / 2 - u * 5;
      float zoom = 1.0F + 0.06F * (1.0F - fade);
      Gui.push(ctx);
      Gui.translate(ctx, cx, cy);
      Gui.scale(ctx, zoom, zoom);
      Gui.translate(ctx, -cx, -cy);
      int x0 = cx - logoW / 2;
      int y0 = cy - logoH / 2;
      // two lights orbiting the logo, each with a fading tail
      double orbitX = logoW / 2.0 + u * 6;
      double orbitY = logoH / 2.0 + u * 5;
      for (int k = 0; k < 2; k++) {
         int c = k == 0 ? VIOLET : CYAN;
         for (int s = 0; s < 16; s++) {
            double ang = t * 2.4 + k * Math.PI - s * 0.06;
            int px = cx + (int)Math.round(Math.cos(ang) * orbitX);
            int py = cy + (int)Math.round(Math.sin(ang) * orbitY);
            double a = (1.0 - s / 16.0) * 0.8 * f;
            int r = s == 0 ? Math.max(1, u / 2 + 1) : Math.max(1, u / 2);
            ctx.fill(px - r, py - r, px + r, py + r, col(s == 0 ? mix(c, 0xFFFFFF, 0.5) : c, a));
         }
      }

      // the logo, each letter floating on its own wave; a shine sweeps over it every few seconds
      double shine = ((t * 0.45) % 1.6) - 0.2;
      for (int i = 0; i < 5; i++) {
         int lx = x0 + i * 6 * u;
         int ly = y0 + (int)Math.round(Math.sin(t * 2.6 - i * 0.7) * u * 0.8);
         int base = mix(VIOLET, CYAN, i / 4.0);
         for (int ry = 0; ry < 7; ry++) {
            for (int rx = 0; rx < 5; rx++) {
               if (BIG[i][ry].charAt(rx) == '#') {
                  int px = lx + rx * u;
                  int py = ly + ry * u;
                  ctx.fill(px + u / 2, py + u / 2, px + u + u / 2, py + u + u / 2, col(0x000000, 0.45 * f));
                  double near = Math.max(0.0, 1.0 - Math.abs((px - x0) / (double)logoW + ry * 0.02 - shine) * 7.0);
                  ctx.fill(px, py, px + u, py + u, col(mix(base, 0xFFFFFF, near * 0.8 + (ry == 0 ? 0.12 : 0.0)), f));
               }
            }
         }
      }

      // the bar: rounded track, gradient fill, a shine running along it, a glowing head
      int bw = Math.min(w * 2 / 5, 44 * u);
      int bh = Math.max(3, u);
      int bx = cx - bw / 2;
      int by = y0 + logoH + u * 11;
      MenuTheme.roundR(ctx, bx - 1, by - 1, bw + 2, bh + 2, (bh + 2) / 2, col(0xFFFFFF, 0.10 * f));
      int fill = Math.round(bw * reloadShown);
      if (fill > 0) {
         double run = (t * 0.9) % 1.4 - 0.2;
         for (int x = 0; x < fill; x++) {
            double near = Math.max(0.0, 1.0 - Math.abs(x / (double)bw - run) * 9.0);
            ctx.fill(bx + x, by, bx + x + 1, by + bh, col(mix(mix(VIOLET, CYAN, x / (double)bw), 0xFFFFFF, near * 0.6), f));
         }

         ctx.fill(bx + fill - 2, by - 1, bx + fill + 1, by + bh + 1, col(0xFFFFFF, 0.6 * f));
         ctx.fill(bx + fill - 6, by - 3, bx + fill + 5, by + bh + 3, col(CYAN, 0.14 * f));
      }

      int dots = (int)(t * 3.0) % 4;
      text(ctx, "LOADING" + ".".repeat(dots) + " ".repeat(3 - dots), cx, by - u * 4, Math.max(1, u / 2), 0xB4B0C4, 0.8 * f, 2);
      text(ctx, Math.round(reloadShown * 100.0F) + "%", cx, by + bh + u * 2, Math.max(1, u / 2), 0xB4B0C4, 0.8 * f, 2);
      Gui.pop(ctx);
   }

   /** A soft light behind the logo that breathes. */
   private static void glow(GuiGraphics ctx, int w, int h, double t, double f) {
      double pulse = 0.75 + 0.25 * Math.sin(t * 1.6);
      int cx = w / 2;
      int cy = h / 2;
      for (int i = 0; i < 14; i++) {
         int rx = (int)((14 + i * 10) * (w / 320.0) * (0.9 + 0.1 * pulse));
         int ry = (int)((8 + i * 5) * (h / 200.0) * (0.9 + 0.1 * pulse));
         ctx.fill(cx - rx, cy - ry, cx + rx, cy + ry, col(mix(VIOLET, 0x2A1B6E, i / 13.0), 0.022 * pulse * f));
      }
   }

   private static void stars(GuiGraphics ctx, int w, int h, double t, double f) {
      long seed = 1234567L;
      for (int i = 0; i < 90; i++) {
         seed = seed * 6364136223846793005L + 1442695040888963407L;
         double rx = (seed >>> 33 & 0xFFFF) / 65535.0;
         seed = seed * 6364136223846793005L + 1442695040888963407L;
         double ry = (seed >>> 33 & 0xFFFF) / 65535.0;
         seed = seed * 6364136223846793005L + 1442695040888963407L;
         double sp = 0.4 + (seed >>> 33 & 0xFF) / 255.0 * 1.4;
         double drift = (t * sp * 2.0) % h;
         int x = (int)(rx * w);
         int y = (int)(((ry * h - drift) % h + h) % h);
         double tw = 0.35 + 0.65 * (0.5 + 0.5 * Math.sin(t * 2.2 + i));
         int c = i % 5 == 0 ? CYAN : i % 3 == 0 ? VIOLET : 0xE6F0FF;
         int size = sp > 1.5 ? 2 : 1;
         ctx.fill(x, y, x + size, y + size, col(c, tw * 0.85 * f));
      }
   }

   /** Two slow ribbons of northern light across the top third. */
   private static final com.astra.compat.QuadBatch AURORA = new com.astra.compat.QuadBatch();

   private static void aurora(GuiGraphics ctx, int w, int h, double t, double f) {
      com.astra.compat.QuadBatch b = AURORA.clear();
      for (int band = 0; band < 2; band++) {
         int c = band == 0 ? MINT : VIOLET;
         for (int x = 0; x < w; x += 2) {
            double wave = Math.sin(x * 0.018 + t * (0.5 + band * 0.25) + band * 2.0) * h * 0.05
               + Math.sin(x * 0.006 - t * 0.3) * h * 0.04;
            int y = (int)(h * (0.18 + band * 0.1) + wave);
            double edge = 0.5 + 0.5 * Math.sin(x * 0.012 + t * 0.7 + band);
            for (int k = 0; k < 6; k++) {
               b.fill(x, y + k * 3, x + 2, y + k * 3 + 3, col(c, (0.10 - k * 0.016) * edge * f));
            }
         }
      }
      b.submit(ctx); // thousands of thin strips as one draw
   }

   /** The four-point star above the logo, pulsing. */
   private static void sparkle(GuiGraphics ctx, int cx, int cy, int u, double t, double f) {
      double a = ease((t - 0.05) / 0.5);
      if (a <= 0.0) {
         return;
      }

      double pulse = 0.85 + 0.15 * Math.sin(t * 3.0);
      int r = (int)(u * 4.0 * pulse * a);
      ctx.fill(cx - 1, cy - r, cx + 1, cy + r, col(0xFFFFFF, 0.9 * a * f));
      ctx.fill(cx - r, cy - 1, cx + r, cy + 1, col(0xFFFFFF, 0.9 * a * f));
      for (int k = 1; k < r; k++) {
         double fall = 1.0 - k / (double)r;
         int wd = Math.max(1, (int)(fall * 2.5));
         ctx.fill(cx - wd, cy - k, cx + wd, cy - k + 1, col(VIOLET, 0.35 * fall * a * f));
         ctx.fill(cx - wd, cy + k, cx + wd, cy + k + 1, col(VIOLET, 0.35 * fall * a * f));
         ctx.fill(cx - k, cy - wd, cx - k + 1, cy + wd, col(CYAN, 0.35 * fall * a * f));
         ctx.fill(cx + k, cy - wd, cx + k + 1, cy + wd, col(CYAN, 0.35 * fall * a * f));
      }

      ctx.fill(cx - 2, cy - 2, cx + 2, cy + 2, col(0xFFFFFF, a * f));
   }

   /** Text in the small 3x5 pixel font, centred on x; spacing = pixels between letters. */
   private static void text(GuiGraphics ctx, String s, int cx, int y, int u, int rgb, double alpha, int spacing) {
      int width = s.length() * (3 * u + spacing * u) - spacing * u;
      int x = cx - width / 2;
      for (int i = 0; i < s.length(); i++) {
         int g = SMALL_CHARS.indexOf(s.charAt(i));
         if (g >= 0) {
            for (int ry = 0; ry < 5; ry++) {
               for (int rx = 0; rx < 3; rx++) {
                  if (SMALL[g][ry].charAt(rx) == '#') {
                     ctx.fill(x + rx * u, y + ry * u, x + rx * u + u, y + ry * u + u, col(rgb, alpha));
                  }
               }
            }
         }

         x += (3 + spacing) * u;
      }
   }
}
