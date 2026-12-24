package com.astra.studio.ui;

import com.astra.gui.lab.Design;
import com.astra.gui.lab.Lab;
import com.astra.studio.view.Nick;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import org.joml.Matrix3x2f;

/**
 * The studio screens in the Glass / Graphite look: while a studio screen draws (or handles the mouse), every
 * GuiGraphics.drawString of the normal game font is drawn with the new menu font instead, and Font.width /
 * plainSubstrByWidth measure with it, so the studio's own centring and button widths fit the new text without
 * touching each call site (see StudioTextGuiMixin and StudioTextFontMixin). The studio draws scaled
 * (ScaledScreen), so the text is rendered at the real pixel size and stays sharp. Classic: nothing changes.
 * Symbols the new fonts do not have (arrows, stars, emoji...) are still drawn in the game font.
 */
public final class StudioText {
   /** Size of normal text in studio units (the pixel font is 9 tall; this matches its capitals and fits its layouts). */
   public static final float SIZE = 8.5F;
   private static int depth;
   private static Thread owner;
   private static float hint = 1.0F;
   private static boolean busy;

   private StudioText() {
   }

   /** Starts studio text for the screen that draws now; scale is that screen's own scale (1 when unscaled). */
   public static void enter(float scale) {
      if (depth++ == 0) {
         owner = Thread.currentThread();
         hint = scale > 0.0F ? scale : 1.0F;
         light.clear();
      }
   }

   /** Light fills (the light accent buttons and tabs) drawn this frame, in screen units: x1, y1, x2, y2. */
   private static final List<float[]> light = new ArrayList<>();

   /** A rounded fill of the studio: remembers light, solid ones so white text on them turns dark. */
   public static void fill(GuiGraphics g, int x1, int y1, int x2, int y2, int color) {
      if (!active() || (color >>> 24) < 0xB0) {
         return;
      }

      if (luma(color) < 0.62F) {
         // a dark fill over a light one (a card on top of it) ends the light area there
         float[] r = box(g, x1, y1, x2, y2);
         light.removeIf(l -> l[0] >= r[0] && l[1] >= r[1] && l[2] <= r[2] && l[3] <= r[3]);
         return;
      }

      if (light.size() < 256) {
         light.add(box(g, x1, y1, x2, y2));
      }
   }

   private static float[] box(GuiGraphics g, float x1, float y1, float x2, float y2) {
      org.joml.Vector2f a = g.pose().transformPosition(x1, y1, new org.joml.Vector2f());
      org.joml.Vector2f b = g.pose().transformPosition(x2, y2, new org.joml.Vector2f());
      return new float[]{Math.min(a.x, b.x), Math.min(a.y, b.y), Math.max(a.x, b.x), Math.max(a.y, b.y)};
   }

   private static float luma(int c) {
      return (0.299F * (c >> 16 & 0xFF) + 0.587F * (c >> 8 & 0xFF) + 0.114F * (c & 0xFF)) / 255.0F;
   }

   /** Light text on a light fill becomes the dark text of the accent buttons. */
   private static int contrast(GuiGraphics g, float x, float y, int color) {
      if (light.isEmpty() || luma(color) < 0.7F) {
         return color;
      }

      org.joml.Vector2f p = g.pose().transformPosition(x, y, new org.joml.Vector2f());
      for (int i = light.size() - 1; i >= 0; i--) {
         float[] l = light.get(i);
         if (p.x >= l[0] && p.x < l[2] && p.y >= l[1] && p.y < l[3]) {
            return color & 0xFF000000 | Lab.d().knobOn & 0xFFFFFF;
         }
      }

      return color;
   }

   public static void exit() {
      if (depth > 0 && --depth == 0) {
         owner = null;
      }
   }

   public static boolean active() {
      return depth > 0 && !busy && Thread.currentThread() == owner && Lab.on();
   }

   /** Runs drawing that shows the game's own look (previews of vanilla buttons, HUD...) in the game font. */
   public static void plain(Runnable r) {
      boolean was = busy;
      busy = true;
      try {
         r.run();
      } finally {
         busy = was;
      }
   }

