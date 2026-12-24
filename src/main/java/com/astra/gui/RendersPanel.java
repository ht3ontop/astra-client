package com.astra.gui;

import com.astra.Effects;
import com.astra.Looks;
import com.astra.MenuTheme;
import com.astra.Trails;
import java.util.Locale;
import java.util.function.BooleanSupplier;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleSupplier;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

/**
 * Renders: three tabs (Players, Hands, More). Players and Hands show a grid of animated style tiles (the
 * hovered one is named under the grid), colour swatches and the sliders that matter for the chosen style;
 * Players also has the live preview window. More holds every extra setting, grouped under headings.
 */
final class RendersPanel extends PanelBase {
   private static final String[] TABS = {"Players", "Hands", "More"};
   private static final int[] HAND_TO_PLAYER = Looks.HAND_TO_PLAYER;
   private static int tab;
   private static final int[] SCROLL = new int[3];

   private ColourPopup popup;
   private Slider drag;
   private int flowY;
   private int flowTop;
   private int flowX;
   private int flowW;

   private record Slider(int x, int w, double min, double max, double snap, DoubleConsumer set) {
   }

   RendersPanel(AstraScreen screen, Font font) {
      super(screen, font);
   }

   // --- small drawing helpers ---------------------------------------------------------------------

   private static int card() {
      return AstraScreen.withAlpha(0x000000, 90);
   }

   private static int mix(int a, int b, float f) {
      int r = (int)((a >> 16 & 255) + ((b >> 16 & 255) - (a >> 16 & 255)) * f);
      int g = (int)((a >> 8 & 255) + ((b >> 8 & 255) - (a >> 8 & 255)) * f);
      int bl = (int)((a & 255) + ((b & 255) - (a & 255)) * f);
      return r << 16 | g << 8 | bl;
   }

   private void act(Runnable r) {
      r.run();
      Effects.save();
   }

   private void toggle(GuiGraphics ctx, int x, int y, boolean on, Runnable flip) {
      AstraScreen.round(ctx, x, y, 22, 11, on ? AstraScreen.withAlpha(MenuTheme.accent(), 230) : 0x40FFFFFF);
      AstraScreen.round(ctx, on ? x + 12 : x + 1, y + 1, 9, 9, on ? 0xFFFFFFFF : 0xFFB0B4C0);
      this.hit(x - 2, y - 2, 26, 15, () -> this.act(flip));
   }

   private void sliderBar(GuiGraphics ctx, int x, int cy, int w, double min, double max, double snap, double value, DoubleConsumer set) {
      AstraScreen.round(ctx, x, cy - 2, w, 4, 0x40FFFFFF);
      float f = (float)Math.max(0.0, Math.min(1.0, (value - min) / (max - min)));
      AstraScreen.round(ctx, x, cy - 2, Math.max(4, Math.round(w * f)), 4, AstraScreen.withAlpha(MenuTheme.accent(), 230));
      AstraScreen.round(ctx, x + Math.round(w * f) - 4, cy - 4, 8, 8, 0xFFFFFFFF);
      Slider s = new Slider(x, w, min, max, snap, set);
      this.hit(x - 4, cy - 7, w + 8, 14, () -> {
         this.drag = s;
         this.applySlider(s, this.clickX);
      });
   }

   private void applySlider(Slider s, double mx) {
      double f = Math.max(0.0, Math.min(1.0, (mx - s.x) / s.w));
      double v = s.min + (s.max - s.min) * f;
      if (s.snap > 0) {
         v = Math.round(v / s.snap) * s.snap;
      }

      s.set.accept(Math.max(s.min, Math.min(s.max, v)));
   }

   @Override
   boolean drag(double mx, double my) {
      if (this.turning) {
         com.astra.EffectPreview.turn((float)(mx - this.lastX) * 2.5F);
         this.lastX = mx;
         return true;
      }

      if (this.popup != null && this.popup.dragging()) {
         this.popup.move(mx, my);
         return true;
      }

      if (this.drag != null) {
         this.applySlider(this.drag, mx);
         return true;
      }

      return false;
   }

   @Override
   void release() {
      this.turning = false;
      if (this.popup != null) {
         this.popup.release();
      }

      if (this.drag != null) {
         this.drag = null;
         Effects.save();
      }
   }

