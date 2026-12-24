package com.astra;

import net.minecraft.client.gui.GuiGraphics;

/**
 * The shared look of Astra's small cards (pause menu cards, the music HUD): a soft shadow, dark glass
 * tinted a little with the theme colour, a faint light edge on top, a thin outline and a rounded
 * progress bar with a knob. One place, so every card looks like it belongs to the same client.
 */
public final class HudCard {
   private HudCard() {
   }

   /**
    * A card. opacity 0..1 scales the whole background (0 = only the content shows), hover 0..1 lifts it
    * a little and gives it an accent edge.
    */
   public static void panel(GuiGraphics c, int x, int y, int w, int h, int r, float opacity, float hover, int accent) {
      if (opacity <= 0.01F) {
         return;
      }

      opacity = Math.min(1.0F, opacity);
      hover = Math.max(0.0F, Math.min(1.0F, hover));
      MenuTheme.shadow(c, x, y, w, h, r, 5, Math.round(46 * opacity));
      // dark glass, a touch of the accent mixed in; brighter on hover
      int base = MenuTheme.lerp(0xFF111419, 0xFF000000 | accent & 0xFFFFFF, 0.07F + 0.06F * hover);
      base = MenuTheme.lerp(base, 0xFF1E242B, 0.35F * hover);
      MenuTheme.roundR(c, x, y, w, h, r, Math.round((0xD8 + 0x14 * hover) * opacity) << 24 | base & 0xFFFFFF);
      // a soft accent glow in the top left corner
      MenuTheme.roundR(c, x, y, Math.max(r * 2, w / 2), Math.max(r * 2, h / 2), r, Math.round(0x12 * opacity) << 24 | accent & 0xFFFFFF);
      // a faint light along the top edge (glass)
      c.fill(x + r, y + 1, x + w - r, y + 2, Math.round(0x16 * opacity) << 24 | 0xFFFFFF);
      int edge = MenuTheme.lerp(0x24FFFFFF, 0x90000000 | accent & 0xFFFFFF, hover);
      MenuTheme.outlineR(c, x, y, w, h, r, Math.round((edge >>> 24) * opacity) << 24 | edge & 0xFFFFFF);
   }

   /** A rounded progress bar (track + accent fill + small knob), 3 px high. */
   public static void bar(GuiGraphics c, int x, int y, int w, float progress, int accent, boolean knob) {
      if (w <= 0) {
         return;
      }

      progress = Math.max(0.0F, Math.min(1.0F, progress));
      MenuTheme.roundR(c, x, y, w, 3, 1, 0x38FFFFFF);
      int done = Math.round(w * progress);
      if (done > 0) {
         int light = MenuTheme.lerp(0xFF000000 | accent, 0xFFFFFFFF, 0.3F);
         c.fillGradient(x + 1, y, x + done, y + 3, light, 0xFF000000 | accent);
         c.fill(x, y + 1, x + 1, y + 2, 0xFF000000 | accent);
      }

      if (knob) {
         int kx = x + done;
         MenuTheme.roundR(c, kx - 3, y - 2, 7, 7, 3, 0xFFFFFFFF);
         MenuTheme.outlineR(c, kx - 3, y - 2, 7, 7, 3, 0x60000000 | accent & 0xFFFFFF);
      }
   }

   /** A square picture (the cover) with rounded corners: the corner rows are drawn one by one, pulled in. */
   public static void roundedTexture(GuiGraphics c, net.minecraft.resources.Identifier id, int x, int y, int size, int r) {
      r = Math.min(r, size / 2);
      for (int i = 0; i < r; i++) {
         double d = r - i - 0.5;
         int in = (int)Math.round(r - Math.sqrt(Math.max(0.0, r * r - d * d)));
         com.astra.compat.Gui.region(c, id, x + in, y + i, size - 2 * in, 1, in, i, size - 2 * in, 1, size, size);
         com.astra.compat.Gui.region(c, id, x + in, y + size - 1 - i, size - 2 * in, 1, in, size - 1 - i, size - 2 * in, 1, size, size);
      }

      com.astra.compat.Gui.region(c, id, x, y + r, size, size - 2 * r, 0.0F, r, size, size - 2 * r, size, size);
      MenuTheme.outlineR(c, x, y, size, size, r, 0x26FFFFFF);
   }

   /** Three little bars that bounce while music plays. */
   public static void equalizer(GuiGraphics c, int x, int bottom, int accent) {
      long ms = System.currentTimeMillis();
      for (int i = 0; i < 3; i++) {
         int bh = 2 + (int)(3.5 * (1 + Math.sin(ms / 160.0 + i * 1.9)));
         MenuTheme.roundR(c, x + i * 3, bottom - bh, 2, bh, 1, 0xFF000000 | accent);
      }
   }

   /** Eases v towards target at the same speed at any frame rate. */
   public static float approach(float v, float target, float dtSeconds) {
      float k = 1.0F - (float)Math.exp(-dtSeconds * 14.0F);
      return v + (target - v) * k;
   }
}
