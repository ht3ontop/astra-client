package com.astra;

import com.astra.compat.Gui;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

/** The lyrics on your screen: the line playing now, the ones around it, with a choice of animated looks. */
public final class LyricsHud {
   public static final String[] STYLES = {"Fade", "Glow", "Karaoke", "Scatter", "Wave", "3D"};
   public static final String[] LINE_COUNTS = {"1 line", "3 lines", "5 lines"};
   public static final String[] CORNERS = SpotifyOverlay.CORNERS;
   private static int lastIdx = -2;
   private static long lineChangedAt;
   /** Game test: show these instead of the real song. */
   private static boolean demo;
   private static long demoStart;

   private LyricsHud() {
   }

   public static void startDemo(List<Lyrics.Line> lines) {
      Lyrics.setForTest(lines);
      demo = true;
      demoStart = System.currentTimeMillis();
   }

   static boolean demo() {
      return demo;
   }

   static String demoArtist() {
      return "Astra";
   }

   static long position() {
      if (demo) {
         return System.currentTimeMillis() - demoStart;
      }

      return SpotifyWatcher.positionMillis() + Math.round(Effects.lyricsOffset * 1000.0);
   }

   public static void renderHud(GuiGraphics ctx) {
      if (!Effects.lyrics || !SkyLyrics.onScreen()) {
         return;
      }

      Minecraft mc = Minecraft.getInstance();
      if (mc.options.hideGui || mc.player == null) {
         return;
      }

      render(ctx, ctx.guiWidth(), ctx.guiHeight());
   }

   /** Draws the lyrics block on a screen of this size (also used by the game test). */
   public static void render(GuiGraphics ctx, int sw, int sh) {
      Minecraft mc = Minecraft.getInstance();
      Font font = mc.font;
      if (!demo) {
         SpotifyWatcher.start();
         SpotifyWatcher.Track t = SpotifyWatcher.track();
         if (t == null || !t.playing() && Effects.lyricsOnlyPlaying) {
            return;
         }

         Lyrics.tick(t);
      }

      List<Lyrics.Line> lines = Lyrics.lines();
      float scale = Effects.lyricsSize / 100.0F;
      if (lines.isEmpty()) {
         String s = Lyrics.status();
         if (!s.isEmpty() && Effects.lyricsStatus) {
            drawBlock(ctx, font, sw, sh, scale, new String[]{s}, 0, 0.5F, 0.0F, 0.0F);
         }

         return;
      }

      long pos = position();
      int idx = Lyrics.index(lines, pos);
      long now = System.currentTimeMillis();
      if (idx != lastIdx) {
         lastIdx = idx;
         lineChangedAt = now;
      }

      int span = Effects.lyricsLines == 0 ? 0 : Effects.lyricsLines == 1 ? 1 : 2;
      String[] texts = new String[span * 2 + 1];
      for (int i = -span; i <= span; i++) {
         int k = idx + i;
         texts[i + span] = k >= 0 && k < lines.size() ? lines.get(k).text() : "";
      }

      if (idx < 0) {
         // Before the first line: just the dots of an intro.
         texts[span] = "♪";
      }

      long next = idx >= 0 && idx + 1 < lines.size() ? lines.get(idx + 1).ms() : (idx >= 0 ? lines.get(idx).ms() + 4000L : 0L);
      float progress = idx < 0 || next <= lines.get(idx).ms() ? 0.0F : Math.max(0.0F, Math.min(1.0F, (pos - lines.get(idx).ms()) / (float)(next - lines.get(idx).ms())));
      float since = Math.min(1.0F, (now - lineChangedAt) / 350.0F);
      float ease = 1.0F - (1.0F - since) * (1.0F - since) * (1.0F - since);
      drawBlock(ctx, font, sw, sh, scale, texts, span, ease, progress, (now - lineChangedAt) / 1000.0F);
   }

   private static int withA(int rgb, float a) {
      return (int)(Math.max(0.0F, Math.min(1.0F, a)) * 255.0F) << 24 | rgb & 0xFFFFFF;
   }

   private static int mixWhite(int rgb, float k) {
      int r = (int)((rgb >> 16 & 255) + (255 - (rgb >> 16 & 255)) * k);
      int g = (int)((rgb >> 8 & 255) + (255 - (rgb >> 8 & 255)) * k);
      int b = (int)((rgb & 255) + (255 - (rgb & 255)) * k);
      return r << 16 | g << 8 | b;
   }

