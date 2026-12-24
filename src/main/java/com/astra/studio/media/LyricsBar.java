package com.astra.studio.media;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.RenderingHints;
import java.awt.font.FontRenderContext;
import java.awt.font.LineMetrics;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import com.astra.studio.access.AccessControl;
import com.astra.studio.compat.Compat;
import com.astra.studio.config.ModConfig;
import com.astra.studio.hit.HitColor;
import com.astra.studio.mixin.BossOverlayAccessor;
import com.astra.studio.ui.Theme;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.util.Util;
import net.minecraft.resources.Identifier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.BossHealthOverlay;
import net.minecraft.util.Mth;
import org.joml.Matrix3x2fStack;

public final class LyricsBar {
   private static final int TEXT_PX = 36;
   private static final int PAD = 6;
   private static final int DIM = -7370074;
   private static final int HEIGHT = 16;
   private static final int CUT = 5;
   private static final Pattern WORD = Pattern.compile("\\S+");
   private static LyricsBar.Bar bar;
   private static int counter;
   private static float scroll;
   private static long lastFrame;
   public static boolean editing;

   public static void render(GuiGraphics ctx) {
      ModConfig c = ModConfig.get();
      if (c.lyricsOn && c.lyricsBar && !editing && AccessControl.isAllowed()) {
         Minecraft mc = Minecraft.getInstance();
         if (!mc.options.hideGui) {
            if (!mc.options.keyPlayerList.isDown()) {
               FloatingLyrics.View v = FloatingLyrics.currentView();
               if (v != null) {
                  int[] p = position(mc.getWindow().getGuiScaledWidth(), mc.getWindow().getGuiScaledHeight());
                  draw(ctx, v, p[0], p[1], c.lyricsBarScale);
               }
            }
         }
      }
   }

   public static void drawPreview(GuiGraphics ctx, int x, int y, float scale) {
      draw(ctx, FloatingLyrics.currentOrSample(), x, y, scale);
   }

   public static int[] position(int screenW, int screenH) {
      ModConfig c = ModConfig.get();
      int w = Math.round(c.lyricsBarWidth * c.lyricsBarScale);
      int h = Math.round(16.0F * c.lyricsBarScale);
      int x = Math.round(c.lyricsBarX * Math.max(0, screenW - w));
      int y = Math.round(c.lyricsBarY * Math.max(0, screenH - h));
      if (y <= 4) {
         y = top(Minecraft.getInstance());
      }

      return new int[]{x, y, w, h};
   }

   private static int accent() {
      ModConfig c = ModConfig.get();
      if (c.lyricsBarRainbow) {
         return HitColor.rainbow((float)Util.getMillis() / 1000.0F);
      } else {
         return c.lyricsBarCoverColor && MediaSession.coverReady() ? MediaSession.coverColor() : c.lyricsBarColor | 0xFF000000;
      }
   }