   private boolean clickInner(double mx, double my) {
      if (this.popup != null) {
         if (this.popup.click(mx, my)) {
            return true;
         }

         this.popup = null;
      }

      boolean r = super.click(mx, my);
      if (r) {
         Effects.save();
      }

      return r;
   }

   @Override
   boolean scroll(double mx, double my, double amount) {
      SCROLL[tab] = Math.max(0, SCROLL[tab] - (int)Math.signum(amount) * 20);
      return true;
   }

   // --- master switches ---------------------------------------------------------------------------

   private static boolean tabOn(int t) {
      return switch (t) {
         case 0 -> Effects.glowPlayers;
         case 1 -> Effects.handChams;
         default -> true;
      };
   }

   private static void flipTab(int t) {
      if (t == 0) {
         Effects.glowPlayers = !Effects.glowPlayers;
      } else if (t == 1) {
         Effects.handChams = !Effects.handChams;
      }
   }

   private static void resetAll() {
      Effects.glowPlayers = false;
      Effects.glowColor = 0xFF5AB4;
      Effects.glowColor2 = 0xFF5AB4;
      Effects.glowStyle = Looks.AURA;
      Effects.glowFill = 30;
      Effects.glowThickness = 3;
      Effects.glowSpeed = 4;
      Effects.glowOutline = true;
      Effects.glowSeeThrough = false;
      Effects.glowSelf = false;
      Effects.glowDistance = 0;
      Effects.glowSkipTeam = false;
      Effects.glowHealth = false;
      Effects.glowIntensity = 100;
      Effects.handChams = false;
      Effects.handChamsColor = 0x9D7BFF;
      Effects.handColor2 = 0x55D6FF;
      Effects.handStyle = 0;
      Effects.handChamsOpacity = 45;
      Effects.handThickness = 3;
      Effects.handSpeed = 4;
      Effects.handIntensity = 100;
   }

   // --- drawing -----------------------------------------------------------------------------------

   @Override
   protected void draw(GuiGraphics ctx, int mx, int my) {
      this.lastMouseX = mx;
      this.lastMouseY = my;
      this.previewRect = null;
      boolean wide = this.w >= 230;
      int tw = Math.max(34, Math.min(56, (this.w - 30 - (wide ? this.buttonWidth("Reset") : 0) - 12) / TABS.length));
      AstraScreen.round(ctx, this.x, this.y, tw * TABS.length + 4, 18, card());
      for (int i = 0; i < TABS.length; i++) {
         int tx = this.x + 2 + i * tw;
         boolean sel = tab == i;
         boolean hov = over(mx, my, tx, this.y + 2, tw, 14);
         if (sel) {
            AstraScreen.round(ctx, tx, this.y + 2, tw, 14, AstraScreen.withAlpha(MenuTheme.accent(), 70));
         }

         String label = this.fit(TABS[i], tw - 12);
         int shift = i < 2 ? 6 : 0;
         int lx = tx + (tw - this.font.width(label) - shift) / 2 + shift;
         if (i < 2) {
            AstraScreen.round(ctx, lx - 7, this.y + 7, 4, 4, tabOn(i) ? MenuTheme.accent() : 0x50FFFFFF);
         }

         this.text(ctx, label, lx, this.y + 5, sel || hov ? MenuTheme.text() : MenuTheme.subtext());
         int idx = i;
         this.hit(tx, this.y + 2, tw, 14, () -> {
            tab = idx;
            this.popup = null;
         });
      }

      int right = this.x + this.w;
      if (tab < 2) {
         this.toggle(ctx, right - 22, this.y + 3, tabOn(tab), () -> flipTab(tab));
         right -= 30;
      }

      if (wide) {
         int rw = this.buttonWidth("Reset");
         this.button(ctx, right - rw, this.y, rw, 18, "Reset", mx, my, false, () -> this.act(RendersPanel::resetAll));
      }

      int top = this.y + 24;
      // The live preview: on the right of a wide page, under the rows in a narrow one.
      this.flowX = this.x;
      this.flowW = this.w;
      int bottom = this.bottom - 12;
      boolean world = Minecraft.getInstance().level != null;
      if (tab == 0 && world) {
         if (this.w > 330) {
            int pw = Math.min(150, this.w * 2 / 5);
            this.preview(ctx, this.x + this.w - pw, top, this.x + this.w, bottom);
            this.flowW = this.w - pw - 10;
         } else {
            int ph = Math.max(64, Math.min(120, (bottom - top) * 2 / 5));
            this.preview(ctx, this.x, bottom - ph, this.x + this.w, bottom);
            bottom -= ph + 6;
         }
      }

      this.flowTop = top;
      this.flow(ctx, mx, my, top, bottom);
      this.text(ctx, "Only you see these looks", this.x, this.bottom - 8, MenuTheme.subtext());
      if (this.popup != null) {
         this.popup.render(ctx, this.font, System.currentTimeMillis() / 1000.0);
      }
   }

