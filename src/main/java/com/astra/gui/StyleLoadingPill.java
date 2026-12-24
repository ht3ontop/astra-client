package com.astra.gui;

import com.astra.MenuTheme;
import com.astra.compat.Gui;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

/** The small "Loading styles ..." card in the top right corner while a style change loads (the menu stays open). */
public final class StyleLoadingPill {
   public static int drawsForTest;

   private StyleLoadingPill() {
   }

   public static void draw(GuiGraphics ctx, int x2, int y1, float progress) {
      drawsForTest++;
      if (com.astra.gui.lab.Lab.on() && !com.astra.gui.lab.Lab.drawing()) {
         try {
            drawLab(ctx, x2, y1, progress);
            return;
         } catch (RuntimeException e) {
            // the new look could not draw yet (very early in the start): the plain card below
         }
      }

      Font font = Minecraft.getInstance().font;
      String text = "Loading styles ...";
      float sc = 0.75F;
      int bw = Math.max(90, Math.round(font.width(text) * sc) + 16);
      int x1 = x2 - bw;
      int h = 22;
      MenuTheme.roundR(ctx, x1, y1, bw, h, 5, 0xD0101118);
      MenuTheme.outlineR(ctx, x1, y1, bw, h, 5, 0x30FFFFFF);
      Gui.push(ctx);
      Gui.translate(ctx, x1 + 8, y1 + 4);
      Gui.scale(ctx, sc, sc);
      ctx.drawString(font, text, 0, 0, 0xFFE8E8F2, false);
      Gui.pop(ctx);
      int bx1 = x1 + 8;
      int bx2 = x1 + bw - 8;
      int by = y1 + h - 7;
      ctx.fill(bx1, by, bx2, by + 3, 0x40FFFFFF);
      int fill = bx1 + Math.round((bx2 - bx1) * Math.max(0.0F, Math.min(1.0F, progress)));
      if (fill > bx1) {
         ctx.fill(bx1, by, fill, by + 3, MenuTheme.accent() | 0xFF000000);
      }
   }

   /** Glass / Graphite: a rounded glass card with the Astra mark, sharp text, the percent and a soft bar. */
   public static void drawLab(GuiGraphics ctx, int x2, int y1, float progress) {
      com.astra.gui.lab.Design d = com.astra.gui.lab.Lab.d();
      float p = Math.max(0.0F, Math.min(1.0F, progress));
      String text = "Loading styles";
      String pct = Math.round(p * 100.0F) + "%";
      com.astra.gui.lab.Lab.begin(ctx);
      float tw = com.astra.gui.lab.Lab.width(com.astra.gui.lab.Lab.SEMIBOLD, 7.5F, text);
      float pw = com.astra.gui.lab.Lab.width(com.astra.gui.lab.Lab.MEDIUM, 6.8F, "100%");
      float bw = Math.max(120.0F, 30.0F + tw + 10.0F + pw + 10.0F);
      float h = 28.0F;
      float x1 = x2 - bw;
      float r = Math.min(d.panelRadius * 0.5F, h / 2.0F);
      com.astra.gui.lab.Lab.shadow(x1, y1 + (d.seeThrough ? 0.0F : 2.0F), bw, h, r, 10.0F, d.shadow, d.seeThrough);
      com.astra.gui.lab.Lab.rect(x1, y1, bw, h, r, d.seeThrough ? 0xD00C1220 : d.window, d.seeThrough ? 0xE0080C18 : d.windowLow);
      com.astra.gui.lab.Lab.border(x1, y1, bw, h, r, 1.0F, d.windowLine, d.windowLineLow);
      // the mark turns slowly while it loads
      float pulse = 0.65F + 0.35F * (float)Math.sin(System.currentTimeMillis() / 260.0);
      com.astra.gui.lab.Lab.logo(x1 + 14.0F, y1 + h / 2.0F, 11.0F, com.astra.gui.lab.Lab.fade(d.accent, pulse));
      com.astra.gui.lab.Lab.text(com.astra.gui.lab.Lab.SEMIBOLD, 7.5F, text, x1 + 26.0F, y1 + 10.5F, d.text);
      com.astra.gui.lab.Lab.text(com.astra.gui.lab.Lab.MEDIUM, 6.8F, pct, x2 - 10.0F - com.astra.gui.lab.Lab.width(com.astra.gui.lab.Lab.MEDIUM, 6.8F, pct), y1 + 10.5F, d.muted);
      float bx = x1 + 26.0F;
      float bwid = x2 - 10.0F - bx;
      float by = y1 + h - 9.0F;
      com.astra.gui.lab.Lab.rect(bx, by, bwid, 3.0F, 1.5F, d.trackOff);
      if (p > 0.0F) {
         com.astra.gui.lab.Lab.rect(bx, by, Math.max(3.0F, bwid * p), 3.0F, 1.5F, d.accent, com.astra.gui.lab.Lab.mix(d.accent, 0xFFFFFFFF, 0.25F));
      }

      com.astra.gui.lab.Lab.end();
   }
}
