package com.astra.gui;

import com.astra.compat.Gui;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.Identifier;

/**
 * The style card look: a soft dark stage (gradient), an accent glow rising from the bottom on the
 * picked or hovered card, a round white light behind the item, the item floating up and down (and
 * rocking a little under the mouse), and glass on top: a light top edge and a shine running over the
 * hovered card.
 */
public final class PreviewMotion {
   private static Identifier spot;

   private PreviewMotion() {
   }

   /** The stage behind a preview, in (x, y, w, h), with the soft light behind the item. hover: 0..1. */
   public static void stage(GuiGraphics c, int x, int y, int w, int h, float hover, boolean active) {
      // One look for every card: the shared card preview stage (see docs/previews.md).
      com.astra.studio.preview.CardPreview.stage(c, x, y, w, h, hover, active, com.astra.MenuTheme.accent(), true);
   }

   /** Draws the preview picture in (x, y, w, h) floating; t: seconds, hover: 0..1. */
   public static void draw(GuiGraphics c, Identifier id, int x, int y, int w, int h, int texW, int texH, int tint, double t, int seed, boolean lively) {
      float hover = lively ? 1.0F : 0.0F;
      float bob = (float)Math.sin(t * 2.0) * 1.5F;
      float tilt = (float)Math.sin(t * 2.6) * 0.12F * hover;
      Gui.push(c);
      Gui.translate(c, x + w / 2.0F, y + h / 2.0F + bob);
      c.pose().rotate(tilt);
      Gui.texture(c, id, -w / 2, -h / 2, w, h, texW, texH, tint);
      Gui.pop(c);
   }

   /** Glass over a card: a light band at the top, a bright top edge, and a shine passing on hover. */
   public static void glass(GuiGraphics c, int x1, int y1, int x2, int y2, boolean hover) {
      int w = x2 - x1;
      int h = y2 - y1;
      if (w < 8 || h < 8) {
         return;
      }

      int top = Math.round(255.0F * 0.16F * 0.8F);
      int hh = Math.max(3, Math.min(24, Math.round(h * 0.5F)));
      c.fillGradient(x1 + 2, y1 + 2, x2 - 2, y1 + hh, Math.round(top * (1.0F - 2.0F / hh)) << 24 | 0xFFFFFF, 0x00FFFFFF);
      c.fill(x1 + 2, y1 + 1, x2 - 2, y1 + 2, Math.min(255, Math.round(top * 1.7F)) << 24 | 0xFFFFFF);
      if (!hover) {
         return;
      }

      float tt = (System.currentTimeMillis() % 1600L) / 1600.0F;
      int band = Math.max(14, Math.min(44, w / 4));
      int bx = x1 - band + Math.round(tt * (w + band));
      int ga = Math.round(56.0F * 0.8F);
      c.enableScissor(x1 + 1, y1 + 2, x2 - 1, y2 - 2);
      hGradient(c, bx, y1, bx + band / 2, y2, 0x00FFFFFF, ga << 24 | 0xFFFFFF);
      hGradient(c, bx + band / 2, y1, bx + band, y2, ga << 24 | 0xFFFFFF, 0x00FFFFFF);
      c.disableScissor();
   }

   private static void hGradient(GuiGraphics c, int x1, int y1, int x2, int y2, int from, int to) {
      int n = Math.max(1, x2 - x1);
      for (int i = 0; i < n; i++) {
         float k = n == 1 ? 0.0F : i / (float)(n - 1);
         int a = Math.round((from >>> 24) + ((to >>> 24) - (from >>> 24)) * k);
         c.fill(x1 + i, y1, x1 + i + 1, y2, a << 24 | (to & 0xFFFFFF));
      }
   }

   /** A soft round light (white, fading out smoothly to the edge). */
   private static Identifier spot() {
      if (spot == null) {
         NativeImage img = new NativeImage(64, 64, true);
         float cc = 31.5F;
         for (int py = 0; py < 64; py++) {
            for (int px = 0; px < 64; px++) {
               float d = (float)Math.sqrt((px - cc) * (px - cc) + (py - cc) * (py - cc)) / 32.0F;
               float a = Math.max(0.0F, 1.0F - d);
               a = a * a * (3.0F - 2.0F * a);
               Gui.setPx(img, px, py, Math.round(a * 255.0F) << 24 | 0xFFFFFF);
            }
         }

         spot = Identifier.fromNamespaceAndPath("astra", "preview/spot");
         Minecraft.getInstance().getTextureManager().register(spot, Gui.dynamicTexture("Astra preview spot", img));
      }

      return spot;
   }

   /** Kept for callers from before: nothing to free any more. */
   public static void release() {
   }
}