   private int[] previewRect;
   private double lastMouseX;
   private double lastMouseY;
   private boolean turning;
   private double lastX;

   /** A small switch chip drawn on the preview. */
   private int chip(GuiGraphics ctx, int x, int y, String label, boolean on, int mx, int my, Runnable flip) {
      int w = this.font.width(label) + 14;
      boolean hov = over(mx, my, x, y, w, 12);
      AstraScreen.round(ctx, x, y, w, 12, on ? AstraScreen.withAlpha(MenuTheme.accent(), hov ? 230 : 190) : hov ? 0xB0303040 : 0xA0000000);
      AstraScreen.round(ctx, x + 4, y + 4, 4, 4, on ? 0xFFFFFFFF : 0x60FFFFFF);
      this.text(ctx, label, x + 11, y + 2, on ? 0xFFFFFFFF : 0xFFB8BCC8);
      this.hit(x, y, w, 12, flip);
      return w + 3;
   }

   @Override
   boolean click(double mx, double my) {
      boolean handled = this.clickInner(mx, my);
      int[] r = this.previewRect;
      if (!handled && r != null && tab == 0 && !EffectPreview_spin() && mx >= r[0] && mx < r[2] && my >= r[1] && my < r[3] - 12) {
         this.turning = true;
         this.lastX = mx;
         return true;
      }

      return handled;
   }

   private static boolean EffectPreview_spin() {
      return com.astra.EffectPreview.renderSpin;
   }

   private void preview(GuiGraphics ctx, int x0, int y0, int x1, int y1) {
      this.previewRect = new int[]{x0, y0, x1, y1};
      AstraScreen.outline(ctx, x0 - 1, y0 - 1, x1 - x0 + 2, y1 - y0 + 2, MenuTheme.edgeSoft());
      GenPreview.draw(ctx, this.font, "render", "", MenuTheme.accent() & 0xFFFFFF, x0, y0, x1, y1, (int)this.lastMouseX, (int)this.lastMouseY);
      ctx.fill(x0, y1 - 12, x1, y1, 0xA0000000);
      String label = "Preview · " + Looks.PLAYER_STYLES[Math.max(0, Math.min(com.astra.Looks.PLAYER_STYLES.length - 1, Effects.glowStyle))];
      ctx.drawString(this.font, label, x0 + 4, y1 - 10, 0xFFE6E6F0, false);
   }

   /** The scrolling column of the current tab. */
   private void flow(GuiGraphics ctx, int mx, int my, int top, int bottom) {
      int area = bottom - top;
      this.flowY = top - SCROLL[tab];
      ctx.enableScissor(this.x - 4, top, this.x + this.w + 4, bottom);
      switch (tab) {
         case 0 -> this.playersTab(ctx, mx, my);
         case 1 -> this.handsTab(ctx, mx, my);
         default -> this.moreTab(ctx, mx, my);
      }

      ctx.disableScissor();
      int content = this.flowY + SCROLL[tab] - top;
      SCROLL[tab] = Math.max(0, Math.min(SCROLL[tab], Math.max(0, content - area)));
      if (content > area) {
         // A thin scroll bar at the right edge.
         int bh = Math.max(14, area * area / content);
         int by = top + (area - bh) * SCROLL[tab] / Math.max(1, content - area);
         AstraScreen.round(ctx, this.x + this.w + 1, by, 2, bh, 0x50FFFFFF);
      }
   }

   private boolean inView(int y, int h) {
      return y + h > this.flowTop && y < this.bottom - 12;
   }

   // --- flow rows ---------------------------------------------------------------------------------

   private void heading(GuiGraphics ctx, String s) {
      this.flowY += 4;
      this.text(ctx, s, this.flowX, this.flowY + 2, MenuTheme.text());
      ctx.fill(this.flowX, this.flowY + 12, this.flowX + this.flowW, this.flowY + 13, 0x14FFFFFF);
      this.flowY += 17;
   }