   /** The vanilla text field frame of a studio field becomes a rounded field like the menus'. */
   public static boolean field(GuiGraphics g, net.minecraft.resources.Identifier sprite, int x, int y, int w, int h) {
      String p = sprite.getPath();
      if (!"minecraft".equals(sprite.getNamespace()) || !p.startsWith("widget/text_field")) {
         return false;
      }

      boolean focus = p.endsWith("highlighted");
      int r = Math.min(4, h / 2);
      Theme.roundFill(g, x, y, x + w, y + h, r, Theme.FIELD, true, true);
      int line = focus ? Theme.withAlpha(Theme.ACCENT_A, 0.8F) : Lab.d().controlLine;
      Theme.roundOutline(g, x, y, x + w, y + h, r, line, line);
      return true;
   }

   // ---- drawing ----

   private record Run(String text, int color, boolean bold) {
   }

   /** Draws the text in the new font; false = not handled (the game draws it as usual). */
   public static boolean draw(GuiGraphics g, Font font, FormattedCharSequence seq, int x, int y, int color, boolean shadow) {
      if (!active() || Lab.drawing() || font != Minecraft.getInstance().font) {
         return false;
      }

      if (color >>> 24 == 0) {
         return true;
      }

      List<Run> runs = runs(Nick.apply(seq), color);
      if (runs == null) {
         return false;
      }

      boolean onLight = false;
      if (!light.isEmpty()) {
         onLight = contrast(g, x + 1.0F, y + 4.0F, 0xFFFFFFFF) != 0xFFFFFFFF;
      }

      Matrix3x2f m = new Matrix3x2f(g.pose());
      float k = (float)Math.sqrt(m.m00 * m.m00 + m.m01 * m.m01);
      if (!(k > 0.0F)) {
         return false;
      }

      busy = true;
      try {
         g.pose().pushMatrix();
         g.pose().scale(1.0F / k, 1.0F / k);
         Lab.begin(g);
         g.pose().popMatrix();
         float cx = x;
         float cy = y + 4.0F;
         float size = SIZE * k;
         for (Run run : runs) {
            Run r = onLight && luma(run.color) >= 0.7F ? new Run(run.text, run.color & 0xFF000000 | Lab.d().knobOn & 0xFFFFFF, run.bold) : run;
            int weight = r.bold ? Lab.BOLD : Lab.MEDIUM;
            for (String part : segments(r.text)) {
               if (part.isEmpty()) {
                  continue;
               }

               if (supported(part.charAt(0))) {
                  if (shadow && !onLight) {
                     int sc = Lab.fade(0xFF000000, 0.55F * ((r.color >>> 24) / 255.0F));
                     Lab.text(weight, size, part, (cx + 0.6F) * k, (cy + 0.6F) * k, sc);
                  }

                  cx = Lab.text(weight, size, part, cx * k, cy * k, r.color) / k;
               } else {
                  g.drawString(font, part, Math.round(cx), y, r.color, shadow);
                  cx += font.width(part);
               }
            }
         }

         Lab.end();
      } finally {
         busy = false;
      }

      return true;
   }

   /** Splits the text into style runs; null when a run uses another font (icons...), which stays vanilla. */
   private static List<Run> runs(FormattedCharSequence seq, int color) {
      List<Run> out = new ArrayList<>();
      StringBuilder sb = new StringBuilder();
      Style[] cur = new Style[1];
      boolean[] other = new boolean[1];
      seq.accept((index, style, cp) -> {
         if (!style.getFont().equals(Style.EMPTY.getFont())) {
            other[0] = true;
            return false;
         }

         if (cur[0] != null && !same(cur[0], style)) {
            out.add(run(sb.toString(), cur[0], color));
            sb.setLength(0);
         }

         cur[0] = style;
         sb.appendCodePoint(cp);
         return true;
      });
      if (other[0]) {
         return null;
      }

      if (cur[0] != null && sb.length() > 0) {
         out.add(run(sb.toString(), cur[0], color));
      }

      return out;
   }

   private static boolean same(Style a, Style b) {
      return a.isBold() == b.isBold() && java.util.Objects.equals(a.getColor(), b.getColor());
   }

