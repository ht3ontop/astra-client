package com.astra.gui;

import com.astra.MenuTheme;
import com.astra.compat.Gui;
import com.astra.compat.AstraBaseScreen;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;

/**
 * A page of the astra menu that draws and handles itself (Sounds, Photo, Friends). Buttons are drawn
 * and registered in the same pass ("immediate mode"), so a click hits exactly what was drawn last.
 */
abstract class PanelBase {
   protected final AstraScreen screen;
   protected final Font font;
   protected int x;
   protected int y;
   protected int w;
   protected int bottom;
   private final List<Hit> hits = new ArrayList<>();
   /** Where the click that runs a button's action happened. */
   protected double clickX;
   protected double clickY;

   private record Hit(int x, int y, int w, int h, Runnable action) {
   }

   PanelBase(AstraScreen screen, Font font) {
      this.screen = screen;
      this.font = font;
   }

   final void layout(int x, int y, int w, int bottom) {
      this.x = x;
      this.y = y;
      this.w = w;
      this.bottom = bottom;
      this.labFields.clear();
      this.init();
   }

   /** Called on every (re)build of the menu: add text fields here. */
   protected void init() {
   }

   final void render(GuiGraphics ctx, int mx, int my) {
      this.hits.clear();
      this.hitTop = Integer.MIN_VALUE;
      this.hitBottom = Integer.MAX_VALUE;
      if (com.astra.gui.lab.Lab.on() && !this.labFields.isEmpty()) {
         // Glass / Graphite: the rounded boxes behind the text fields (the fields themselves draw without a frame)
         boolean was = com.astra.gui.lab.Lab.drawing();
         if (!was) {
            com.astra.gui.lab.Lab.begin(ctx);
         }

         for (EditBox f : this.labFields) {
            if (f.visible) {
               LabUi.field(f.getX() - 5.0F, f.getY() - 5.0F, f.getWidth() + 8.0F, 18.0F, f.isFocused());
               if (f.getValue().isEmpty() && !f.isFocused()) {
                  String hint = com.astra.gui.lab.Lab.fit(com.astra.gui.lab.Lab.MEDIUM, 7.5F, f.getMessage().getString(), f.getWidth() - 2.0F);
                  com.astra.gui.lab.Lab.text(com.astra.gui.lab.Lab.MEDIUM, 7.5F, hint, f.getX(), f.getY() + 3.5F, com.astra.gui.lab.Lab.fade(com.astra.gui.lab.Lab.d().muted, 0.75F));
               }
            }
         }

         if (!was) {
            com.astra.gui.lab.Lab.end();
         }
      }

      this.draw(ctx, mx, my);
   }

   /** Text fields made with {@link #field} while the new look is on: their rounded boxes are drawn first. */
   private final List<EditBox> labFields = new ArrayList<>();

   /** Lab look: the old theme fills become the new card colours (others, like accents, stay as they are). */
   static int labFill(int fill) {
      com.astra.gui.lab.Design d = com.astra.gui.lab.Lab.d();
      if (fill == MenuTheme.card()) {
         return d.card;
      } else if (fill == MenuTheme.cardHover()) {
         return d.cardHover;
      } else if (fill == MenuTheme.panel()) {
         return d.panel;
      }

      return fill;
   }

   /** A rounded box: the old look as before, the new look as a smooth rounded shape in the new colours. */
   protected static void roundBox(GuiGraphics ctx, int x, int y, int w, int h, int fill) {
      if (!com.astra.gui.lab.Lab.on() || w <= 0 || h <= 0) {
         AstraScreen.round(ctx, x, y, w, h, fill);
         return;
      }

      boolean was = com.astra.gui.lab.Lab.drawing();
      if (!was) {
         com.astra.gui.lab.Lab.begin(ctx);
      }

      float r = Math.min(Math.min(w, h) / 2.0F, Math.min(com.astra.gui.lab.Lab.d().rowRadius, 9.0F));
      com.astra.gui.lab.Lab.rect(x, y, w, h, r, labFill(fill));
      if (!was) {
         com.astra.gui.lab.Lab.end();
      }
   }

