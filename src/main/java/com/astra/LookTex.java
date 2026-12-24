package com.astra;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/**
 * Textures for the Renders looks, laid out like a player skin: every face of every body part knows how far
 * each texel is from the face's edge and how high up on the body it sits. So a look can light up only the
 * edges (a clean thin outline of each part), fade softly from the edges inwards (a glow with no flat
 * patches), or run patterns across the whole body (scan lines that go straight across, a gradient from head
 * to feet). Static textures are made once; animated ones are redrawn at most 20 times a second and only
 * while a look that uses them is on screen. All shared by every player: nothing is made per player.
 */
final class LookTex {
   static final int LINES = 0;
   static final int SOFT = 1;
   static final int RIM = 2;
   static final int GRID = 3;
   static final int HOLO = 4;
   static final int STARS = 5;
   static final int ENERGY = 6;
   static final int PULSE = 7;
   static final int RAINBOW = 8;
   static final int GRADIENT = 9;
   private static final int KINDS = 10;
   /** Texels per skin pixel: fine for the static ones (thin lines), coarser for the animated ones (cheap to redraw). */
   private static final int FINE = 4;
   private static final int COARSE = 2;

   /**
    * The boxes of Astra's shell model (GlowFeature) and of the first-person arm: u, v, width, height, depth on the
    * 64 x 64 skin, and the top of the box on a body 32 pixels high (0 = top of the head).
    */
   private static final int[][] BOXES = {
      {0, 0, 8, 8, 8, 0},     // head
      {16, 16, 8, 12, 4, 8},  // body
      {40, 16, 4, 12, 4, 8},  // right arm
      {32, 48, 4, 12, 4, 8},  // left arm
      {32, 0, 3, 12, 4, 8},   // right arm, slim (shell only, on the free hat area)
      {48, 0, 3, 12, 4, 8},   // left arm, slim
      {0, 16, 4, 6, 4, 20},   // right thigh
      {0, 32, 4, 6, 4, 26},   // right shin (shell only, on the free pants area)
      {16, 48, 4, 6, 4, 20},  // left thigh
      {0, 48, 4, 6, 4, 26}};  // left shin

   /** Where the slim arms and the shins of the shell model sit on the texture. */
   static final int SLIM_RIGHT_U = 32;
   static final int SLIM_RIGHT_V = 0;
   static final int SLIM_LEFT_U = 48;
   static final int SLIM_LEFT_V = 0;
   static final int RIGHT_SHIN_V = 32;
   static final int LEFT_SHIN_U = 0;
   static final int LEFT_SHIN_V = 48;

   /** Per texel at one resolution: distance to the face's edge (skin pixels, -1 = unused), height 0..32, the way around the part, x / y on the face (skin pixels). */
   private record Map(int size, float[] edge, float[] height, float[] around, float[] fx, float[] fy) {
   }

   private static Map fine;
   private static Map coarse;
   private static final Identifier[] IDS = new Identifier[KINDS];
   private static final DynamicTexture[] TEX = new DynamicTexture[KINDS];
   private static final long[] AT = new long[KINDS];
   private static final int[] KEY = new int[KINDS];

   private LookTex() {
   }

   private static Map map(int res) {
      int n = 64 * res;
      float[] edge = new float[n * n];
      float[] height = new float[n * n];
      float[] around = new float[n * n];
      float[] fx = new float[n * n];
      float[] fy = new float[n * n];
      java.util.Arrays.fill(edge, -1.0F);
      for (int[] b : BOXES) {
         int u = b[0];
         int v = b[1];
         int w = b[2];
         int h = b[3];
         int d = b[4];
         int top = b[5];
         // the two caps (top, bottom), then the four sides unrolled around the part
         face(res, n, edge, height, around, fx, fy, u + d, v, w, d, top, top);
         face(res, n, edge, height, around, fx, fy, u + d + w, v, w, d, top + h, top + h);
         face(res, n, edge, height, around, fx, fy, u, v + d, 2 * (d + w), h, top, top + h);
      }

      // the sides were filled as one strip: give each of the four sides its own edges
      for (int[] b : BOXES) {
         int u = b[0];
         int v = b[1] + b[4];
         int w = b[2];
         int h = b[3];
         int d = b[4];
         int[] xs = {u, u + d, u + d + w, u + 2 * d + w, u + 2 * d + 2 * w};
         for (int s = 0; s < 4; s++) {
            for (int ty = v * res; ty < (v + h) * res; ty++) {
               for (int tx = xs[s] * res; tx < xs[s + 1] * res; tx++) {
                  float lx = (tx + 0.5F) / res - xs[s];
                  float ly = (ty + 0.5F) / res - v;
                  float fw = xs[s + 1] - xs[s];
                  int i = ty * n + tx;
                  edge[i] = Math.min(Math.min(lx, fw - lx), Math.min(ly, h - ly));
                  fx[i] = lx;
                  fy[i] = ly;
               }
            }
         }
      }

      return new Map(n, edge, height, around, fx, fy);
   }