   private void toggleRow(GuiGraphics ctx, String label, BooleanSupplier get, Runnable flip) {
      int y = this.flowY;
      this.flowY += 20;
      if (this.inView(y, 20)) {
         this.text(ctx, this.fit(label, this.flowW - 36), this.flowX, y + 5, MenuTheme.text());
         this.toggle(ctx, this.flowX + this.flowW - 26, y + 4, get.getAsBoolean(), flip);
      }
   }

   private void sliderRow(GuiGraphics ctx, String label, double min, double max, double snap, String fmt, DoubleSupplier get, DoubleConsumer set) {
      int y = this.flowY;
      this.flowY += 20;
      if (!this.inView(y, 20)) {
         return;
      }

      this.text(ctx, label, this.flowX, y + 5, MenuTheme.text());
      String val = String.format(Locale.ROOT, fmt, get.getAsDouble());
      this.text(ctx, val, this.flowX + this.flowW - 8 - this.font.width(val), y + 5, MenuTheme.subtext());
      int sw = Math.max(40, Math.min(110, this.flowW / 3));
      this.sliderBar(ctx, this.flowX + this.flowW - 62 - sw, y + 9, sw, min, max, snap, get.getAsDouble(), set);
   }

   private void choiceRow(GuiGraphics ctx, int mx, int my, String label, String[] names, IntSupplier get, IntConsumer set) {
      int y = this.flowY;
      this.flowY += 20;
      if (!this.inView(y, 20)) {
         return;
      }

      this.text(ctx, label, this.flowX, y + 5, MenuTheme.text());
      int cur = Math.floorMod(get.getAsInt(), names.length);
      int bw = Math.min(120, this.flowW - this.font.width(label) - 10);
      int bx = this.flowX + this.flowW - bw;
      this.button(ctx, bx, y + 1, 16, 16, "<", mx, my, false, () -> this.act(() -> set.accept(Math.floorMod(cur - 1, names.length))));
      this.button(ctx, bx + bw - 16, y + 1, 16, 16, ">", mx, my, false, () -> this.act(() -> set.accept(Math.floorMod(cur + 1, names.length))));
      String shown = this.fit(names[cur], bw - 40);
      this.text(ctx, shown, bx + 20 + (bw - 40 - this.font.width(shown)) / 2, y + 5, MenuTheme.text());
   }

   private void colourRow(GuiGraphics ctx, int mx, int my, String label, IntSupplier get, IntConsumer set) {
      int y = this.flowY;
      this.flowY += 20;
      if (!this.inView(y, 20)) {
         return;
      }

      this.text(ctx, label, this.flowX, y + 5, MenuTheme.text());
      int n = Trails.FX_COLOURS.length;
      int sw = 9;
      int gap = 5;
      int cur = get.getAsInt() & 0xFFFFFF;
      int right = this.flowX + this.flowW - 4;
      int x0 = right - (n + 1) * sw - n * gap;
      boolean custom = true;
      for (int i = 0; i < n; i++) {
         if (Trails.paletteRgb(i) == cur) {
            custom = false;
         }
      }

      for (int i = 0; i <= n; i++) {
         int sx = x0 + i * (sw + gap);
         int sy = y + 9;
         boolean isCustom = i == n;
         int col = isCustom ? cur : Trails.paletteRgb(i);
         boolean on = isCustom ? custom : Trails.paletteRgb(i) == cur;
         if (on || over(mx, my, sx - 3, sy - sw / 2 - 3, sw + 6, sw + 6)) {
            AstraScreen.round(ctx, sx - 2, sy - sw / 2 - 2, sw + 4, sw + 4, on ? 0xFFFFFFFF : 0x60FFFFFF);
            AstraScreen.round(ctx, sx - 1, sy - sw / 2 - 1, sw + 2, sw + 2, 0xFF101018);
         }

         AstraScreen.round(ctx, sx, sy - sw / 2, sw, sw, 0xFF000000 | col);
         int idx = i;
         this.hit(sx - 3, sy - sw / 2 - 3, sw + 6, sw + 6, () -> {
            if (idx < n) {
               this.act(() -> set.accept(Trails.paletteRgb(idx)));
            } else {
               this.popup = new ColourPopup(label, cur, (int)this.clickX - 100, (int)this.clickY + 10, this.x, this.x + this.w, this.y, this.bottom + 30, c -> {
                  set.accept(c);
                  Effects.save();
               });
            }
         });
      }
   }

