package com.astra.gui;

import java.util.function.IntConsumer;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

final class ColourPopup {
   static final int W = 132;
   static final int H = 92;
   private static final int[] PRESETS = new int[]{
      16726843, 16747039, 16767291, 8257339, 3066944, 59903, 3909631, 3099647, 9059327, 14236671, 16739285, 16777215, 9079434, 2763306
   };
   private final String title;
   private final IntConsumer onChange;
   final int x;
   final int y;
   private int color;
   private float hue;
   private float sat;
   private float val;
   private int drag;

   ColourPopup(String title, int color, int x, int y, int minX, int maxX, int minY, int maxY, IntConsumer onChange) {
      this.title = title;
      this.onChange = onChange;
      this.x = Math.max(minX, Math.min(x, maxX - 132));
      this.y = Math.max(minY, Math.min(y, maxY - 92));
      this.setColor(color);
   }

   private void setColor(int c) {
      this.color = c & 16777215;
      float r = (c >> 16 & 0xFF) / 255.0F;
      float g = (c >> 8 & 0xFF) / 255.0F;
      float b = (c & 0xFF) / 255.0F;
      float max = Math.max(r, Math.max(g, b));
      float min = Math.min(r, Math.min(g, b));
      float d = max - min;
      if (d > 0.0F) {
         float h;
         if (max == r) {
            h = (g - b) / d % 6.0F / 6.0F;
         } else if (max == g) {
            h = ((b - r) / d + 2.0F) / 6.0F;
         } else {
            h = ((r - g) / d + 4.0F) / 6.0F;
         }

         this.hue = h < 0.0F ? h + 1.0F : h;
      }

      this.sat = max == 0.0F ? 0.0F : d / max;
      this.val = max;
   }

   boolean contains(double mx, double my) {
      return mx >= this.x && mx < this.x + 132 && my >= this.y && my < this.y + 92;
   }

   void render(GuiGraphics ctx, Font tr, double time) {
      if (com.astra.gui.lab.Lab.on() && !com.astra.gui.lab.Lab.drawing()) {
         this.renderLab(ctx);
         return;
      }

      AstraScreen.round(ctx, this.x, this.y, 132, 92, -267251942);
      AstraScreen.outline(ctx, this.x, this.y, 132, 92, AstraScreen.accent(time));
      ctx.drawString(tr, Component.literal(this.title).withStyle(ChatFormatting.BOLD), this.x + 5, this.y + 4, -1, false);
      AstraScreen.round(ctx, this.x + 132 - 18, this.y + 3, 13, 10, 0xFF000000 | this.color);
      int sx = this.x + 5;
      int sy = this.y + 16;
      int sw = 122;
      int sh = 36;

      for (int i = 0; i < sw; i++) {
         ctx.fillGradient(sx + i, sy, sx + i + 1, sy + sh, 0xFF000000 | hsv(this.hue, (float)i / (sw - 1), 1.0F), -16777216);
         ctx.fill(sx + i, sy + sh + 4, sx + i + 1, sy + sh + 9, 0xFF000000 | hsv((float)i / (sw - 1), 1.0F, 1.0F));
      }

      int kx = sx + Math.round(this.sat * (sw - 1));
      int ky = sy + Math.round((1.0F - this.val) * (sh - 1));
      AstraScreen.outline(ctx, kx - 2, ky - 2, 5, 5, -1);
      int hx = sx + Math.round(this.hue * (sw - 1));
      ctx.fill(hx - 1, sy + sh + 3, hx + 2, sy + sh + 10, -1);
      int py = sy + sh + 14;

      for (int i = 0; i < PRESETS.length; i++) {
         int px = sx + i % 7 * 18;
         int ppy = py + i / 7 * 11;
         AstraScreen.round(ctx, px, ppy, 16, 9, 0xFF000000 | PRESETS[i]);
         if (PRESETS[i] == this.color) {
            AstraScreen.outline(ctx, px, ppy, 16, 9, -1);
         }
      }
   }

   private final long openedAt = System.currentTimeMillis();