   /** Fills one rectangle: heights from y0 (top row) to y1 (bottom row); around = the x inside the rectangle. */
   private static void face(int res, int n, float[] edge, float[] height, float[] around, float[] fx, float[] fy, int x, int y, int w, int h, float y0, float y1) {
      for (int ty = y * res; ty < (y + h) * res; ty++) {
         for (int tx = x * res; tx < (x + w) * res; tx++) {
            float lx = (tx + 0.5F) / res - x;
            float ly = (ty + 0.5F) / res - y;
            int i = ty * n + tx;
            edge[i] = Math.min(Math.min(lx, w - lx), Math.min(ly, h - ly));
            height[i] = y0 + (y1 - y0) * ly / h;
            around[i] = lx;
            fx[i] = lx;
            fy[i] = ly;
         }
      }
   }

   private static boolean animated(int kind) {
      return kind >= HOLO;
   }

   /** The texture for a look, redrawn first when it moves (or its colours changed). Render thread only. */
   static Identifier get(int kind, int c1, int c2) {
      boolean anim = animated(kind);
      if (IDS[kind] == null) {
         int res = anim ? COARSE : FINE;
         if (anim && coarse == null) {
            coarse = map(COARSE);
         } else if (!anim && fine == null) {
            fine = map(FINE);
         }

         int n = 64 * res;
         NativeImage img = new NativeImage(n, n, true);
         TEX[kind] = (DynamicTexture)com.astra.studio.compat.Compat.smoothTexture("look " + kind, img);
         IDS[kind] = Identifier.fromNamespaceAndPath("astra", "looks_tex_" + kind);
         Minecraft.getInstance().getTextureManager().register(IDS[kind], TEX[kind]);
         AT[kind] = 0L;
         KEY[kind] = 0;
         if (!anim) {
            draw(kind, 0.0F, c1, c2);
         }
      }

      if (anim) {
         long now = System.currentTimeMillis();
         int key = c1 * 31 + c2;
         if (now - AT[kind] >= 50L || key != KEY[kind]) {
            AT[kind] = now;
            KEY[kind] = key;
            draw(kind, (now % 3_600_000L) / 1000.0F, c1, c2);
         }
      }

      return IDS[kind];
   }

   private static float line(float d, float w) {
      // a crisp line w pixels wide on the edge, anti-aliased over a quarter pixel
      return Mth.clamp((w - d) / 0.25F + 0.5F, 0.0F, 1.0F);
   }

   private static float hash(int x, int y) {
      int h = x * 374761393 + y * 668265263;
      h = (h ^ h >>> 13) * 1274126177;
      return ((h ^ h >>> 16) & 0xFFFF) / 65535.0F;
   }