   /** A rounded outline, like {@link #roundBox}. */
   protected static void outlineBox(GuiGraphics ctx, int x, int y, int w, int h, int color) {
      if (!com.astra.gui.lab.Lab.on() || w <= 0 || h <= 0) {
         AstraScreen.outline(ctx, x, y, w, h, color);
         return;
      }

      boolean was = com.astra.gui.lab.Lab.drawing();
      if (!was) {
         com.astra.gui.lab.Lab.begin(ctx);
      }

      com.astra.gui.lab.Design d = com.astra.gui.lab.Lab.d();
      int c = color == MenuTheme.cardHover() || color == MenuTheme.card() || color == MenuTheme.edge() ? d.cardLine : color;
      float r = Math.min(Math.min(w, h) / 2.0F, Math.min(d.rowRadius, 9.0F));
      com.astra.gui.lab.Lab.border(x, y, w, h, r, 1.0F, c, c);
      if (!was) {
         com.astra.gui.lab.Lab.end();
      }
   }

   /** Lab look: drops a leading symbol the new fonts do not have ("✖ ", "▶ "...) and uses plain dots. */
   static String labText(String s) {
      String t = s.replace("\u2026", "...").replace("\u00d7", "x");
      if (t.length() > 1) {
         // symbols the new fonts do not have (arrows, shapes, emoji) inside a text
         t = t.replaceAll("[\u2190-\u2bff]|[\ud800-\udfff]", "").replaceAll(" {2,}\u00b7 {2,}", "  -  ").replaceAll("\u00b7\\s*$", "").replaceAll("  +", "  ").strip();
         if (t.isEmpty()) {
            t = s;
         }
      }

      int i = 0;
      while (i < t.length() && t.charAt(i) > 0x2000 && t.charAt(i) != '\u20ac') {
         i++;
      }

      return i > 0 && i < t.length() ? t.substring(i).stripLeading() : t;
   }

   /** Lab look: a button whose label is only a symbol gets the matching icon (null = draw the label). */
   static com.astra.gui.lab.Icon labGlyph(String l) {
      return switch (l) {
         case "\u2715", "\u2716", "\u00d7", "x", "X" -> com.astra.gui.lab.Icon.CLOSE;
         case "\ud83d\uddd1" -> com.astra.gui.lab.Icon.CLOSE;
         case "\u25b6", "\u25ba", ">", "\u2192", "\u203a", "\u00bb" -> com.astra.gui.lab.Icon.NEXT;
         case "\u25c0", "\u25c4", "<", "\u2190", "\u2039", "\u00ab" -> com.astra.gui.lab.Icon.BACK;
         case "\u27f3", "\u21ba", "\u21bb", "\u27f2" -> com.astra.gui.lab.Icon.REFRESH;
         case "\u2714", "\u2713" -> com.astra.gui.lab.Icon.CHECK;
         case "\u2605", "\u2606" -> com.astra.gui.lab.Icon.STAR;
         case "\u2665", "\u2661", "\u2764" -> com.astra.gui.lab.Icon.HEART;
         case "\ud83d\udd12" -> com.astra.gui.lab.Icon.LOCK;
         case "\u270e", "\u270f" -> com.astra.gui.lab.Icon.WRENCH;
         case "\u2699" -> com.astra.gui.lab.Icon.SLIDERS;
         case "\u25bc", "\u25be", "\u2304" -> com.astra.gui.lab.Icon.CHEVRON;
         case "\u2630", "\u2261" -> com.astra.gui.lab.Icon.LAYERS;
         default -> null;
      };
   }

   /** Lab look: the old theme text colours become the new ones. */
   static int labColour(int color) {
      com.astra.gui.lab.Design d = com.astra.gui.lab.Lab.d();
      if (color == MenuTheme.text() || color == -1 || color == 0xFFFFFFFF) {
         return color == MenuTheme.text() ? d.text : color;
      }

      return color == MenuTheme.subtext() ? d.muted : color;
   }

   protected abstract void draw(GuiGraphics ctx, int mx, int my);

   boolean click(double mx, double my) {
      for (int i = this.hits.size() - 1; i >= 0; i--) {
         Hit h = this.hits.get(i);
         if (mx >= h.x && mx < h.x + h.w && my >= h.y && my < h.y + h.h) {
            this.clickX = mx;
            this.clickY = my;
            Gui.clickSound();
            h.action.run();
            return true;
         }
      }

      return false;
   }