   /** Glass / Graphite: a small rounded window, the colour field and hue bar with round knobs, round swatches. */
   private void renderLab(GuiGraphics ctx) {
      com.astra.gui.lab.Design d = com.astra.gui.lab.Lab.d();
      float k = LabUi.ease((System.currentTimeMillis() - this.openedAt) / 200.0F);
      float r = Math.min(d.panelRadius * 0.5F, 12.0F);
      int sx = this.x + 5;
      int sy = this.y + 16;
      int sw = 122;
      int sh = 36;
      com.astra.gui.lab.Lab.begin(ctx);
      com.astra.gui.lab.Lab.alpha(k);
      // the window is a little bigger than the hit box, so the content keeps its old place
      float px = this.x - 3.0F;
      float py = this.y - 3.0F;
      com.astra.gui.lab.Lab.shadow(px, py + (d.seeThrough ? 0.0F : 3.0F), W + 6.0F, H + 6.0F, r, 14.0F, d.shadow, d.seeThrough);
      com.astra.gui.lab.Lab.rect(px, py, W + 6.0F, H + 6.0F, r, d.seeThrough ? 0xE00C1220 : d.window, d.seeThrough ? 0xF0080C18 : d.windowLow);
      com.astra.gui.lab.Lab.border(px, py, W + 6.0F, H + 6.0F, r, 1.0F, d.windowLine, d.windowLineLow);
      com.astra.gui.lab.Lab.text(com.astra.gui.lab.Lab.SEMIBOLD, 7.5F, com.astra.gui.lab.Lab.fit(com.astra.gui.lab.Lab.SEMIBOLD, 7.5F, this.title, W - 30.0F), this.x + 5.0F, this.y + 8.0F, d.text);
      com.astra.gui.lab.Lab.rect(this.x + W - 20.0F, this.y + 3.0F, 15.0F, 10.0F, 5.0F, 0xFF000000 | this.color);
      com.astra.gui.lab.Lab.border(this.x + W - 20.0F, this.y + 3.0F, 15.0F, 10.0F, 5.0F, 1.0F, 0x50FFFFFF, 0x30FFFFFF);
      com.astra.gui.lab.Lab.end();
      // the colour field and hue bar (vanilla gradients, one column at a time)
      for (int i = 0; i < sw; i++) {
         ctx.fillGradient(sx + i, sy, sx + i + 1, sy + sh, 0xFF000000 | hsv(this.hue, (float)i / (sw - 1), 1.0F), -16777216);
         ctx.fill(sx + i, sy + sh + 4, sx + i + 1, sy + sh + 9, 0xFF000000 | hsv((float)i / (sw - 1), 1.0F, 1.0F));
      }

      com.astra.gui.lab.Lab.begin(ctx);
      com.astra.gui.lab.Lab.alpha(k);
      // soften the corners of the field and the bar with a frame in the window colour
      com.astra.gui.lab.Lab.border(sx - 1.0F, sy - 1.0F, sw + 2.0F, sh + 2.0F, 5.0F, 3.0F, d.seeThrough ? 0xFF0B1120 : d.window, d.seeThrough ? 0xFF0B1120 : d.window);
      com.astra.gui.lab.Lab.border(sx - 1.0F, sy + sh + 3.0F, sw + 2.0F, 7.0F, 3.5F, 2.0F, d.seeThrough ? 0xFF0B1120 : d.window, d.seeThrough ? 0xFF0B1120 : d.window);
      float kx = sx + this.sat * (sw - 1);
      float ky = sy + (1.0F - this.val) * (sh - 1);
      com.astra.gui.lab.Lab.shadow(kx - 3.5F, ky - 3.5F, 7.0F, 7.0F, 3.5F, 3.0F, 0x80000000, false);
      com.astra.gui.lab.Lab.rect(kx - 3.5F, ky - 3.5F, 7.0F, 7.0F, 3.5F, 0xFFFFFFFF);
      com.astra.gui.lab.Lab.rect(kx - 2.0F, ky - 2.0F, 4.0F, 4.0F, 2.0F, 0xFF000000 | this.color);
      float hx = sx + this.hue * (sw - 1);
      com.astra.gui.lab.Lab.shadow(hx - 3.5F, sy + sh + 3.0F, 7.0F, 7.0F, 3.5F, 3.0F, 0x80000000, false);
      com.astra.gui.lab.Lab.rect(hx - 3.5F, sy + sh + 3.0F, 7.0F, 7.0F, 3.5F, 0xFFFFFFFF);
      com.astra.gui.lab.Lab.rect(hx - 2.0F, sy + sh + 4.5F, 4.0F, 4.0F, 2.0F, 0xFF000000 | hsv(this.hue, 1.0F, 1.0F));
      int py2 = sy + sh + 14;
      for (int i = 0; i < PRESETS.length; i++) {
         float cx = sx + i % 7 * 18 + 8.0F;
         float cy = py2 + i / 7 * 11 + 4.5F;
         boolean on = PRESETS[i] == this.color;
         if (on) {
            com.astra.gui.lab.Lab.border(cx - 6.5F, cy - 6.5F, 13.0F, 13.0F, 6.5F, 1.5F, d.text, d.text);
         }

         com.astra.gui.lab.Lab.rect(cx - 4.5F, cy - 4.5F, 9.0F, 9.0F, 4.5F, 0xFF000000 | PRESETS[i]);
      }

      com.astra.gui.lab.Lab.end();
   }

