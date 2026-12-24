package com.astra.studio;

import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.AfterInit;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.AfterRender;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents.AllowMouseClick;
import com.astra.studio.access.AccessControl;
import com.astra.studio.compat.Compat;
import com.astra.studio.config.ModConfig;
import com.astra.studio.media.Lyrics;
import com.astra.studio.media.MediaHud;
import com.astra.studio.media.MediaSession;
import com.astra.studio.ui.Lang;
import com.astra.studio.ui.Theme;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.util.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import org.joml.Matrix3x2fStack;

public final class PauseMusic {
   private static final List<PauseMusic.Hot> HOTS = new ArrayList<>();
   private static long wakeUntil;
   private static long openedAt;
   static MediaSession.Track testTrack;
   static boolean testMode;
   private static float scale = 1.0F;
   private static int originX;
   private static int originY;
   private static final int PAD = 7;
   private static int lyricIndex = -1;
   private static long lyricChanged;

   public static void register() {
      ScreenEvents.AFTER_INIT
         .register(
            (AfterInit)(client, screen, w, h) -> {
               if (screen instanceof PauseScreen) {
                  openedAt = Util.getMillis();
                  if (!testMode) {
                     wakeUntil = openedAt + 60000L;
                  }

                  ScreenEvents.afterRender(screen).register((AfterRender)(s, ctx, mx, my, delta) -> Safe.run("PauseMusic", () -> render(s, ctx, mx, my)));
                  ScreenMouseEvents.allowMouseClick(screen)
                     .register((AllowMouseClick)(s, click) -> !click(click.x(), click.y(), click.button()));
               }
            }
         );
   }

   public static boolean awake() {
      return !testMode && ModConfig.get().pauseMusicOn && Util.getMillis() < wakeUntil;
   }

   public static boolean wantsLyrics() {
      return awake() && ModConfig.get().pauseMusicLyrics;
   }

   private static MediaSession.Track track() {
      return testMode ? testTrack : MediaSession.chosen();
   }

   private static void render(Screen screen, GuiGraphics ctx, int mx, int my) {
      HOTS.clear();
      ModConfig c = ModConfig.get();
      if (c.pauseMusicOn && (MediaSession.supported() || testMode) && AccessControl.isAllowed()) {
         if (!testMode) {
            wakeUntil = Util.getMillis() + 60000L;
         }

         MediaSession.Track t = track();
         if (t != null || !c.pauseMusicHideIdle) {
            float s = Math.max(0.5F, Math.min(1.5F, c.pauseMusicScale));
            int free = Math.round(((screen.width - 216) / 2.0F - 18.0F) / s);
            if (free >= 112) {
               int w = Math.min(172, free);
               int cover = w - 14;
               int h = height(t, w, cover);
               int maxH = Math.round((screen.height - 12) / s);
               if (h > maxH) {
                  cover = Math.max(36, cover - (h - maxH));
                  h = height(t, w, cover);
               }

               int sw = Math.round(w * s);
               int sh = Math.round(h * s);
               int area = Math.round((screen.width - 216) / 2.0F) - 6;
               int normalW = Math.min(172, Math.round((screen.width - 216) / 2.0F - 18.0F));
               float mid = c.pauseMusicRight ? screen.width - 12 - normalW / 2.0F : 12.0F + normalW / 2.0F;
               int x = Math.round(mid - sw / 2.0F);
               if (c.pauseMusicRight) {
                  x = Math.max(screen.width - area, Math.min(screen.width - 6 - sw, x));
               } else {
                  x = Math.max(6, Math.min(area - sw, x));
               }

               int y = Math.max(6, (screen.height - sh) / 2);
               scale = s;
               originX = x;
               originY = y;
               Matrix3x2fStack m = ctx.pose();
               m.pushMatrix();
               m.translate(x, y);
               m.scale(s, s);
               draw(ctx, t, 0, 0, w, cover, Math.round((mx - x) / s), Math.round((my - y) / s), true);
               m.popMatrix();
            }
         }
      }
   }

   static void drawPreview(GuiGraphics ctx, int x, int y, int w) {
      draw(ctx, MediaHud.sample(), x, y, w, w - 14, -1, -1, false);
   }

   static int height(MediaSession.Track t, int w) {
      return height(t, w, w - 14);
   }

   private static int height(MediaSession.Track t, int w, int cover) {
      if (t == null) {
         return 50;
      } else {
         int h = 7 + cover + 8 + 22 + 14 + 22;
         if (ModConfig.get().pauseMusicLyrics) {
            h += 30;
         }

         return h + 7 - 2;
      }
   }

   private static Font font() {
      return Minecraft.getInstance().font;
   }