   private static void draw(GuiGraphics ctx, FloatingLyrics.View v, int x, int y, float scale) {
      boolean line = false;
      String text;
      if (v.message() != null) {
         text = v.message();
      } else if (v.index() >= 0 && v.index() < v.lines().size()) {
         text = FloatingLyrics.shown(v.lines().get(v.index()).text());
         line = true;
      } else {
         MediaSession.Track t = MediaSession.chosen();
         text = "♪  " + (t != null && t.title() != null && !t.title().isBlank() ? t.title() : "…");
      }

      LyricsBar.Bar b = bar(text);
      if (b != null) {
         ModConfig c = ModConfig.get();
         int word = line ? FloatingLyrics.currentWord(v, b.x0().length) : -1;
         int accent = accent();
         int textColor = c.lyricsBarTextColor | 0xFF000000;
         int bw = c.lyricsBarWidth;
         int bh = 16;
         Matrix3x2fStack m = ctx.pose();
         m.pushMatrix();
         m.translate(x, y);
         m.scale(scale, scale);
         background(ctx, bw, bh, accent);
         if (c.lyricsBarStripe) {
            ctx.fillGradient(4, 4, 6, bh - 4, accent, Theme.lerpColor(accent, -16777216, 0.45F));
         }

         if (line && c.lyricsBarLine) {
            int done = Math.round((bw - ("flat".equals(look()) ? 0 : 5)) * FloatingLyrics.karaoke(v));
            if (done > 0) {
               ctx.fill(0, bh - 1, done, bh, accent);
            }
         }

         int tx0 = c.lyricsBarStripe ? 10 : 6;
         int tx1 = bw - 8;
         int viewW = tx1 - tx0;
         float s = 9.5F / b.rowPx();
         float textW = b.textW() * s;
         float target = 0.0F;
         if (word >= 0) {
            target = Mth.clamp((b.x0()[word] + b.x1()[word]) / 2.0F * s - viewW * 0.45F, 0.0F, Math.max(0.0F, textW - viewW));
         }

         long now = Util.getNanos();
         float dt = lastFrame == 0L ? 1.0F : Math.min(0.25F, (float)(now - lastFrame) / 1.0E9F);
         lastFrame = now;
         scroll = scroll + (target - scroll) * (1.0F - (float)Math.exp(-dt * 7.0F));
         if (textW <= viewW) {
            scroll = 0.0F;
         }

         float ty = (bh - b.h() * s) / 2.0F;
         ctx.enableScissor(tx0, 0, tx1, bh);
         m.pushMatrix();
         m.translate(tx0 - scroll, ty);
         m.scale(s, s);
         int from = word >= 0 ? Math.max(0, Math.round(b.x0()[word]) - 2) : (line ? 0 : b.w());
         int to = word >= 0 ? Math.min(b.w(), Math.round(b.x1()[word]) + 2) : from;
         section(ctx, b.bright(), b, 0, from, textColor);
         section(ctx, b.bright(), b, from, to, accent);
         section(ctx, b.dim(), b, to, b.w(), textColor);
         if (word >= 0 && c.lyricsBarUnderline) {
            int under = 6 + Math.round(b.rowPx());
            ctx.fill(from + 2, under, to - 2, under + 5, accent);
         }

         m.popMatrix();
         ctx.disableScissor();
         m.popMatrix();
      }
   }

   private static String look() {
      ModConfig c = ModConfig.get();
      if (!"menu".equals(c.lyricsBarBackground)) {
         return c.lyricsBarBackground;
      } else {
         return switch (c.look) {
            case GLASS -> "glass";
            case FLAT -> "flat";
            default -> "modern";
         };
      }
   }

   private static void background(GuiGraphics ctx, int w, int h, int accent) {
      float a = ModConfig.get().lyricsBarOpacity;
      String var5 = look();
      switch (var5) {
         case "glass":
            shape(ctx, -1, -1, w + 2, h + 2, 5, Theme.withAlpha(-1, 0.33F * a));
            shape(ctx, 0, 0, w, h, 5, Theme.withAlpha(-15459541, 0.7F * a));
            break;
         case "flat":
            ctx.fill(0, 0, w, h, Theme.withAlpha(-15197921, a));
            break;
         case "color":
            shape(ctx, 0, 0, w, h, 5, Theme.withAlpha(Theme.lerpColor(accent, -16777216, 0.55F), a));
         case "none":
            break;
         default:
            shape(ctx, -1, -1, w + 2, h + 2, 5, Theme.withAlpha(accent, 0.4F * a));
            shape(ctx, 0, 0, w, h, 5, Theme.withAlpha(-15921645, a));
      }
   }

   private static int top(Minecraft mc) {
      BossHealthOverlay overlay = mc.gui.getBossOverlay();
      int bosses = ((BossOverlayAccessor)overlay).astra$events().size();
      if (bosses == 0) {
         return 4;
      } else {
         int y = 12;

         for (int i = 1; i < bosses && y + 19 < mc.getWindow().getGuiScaledHeight() / 3; i++) {
            y += 19;
         }

         return y + 8;
      }
   }

