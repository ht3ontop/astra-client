package com.astra.gui;

import com.astra.MenuTheme;
import com.astra.compat.Gui;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

/**
 * Small pictures of what a menu setting does: a mini Astra menu in a theme / menu style / layout, the pause menu
 * backgrounds, the accent colours. Shown in a pop-up while the mouse is over a Design setting, with all choices side by
 * side and the one you have marked.
 */
final class ThemePreview {
   /** The colours and layout of one mini menu; round = the corner size (0 square .. 4 pill, like the buttons). */
   record Spec(int bg, int card, int line, int sub, int accent, int accent2, int text, boolean topBar, boolean list, int round) {
      /** What the menu looks like now. */
      static Spec now() {
         int[] sh = MenuTheme.shellColors(MenuTheme.shellStyle);
         MenuTheme.Palette p = MenuTheme.current();
         return new Spec(sh[0], sh[1], sh[3], sh[4], MenuTheme.accent(), p.accent2(), p.text(), MenuTheme.navLayout == 1, MenuTheme.layout == 1, MenuTheme.btnRound);
      }

      /** How a Design preset looks. */
      static Spec of(MenuTheme.Preset pr) {
         int[] sh = MenuTheme.shellColors(pr.shell());
         MenuTheme.Palette p = pr.palette();
         int acc = pr.accent() != -1 ? pr.accent() | 0xFF000000 : p.accent();
         return new Spec(sh[0], sh[1], sh[3], sh[4], acc, p.accent2(), p.text(), pr.nav() == 1, pr.layout() == 1, pr.btnRound());
      }

      Spec palette(MenuTheme.Palette p) {
         return new Spec(this.bg, this.card, this.line, this.sub, MenuTheme.customAccent != -1 ? MenuTheme.customAccent | 0xFF000000 : p.accent(), p.accent2(), p.text(), this.topBar, this.list, this.round);
      }

      Spec shell(int style) {
         int[] sh = MenuTheme.shellColors(style);
         return new Spec(sh[0], sh[1], sh[3], sh[4], this.accent, this.accent2, this.text, this.topBar, this.list, this.round);
      }

      Spec accent(int rgb) {
         return new Spec(this.bg, this.card, this.line, this.sub, rgb | 0xFF000000, this.accent2, this.text, this.topBar, this.list, this.round);
      }

      Spec nav(boolean top) {
         return new Spec(this.bg, this.card, this.line, this.sub, this.accent, this.accent2, this.text, top, this.list, this.round);
      }

      Spec list(boolean list) {
         return new Spec(this.bg, this.card, this.line, this.sub, this.accent, this.accent2, this.text, this.topBar, list, this.round);
      }

      /** Corner radius for a box this big. */
      int r(int w, int h, int max) {
         int r = switch (this.round) {
            case 0 -> 0;
            case 1 -> 1;
            case 2 -> 2;
            case 3 -> 4;
            default -> Math.min(w, h) / 2;
         };
         return Math.max(0, Math.min(Math.min(max, r), Math.min(w, h) / 2));
      }
   }

   /** One choice in a pop-up. */
   record Tile(String label, Consumer<int[]> draw) {
   }

   private ThemePreview() {
   }

   private static int alpha(int c, float a) {
      return Math.round((c >>> 24) * a) << 24 | c & 0xFFFFFF;
   }

   private static void box(GuiGraphics ctx, int x, int y, int w, int h, int r, int color) {
      if (w <= 0 || h <= 0) {
         return;
      }

      if (r <= 0) {
         ctx.fill(x, y, x + w, y + h, color);
      } else {
         MenuTheme.roundR(ctx, x, y, w, h, r, color);
      }
   }

   private static void edge(GuiGraphics ctx, int x, int y, int w, int h, int r, int color) {
      if (r <= 0) {
         ctx.fill(x, y, x + w, y + 1, color);
         ctx.fill(x, y + h - 1, x + w, y + h, color);
         ctx.fill(x, y + 1, x + 1, y + h - 1, color);
         ctx.fill(x + w - 1, y + 1, x + w, y + h - 1, color);
      } else {
         MenuTheme.outlineR(ctx, x, y, w, h, r, color);
      }
   }

   /** A little game world behind the menu (sky, sun, hills, grass), so see-through styles look see-through. */
   private static void world(GuiGraphics ctx, int x, int y, int w, int h) {
      int horizon = y + h * 3 / 5;
      ctx.fillGradient(x, y, x + w, horizon, 0xFF5E93D6, 0xFFB7D3EE);
      ctx.fill(x + w * 3 / 4, y + h / 6, x + w * 3 / 4 + Math.max(3, w / 16), y + h / 6 + Math.max(3, w / 16), 0xFFFFF4C2);
      for (int i = 0; i < w; i += 2) {
         int hill = (int)(Math.sin(i * 0.11) * h * 0.05 + Math.sin(i * 0.037) * h * 0.08);
         ctx.fill(x + i, horizon - 4 + hill, x + Math.min(w, i + 2), horizon, 0xFF4F8A3A);
      }

      ctx.fillGradient(x, horizon, x + w, y + h, 0xFF5FA244, 0xFF35651F);
      ctx.fill(x, y, x + w, y + h, 0x30000000);
   }