   boolean click(double mx, double my) {
      if (!this.contains(mx, my)) {
         return false;
      }

      int sx = this.x + 5;
      int sy = this.y + 16;
      int sw = 122;
      int sh = 36;
      if (my >= sy && my < sy + sh) {
         this.drag = 1;
      } else {
         if (!(my >= sy + sh + 2) || !(my < sy + sh + 11)) {
            int py = sy + sh + 14;

            for (int i = 0; i < PRESETS.length; i++) {
               int px = sx + i % 7 * 18;
               int ppy = py + i / 7 * 11;
               if (mx >= px && mx < px + 16 && my >= ppy && my < ppy + 9) {
                  this.setColor(PRESETS[i]);
                  this.onChange.accept(this.color);
               }
            }

            return true;
         }

         this.drag = 2;
      }

      this.move(mx, my);
      return true;
   }

   boolean dragging() {
      return this.drag != 0;
   }

   void move(double mx, double my) {
      int sx = this.x + 5;
      int sy = this.y + 16;
      int sw = 122;
      int sh = 36;
      if (this.drag == 1) {
         this.sat = (float)Math.max(0.0, Math.min(1.0, (mx - sx) / (sw - 1)));
         this.val = (float)Math.max(0.0, Math.min(1.0, 1.0 - (my - sy) / (sh - 1)));
      } else {
         if (this.drag != 2) {
            return;
         }

         this.hue = (float)Math.max(0.0, Math.min(1.0, (mx - sx) / (sw - 1)));
      }

      this.color = hsv(this.hue, this.sat, this.val);
      this.onChange.accept(this.color);
   }

   void release() {
      this.drag = 0;
   }

   private static int hsv(float h, float s, float v) {
      float hh = h % 1.0F * 6.0F;
      int i = (int)Math.floor(hh);
      float f = hh - i;
      float p = v * (1.0F - s);
      float q = v * (1.0F - s * f);
      float t = v * (1.0F - s * (1.0F - f));
      float r;
      float g;
      float b;
      switch (i) {
         case 0:
            r = v;
            g = t;
            b = p;
            break;
         case 1:
            r = q;
            g = v;
            b = p;
            break;
         case 2:
            r = p;
            g = v;
            b = t;
            break;
         case 3:
            r = p;
            g = q;
            b = v;
            break;
         case 4:
            r = t;
            g = p;
            b = v;
            break;
         default:
            r = v;
            g = p;
            b = q;
      }

      return Math.round(r * 255.0F) << 16 | Math.round(g * 255.0F) << 8 | Math.round(b * 255.0F);
   }
}
