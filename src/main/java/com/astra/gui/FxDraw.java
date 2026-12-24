package com.astra.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

/**
 * Soft light for the effect previews: round glows, soft beams and smooth rings, each one textured quad
 * (scaled and turned with the pose), so they are smooth at any size and cost far less than rows of
 * square fill() dots.
 */
public final class FxDraw {
   private static Identifier glow;
   private static Identifier ring;
   private static Identifier ringSoft;
   private static Identifier line;

   private FxDraw() {
   }

   private static Identifier tex(String name, int size, java.util.function.DoubleBinaryOperator alpha) {
      com.mojang.blaze3d.platform.NativeImage img = new com.mojang.blaze3d.platform.NativeImage(size, size, true);
      for (int y = 0; y < size; y++) {
         for (int x = 0; x < size; x++) {
            double px = (x + 0.5) / size * 2.0 - 1.0;
            double py = (y + 0.5) / size * 2.0 - 1.0;
            double a = Math.max(0.0, Math.min(1.0, alpha.applyAsDouble(px, py)));
            com.astra.compat.Gui.setPx(img, x, y, (int)Math.round(a * 255.0) << 24 | 0xFFFFFF);
         }
      }

      Identifier id = Identifier.fromNamespaceAndPath("astra", "fxdraw/" + name);
      Minecraft.getInstance().getTextureManager().register(id, com.astra.studio.compat.Compat.smoothTexture("fx " + name, img));
      return id;
   }

   private static Identifier glowTex() {
      if (glow == null) {
         // bright middle, long soft tail (like light, not a disc)
         glow = tex("glow", 64, (x, y) -> {
            double r = Math.sqrt(x * x + y * y);
            double f = Math.max(0.0, 1.0 - r);
            return f * f * (0.35 + 0.65 * f * f) * 1.0 + Math.exp(-r * r * 30.0) * 0.6;
         });
      }

      return glow;
   }

   /** Soft across, flat along (fading only at the very ends), so beams joined end to end make one smooth line. */
   private static Identifier lineTex() {
      if (line == null) {
         line = tex("line", 64, (x, y) -> {
            double end = Math.min(1.0, (1.0 - Math.abs(x)) / 0.25);
            double across = Math.exp(-y * y * 5.0) * (0.55 + 0.45 * Math.exp(-y * y * 40.0));
            return across * end;
         });
      }

      return line;
   }

   private static Identifier ringTex(boolean soft) {
      if (soft ? ringSoft == null : ring == null) {
         Identifier id = tex(soft ? "ring_soft" : "ring", 128, (x, y) -> {
            double r = Math.sqrt(x * x + y * y);
            double d = Math.abs(r - 0.9) / (soft ? 0.09 : 0.035);
            return Math.exp(-d * d) + (soft ? 0.0 : 0.25 * Math.exp(-Math.pow((r - 0.9) / 0.09, 2)));
         });
         if (soft) {
            ringSoft = id;
         } else {
            ring = id;
         }
      }

      return soft ? ringSoft : ring;
   }

   private static int argb(float a, int rgb) {
      return Math.round(Math.max(0.0F, Math.min(1.0F, a)) * 255.0F) << 24 | rgb & 0xFFFFFF;
   }

   /** A round soft glow of radius r around (x, y). */
   public static void glow(GuiGraphics c, float x, float y, float r, float a, int rgb) {
      if (a < 0.02F || r < 0.3F) {
         return;
      }

      c.pose().pushMatrix();
      c.pose().translate(x - r, y - r);
      c.pose().scale(r / 32.0F, r / 32.0F);
      c.blit(RenderPipelines.GUI_TEXTURED, glowTex(), 0, 0, 0.0F, 0.0F, 64, 64, 64, 64, 64, 64, argb(a, rgb));
      c.pose().popMatrix();
   }