   private static void section(GuiGraphics ctx, Identifier image, LyricsBar.Bar b, int x0, int x1, int color) {
      if (x1 > x0) {
         ctx.blit(RenderPipelines.GUI_TEXTURED, image, x0, 0, x0, 0.0F, x1 - x0, b.h(), x1 - x0, b.h(), b.w(), b.h(), color);
      }
   }

   private static LyricsBar.Bar bar(String text) {
      if (bar != null && bar.text().equals(text)) {
         return bar;
      } else {
         Minecraft mc = Minecraft.getInstance();
         Font font = new Font(firstInstalled("Segoe UI", "Arial"), 0, 36);
         if (font.canDisplayUpTo(text) >= 0) {
            font = new Font("Segoe UI Symbol", 0, 36);
         }

         FontRenderContext frc = new FontRenderContext(null, true, true);
         LineMetrics lm = font.getLineMetrics(text, frc);
         float ascent = lm.getAscent();
         float rowH = ascent + lm.getDescent();
         float textW = (float)font.getStringBounds(text, frc).getWidth();
         int w = (int)Math.ceil(textW) + 12;
         int h = (int)Math.ceil(rowH) + 12;
         List<float[]> pos = new ArrayList<>();
         Matcher mt = WORD.matcher(text);

         while (mt.find()) {
            float a = (float)font.getStringBounds(text.substring(0, mt.start()), frc).getWidth();
            float e = (float)font.getStringBounds(text.substring(0, mt.end()), frc).getWidth();
            pos.add(new float[]{6.0F + a, 6.0F + e});
         }

         float[] x0 = new float[pos.size()];
         float[] x1 = new float[pos.size()];

         for (int i = 0; i < pos.size(); i++) {
            x0[i] = pos.get(i)[0];
            x1[i] = pos.get(i)[1];
         }

         Identifier bright = upload(paint(text, font, w, h, ascent, -1), "bright");
         Identifier dim = upload(paint(text, font, w, h, ascent, -7370074), "dim");
         if (bar != null) {
            mc.getTextureManager().release(bar.bright());
            mc.getTextureManager().release(bar.dim());
         }

         bar = new LyricsBar.Bar(text, bright, dim, w, h, rowH, textW + 12.0F, x0, x1);
         return bar;
      }
   }

   private static BufferedImage paint(String text, Font font, int w, int h, float ascent, int color) {
      BufferedImage img = new BufferedImage(w, h, 2);
      Graphics2D g = img.createGraphics();
      g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
      g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
      g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
      g.setFont(font);
      g.setColor(new Color(color, true));
      g.fill(font.createGlyphVector(g.getFontRenderContext(), text).getOutline(6.0F, 6.0F + ascent));
      g.dispose();
      return img;
   }

   private static Identifier upload(BufferedImage bi, String kind) {
      NativeImage ni = new NativeImage(bi.getWidth(), bi.getHeight(), true);

      for (int y = 0; y < bi.getHeight(); y++) {
         for (int x = 0; x < bi.getWidth(); x++) {
            ni.setPixel(x, y, bi.getRGB(x, y));
         }
      }

      Identifier id = Identifier.fromNamespaceAndPath("astrax", "lyrics/bar_" + kind + "_" + counter++);
      Minecraft.getInstance().getTextureManager().register(id, Compat.smoothTexture("lyrics bar", ni));
      return id;
   }

   private static String firstInstalled(String... names) {
      Set<String> all = Set.of(GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames());

      for (String n : names) {
         if (all.contains(n)) {
            return n;
         }
      }

      return "SansSerif";
   }

   private static void shape(GuiGraphics ctx, int x, int y, int w, int h, int cut, int color) {
      for (int i = 0; i < h; i++) {
         int left = Math.max(0, cut - i);
         int right = Math.max(0, cut - (h - 1 - i));
         ctx.fill(x + left, y + i, x + w - right, y + i + 1, color);
      }
   }

   private LyricsBar() {
   }

   private record Bar(String text, Identifier bright, Identifier dim, int w, int h, float rowPx, float textW, float[] x0, float[] x1) {
   }
}