   /** A mini Astra menu in the box (x, y, w, h): header, pages, cards with switches, in the spec's colours and corners. */
   static void menu(GuiGraphics ctx, int x, int y, int w, int h, Spec s) {
      world(ctx, x, y, w, h);
      int m = Math.max(3, Math.min(w, h) / 14);
      int fx = x + m;
      int fy = y + m;
      int fw = w - m * 2;
      int fh = h - m * 2;
      int fr = s.r(fw, fh, 6);
      MenuTheme.shadow(ctx, fx, fy, fw, fh, Math.max(1, fr), 4, 60);
      box(ctx, fx, fy, fw, fh, fr, s.bg());
      edge(ctx, fx, fy, fw, fh, fr, s.line());
      int text = s.text() | 0xFF000000;
      int sub = s.sub() | 0xFF000000;
      // header: logo dot, title, search box
      int hh = Math.max(9, fh / 7);
      box(ctx, fx + 4, fy + hh / 2 - 2, 4, 4, 2, s.accent());
      ctx.fill(fx + 11, fy + hh / 2 - 1, fx + 11 + Math.max(10, fw / 6), fy + hh / 2 + 1, text);
      int sw = Math.max(16, fw / 4);
      box(ctx, fx + fw - sw - 4, fy + hh / 2 - 3, sw, 6, s.r(sw, 6, 3), alpha(s.card() | 0xFF000000, 0.55F));
      ctx.fill(fx + fw - sw - 1, fy + hh / 2 - 1, fx + fw - sw + 4, fy + hh / 2, sub);
      ctx.fill(fx + 3, fy + hh, fx + fw - 3, fy + hh + 1, s.line());
      int cx = fx + 4;
      int cy = fy + hh + 4;
      int cw = fw - 8;
      int ch = fh - hh - 8;
      int pages = 5;
      if (s.topBar()) {
         int tw = Math.max(8, (cw - 4) / pages);
         for (int i = 0; i < pages; i++) {
            int tx = cx + i * tw;
            if (i == 0) {
               box(ctx, tx, cy, tw - 3, 6, s.r(tw, 6, 3), alpha(s.accent(), 0.30F));
               ctx.fill(tx + 2, cy + 5, tx + tw - 5, cy + 6, s.accent());
            }

            ctx.fill(tx + 3, cy + 2, tx + tw - 6, cy + 3, i == 0 ? text : sub);
         }

         cy += 10;
         ch -= 10;
      } else {
         int rail = Math.max(16, fw / 5);
         int ih = Math.max(6, Math.min(9, (ch - 2) / pages));
         for (int i = 0; i < pages; i++) {
            int iy = cy + i * (ih + 1);
            if (i == 0) {
               box(ctx, cx, iy, rail, ih, s.r(rail, ih, 3), alpha(s.accent(), 0.28F));
               ctx.fill(cx, iy + 1, cx + 1, iy + ih - 1, s.accent());
            }

            box(ctx, cx + 3, iy + ih / 2 - 1, 2, 2, 1, i == 0 ? s.accent() : sub);
            ctx.fill(cx + 7, iy + ih / 2 - 1, cx + rail - 3 - i % 2 * 3, iy + ih / 2, i == 0 ? text : sub);
         }

         ctx.fill(cx + rail + 2, cy, cx + rail + 3, cy + ch, s.line());
         cx += rail + 6;
         cw -= rail + 6;
      }

      if (s.list()) {
         int rh = Math.max(7, Math.min(10, ch / 5));
         for (int i = 0; i * (rh + 2) + rh <= ch; i++) {
            int ry = cy + i * (rh + 2);
            box(ctx, cx, ry, cw, rh, s.r(cw, rh, 3), s.card());
            box(ctx, cx + 2, ry + rh / 2 - 2, 4, 4, s.r(4, 4, 2), i % 3 == 1 ? s.accent2() : s.accent());
            ctx.fill(cx + 9, ry + rh / 2 - 1, cx + 9 + Math.max(6, cw / 3 - i % 2 * 4), ry + rh / 2, text);
            toggle(ctx, cx + cw - 10, ry + rh / 2 - 2, i % 3 != 2, s);
         }
      } else {
         int cols = cw >= 90 ? 3 : 2;
         int gap = 3;
         int tw = (cw - gap * (cols - 1)) / cols;
         int th = Math.max(16, Math.min(24, tw * 2 / 3));
         for (int i = 0; ; i++) {
            int tx = cx + i % cols * (tw + gap);
            int ty = cy + i / cols * (th + gap);
            if (ty + th > cy + ch) {
               break;
            }

            int r = s.r(tw, th, 5);
            box(ctx, tx, ty, tw, th, r, s.card());
            if (i == 0) {
               edge(ctx, tx, ty, tw, th, r, alpha(s.accent(), 0.85F));
            }

            box(ctx, tx + 3, ty + 3, 5, 5, s.r(5, 5, 2), i % 3 == 1 ? s.accent2() : s.accent());
            ctx.fill(tx + 3, ty + th - 8, tx + Math.max(6, tw - 6 - i % 2 * 5), ty + th - 7, text);
            ctx.fill(tx + 3, ty + th - 5, tx + Math.max(5, tw / 2), ty + th - 4, sub);
            toggle(ctx, tx + tw - 11, ty + 3, i % 4 != 3, s);
         }
      }
   }