   private static void draw(int kind, float t, int c1, int c2) {
      NativeImage img = TEX[kind].getPixels();
      if (img == null) {
         return;
      }

      Map m = animated(kind) ? coarse : fine;
      int n = m.size();
      float sweep = Mth.frac(t * 0.28F) * 44.0F - 6.0F;
      float band = Mth.frac(t * 0.45F) * 40.0F - 4.0F;
      int glitchRow = hash((int)(t * 7.0F), 3) > 0.7F ? (int)(hash((int)(t * 7.0F), 9) * 32.0F) : -10;
      for (int i = 0; i < n * n; i++) {
         float d = m.edge()[i];
         int x = i % n;
         int y = i / n;
         if (d < 0.0F) {
            com.astra.compat.Gui.setPx(img, x, y, 0);
            continue;
         }

         float hy = m.height()[i];
         float ar = m.around()[i];
         float a;
         int rgb = 0xFFFFFF;
         switch (kind) {
            case LINES -> a = Math.max(line(d, 0.32F), 0.30F * (float)Math.exp(-d * 2.2F));
            case SOFT -> a = 0.06F + 0.94F * (float)Math.exp(-d * 0.75F);
            case RIM -> a = 0.02F + 0.98F * (float)Math.exp(-d * 1.5F);
            case GRID -> {
               // a thin line every 2 skin pixels across each face, the part's own edges brighter
               float px = m.fx()[i];
               float py = m.fy()[i];
               float gd = Math.min(Math.abs(px - Math.round(px / 2.0F) * 2.0F), Math.abs(py - Math.round(py / 2.0F) * 2.0F));
               a = Math.max(line(d, 0.3F), 0.55F * line(gd, 0.12F)) + 0.04F;
            }
            case HOLO -> {
               float scan = (float)Math.pow(0.5F + 0.5F * Mth.sin(hy * 2.4F - t * 7.0F), 6.0) * 0.55F;
               float sw = (float)Math.exp(-(hy - sweep) * (hy - sweep) / 2.5F) * 0.9F;
               float gl = (int)hy == glitchRow ? 0.45F : 0.0F;
               a = 0.10F + scan + sw + gl + 0.6F * line(d, 0.35F);
            }
            case STARS -> {
               int sx = Math.floorMod(x + (int)(t * 3.0F), n);
               float h = hash(sx, y);
               float star = h > 0.965F ? 0.55F + 0.45F * Mth.sin(t * 3.0F + h * 60.0F) : h > 0.75F ? 0.07F : 0.0F;
               a = star + 0.35F * (float)Math.exp(-d * 1.6F);
            }
            case ENERGY -> {
               float v = Mth.sin(ar * 0.55F + t * 2.6F + Mth.sin(hy * 0.42F - t * 1.3F) * 2.0F) + Mth.sin(hy * 0.5F - t * 2.1F + Mth.sin(ar * 0.3F + t) * 1.5F);
               float b = Math.max(0.0F, 1.0F - Math.abs(v) * 0.85F);
               a = b * b * b * 0.95F + 0.25F * (float)Math.exp(-d * 1.4F);
            }
            case PULSE -> {
               float k = (float)Math.exp(-(hy - (32.0F - band)) * (hy - (32.0F - band)) / 5.0F);
               a = 0.08F + 0.85F * k + 0.45F * (float)Math.exp(-d * 1.3F);
            }
            case RAINBOW -> {
               rgb = Mth.hsvToRgb(Mth.frac(hy / 32.0F * 0.85F + ar * 0.012F - t * 0.25F), 0.78F, 1.0F);
               a = 0.10F + Math.max(line(d, 0.4F), 0.7F * (float)Math.exp(-d * 1.1F));
            }
            default -> {
               // GRADIENT: head in the first colour, feet in the second, the middle drifting slowly
               float f = Mth.clamp(hy / 32.0F + 0.18F * Mth.sin(t * 0.9F), 0.0F, 1.0F);
               f = f * f * (3.0F - 2.0F * f);
               rgb = lerp(c1, c2, f);
               a = 0.10F + Math.max(line(d, 0.4F), 0.7F * (float)Math.exp(-d * 1.1F));
            }
         }

         int al = Math.round(Mth.clamp(a, 0.0F, 1.0F) * 255.0F);
         com.astra.compat.Gui.setPx(img, x, y, al << 24 | rgb & 0xFFFFFF);
      }

      TEX[kind].upload();
   }

   private static int lerp(int a, int b, float k) {
      int r = (int)((a >> 16 & 255) + ((b >> 16 & 255) - (a >> 16 & 255)) * k);
      int g = (int)((a >> 8 & 255) + ((b >> 8 & 255) - (a >> 8 & 255)) * k);
      int bl = (int)((a & 255) + ((b & 255) - (a & 255)) * k);
      return r << 16 | g << 8 | bl;
   }
}
