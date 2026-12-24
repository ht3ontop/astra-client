package com.astra.looks;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Small drawing helpers for the look previews (colours follow Astra's menu theme). */
public final class LookUi {
   private LookUi() {
   }

   public static int accentSoft() {
      return lerpColor(0xFF000000 | com.astra.MenuTheme.accent(), -1, 0.55F);
   }

   public static String t(String en, String de) {
      return en;
   }

   public static int withAlpha(int color, float alpha) {
      int a = (int)((color >>> 24) * Math.max(0.0F, Math.min(1.0F, alpha)));
      return a << 24 | color & 0xFFFFFF;
   }

   public static int lerpColor(int a, int b, float t) {
      int aa = a >>> 24, ar = a >> 16 & 255, ag = a >> 8 & 255, ab = a & 255;
      int ba = b >>> 24, br = b >> 16 & 255, bg = b >> 8 & 255, bb = b & 255;
      return (int)(aa + (ba - aa) * t) << 24 | (int)(ar + (br - ar) * t) << 16 | (int)(ag + (bg - ag) * t) << 8 | (int)(ab + (bb - ab) * t);
   }

   public static void smallText(GuiGraphics ctx, Font tr, String text, float x, float y, int color, float scale, boolean shadow) {
      ctx.pose().pushMatrix();
      ctx.pose().translate(x, y);
      ctx.pose().scale(scale, scale);
      ctx.drawString(tr, text, 0, 0, color, shadow);
      ctx.pose().popMatrix();
   }

   public static void outline(GuiGraphics ctx, int x1, int y1, int x2, int y2, int color) {
      ctx.fill(x1, y1, x2, y1 + 1, color);
      ctx.fill(x1, y2 - 1, x2, y2, color);
      ctx.fill(x1, y1 + 1, x1 + 1, y2 - 1, color);
      ctx.fill(x2 - 1, y1 + 1, x2, y2 - 1, color);
   }

   public static void item(GuiGraphics ctx, Item item, int x, int y) {
      ctx.renderItem(new ItemStack(item), x, y);
   }
}
