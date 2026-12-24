package com.astra.studio.ui;

import java.awt.Color;
import com.astra.studio.compat.Compat;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

public final class ColorWheel {
   private static final Identifier TEX = Identifier.fromNamespaceAndPath("astrax", "color_wheel");
   private static final int RES = 128;
   public static final int GAP = 6;
   public static final int BAR = 10;
   private static boolean registered;

   private static void ensure() {
      if (!registered) {
         registered = true;
         NativeImage img = new NativeImage(128, 128, false);
         double c = 63.5;

         for (int y = 0; y < 128; y++) {
            for (int x = 0; x < 128; x++) {
               double dx = x - c;
               double dy = y - c;
               double r = Math.sqrt(dx * dx + dy * dy) / c;
               if (r > 1.0) {
                  img.setPixel(x, y, 0);
               } else {
                  float hue = (float)((Math.atan2(dy, dx) / (Math.PI * 2) + 1.0) % 1.0);
                  int rgb = Color.HSBtoRGB(hue, (float)Math.min(1.0, r), 1.0F) & 16777215;
                  int alpha = r > 0.97 ? (int)Math.round(255.0 * (1.0 - (r - 0.97) / 0.03)) : 255;
                  img.setPixel(x, y, alpha << 24 | rgb);
               }
            }
         }

         Minecraft.getInstance().getTextureManager().register(TEX, Compat.previewTexture("color wheel", img));
      }
   }

   public static void icon(GuiGraphics ctx, int x, int y, int size) {
      ensure();
      ctx.blit(RenderPipelines.GUI_TEXTURED, TEX, x, y, 0.0F, 0.0F, size, size, 128, 128, 128, 128);
   }

   public static void draw(GuiGraphics ctx, int x, int y, int size, int color) {
      ensure();
      float[] hsb = hsb(color);
      ctx.blit(RenderPipelines.GUI_TEXTURED, TEX, x, y, 0.0F, 0.0F, size, size, 128, 128, 128, 128);
      if (hsb[2] < 0.99F) {
         int a = Math.round((1.0F - hsb[2]) * 200.0F);
         int r = size / 2;
         int cx = x + r;
         int cy = y + r;

         for (int dy = -r; dy < r; dy++) {
            int half = (int)Math.round(Math.sqrt(Math.max(0.0, r * r - (dy + 0.5) * (dy + 0.5))));
            ctx.fill(cx - half, cy + dy, cx + half, cy + dy + 1, a << 24);
         }
      }

      double ang = hsb[0] * 2.0F * Math.PI;
      double rad = hsb[1] * (size / 2.0 - 1.0);
      int mx = x + size / 2 + (int)Math.round(Math.cos(ang) * rad);
      int my = y + size / 2 + (int)Math.round(Math.sin(ang) * rad);
      ctx.fill(mx - 3, my - 3, mx + 4, my + 4, -16777216);
      ctx.fill(mx - 2, my - 2, mx + 3, my + 3, -1);
      ctx.fill(mx - 1, my - 1, mx + 2, my + 2, color | 0xFF000000);
      int bx = x + size + 6;
      int top = Color.HSBtoRGB(hsb[0], hsb[1], 1.0F) | 0xFF000000;
      ctx.fill(bx - 1, y - 1, bx + 10 + 1, y + size + 1, 1627389951);
      ctx.fillGradient(bx, y, bx + 10, y + size, top, -16777216);
      int vy = y + Math.round((1.0F - hsb[2]) * (size - 1));
      ctx.fill(bx - 2, vy - 1, bx + 10 + 2, vy + 2, -1);
      ctx.fill(bx - 1, vy, bx + 10 + 1, vy + 1, -16777216);
   }

   public static int width(int size) {
      return size + 6 + 10;
   }

   public static int part(double mx, double my, int x, int y, int size) {
      double r = size / 2.0;
      double dx = mx - (x + r);
      double dy = my - (y + r);
      if (dx * dx + dy * dy <= (r + 2.0) * (r + 2.0)) {
         return 0;
      } else {
         int bx = x + size + 6;
         return mx >= bx - 2 && mx < bx + 10 + 2 && my >= y - 2 && my < y + size + 2 ? 1 : -1;
      }
   }

   public static int pick(int part, double mx, double my, int x, int y, int size, int color) {
      float[] hsb = hsb(color);
      if (part == 0) {
         double r = size / 2.0;
         double dx = mx - (x + r);
         double dy = my - (y + r);
         float hue = (float)((Math.atan2(dy, dx) / (Math.PI * 2) + 1.0) % 1.0);
         float sat = (float)Math.min(1.0, Math.sqrt(dx * dx + dy * dy) / (r - 1.0));
         float val = hsb[2] < 0.15F ? 1.0F : hsb[2];
         return Color.HSBtoRGB(hue, sat, val) | 0xFF000000;
      } else {
         float val = (float)Math.max(0.0, Math.min(1.0, 1.0 - (my - y) / (size - 1)));
         return Color.HSBtoRGB(hsb[0], hsb[1], val) | 0xFF000000;
      }
   }

   private static float[] hsb(int color) {
      return Color.RGBtoHSB(color >> 16 & 0xFF, color >> 8 & 0xFF, color & 0xFF, null);
   }

   private ColorWheel() {
   }
}