   /** A glowing spark: a soft halo in the colour and a small white-hot middle. */
   public static void spark(GuiGraphics c, float x, float y, float r, float a, int rgb) {
      glow(c, x, y, r * 2.2F, a * 0.55F, rgb);
      glow(c, x, y, r * 0.9F, a, lighten(rgb, 0.65F));
   }

   /** An oval of soft light (ellipse glow), e.g. light pooled on the floor. */
   public static void oval(GuiGraphics c, float x, float y, float rx, float ry, float a, int rgb) {
      if (a < 0.02F || rx < 0.3F || ry < 0.3F) {
         return;
      }

      c.pose().pushMatrix();
      c.pose().translate(x - rx, y - ry);
      c.pose().scale(rx / 32.0F, ry / 32.0F);
      c.blit(RenderPipelines.GUI_TEXTURED, glowTex(), 0, 0, 0.0F, 0.0F, 64, 64, 64, 64, 64, 64, argb(a, rgb));
      c.pose().popMatrix();
   }

   /** A soft beam from a to b, w thick: a wide faint glow and a thin bright core. */
   public static void beam(GuiGraphics c, float ax, float ay, float bx, float by, float w, float a, int rgb) {
      float len = (float)Math.hypot(bx - ax, by - ay);
      if (a < 0.02F || len < 0.2F) {
         return;
      }

      float ang = (float)Math.atan2(by - ay, bx - ax);
      stroke(c, ax, ay, len, ang, w * 2.4F, a * 0.45F, rgb);
      stroke(c, ax, ay, len, ang, Math.max(0.8F, w * 0.8F), a, lighten(rgb, 0.55F));
   }

   private static void stroke(GuiGraphics c, float ax, float ay, float len, float ang, float w, float a, int rgb) {
      c.pose().pushMatrix();
      c.pose().translate(ax, ay);
      c.pose().rotate(ang);
      // the glow stretched along the line, a little past both ends so joints stay smooth
      // the end fades are centred on the end points: neighbours cross-fade into one even line
      float pad = len * 0.0715F;
      c.pose().translate(-pad, -w);
      c.pose().scale((len + pad * 2.0F) / 64.0F, w * 2.0F / 64.0F);
      c.blit(RenderPipelines.GUI_TEXTURED, lineTex(), 0, 0, 0.0F, 0.0F, 64, 64, 64, 64, 64, 64, argb(a, rgb));
      c.pose().popMatrix();
   }

   /** A smooth ring (ellipse rx x ry): one quad. soft = a wide, blurry ring (a shock front). */
   public static void ring(GuiGraphics c, float cx, float cy, float rx, float ry, float a, int rgb, boolean soft) {
      if (a < 0.02F || rx < 0.5F) {
         return;
      }

      float sx = rx / 0.9F;
      float sy = ry / 0.9F;
      c.pose().pushMatrix();
      c.pose().translate(cx - sx, cy - sy);
      c.pose().scale(sx / 64.0F, sy / 64.0F);
      c.blit(RenderPipelines.GUI_TEXTURED, ringTex(soft), 0, 0, 0.0F, 0.0F, 128, 128, 128, 128, 128, 128, argb(a, rgb));
      c.pose().popMatrix();
   }

   static int lighten(int rgb, float k) {
      int r = rgb >> 16 & 255;
      int g = rgb >> 8 & 255;
      int b = rgb & 255;
      return (int)(r + (255 - r) * k) << 16 | (int)(g + (255 - g) * k) << 8 | (int)(b + (255 - b) * k);
   }

   /** "Off" chip in the corner and the whole window dimmed: shows what you would get, clearly not switched on. */
   public static void off(GuiGraphics c, net.minecraft.client.gui.Font font, int x0, int y0, int x1, int y1) {
      c.fill(x0, y0, x1, y1, 0x58000000);
      String s = "Off";
      int w = font.width(s) + 10;
      AstraScreen.round(c, x0 + 4, y0 + 4, w, 11, 0xC0101018);
      c.drawString(font, s, x0 + 9, y0 + 6, 0xFFB8BCC8, false);
   }
}