   boolean scroll(double mx, double my, double amount) {
      return false;
   }

   boolean key(AstraBaseScreen.Key key) {
      return false;
   }

   boolean drag(double mx, double my) {
      return false;
   }

   void release() {
   }

   boolean files(List<Path> paths) {
      return false;
   }

   void closed() {
   }

   protected void hit(int x, int y, int w, int h, Runnable action) {
      if (this.hitTop != Integer.MIN_VALUE || this.hitBottom != Integer.MAX_VALUE) {
         // Inside a smooth-scrolling list: only the part of a row that can be seen can be clicked.
         int top = Math.max(y, this.hitTop);
         int end = Math.min(y + h, this.hitBottom);
         if (end <= top) {
            return;
         }

         y = top;
         h = end - top;
      }

      this.hits.add(new Hit(x, y, w, h, action));
   }

   private int hitTop = Integer.MIN_VALUE;
   private int hitBottom = Integer.MAX_VALUE;

   /**
    * Smooth scrolling for a list that scrolls in whole rows: starts cutting drawing and clicks to
    * {@code top..bottom} and returns the drawn scroll in pixels (row {@code i} sits at
    * {@code top + i * rowH - drawn}). Close with {@link #endList}.
    */
   protected int beginList(GuiGraphics ctx, Glide glide, int scrollRows, int rowH, int top, int bottom) {
      return this.beginListPx(ctx, glide, scrollRows * rowH, top, bottom);
   }

   /** Like {@link #beginList} for a list that scrolls in pixels. */
   protected int beginListPx(GuiGraphics ctx, Glide glide, int scrollPx, int top, int bottom) {
      int drawn = glide.follow(scrollPx);
      ctx.enableScissor(this.x - 4, top, this.x + this.w + 4, bottom);
      this.hitTop = top;
      this.hitBottom = bottom;
      return drawn;
   }

   /** Whether the mouse is inside the open list's visible part (always true outside a list). */
   protected boolean inList(int my) {
      return my >= this.hitTop && my < this.hitBottom;
   }

   protected void endList(GuiGraphics ctx) {
      ctx.disableScissor();
      this.hitTop = Integer.MIN_VALUE;
      this.hitBottom = Integer.MAX_VALUE;
   }

   protected static boolean over(int mx, int my, int x, int y, int w, int h) {
      return mx >= x && mx < x + w && my >= y && my < y + h;
   }