   // --- the animated style tiles ------------------------------------------------------------------

   /** A grid of style tiles; the hovered (or else the chosen) one is named under it. */
   private void tiles(GuiGraphics ctx, int mx, int my, String[] names, int[] kind, IntSupplier get, IntConsumer set, int rgb1, int rgb2, int speed) {
      int cols = this.flowW >= 220 ? 4 : this.flowW >= 150 ? 3 : 2;
      int gap = 4;
      int ts = Math.min(46, (this.flowW - gap * (cols - 1)) / cols);
      int rows = (names.length + cols - 1) / cols;
      int y0 = this.flowY + 2;
      float t = (System.currentTimeMillis() % 100000L) / 1000.0F;
      String name = names[Math.floorMod(get.getAsInt(), names.length)];
      for (int i = 0; i < names.length; i++) {
         int tx = this.flowX + (i % cols) * (ts + gap);
         int ty = y0 + (i / cols) * (ts + gap);
         if (!this.inView(ty, ts)) {
            continue;
         }

         boolean sel = get.getAsInt() == i;
         boolean hov = over(mx, my, tx, ty, ts, ts) && my >= this.flowTop && my < this.bottom - 12;
         if (hov) {
            name = names[i];
         }

         AstraScreen.round(ctx, tx, ty, ts, ts, sel ? AstraScreen.withAlpha(MenuTheme.accent(), 80) : hov ? 0x26FFFFFF : card());
         if (sel) {
            AstraScreen.outline(ctx, tx, ty, ts, ts, AstraScreen.withAlpha(MenuTheme.accent(), 220));
         }

         ctx.enableScissor(tx + 1, Math.max(ty + 1, this.flowTop), tx + ts - 1, Math.min(ty + ts - 1, this.bottom - 12));
         this.styleIcon(ctx, kind[i], tx + ts / 2, ty + ts / 2 + 1, ts, t, rgb1, rgb2, speed);
         ctx.disableScissor();
         int idx = i;
         this.hit(tx, Math.max(ty, this.flowTop), ts, ts, () -> this.act(() -> set.accept(idx)));
      }

      this.flowY = y0 + rows * (ts + gap);
      this.text(ctx, this.fit(name, this.flowW), this.flowX, this.flowY + 1, MenuTheme.subtext());
      this.flowY += 12;
   }

   private static void rect(GuiGraphics c, int x, int y, int w, int h, float a, int rgb) {
      if (a < 0.02F || w <= 0 || h <= 0) {
         return;
      }

      c.fill(x, y, x + w, y + h, Math.round(Math.min(1.0F, a) * 255.0F) << 24 | rgb & 0xFFFFFF);
   }

