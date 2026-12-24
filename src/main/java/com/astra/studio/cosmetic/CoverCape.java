package com.astra.studio.cosmetic;

import java.awt.Color;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.font.GlyphVector;
import java.awt.geom.RoundRectangle2D.Float;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
import com.astra.studio.config.ModConfig;
import com.astra.studio.media.MediaSession;
import net.minecraft.client.Minecraft;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class CoverCape {
   private static final Logger LOGGER = LoggerFactory.getLogger("Astra");
   public static final String ID = "spotify_cover_cape";
   private static final int W = 240;
   private static final int H = 384;
   private static Cosmetics.Def def;
   private static int[] pixels;
   private static String key = "";
   private static volatile CoverCape.Composed ready;
   public static BufferedImage testImage;
   public static String testTitle = "";
   public static String testArtist = "";
   public static boolean testPlaying = true;

   public static boolean wantsMedia() {
      ModConfig c = ModConfig.get();
      return c.coverCapeOn
         && c.cosmeticsOn
         && testImage == null
         && !Cosmetics.hidden(Cosmetics.Slot.BACK)
         && Minecraft.getInstance().player != null
         && System.getProperty("astrax.devshot") == null;
   }

   public static boolean active() {
      ModConfig c = ModConfig.get();
      if (c.coverCapeOn && (def != null || ready != null)) {
         if (testImage != null) {
            return testPlaying || !c.coverCapeOnlyPlaying;
         } else {
            MediaSession.Track t = MediaSession.chosen();
            return t != null && t.cover() != null && !t.cover().isEmpty() ? t.playing() || !c.coverCapeOnlyPlaying : false;
         }
      } else {
         return false;
      }
   }

   static Cosmetics.Def def() {
      CoverCape.Composed r = ready;
      if (r != null) {
         ready = null;
         pixels = r.px();
         def = Cosmetics.coverCapeDef("spotify_cover_cape", r.inner(), CoverCape::paint);
         Cosmetics.retexture(def);
      }

      return def;
   }

   public static void tick(Minecraft mc) {
      ModConfig c = ModConfig.get();
      if (c.coverCapeOn) {
         BufferedImage test = testImage;
         String file;
         String title;
         String artist;
         if (test != null) {
            file = "test:" + System.identityHashCode(test);
            title = testTitle;
            artist = testArtist;
         } else {
            if (System.getProperty("astrax.devshot") != null) {
               return;
            }

            MediaSession.Track t = MediaSession.chosen();
            if (t == null || t.cover() == null || t.cover().isEmpty()) {
               return;
            }

            file = t.cover();
            title = t.title();
            artist = t.artist();
         }

         if (!c.coverCapeText) {
            artist = "";
            title = "";
         }

         String k = file + "\n" + title + "\n" + artist;
         if (!k.equals(key)) {
            key = k;
            String fTitle = title;
            String fArtist = artist;
            Thread th = new Thread(() -> {
               try {
                  BufferedImage src = test != null ? test : ImageIO.read(new File(file));
                  if (src == null) {
                     return;
                  }

                  CoverCape.Composed done = compose(k, src, fTitle, fArtist);
                  mc.execute(() -> {
                     if (k.equals(key)) {
                        ready = done;
                     }
                  });
               } catch (Exception var8x) {
                  LOGGER.warn("Cover-Cape: Cover konnte nicht gelesen werden: {}", var8x.toString());
               }
            }, "Astra cover cape");
            th.setDaemon(true);
            th.start();
         }
      }
   }

   private static void paint(ArtCapes.Canvas c) {
      int[] src = pixels;
      if (src != null) {
         if (c.w == 240 && c.h == 384) {
            System.arraycopy(src, 0, c.px, 0, src.length);
         } else {
            for (int y = 0; y < c.h; y++) {
               for (int x = 0; x < c.w; x++) {
                  c.px[y * c.w + x] = src[y * 384 / c.h * 240 + x * 240 / c.w];
               }
            }
         }
      }
   }

   private static CoverCape.Composed compose(String key, BufferedImage src, String title, String artist) {
      BufferedImage out = new BufferedImage(240, 384, 2);
      Graphics2D g = out.createGraphics();
      g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
      g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
      g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
      g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
      int sw = src.getWidth();
      int sh = src.getHeight();
      int cw = Math.max(1, Math.min(sw, Math.round(sh * 240 / 384.0F)));
      int ch = Math.max(1, Math.min(sh, Math.round(cw * 384 / 240.0F)));
      BufferedImage tiny = new BufferedImage(10, 16, 2);
      Graphics2D tg = tiny.createGraphics();
      tg.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
      tg.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
      tg.drawImage(src, 0, 0, 10, 16, (sw - cw) / 2, (sh - ch) / 2, (sw + cw) / 2, (sh + ch) / 2, null);
      tg.dispose();
      g.drawImage(tiny, -12, -12, 264, 408, null);
      g.setPaint(new GradientPaint(0.0F, 0.0F, new Color(0, 0, 0, 105), 0.0F, 384.0F, new Color(0, 0, 0, 175)));
      g.fillRect(0, 0, 240, 384);
      boolean text = !title.isBlank() || !artist.isBlank();
      int size = 192;
      int cx = (240 - size) / 2;
      int cy = text ? 30 : (384 - size) / 2 - 10;

      for (int i = 6; i >= 1; i--) {
         g.setColor(new Color(0, 0, 0, 18));
         g.fill(new Float(cx - i + 3, cy - i + 6, size + 2 * i, size + 2 * i, 18 + i * 2, 18 + i * 2));
      }

      Shape round = new Float(cx, cy, size, size, 16.0F, 16.0F);
      Shape oldClip = g.getClip();
      g.setClip(round);
      int side = Math.min(sw, sh);
      g.drawImage(src, cx, cy, cx + size, cy + size, (sw - side) / 2, (sh - side) / 2, (sw + side) / 2, (sh + side) / 2, null);
      g.setClip(oldClip);
      if (text) {
         int y = cy + size + 40;
         if (!title.isBlank()) {
            line(g, title, new Font("SansSerif", 1, 1).deriveFont(23.0F), y, -1);
            y += 30;
         }

         if (!artist.isBlank()) {
            line(g, artist, new Font("SansSerif", 0, 1).deriveFont(18.0F), y, -3617578);
         }
      }

      g.dispose();
      int[] px = out.getRGB(0, 0, 240, 384, null, 0, 240);

      for (int i = 0; i < px.length; i++) {
         px[i] |= -16777216;
      }

      int avg = average(tiny);
      return new CoverCape.Composed(key, px, ArtCapes.mix(avg, -16777216, 0.55));
   }

   private static void line(Graphics2D g, String s, Font font, int y, int argb) {
      String t = s.strip();
      int max = 216;

      GlyphVector gv;
      for (gv = font.createGlyphVector(g.getFontRenderContext(), t);
         t.length() > 1 && gv.getLogicalBounds().getWidth() > max;
         gv = font.createGlyphVector(g.getFontRenderContext(), t + "…")
      ) {
         t = t.substring(0, t.length() - 1).strip();
      }

      float x = (float)((240.0 - gv.getLogicalBounds().getWidth()) / 2.0);
      g.setColor(new Color(0, 0, 0, 140));
      g.drawGlyphVector(gv, x + 1.5F, y + 2.0F);
      g.setColor(new Color(argb, true));
      g.drawGlyphVector(gv, x, y);
   }

   private static int average(BufferedImage img) {
      long r = 0L;
      long gr = 0L;
      long b = 0L;
      long n = 0L;

      for (int y = 0; y < img.getHeight(); y++) {
         for (int x = 0; x < img.getWidth(); x++) {
            int p = img.getRGB(x, y);
            r += p >> 16 & 0xFF;
            gr += p >> 8 & 0xFF;
            b += p & 0xFF;
            n++;
         }
      }

      return n == 0L ? -13619152 : 0xFF000000 | (int)(r / n) << 16 | (int)(gr / n) << 8 | (int)(b / n);
   }

   public static void resetForTest() {
      key = "";
      ready = null;
   }

   private CoverCape() {
   }

   private record Composed(String key, int[] px, int inner) {
   }
}
