package com.astra.shield;

import net.minecraft.client.gui.GuiGraphics;

/**
 * The 16x14 shield icon of the Shield Fixes crosshair indicator, drawn pixel by pixel (no texture needed).
 * Own artwork: a heater shield, outlined (raising), filled (blocking) or with a "!" (disabled).
 */
final class ShieldIcon {
   static final int W = 16;
   static final int H = 14;
   private static final int TOP = 1;
   private static final int BOTTOM = 12;

   private ShieldIcon() {
   }

   /** Left / right x of the shield shape in row {@code r}, or null when the row is empty. */
   private static int[] span(int r) {
      if (r < TOP || r > BOTTOM) {
         return null;
      }
      if (r <= 7) {
         return new int[]{2, 13};
      }
      int in = r - 7;
      return new int[]{2 + in, 13 - in};
   }

   private static void row(GuiGraphics g, int x, int y, int r, int from, int to, int color) {
      if (to >= from) {
         g.fill(x + from, y + r, x + to + 1, y + r + 1, color);
      }
   }

   private static void outline(GuiGraphics g, int x, int y, int color) {
      for (int r = TOP; r <= BOTTOM; r++) {
         int[] s = span(r);
         if (r == TOP || r == BOTTOM) {
            row(g, x, y, r, s[0], s[1], color);
            continue;
         }
         int[] below = span(r + 1);
         row(g, x, y, r, s[0], s[0], color);
         row(g, x, y, r, s[1], s[1], color);
         // diagonal edges: close the gap to the next (narrower) row
         if (below != null && below[0] > s[0] + 1) {
            row(g, x, y, r, s[0] + 1, below[0] - 1, color);
            row(g, x, y, r, below[1] + 1, s[1] - 1, color);
         }
      }
   }

   private static void fillRows(GuiGraphics g, int x, int y, int fromRow, int color) {
      for (int r = Math.max(TOP, fromRow); r <= BOTTOM; r++) {
         int[] s = span(r);
         row(g, x, y, r, s[0], s[1], color);
      }
   }

   static void drawFull(GuiGraphics g, int x, int y, int color) {
      fillRows(g, x, y, TOP, color);
   }

   /** Outline, filled from the bottom up to {@code progress} (0..1). */
   static void drawProgress(GuiGraphics g, int x, int y, int color, float progress) {
      outline(g, x, y, color);
      int rows = BOTTOM - TOP + 1;
      int filled = Math.round(rows * Math.max(0.0F, Math.min(1.0F, progress)));
      if (filled > 0) {
         fillRows(g, x, y, BOTTOM - filled + 1, color);
      }
   }

   static void drawDisabled(GuiGraphics g, int x, int y, int color) {
      outline(g, x, y, color);
      // "!" in the middle
      g.fill(x + 7, y + 3, x + 9, y + 8, color);
      g.fill(x + 7, y + 9, x + 9, y + 11, color);
   }
}