   /** A small person in the look of a style, moving in the style's own way. */
   private void styleIcon(GuiGraphics c, int kind, int cx, int cy, int ts, float t, int c1, int c2, int speed) {
      int s = Math.max(3, ts / 12);
      int bw = s * 3;
      int bh = s * 4;
      int hx = cx - s;
      int hy = cy - bh / 2 - s * 2 - 1;
      float sp = 0.12F * speed;
      float wave = 0.5F + 0.5F * (float)Math.sin(t * sp * 6.2832F);
      int rgb = c1 & 0xFFFFFF;
      int rgb2 = c2 & 0xFFFFFF;
      switch (kind) {
         case Looks.AURA -> {
            for (int k = 3; k >= 1; k--) {
               rect(c, hx - k * 2, hy - k * 2, s * 2 + k * 4, s * 2 + k * 4, 0.10F * (0.7F + 0.3F * wave), rgb);
               rect(c, cx - bw / 2 - k * 2, cy - bh / 2 - k * 2, bw + k * 4, bh + k * 4, 0.10F * (0.7F + 0.3F * wave), rgb);
            }
         }
         case Looks.CHAMS -> {
            rect(c, hx - 1, hy - 1, s * 2 + 2, s * 2 + 2, 0.55F, rgb);
            rect(c, cx - bw / 2 - 1, cy - bh / 2 - 1, bw + 2, bh + 2, 0.55F, rgb);
         }
         case Looks.PULSE -> {
            int col = mix(rgb, rgb2, 1.0F - wave);
            rect(c, hx - 2, hy - 2, s * 2 + 4, s * 2 + 4, 0.25F * wave, col);
            rect(c, cx - bw / 2 - 2, cy - bh / 2 - 2, bw + 4, bh + 4, 0.25F * wave, col);
            rect(c, hx, hy, s * 2, s * 2, 0.3F + 0.6F * wave, col);
            rect(c, cx - bw / 2, cy - bh / 2, bw, bh, 0.3F + 0.6F * wave, col);
         }
         case Looks.RAINBOW -> {
            int col = java.awt.Color.HSBtoRGB((t * sp) % 1.0F, 0.72F, 1.0F);
            rect(c, hx - 1, hy - 1, s * 2 + 2, s * 2 + 2, 0.25F, col);
            rect(c, cx - bw / 2 - 1, cy - bh / 2 - 1, bw + 2, bh + 2, 0.25F, col);
            rect(c, hx, hy, s * 2, s * 2, 0.7F, col);
            rect(c, cx - bw / 2, cy - bh / 2, bw, bh, 0.7F, col);
         }
         case Looks.GRADIENT -> {
            int col = mix(rgb, rgb2, wave);
            rect(c, hx, hy, s * 2, s * 2, 0.8F, col);
            for (int i = 0; i < bh; i++) {
               rect(c, cx - bw / 2, cy - bh / 2 + i, bw, 1, 0.8F, mix(rgb, rgb2, (wave + (float)i / bh) % 1.0F));
            }
         }
         case Looks.WIRE -> {
            for (int i = 0; i <= s * 2; i += 2) {
               rect(c, hx + i, hy, 1, s * 2, 0.85F, rgb);
               rect(c, hx, hy + i, s * 2, 1, 0.85F, rgb);
            }

            for (int i = 0; i <= bw; i += 2) {
               rect(c, cx - bw / 2 + i, cy - bh / 2, 1, bh, 0.85F, rgb);
            }

            for (int i = 0; i <= bh; i += 2) {
               rect(c, cx - bw / 2, cy - bh / 2 + i, bw, 1, 0.85F, rgb);
            }
         }
         case Looks.RIM -> {
            int col = mix(rgb, rgb2, wave);
            rect(c, hx, hy, s * 2, s * 2, 0.12F, col);
            rect(c, cx - bw / 2, cy - bh / 2, bw, bh, 0.12F, col);
            for (int k = 0; k < 2; k++) {
               int e = 1 + k;
               rect(c, hx - k, hy - k, s * 2 + 2 * k, e, 0.7F - 0.3F * k, col);
               rect(c, hx - k, hy + s * 2 - 1 + k, s * 2 + 2 * k, e, 0.7F - 0.3F * k, col);
               rect(c, hx - k, hy - k, e, s * 2 + 2 * k, 0.7F - 0.3F * k, col);
               rect(c, hx + s * 2 - 1 + k, hy - k, e, s * 2 + 2 * k, 0.7F - 0.3F * k, col);
               rect(c, cx - bw / 2 - k, cy - bh / 2 - k, bw + 2 * k, e, 0.7F - 0.3F * k, col);
               rect(c, cx - bw / 2 - k, cy + bh / 2 - 1 + k, bw + 2 * k, e, 0.7F - 0.3F * k, col);
               rect(c, cx - bw / 2 - k, cy - bh / 2 - k, e, bh + 2 * k, 0.7F - 0.3F * k, col);
               rect(c, cx + bw / 2 - 1 + k, cy - bh / 2 - k, e, bh + 2 * k, 0.7F - 0.3F * k, col);
            }
         }
         case Looks.HOLO -> {
            for (int i = 0; i < bh; i++) {
               rect(c, cx - bw / 2, cy - bh / 2 + i, bw, 1, (i + (int)(t * 12)) % 3 == 0 ? 0.85F : 0.25F, rgb);
            }

            for (int i = 0; i < s * 2; i++) {
               rect(c, hx, hy + i, s * 2, 1, (i + (int)(t * 12)) % 3 == 0 ? 0.85F : 0.25F, rgb);
            }
         }
         case Looks.GALAXY -> {
            rect(c, hx, hy, s * 2, s * 2, 0.9F, mix(rgb, 0x05030F, 0.75F));
            rect(c, cx - bw / 2, cy - bh / 2, bw, bh, 0.9F, mix(rgb, 0x05030F, 0.75F));
            for (int k = 0; k < 7; k++) {
               int sx = cx - bw / 2 + Math.floorMod(k * 7 + (int)(t * 2), Math.max(1, bw));
               int sy = cy - bh / 2 + Math.floorMod(k * 5 + 3, Math.max(1, bh));
               float tw = 0.5F + 0.5F * (float)Math.sin(t * 4 + k);
               rect(c, sx, sy, 1, 1, tw, 0xFFFFFF);
            }

            rect(c, hx + s / 2, hy + s / 2, 1, 1, 0.9F, 0xFFFFFF);
         }
         case Looks.ENERGY -> {
            for (int i = 0; i < bh; i++) {
               float v = (float)Math.abs(Math.sin(i * 0.5 + t * 4.0));
               rect(c, cx - bw / 2, cy - bh / 2 + i, bw, 1, 0.2F + 0.7F * v, mix(rgb, rgb2, v));
            }

            rect(c, hx, hy, s * 2, s * 2, 0.7F, mix(rgb, rgb2, wave));
            rect(c, cx - bw / 2 - 2, cy - bh / 2 - 2, bw + 4, bh + 4, 0.12F, rgb);
         }
         case Looks.GHOST -> {
            rect(c, hx, hy, s * 2, s * 2, 0.3F + 0.3F * wave, rgb);
            rect(c, cx - bw / 2, cy - bh / 2, bw, bh, 0.3F + 0.3F * wave, rgb);
            float f = (t * sp) % 1.0F;
            int g = Math.round(1 + f * s * 2);
            rect(c, cx - bw / 2 - g, cy - bh / 2 - g, bw + g * 2, bh + g * 2, 0.25F * (1.0F - f), mix(rgb, rgb2, f));
         }
         default -> {
            // Outline: the figure with a thin line around it.
            rect(c, hx, hy, s * 2, s * 2, 0.35F, 0x606878);
            rect(c, cx - bw / 2, cy - bh / 2, bw, bh, 0.35F, 0x606878);
            AstraScreen.outline(c, hx - 1, hy - 1, s * 2 + 2, s * 2 + 2, 0xFF000000 | rgb);
            AstraScreen.outline(c, cx - bw / 2 - 1, cy - bh / 2 - 1, bw + 2, bh + 2, 0xFF000000 | rgb);
         }
      }
   }