   private static void drawBlock(GuiGraphics ctx, Font font, int sw, int sh, float scale, String[] texts, int cur, float ease, float progress, float age) {
      int lineH = Math.round(14 * scale);
      int maxW = 0;
      for (String s : texts) {
         maxW = Math.max(maxW, Math.round(font.width(s) * scale * (Effects.lyricsStyle == 1 || Effects.lyricsStyle == 5 ? 1.3F : 1.0F)));
      }

      maxW = Math.min(maxW, sw - 24);
      int w = maxW + 16;
      int h = texts.length * lineH + 8;
      int c = Math.max(0, Math.min(CORNERS.length - 1, Effects.lyricsCorner));
      int x = switch (c) {
         case 0, 2, 6 -> 8;
         case 1, 3, 7 -> sw - w - 8;
         default -> (sw - w) / 2;
      };
      int y = switch (c) {
         case 0, 1, 4 -> 8;
         case 2, 3 -> sh - h - 8;
         case 5 -> sh - h - 62;
         default -> (sh - h) / 2;
      };
      if (Effects.lyricsBg > 0) {
         com.astra.gui.AstraScreen.round(ctx, x, y, w, h, withA(0x000000, Effects.lyricsBg / 100.0F));
      }

      int base = Effects.lyricsColor & 0xFFFFFF;
      for (int i = 0; i < texts.length; i++) {
         String s = texts[i];
         if (s.isEmpty()) {
            continue;
         }

         boolean now = i == cur;
         float dist = Math.abs(i - cur);
         // The block slides up one line when the line changes.
         float slide = (1.0F - ease) * lineH;
         float ty = y + 4 + i * lineH + slide;
         float a = now ? 0.55F + 0.45F * ease : Math.max(0.18F, 0.5F - 0.17F * dist);
         if (i == cur + 1) {
            a = Math.min(0.55F, a + 0.2F * ease * 0.0F);
         }

         float tx = x + 8 + (maxW - font.width(s) * scale) / 2.0F;
         int col = now ? base : mixWhite(base, 0.7F);
         Gui.push(ctx);
         Gui.translate(ctx, tx, ty);
         Gui.scale(ctx, scale, scale);
         if (now) {
            drawCurrent(ctx, font, s, col, a, progress, age);
         } else {
            ctx.drawString(font, s, 0, 0, withA(col, a), true);
         }

         Gui.pop(ctx);
      }
   }

   private static void drawCurrent(GuiGraphics ctx, Font font, String s, int col, float a, float progress, float age) {
      switch (Effects.lyricsStyle) {
         case 1 -> {
            // Glow: soft copies around the text.
            for (int d = 3; d >= 1; d--) {
               int ga = withA(col, 0.12F * a);
               ctx.drawString(font, s, d, 0, ga, false);
               ctx.drawString(font, s, -d, 0, ga, false);
               ctx.drawString(font, s, 0, d, ga, false);
               ctx.drawString(font, s, 0, -d, ga, false);
            }

            ctx.drawString(font, s, 0, 0, withA(mixWhite(col, 0.45F), a), false);
         }
         case 2 -> {
            // Karaoke: dim line, filled from the left as the line plays.
            ctx.drawString(font, s, 0, 0, withA(col, 0.4F), true);
            int fillW = Math.round(font.width(s) * progress);
            ctx.enableScissor(0, -2, fillW, 12);
            ctx.drawString(font, s, 0, 0, withA(mixWhite(col, 0.35F), 1.0F), true);
            ctx.disableScissor();
         }
         case 3 -> {
            // Scatter: every letter flies in from its own spot.
            float x = 0;
            float p = Math.min(1.0F, age / 0.55F);
            for (int i = 0; i < s.length(); i++) {
               String ch = String.valueOf(s.charAt(i));
               float r1 = rnd(s.hashCode(), i, 1);
               float r2 = rnd(s.hashCode(), i, 2);
               float k = 1.0F - (float)Math.pow(p, 0.6);
               ctx.drawString(font, ch, Math.round(x + (r1 - 0.5F) * 40 * k), Math.round((r2 - 0.5F) * 30 * k), withA(col, a * (0.25F + 0.75F * p)), true);
               x += font.width(ch);
            }
         }
         case 4 -> {
            // Wave: the letters bob.
            float x = 0;
            float t = System.currentTimeMillis() / 220.0F;
            for (int i = 0; i < s.length(); i++) {
               String ch = String.valueOf(s.charAt(i));
               ctx.drawString(font, ch, Math.round(x), Math.round((float)Math.sin(t + i * 0.55F) * 2.0F), withA(col, a), true);
               x += font.width(ch);
            }
         }
         case 5 -> {
            // 3D: the letters pushed back in layers.
            for (int d = 5; d >= 1; d--) {
               ctx.drawString(font, s, d, d, d == 5 ? withA(0x000000, 0.35F * a) : withA((col >> 1) & 0x7F7F7F | 0x101010, 0.8F * a), false);
            }

            ctx.drawString(font, s, 0, 0, withA(mixWhite(col, 0.3F), a), false);
         }
         default -> ctx.drawString(font, s, 0, 0, withA(col, a), true);
      }
   }

   private static float rnd(int seed, int i, int k) {
      long h = seed * 6364136223846793005L + i * 1442695040888963407L + k * 0x9E3779B97F4A7C15L;
      h ^= h >>> 33;
      h *= 0xff51afd7ed558ccdL;
      h ^= h >>> 33;
      return (h >>> 40) / (float)(1L << 24);
   }
}