   /** A themed button; null action = greyed out. */
   protected void button(GuiGraphics ctx, int x, int y, int w, int h, String label, int mx, int my, boolean primary, Runnable action) {
      boolean on = action != null;
      boolean hover = on && over(mx, my, x, y, w, h);
      if (com.astra.gui.lab.Lab.on()) {
         boolean was = com.astra.gui.lab.Lab.drawing();
         if (!was) {
            com.astra.gui.lab.Lab.begin(ctx);
         }

         if (!on) {
            com.astra.gui.lab.Lab.alpha(0.45F);
         }

         com.astra.gui.lab.Icon glyph = labGlyph(label.strip());
         if (glyph != null) {
            float hv = LabUi.hover("panel:" + x + ":" + y, hover);
            com.astra.gui.lab.Design d = com.astra.gui.lab.Lab.d();
            float r = Math.min(Math.min(w, h) / 2.0F, d.rowRadius);
            com.astra.gui.lab.Lab.rect(x, y, w, h, r, primary && on ? d.accent : com.astra.gui.lab.Lab.mix(d.control, d.cardHover, hv));
            com.astra.gui.lab.Lab.border(x, y, w, h, r, 1.0F, d.controlLine, d.controlLine);
            com.astra.gui.lab.Lab.icon(glyph, x + w / 2.0F, y + h / 2.0F, Math.min(h, w) * 0.45F, d.iconStroke, primary && on ? 0xFF0E1116 : d.text);
            if (!on) {
               com.astra.gui.lab.Lab.alpha(1.0F);
            }

            if (!was) {
               com.astra.gui.lab.Lab.end();
            }

            if (on) {
               this.hit(x, y, w, h, action);
            }

            return;
         }

         String t = labText(label);
         String strip = label.strip();
         if (!strip.isEmpty() && strip.length() <= 2 && strip.charAt(0) > 0x2000) {
            // a lone symbol without an icon: the new button, the symbol in the game's font on top
            LabUi.button("panel:" + x + ":" + y, "", null, x, y, w, h, on ? mx : -1, on ? my : -1, primary && on);
            if (!on) {
               com.astra.gui.lab.Lab.alpha(1.0F);
            }

            com.astra.gui.lab.Lab.end();
            ctx.drawString(this.font, strip, x + (w - this.font.width(strip)) / 2, y + (h - 8) / 2, on ? 0xFFFFFFFF : 0xFF808080, false);
            if (was) {
               com.astra.gui.lab.Lab.begin(ctx);
            }

            if (on) {
               this.hit(x, y, w, h, action);
            }

            return;
         }

         float size = Math.min(8.0F, h * 0.45F);
         t = com.astra.gui.lab.Lab.fit(com.astra.gui.lab.Lab.SEMIBOLD, size, t, w - 6.0F);
         LabUi.button("panel:" + x + ":" + y, t, null, x, y, w, h, on ? mx : -1, on ? my : -1, primary && on);
         if (!on) {
            com.astra.gui.lab.Lab.alpha(1.0F);
         }

         if (!was) {
            com.astra.gui.lab.Lab.end();
         }

         if (on) {
            this.hit(x, y, w, h, action);
         }

         return;
      }

      // The menu's own button: a flat filled pill, no outline.
      int fill = !on ? 0x30000000 : primary ? AstraScreen.withAlpha(hover ? MenuTheme.accentHover() : MenuTheme.accent(), hover ? 235 : 190) : hover ? 0x34FFFFFF : 0x1CFFFFFF;
      AstraScreen.round(ctx, x, y, w, h, fill);
      String text = this.fit(label, w - 6);
      int color = !on ? 0xFF808080 : primary ? 0xFFFFFFFF : MenuTheme.text();
      ctx.drawString(this.font, text, x + (w - this.font.width(text)) / 2, y + (h - 8) / 2, color, false);
      if (on) {
         this.hit(x, y, w, h, action);
      }
   }

   protected int buttonWidth(String label) {
      return this.font.width(label) + 12;
   }

   /**
    * Centred text: the old look draws at {@code legacyX} (as before), the new look centres on {@code cx} with
    * the new font's own width.
    */
   protected void textCentered(GuiGraphics ctx, String s, int legacyX, float cx, int y, int color) {
      if (!com.astra.gui.lab.Lab.on()) {
         ctx.drawString(this.font, s, legacyX, y, color, false);
         return;
      }

      String t = labText(s);
      this.text(ctx, t, Math.round(cx - com.astra.gui.lab.Lab.width(com.astra.gui.lab.Lab.MEDIUM, 7.5F, t) / 2.0F), y, color);
   }

   /** The name bar under an effect preview: the old dark strip in the pixel font, or a soft new-font caption. */
   protected void previewCaption(GuiGraphics ctx, String label, int x0, int x1, int y1) {
      if (!com.astra.gui.lab.Lab.on()) {
         ctx.fill(x0, y1 - 12, x1, y1, 0xA0000000);
         ctx.drawString(this.font, this.fit(label, x1 - x0 - 8), x0 + 4, y1 - 10, 0xFFE6E6F0, false);
         return;
      }

      boolean was = com.astra.gui.lab.Lab.drawing();
      if (!was) {
         com.astra.gui.lab.Lab.begin(ctx);
      }

      com.astra.gui.lab.Design d = com.astra.gui.lab.Lab.d();
      String t = com.astra.gui.lab.Lab.fit(com.astra.gui.lab.Lab.MEDIUM, 7.5F, labText(label), x1 - x0 - 20);
      float w = com.astra.gui.lab.Lab.width(com.astra.gui.lab.Lab.MEDIUM, 7.5F, t) + 12.0F;
      com.astra.gui.lab.Lab.rect(x0 + 4, y1 - 17, w, 13.0F, 6.5F, 0xB0101216);
      com.astra.gui.lab.Lab.text(com.astra.gui.lab.Lab.MEDIUM, 7.5F, t, x0 + 10, y1 - 10.5F, d.text);
      if (!was) {
         com.astra.gui.lab.Lab.end();
      }
   }