   // --- tabs --------------------------------------------------------------------------------------

   private void playersTab(GuiGraphics ctx, int mx, int my) {
      int[] kinds = {Looks.OUTLINE, Looks.AURA, Looks.CHAMS, Looks.PULSE, Looks.RAINBOW, Looks.GRADIENT, Looks.WIRE, Looks.RIM, Looks.HOLO, Looks.GALAXY, Looks.ENERGY, Looks.GHOST};
      this.tiles(ctx, mx, my, Looks.PLAYER_STYLES, kinds, () -> Effects.glowStyle, i -> Effects.glowStyle = i, Effects.glowColor, Effects.glowColor2, Effects.glowSpeed);
      int st = Effects.glowStyle;
      this.heading(ctx, "Colour");
      this.colourRow(ctx, mx, my, st == Looks.CHAMS ? "Fill colour" : "Colour", () -> Effects.glowColor, c -> Effects.glowColor = c);
      if (st == Looks.CHAMS || st >= Looks.PULSE && st != Looks.RAINBOW && st != Looks.WIRE) {
         this.colourRow(ctx, mx, my, st == Looks.CHAMS ? "Outline colour" : "Second colour", () -> Effects.glowColor2, c -> Effects.glowColor2 = c);
      }

      if (st >= Looks.CHAMS) {
         this.sliderRow(ctx, "Fill", 0.0, 100.0, 5.0, "%.0f%%", () -> Effects.glowFill, v -> Effects.glowFill = (int)Math.round(v));
      }

      this.sliderRow(ctx, "Brightness", 20, 200, 5, "%.0f%%", () -> Effects.glowIntensity, v -> Effects.glowIntensity = (int)Math.round(v));
      if (st != Looks.OUTLINE && st != Looks.CHAMS) {
         this.sliderRow(ctx, "Thickness", 1, 10, 1, "%.0f", () -> Effects.glowThickness, v -> Effects.glowThickness = (int)Math.round(v));
      }

      if (st == Looks.AURA || st >= Looks.PULSE) {
         this.sliderRow(ctx, "Speed", 1, 10, 1, "%.0f", () -> Effects.glowSpeed, v -> Effects.glowSpeed = (int)Math.round(v));
      }

      this.heading(ctx, "Show on");
      this.toggleRow(ctx, "See through walls", () -> Effects.glowSeeThrough, () -> Effects.glowSeeThrough = !Effects.glowSeeThrough);
      this.toggleRow(ctx, "On yourself (F5)", () -> Effects.glowSelf, () -> Effects.glowSelf = !Effects.glowSelf);
      if (st >= Looks.CHAMS) {
         this.toggleRow(ctx, "Minecraft outline on top", () -> Effects.glowOutline, () -> Effects.glowOutline = !Effects.glowOutline);
      }
   }

