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
      this.init();
   }

   /** Called on every (re)build of the menu: add text fields here. */
   protected void init() {
   }

   final void render(GuiGraphics ctx, int mx, int my) {
      this.hits.clear();
      this.draw(ctx, mx, my);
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
      this.hits.add(new Hit(x, y, w, h, action));
   }

   protected static boolean over(int mx, int my, int x, int y, int w, int h) {
      return mx >= x && mx < x + w && my >= y && my < y + h;
   }

   /** A themed button; null action = greyed out. */
   protected void button(GuiGraphics ctx, int x, int y, int w, int h, String label, int mx, int my, boolean primary, Runnable action) {
      boolean on = action != null;
      boolean hover = on && over(mx, my, x, y, w, h);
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

   protected void text(GuiGraphics ctx, String s, int x, int y, int color) {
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

      return this.screen.addPanelWidget(f);
   }
}
