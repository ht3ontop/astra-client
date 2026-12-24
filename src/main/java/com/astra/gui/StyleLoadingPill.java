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
}
