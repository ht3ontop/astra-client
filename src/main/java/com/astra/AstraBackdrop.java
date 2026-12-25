package com.astra;

import com.astra.compat.Gui;
import com.astra.compat.QuadBatch;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;

/**
 * Astra's own calm background for menus without a world (server list, options, world list ...): dark navy with
 * a few slow, soft cyan / blue light blobs, a faint drifting grid and a large faint blade-A watermark.
 * Light on the GPU: a handful of batched quads per frame (one textured batch for the blobs, one for the grid,
 * one for the logo), no blur, no per-pixel work after the 128x128 blob texture is made once.
 * Turned off with MenuTheme.menuBackdrop; also pickable as the title screen background (AuroraScene "Astra").
 */
public final class AstraBackdrop {
   private static final Identifier BLOB = Identifier.fromNamespaceAndPath("astra", "menu_backdrop_blob");
   private static final Identifier LOGO = Identifier.fromNamespaceAndPath("astra", "textures/ui/logo_white.png");
   private static final int BLOB_SIZE = 128;
   private static final int LOGO_SIZE = 512;
   private static final QuadBatch BLOBS = new QuadBatch();
   private static final QuadBatch GRID = new QuadBatch();
   private static final QuadBatch MARK = new QuadBatch();
   /** x, y (0..1 centre), size (of max(w, h)), speed x, speed y, phase, colour (rgb), alpha (0..255). */
   private static final float[][] LIGHTS = {
      {0.22F, 0.30F, 0.95F, 0.021F, 0.017F, 0.0F, 0x8FE4FF, 46.0F},
      {0.80F, 0.72F, 1.05F, 0.016F, 0.023F, 2.1F, 0x3D6BFF, 54.0F},
      {0.62F, 0.18F, 0.75F, 0.027F, 0.012F, 4.0F, 0x2DD4D4, 30.0F},
      {0.12F, 0.86F, 0.80F, 0.013F, 0.026F, 5.3F, 0x7B8CFF, 34.0F}
   };
   private static boolean blobMade;
   private static boolean blobFailed;

   private AstraBackdrop() {
   }

   /** True when this screen gets the Astra background instead of the panorama (no world, not the title screen). */
   public static boolean covers(Screen screen) {
      return MenuTheme.menuBackdrop() && Minecraft.getInstance().level == null && !(screen instanceof TitleScreen);
   }

   /** The full background for a w x h area (with the faint logo watermark). */
   public static void render(GuiGraphics ctx, int w, int h) {
      render(ctx, w, h, true);
   }

   public static void render(GuiGraphics ctx, int w, int h, boolean watermark) {
      double t = Util.getMillis() / 1000.0;
      // Base: deep navy to graphite.
      ctx.fillGradient(0, 0, w, h, 0xFF070B16, 0xFF0B1322);
      lights(ctx, w, h, t);
      grid(ctx, w, h, t);
      if (watermark && Watermarks.shown()) {
         logo(ctx, w, h, t);
      }

      // Darker top and bottom edges: titles and the bottom buttons stay easy to read.
      int edge = Math.max(4, h / 4);
      ctx.fillGradient(0, 0, w, edge, 0x58000000, 0x00000000);
      ctx.fillGradient(0, h - edge, w, h, 0x00000000, 0x66000000);
   }

   private static void lights(GuiGraphics ctx, int w, int h, double t) {
      if (!ensureBlob()) {
         return;
      }

      float big = Math.max(w, h);
      for (float[] l : LIGHTS) {
         float cx = (float)(l[0] + Math.sin(t * l[3] * 6.2831 + l[5]) * 0.10) * w;
         float cy = (float)(l[1] + Math.cos(t * l[4] * 6.2831 + l[5] * 1.3) * 0.10) * h;
         float size = big * l[2] * (float)(1.0 + Math.sin(t * 0.11 + l[5]) * 0.06);
         int a = Math.round(l[7] * (float)(0.85 + 0.15 * Math.sin(t * 0.23 + l[5] * 2.0)));
         int half = Math.round(size / 2.0F);
         BLOBS.region(Math.round(cx) - half, Math.round(cy) - half, half * 2, half * 2, 0.0F, 0.0F, BLOB_SIZE, BLOB_SIZE, BLOB_SIZE, BLOB_SIZE,
            a << 24 | (int)l[6]);
      }

      BLOBS.submit(ctx, BLOB);
   }

   /** A faint cyan grid, stronger towards the bottom, drifting slowly downwards. */
   private static void grid(GuiGraphics ctx, int w, int h, double t) {
      int step = Math.max(6, h / 11);
      int peak = 0x12;
      int rgb = 0x8FE4FF;
      int shift = (int)(t * 3.0 % step);
      for (int x = (int)(-(t * 1.2) % step); x < w; x += step) {
         if (x >= 0) {
            GRID.gradient(x, 0, x + 1, h, rgb, peak << 24 | rgb);
         }
      }

      for (int y = shift; y < h; y += step) {
         int a = Math.round(peak * Math.min(1.0F, Math.max(0.0F, (float)y / h)));
         if (a > 0) {
            GRID.fill(0, y, w, y + 1, a << 24 | rgb);
         }
      }

      GRID.submit(ctx);
   }

   /** The blade A, large and very faint, right of centre and partly off screen. */
   private static void logo(GuiGraphics ctx, int w, int h, double t) {
      int size = Math.round(Math.min(h * 0.95F, w * 0.6F));
      if (size < 8) {
         return;
      }

      int x = w - Math.round(size * 0.80F);
      int y = (h - size) / 2 + (int)Math.round(Math.sin(t * 0.21) * h * 0.012);
      int a = Math.round(255.0F * (float)(0.045 + 0.012 * Math.sin(t * 0.45)));
      MARK.region(x, y, size, size, 0.0F, 0.0F, LOGO_SIZE, LOGO_SIZE, LOGO_SIZE, LOGO_SIZE, a << 24 | 0xBFEFFF);
      MARK.submit(ctx, LOGO);
   }

   /** A white disc whose alpha falls off smoothly from the centre: tinted and stretched for every light. */
   private static boolean ensureBlob() {
      if (blobMade || blobFailed) {
         return blobMade;
      }

      try {
         NativeImage img = new NativeImage(BLOB_SIZE, BLOB_SIZE, true);
         float c = (BLOB_SIZE - 1) / 2.0F;
         for (int y = 0; y < BLOB_SIZE; y++) {
            for (int x = 0; x < BLOB_SIZE; x++) {
               float dx = (x - c) / c;
               float dy = (y - c) / c;
               float r2 = Math.min(1.0F, dx * dx + dy * dy);
               float a = (float)Math.pow(1.0F - r2, 2.4);
               Gui.setPx(img, x, y, Math.round(a * 255.0F) << 24 | 0xFFFFFF);
            }
         }

         DynamicTexture tex = Gui.dynamicTexture("Astra menu background", img);
         Minecraft.getInstance().getTextureManager().register(BLOB, tex);
         blobMade = true;
      } catch (Exception e) {
         AstraClient.LOGGER.warn("Couldn't make the menu background texture: {}", e.toString());
         blobFailed = true;
         return false;
      }

      return true;
   }
}