   /** Bold text (the old look: the pixel font in bold, as before). */
   protected void bold(GuiGraphics ctx, String s, int x, int y, int color) {
      this.boldCentered(ctx, s, x, Float.NaN, y, color);
   }

   /** Bold text; the new look centres it on {@code cx} when that is a number. */
   protected void boldCentered(GuiGraphics ctx, String s, int legacyX, float cx, int y, int color) {
      if (!com.astra.gui.lab.Lab.on()) {
         ctx.drawString(this.font, net.minecraft.network.chat.Component.literal(s).withStyle(net.minecraft.ChatFormatting.BOLD), legacyX, y, color, false);
         return;
      }

      boolean was = com.astra.gui.lab.Lab.drawing();
      if (!was) {
         com.astra.gui.lab.Lab.begin(ctx);
      }

      String t = labText(s);
      float x = Float.isNaN(cx) ? legacyX : cx - com.astra.gui.lab.Lab.width(com.astra.gui.lab.Lab.BOLD, 8.0F, t) / 2.0F;
      com.astra.gui.lab.Lab.text(com.astra.gui.lab.Lab.BOLD, 8.0F, t, x, y + 4.0F, labColour(color));
      if (!was) {
         com.astra.gui.lab.Lab.end();
      }
   }

   protected void text(GuiGraphics ctx, String s, int x, int y, int color) {
      if (com.astra.gui.lab.Lab.on()) {
         boolean was = com.astra.gui.lab.Lab.drawing();
         if (!was) {
            com.astra.gui.lab.Lab.begin(ctx);
         }

         com.astra.gui.lab.Lab.text(com.astra.gui.lab.Lab.MEDIUM, 7.5F, labText(s), x, y + 4.0F, labColour(color));
         if (!was) {
            com.astra.gui.lab.Lab.end();
         }

         return;
      }

      ctx.drawString(this.font, s, x, y, color, false);
   }

   /** Cuts text to fit a width, with "…" at the end when it had to. */
   protected String fit(String s, int width) {
      if (this.font.width(s) <= width) {
         return s;
      }

      String dots = "…";
      int end = s.length();
      while (end > 0 && this.font.width(s.substring(0, end) + dots) > width) {
         end--;
      }

      return s.substring(0, end) + dots;
   }

   /** Splits text into lines that fit a width. */
   protected List<String> wrap(String s, int width) {
      List<String> lines = new ArrayList<>();
      StringBuilder line = new StringBuilder();
      for (String word : s.split(" ")) {
         String next = line.length() == 0 ? word : line + " " + word;
         if (this.font.width(next) <= width) {
            line.setLength(0);
            line.append(next);
         } else {
            if (line.length() > 0) {
               lines.add(line.toString());
            }

            String rest = word;
            while (this.font.width(rest) > width && rest.length() > 1) {
               int cut = rest.length();
               while (cut > 1 && this.font.width(rest.substring(0, cut)) > width) {
                  cut--;
               }

               lines.add(rest.substring(0, cut));
               rest = rest.substring(cut);
            }

            line.setLength(0);
            line.append(rest);
         }
      }

      if (line.length() > 0) {
         lines.add(line.toString());
      }

      return lines;
   }

   /** A vanilla text field that lives as long as this layout; keeps what was typed across rebuilds. */
   protected EditBox field(int x, int y, int w, String hint, String keep, int max) {
      EditBox f = new EditBox(this.font, x, y, w, 16, net.minecraft.network.chat.Component.literal(hint));
      f.setMaxLength(max);
      f.setHint(net.minecraft.network.chat.Component.literal(hint).withStyle(net.minecraft.ChatFormatting.DARK_GRAY));
      if (keep != null) {
         f.setValue(keep);
      }

      if (com.astra.gui.lab.Lab.on() && (x != 0 || y != 0)) {
         // the rounded box is drawn by render(); the text sits inside it (a field made at 0, 0 is placed by its
         // panel every frame and keeps the old frame)
         f.setBordered(false);
         LabFields.mark(f);
         f.setHint(net.minecraft.network.chat.Component.empty());
         f.setX(x + 5);
         f.setY(y + 4);
         f.setWidth(w - 8);
         this.labFields.add(f);
      }

      return this.screen.addPanelWidget(f);
   }
}