   private static void draw(GuiGraphics ctx, MediaSession.Track t, int x, int y, int w, int cover, int mx, int my, boolean real) {
      Font font = font();
      int h = height(t, w, cover);
      Theme.round(ctx, x, y, x + w, y + h, Theme.withAlpha(-16053232, 0.5F));
      if (t == null) {
         boolean searching = real && !testMode && Util.getMillis() - openedAt < 3000L;
         String l1 = "♪  " + (searching ? Lang.t("Looking for music…", "Suche Musik…") : Lang.t("No music is playing", "Gerade läuft keine Musik"));
         ctx.drawString(font, Theme.ellipsize(font, l1, w - 14), x + 7 + 1, y + 7 + 3, -1, false);
         if (!searching) {
            List<String> hint = wrap(
               font,
               Lang.t("Start Spotify or a video - then you see the song here.", "Starte Spotify oder ein Video - dann siehst du hier den Song."),
               Math.round((w - 14) / 0.75F)
            );

            for (int i = 0; i < Math.min(3, hint.size()); i++) {
               Theme.smallText(ctx, font, hint.get(i), x + 7 + 1, y + 7 + 17 + i * 8, Theme.withAlpha(-1, 0.5F), 0.75F, false);
            }
         }
      } else {
         int cx = x + (w - cover) / 2;
         int cy = y + 7;
         int accent = real && MediaSession.coverReady() ? MediaSession.coverColor() : Theme.ACCENT_A;
         if (real && !testMode && MediaSession.coverReady()) {
            ctx.blit(RenderPipelines.GUI_TEXTURED, MediaSession.COVER, cx, cy, 0.0F, 0.0F, cover, cover, 128, 128, 128, 128);
         } else {
            ctx.fillGradient(cx, cy, cx + cover, cy + cover, Theme.lerpColor(accent, -16777216, 0.25F), Theme.lerpColor(accent, -16777216, 0.8F));
            float sc = Math.max(1.0F, cover / 24.0F);
            float nw = font.width("♪") * sc;
            Theme.smallText(ctx, font, "♪", cx + (cover - nw) / 2.0F, cy + (cover - 8.0F * sc) / 2.0F, -1325400065, sc, false);
         }

         if (!t.playing()) {
            ctx.fill(cx, cy, cx + cover, cy + cover, 1426063360);
         }

         int ty = cy + cover + 8;
         ctx.drawString(font, Theme.ellipsize(font, t.title(), w - 14), x + 7, ty, -1, false);
         String artist = t.artist().isBlank() ? t.appName() : t.artist();
         int ax = x + 7;
         if (t.spotify()) {
            ctx.fill(ax, ty + 13, ax + 3, ty + 16, -14829228);
            ax += 6;
         }

         Theme.smallText(ctx, font, Theme.ellipsize(font, artist, Math.round((x + w - 7 - ax) / 0.8F)), ax, ty + 11.5F, Theme.withAlpha(-1, 0.6F), 0.8F, false);
         int py = ty + 24;
         double pos = t.position();
         double dur = t.dur();
         float frac = dur > 0.0 ? (float)Math.max(0.0, Math.min(1.0, pos / dur)) : 0.0F;
         ctx.fill(x + 7, py, x + w - 7, py + 2, Theme.withAlpha(-1, 0.18F));
         int fx = x + 7 + Math.round((w - 14) * frac);
         if (fx > x + 7) {
            ctx.fill(x + 7, py, fx, py + 2, -1);
         }

         String a = time(pos);
         String b = dur > 0.0 ? time(dur) : "";
         Theme.smallText(ctx, font, a, x + 7, py + 5, Theme.withAlpha(-1, 0.45F), 0.65F, false);
         Theme.smallText(ctx, font, b, x + w - 7 - font.width(b) * 0.65F, py + 5, Theme.withAlpha(-1, 0.45F), 0.65F, false);
         int by = py + 14;
         int mid = x + w / 2;
         button(ctx, mid - 9, by, 18, real, mx, my, true, () -> MediaSession.command("toggle"), (bx, byy, col) -> {
            if (t.playing()) {
               ctx.fill(bx + 6, byy + 5, bx + 8, byy + 13, col);
               ctx.fill(bx + 10, byy + 5, bx + 12, byy + 13, col);
            } else {
               triangle(ctx, bx + 7, byy + 5, 9, true, col);
            }
         });
         button(ctx, mid - 9 - 24, by + 2, 14, real, mx, my, false, () -> MediaSession.command("prev"), (bx, byy, col) -> {
            ctx.fill(bx + 3, byy + 3, bx + 5, byy + 11, col);
            triangle(ctx, bx + 5, byy + 3, 9, false, col);
         });
         button(ctx, mid + 9 + 10, by + 2, 14, real, mx, my, false, () -> MediaSession.command("next"), (bx, byy, col) -> {
            triangle(ctx, bx + 5, byy + 3, 9, true, col);
            ctx.fill(bx + 9, byy + 3, bx + 11, byy + 11, col);
         });
         button(
            ctx,
            x + 7 - 2,
            by + 2,
            14,
            real,
            mx,
            my,
            false,
            () -> MediaSession.volume(-0.05F),
            (bx, byy, col) -> ctx.fill(bx + 4, byy + 6, bx + 10, byy + 8, col)
         );
         button(ctx, x + w - 7 - 12, by + 2, 14, real, mx, my, false, () -> MediaSession.volume(0.05F), (bx, byy, col) -> {
            ctx.fill(bx + 4, byy + 6, bx + 10, byy + 8, col);
            ctx.fill(bx + 6, byy + 4, bx + 8, byy + 10, col);
         });
         if (ModConfig.get().pauseMusicLyrics) {
            int ly = by + 24;
            String now = null;
            String next = "";
            int index = -1;
            if (!real) {
               now = Lang.t("Here you see the lyrics", "Hier stehen die Lyrics");
               next = Lang.t("of the song that is playing", "zum Song, der gerade läuft");
            } else if (Lyrics.status() == Lyrics.Status.SYNCED) {
               List<Lyrics.Line> lines = Lyrics.lines();
               index = Lyrics.index(lines, Lyrics.position(t));
               if (index >= 0 && !lines.get(index).text().isBlank()) {
                  now = lines.get(index).text();
               }

               next = index + 1 < lines.size() ? lines.get(index + 1).text() : "";
            }

            long ms = Util.getMillis();
            if (real && index != lyricIndex) {
               lyricIndex = index;
               lyricChanged = ms;
            }

            float in = real ? Math.min(1.0F, (float)(ms - lyricChanged) / 260.0F) : 1.0F;
            in = 1.0F - (1.0F - in) * (1.0F - in);
            if (now == null) {
               float nw = font.width("♪");
               ctx.drawString(font, "♪", Math.round(mid - nw / 2.0F), ly + 5, Theme.withAlpha(-1, 0.3F), false);
               if (!next.isBlank()) {
                  centered(ctx, font, Theme.ellipsize(font, next, Math.round((w - 14) / 0.8F)), mid, ly + 17, 0.8F, 0.3F);
               }
            } else {
               int drop = Math.round((1.0F - in) * 4.0F);
               List<String> nowLines = wrap(font, now, w - 14);
               int shown = Math.min(2, nowLines.size());

               for (int i = 0; i < shown; i++) {
                  centered(ctx, font, nowLines.get(i), mid, ly + drop + i * 10, 1.0F, 0.15F + 0.85F * in);
               }

               if (shown < 2 && !next.isBlank()) {
                  centered(ctx, font, Theme.ellipsize(font, next, Math.round((w - 14) / 0.8F)), mid, ly + 12, 0.8F, 0.35F * in);
               }
            }
         }
      }
   }