   private static Run run(String s, Style style, int color) {
      int c = color;
      if (style.getColor() != null) {
         c = color & 0xFF000000 | style.getColor().getValue() & 0xFFFFFF;
      }

      return new Run(s.replace("\u2026", "..."), colour(c), style.isBold());
   }

   /** The studio's text colours become the new look's. */
   private static int colour(int c) {
      Design d = Lab.d();
      int rgb = c & 0xFFFFFF;
      int a = c & 0xFF000000;
      if (rgb == (Theme.TEXT & 0xFFFFFF)) {
         return a | d.text & 0xFFFFFF;
      } else if (rgb == (Theme.TEXT_DIM & 0xFFFFFF)) {
         return a | d.muted & 0xFFFFFF;
      }

      return c;
   }

   /** Letters, digits and the usual punctuation are in the new fonts; arrows, shapes, emoji... are not. */
   static boolean supported(char c) {
      return c < 0x250 || c >= 0x2010 && c <= 0x2027 || c == 0x20AC || c >= 0x370 && c < 0x400;
   }

   /** Cuts the text where it switches between letters the new font has and symbols it does not have. */
   private static List<String> segments(String s) {
      List<String> out = new ArrayList<>();
      int start = 0;
      for (int i = 1; i <= s.length(); i++) {
         if (i == s.length() || supported(s.charAt(i)) != supported(s.charAt(start))) {
            out.add(s.substring(start, i));
            start = i;
         }
      }

      return out;
   }

   // ---- measuring ----

   private static float widthOf(Font font, String s, boolean bold) {
      float w = 0.0F;
      int weight = bold ? Lab.BOLD : Lab.MEDIUM;
      for (String part : segments(s.replace("\u2026", "..."))) {
         if (part.isEmpty()) {
            continue;
         }

         if (supported(part.charAt(0))) {
            w += Lab.width(weight, SIZE * hint, part) / hint;
         } else {
            busy = true;
            try {
               w += font.width(part);
            } finally {
               busy = false;
            }
         }
      }

      return w;
   }

   /** Font.width while studio text is on; -1 = not handled. */
   public static int width(Font font, String s) {
      if (!active() || font != Minecraft.getInstance().font || s == null) {
         return -1;
      }

      return (int)Math.ceil(widthOf(font, Nick.apply(s), false));
   }

   public static int width(Font font, FormattedCharSequence seq) {
      if (!active() || font != Minecraft.getInstance().font || seq == null) {
         return -1;
      }

      List<Run> runs = runs(Nick.apply(seq), -1);
      if (runs == null) {
         return -1;
      }

      float w = 0.0F;
      for (Run r : runs) {
         w += widthOf(font, r.text, r.bold);
      }

      return (int)Math.ceil(w);
   }

   public static int width(Font font, FormattedText text) {
      if (!active() || font != Minecraft.getInstance().font || text == null) {
         return -1;
      }

      float[] w = new float[1];
      boolean[] other = new boolean[1];
      Nick.apply(text).visit((style, s) -> {
         if (!style.getFont().equals(Style.EMPTY.getFont())) {
            other[0] = true;
            return java.util.Optional.of(Boolean.TRUE);
         }

         w[0] += widthOf(font, s, style.isBold());
         return java.util.Optional.empty();
      }, Style.EMPTY);
      return other[0] ? -1 : (int)Math.ceil(w[0]);
   }

   /** Font.plainSubstrByWidth while studio text is on; null = not handled. */
   public static String substr(Font font, String s, int max, boolean tail) {
      if (!active() || font != Minecraft.getInstance().font || s == null) {
         return null;
      }

      if (widthOf(font, s, false) <= max) {
         return s;
      }

      int n = s.length();
      int lo = 0;
      int hi = n;
      while (lo < hi) {
         int mid = (lo + hi + 1) / 2;
         String part = tail ? s.substring(n - mid) : s.substring(0, mid);
         if (widthOf(font, part, false) <= max) {
            lo = mid;
         } else {
            hi = mid - 1;
         }
      }

      return tail ? s.substring(n - lo) : s.substring(0, lo);
   }
}