   /** A tiny on/off switch. */
   private static void toggle(GuiGraphics ctx, int x, int y, boolean on, Spec s) {
      box(ctx, x, y, 8, 4, s.round == 0 ? 0 : 2, on ? s.accent() : alpha(s.sub() | 0xFF000000, 0.45F));
      int k = on ? x + 5 : x + 1;
      box(ctx, k, y + 1, 2, 2, s.round == 0 ? 0 : 1, 0xFFFFFFFF);
   }

   /** What is behind the pause menu: 0 see-through, 1 stars, 2 vanilla blur. */
   static void pause(GuiGraphics ctx, int x, int y, int w, int h, int style) {
      switch (style) {
         case 1 -> {
            ctx.fillGradient(x, y, x + w, y + h, 0xFF070A1C, 0xFF111836);
            for (int i = 0; i < 16; i++) {
               int sx = x + 3 + i * 37 % (w - 6);
               int sy = y + 2 + i * 53 % (h - 6);
               ctx.fill(sx, sy, sx + 1, sy + 1, i % 4 == 0 ? 0xFFFFFFFF : 0xFFAAB4E6);
            }
         }
         case 2 -> {
            ctx.fillGradient(x, y, x + w, y + h, 0xFF55606E, 0xFF3A4350);
            ctx.fill(x, y, x + w, y + h, 0x40808890);
         }
         default -> {
            ctx.fillGradient(x, y, x + w, y + h / 2, 0xFF7FB3E8, 0xFFB5D6F2);
            ctx.fillGradient(x, y + h / 2, x + w, y + h, 0xFF5FA244, 0xFF3F7A2E);
            ctx.fill(x, y, x + w, y + h, 0x45000000);
         }
      }

      // the pause menu buttons on top
      for (int i = 0; i < 3; i++) {
         int by = y + h / 2 - 11 + i * 8;
         MenuShell.rnd(ctx, x + w / 2 - 14, by, 28, 6, 0xB0202028);
      }

      MenuShell.line(ctx, x, y, w, h, 0x50FFFFFF);
   }

   /** The pop-up: a title and the choices in rows, the current one marked. */
   static void popup(GuiGraphics ctx, Font font, int mx, int my, int sw, int sh, String title, List<Tile> tiles, int current, int tw, int th) {
      int perRow = Math.max(1, Math.min(tiles.size(), Math.min(5, (sw - 40) / (tw + 8))));
      int rows = (tiles.size() + perRow - 1) / perRow;
      int pw = perRow * (tw + 8) + 8;
      int ph = 18 + rows * (th + 18) + 4;
      int px = Math.max(4, Math.min(sw - pw - 4, mx - pw / 2));
      int py = my - ph - 10;
      if (py < 4) {
         py = Math.min(sh - ph - 4, my + 18);
      }

      Gui.push(ctx);
      Gui.translate(ctx, 0.0F, 0.0F);
      MenuShell.rnd(ctx, px - 1, py - 1, pw + 2, ph + 2, 0xFF000000);
      MenuShell.rnd(ctx, px, py, pw, ph, 0xFF14141A);
      MenuShell.line(ctx, px, py, pw, ph, 0x60FFFFFF);
      ctx.drawString(font, title, px + 8, py + 6, 0xFFFFFFFF, false);
      for (int i = 0; i < tiles.size(); i++) {
         int tx = px + 8 + i % perRow * (tw + 8);
         int ty = py + 18 + i / perRow * (th + 18);
         tiles.get(i).draw().accept(new int[]{tx, ty, tw, th});
         if (i == current) {
            MenuShell.line(ctx, tx - 2, ty - 2, tw + 4, th + 4, MenuTheme.accent() | 0xFF000000);
         }

         String label = font.plainSubstrByWidth(tiles.get(i).label(), tw + 6);
         ctx.drawString(font, label, tx + (tw - font.width(label)) / 2, ty + th + 4, i == current ? 0xFFFFFFFF : 0xFFA8A8B4, false);
      }

      Gui.pop(ctx);
   }
}