   private static void centered(GuiGraphics ctx, Font font, String text, int mid, int y, float scale, float alpha) {
      if (!(alpha <= 0.02F)) {
         float tw = font.width(text) * scale;
         Theme.smallText(ctx, font, text, mid - tw / 2.0F, y, Theme.withAlpha(-1, Math.min(1.0F, alpha)), scale, false);
      }
   }

   private static void button(GuiGraphics ctx, int x, int y, int size, boolean real, int mx, int my, boolean primary, Runnable action, PauseMusic.Icon icon) {
      boolean hover = real && mx >= x && mx < x + size && my >= y && my < y + size;
      if (primary) {
         Theme.round(ctx, x, y, x + size, y + size, hover ? -1 : -285212673);
      } else if (hover) {
         Theme.round(ctx, x, y, x + size, y + size, Theme.withAlpha(-1, 0.14F));
      }

      icon.draw(x, y, primary ? -16053232 : (hover ? -1 : -1325400065));
      if (real) {
         HOTS.add(new PauseMusic.Hot(x, y, x + size, y + size, action));
      }
   }

   private static void triangle(GuiGraphics ctx, int x, int y, int h, boolean right, int color) {
      int w = (h + 1) / 2;

      for (int i = 0; i < w; i++) {
         int col = right ? x + i : x + w - 1 - i;
         ctx.fill(col, y + i, col + 1, y + h - i, color);
      }
   }

   private static String time(double s) {
      int t = (int)Math.max(0.0, s);
      return t / 60 + ":" + String.format("%02d", t % 60);
   }

   private static List<String> wrap(Font font, String text, int width) {
      List<String> out = new ArrayList<>();
      StringBuilder line = new StringBuilder();

      for (String word : text.split(" ")) {
         String test = line.isEmpty() ? word : line + " " + word;
         if (font.width(test) > width && !line.isEmpty()) {
            out.add(line.toString());
            line.setLength(0);
            line.append(word);
         } else {
            line.setLength(0);
            line.append(test);
         }
      }

      if (!line.isEmpty()) {
         out.add(line.toString());
      }

      return out;
   }

   private static boolean click(double sx, double sy, int button) {
      if (button != 0) {
         return false;
      } else {
         double x = (sx - originX) / scale;
         double y = (sy - originY) / scale;

         for (PauseMusic.Hot h : HOTS) {
            if (x >= h.x1() && x < h.x2() && y >= h.y1() && y < h.y2()) {
               if (ModConfig.get().sounds) {
                  Compat.playClick();
               }

               h.action().run();
               return true;
            }
         }

         return false;
      }
   }

   private PauseMusic() {
   }

   private record Hot(int x1, int y1, int x2, int y2, Runnable action) {
   }

   private interface Icon {
      void draw(int var1, int var2, int var3);
   }
}