   private void handsTab(GuiGraphics ctx, int mx, int my) {
      this.tiles(ctx, mx, my, Looks.HAND_STYLES, HAND_TO_PLAYER, () -> Effects.handStyle, i -> Effects.handStyle = i, Effects.handChamsColor, Effects.handColor2, Effects.handSpeed);
      int st = Effects.handStyle;
      this.heading(ctx, "Colour");
      this.colourRow(ctx, mx, my, "Colour", () -> Effects.handChamsColor, c -> Effects.handChamsColor = c);
      if (st == 1 || st == 3 || st == 5 || st >= 7) {
         this.colourRow(ctx, mx, my, "Second colour", () -> Effects.handColor2, c -> Effects.handColor2 = c);
      }

      this.sliderRow(ctx, "Opacity", 5, 100, 5, "%.0f%%", () -> Effects.handChamsOpacity, v -> Effects.handChamsOpacity = (int)Math.round(v));
      this.sliderRow(ctx, "Brightness", 20, 200, 5, "%.0f%%", () -> Effects.handIntensity, v -> Effects.handIntensity = (int)Math.round(v));
      if (st != 0 && st != 4) {
         this.sliderRow(ctx, "Thickness", 1, 10, 1, "%.0f", () -> Effects.handThickness, v -> Effects.handThickness = (int)Math.round(v));
         this.sliderRow(ctx, "Speed", 1, 10, 1, "%.0f", () -> Effects.handSpeed, v -> Effects.handSpeed = (int)Math.round(v));
      }

      this.text(ctx, "The preview shows players only", this.flowX, this.flowY + 6, MenuTheme.subtext());
      this.flowY += 18;
   }

   private void moreTab(GuiGraphics ctx, int mx, int my) {
      this.heading(ctx, "Players");
      this.sliderRow(ctx, "Max distance (0 = no limit)", 0, 128, 4, "%.0f", () -> Effects.glowDistance, v -> Effects.glowDistance = (int)Math.round(v));
      this.toggleRow(ctx, "Leave out teammates", () -> Effects.glowSkipTeam, () -> Effects.glowSkipTeam = !Effects.glowSkipTeam);
      this.toggleRow(ctx, "Colour by health", () -> Effects.glowHealth, () -> Effects.glowHealth = !Effects.glowHealth);
      this.heading(ctx, "Style");
      this.choiceRow(ctx, mx, my, "Player style", Looks.PLAYER_STYLES, () -> Effects.glowStyle, i -> Effects.glowStyle = i);
      this.choiceRow(ctx, mx, my, "Hand style", Looks.HAND_STYLES, () -> Effects.handStyle, i -> Effects.handStyle = i);
      this.sliderRow(ctx, "Player brightness", 20, 200, 5, "%.0f%%", () -> Effects.glowIntensity, v -> Effects.glowIntensity = (int)Math.round(v));
      this.sliderRow(ctx, "Hand brightness", 20, 200, 5, "%.0f%%", () -> Effects.handIntensity, v -> Effects.handIntensity = (int)Math.round(v));
      this.heading(ctx, "Switches");
      this.toggleRow(ctx, "Glowing players", () -> Effects.glowPlayers, () -> Effects.glowPlayers = !Effects.glowPlayers);
      this.toggleRow(ctx, "Hand chams", () -> Effects.handChams, () -> Effects.handChams = !Effects.handChams);
      int y = this.flowY + 4;
      this.flowY += 26;
      if (this.inView(y, 18)) {
         int bw = this.buttonWidth("Reset all Renders settings") + 8;
         this.button(ctx, this.flowX, y, bw, 18, "Reset all Renders settings", mx, my, false, () -> this.act(RendersPanel::resetAll));
      }
   }
}
