package com.astra.studio.view;

import java.awt.Color;
import com.astra.studio.access.AccessControl;
import com.astra.studio.compat.Compat;
import com.astra.studio.config.ModConfig;
import com.astra.studio.perf.FpsSaver;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.util.Util;
import net.minecraft.client.Minecraft;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;

public final class Aurora {
   private static final int SEGMENTS = 72;
   private static float fade;
   private static long lastFrame;
   private static float pTime;
   private static float pR;
   private static float pStrength;
   private static float pSize;
   private static float pHeight;
   private static int pBands;
   private static final float[] BIG_NEAR = new float[]{0.7F, 0.38F, 0.95F, 0.28F, 0.55F};
   public static boolean noCullForTest;
   private static final boolean[] EDGE_IN = new boolean[73];
   private static final float[][] Q = new float[4][6];
   private static final int[] QC = new int[4];
   private static final float[] XS = new float[73];
   private static final float[] ZS = new float[73];
   private static final float[] YS = new float[73];
   private static final float[] HS = new float[73];
   private static final float[] ALPHA = new float[73];
   private static final float[] HUE = new float[73];
   private static final int[][] COLS = new int[5][73];
   private static final boolean[][] OUT = new boolean[5][73];
   private static final boolean[][] VIS = new boolean[4][72];
   private static final float[][] SEAM = new float[2][6];
   private static final float[][] PART = new float[4][];
   private static final int[] PART_C = new int[4];
   private static final int[] NATURAL = new int[]{3080074, 3073746, 3965695, 10112511};
   private static final int[] NATURAL_BIG = new int[]{4063156, 3138544, 8154111, 13921279};
   private static final float[] ROW_Y = new float[]{0.0F, 0.4F, 1.0F};
   private static final float[] ROW_V = new float[]{1.0F, 0.6F, 0.0F};
   private static final float[] ROW_Y_BIG = new float[]{0.0F, 0.1F, 0.3F, 0.6F, 1.0F};
   private static final float[] ROW_V_BIG = new float[]{1.0F, 0.94F, 0.85F, 0.68F, 0.1F};

   public static boolean active() {
      return ModConfig.get().auroraOn && AccessControl.isAllowed() && !FpsSaver.off("aurora");
   }

   private static float target(Minecraft mc) {
      ModConfig c = ModConfig.get();
      return !active() ? 0.0F : skyFactor(mc, c.auroraNightOnly, c.auroraEverywhere);
   }

   public static float skyFactor(Minecraft mc, boolean nightOnly, boolean everywhere) {
      if (mc.level == null) {
         return 0.0F;
      } else {
         boolean overworld = RealSky.normalSky(mc.level);
         if (!overworld) {
            return everywhere ? 1.0F : 0.0F;
         } else {
            float rain = 1.0F - 0.85F * Math.max(0.0F, Math.min(1.0F, mc.level.getRainLevel(1.0F)));
            if (!nightOnly) {
               return rain;
            } else {
               long fixed = WorldTweaks.fixedTime();
               if (fixed >= 0L) {
                  return RealSky.nightAt(fixed) * rain;
               } else {
                  float n = (mc.level.getSkyDarken() - 3.0F) / 7.0F;
                  n = Math.max(0.0F, Math.min(1.0F, n));
                  return n * n * (3.0F - 2.0F * n) * rain;
               }
            }
         }
      }
   }

   public static void render(PoseStack matrices, SubmitNodeCollector collector) {
      if (!RealSky.drawsAurora()) {
         Minecraft mc = Minecraft.getInstance();
         if (prepare(mc)) {
            RealSky.updateView(mc);
            collector.submitCustomGeometry(
               matrices, RealSky.sortedForTest ? Compat.glow(RealSky.atlas(mc)) : Compat.glowInOrder(RealSky.atlas(mc)), (pose, vc) -> draw(vc, pose)
            );
         }
      }
   }

   static boolean prepare(Minecraft mc) {
      long now = Util.getMillis();
      float dt = lastFrame == 0L ? 0.0F : Math.min(0.25F, (float)(now - lastFrame) / 1000.0F);
      lastFrame = now;
      float goal = target(mc);
      fade = fade + (goal - fade) * Math.min(1.0F, dt * 1.5F);
      if (goal == 0.0F && fade < 0.01F) {
         fade = 0.0F;
      }

      if (!(fade <= 0.003F) && mc.level != null && active()) {
         ModConfig c = ModConfig.get();
         pTime = (float)(RealSky.animMillis() % 3600000L) / 1000.0F * Math.max(0.1F, Math.min(3.0F, c.auroraSpeed));
         int chunks = mc.options.getEffectiveRenderDistance();
         pR = Math.max(12.0F, Math.min(80.0F, chunks * 16.0F * 0.28F));
         pBands = Math.max(1, Math.min(5, c.auroraBands));
         pStrength = Math.max(0.0F, Math.min(1.0F, c.auroraBrightness)) * fade;
         pSize = Math.max(0.4F, Math.min(2.0F, c.auroraSize));
         pHeight = Math.max(0.0F, Math.min(1.0F, c.auroraHeight));
         return true;
      } else {
         return false;
      }
   }

   static void draw(VertexConsumer vc, Pose pose) {
      RealSky.upNormal(pose);
      ModConfig c = ModConfig.get();
      boolean big = c.auroraStyle == 1;

      for (int b = 0; b < pBands; b++) {
         band(vc, pose, b, pBands, pR, pTime, pStrength, pSize, pHeight, c, big, 0);
         if (big) {
            band(vc, pose, b, pBands, pR, pTime, pStrength, pSize, pHeight, c, true, 1);
         }
      }
   }

   private static void band(
      VertexConsumer vc, Pose pose, int b, int bands, float r, float t, float strength, float size, float height, ModConfig c, boolean big, int layer
   ) {
      float yaw = 0.4F + b * (float)((Math.PI * 2) / bands) + (bands == 2 ? 0.6F : 0.0F);
      float dx = (float)Math.cos(yaw);
      float dz = RealSky.fastSin(yaw);
      float px = -dz;
      float pz = dx;
      float offset;
      float len;
      float baseY;
      float curtain;
      if (big) {
         offset = r * (BIG_NEAR[b % BIG_NEAR.length] + 0.06F * RealSky.fastSin(t * 0.04F + b * 1.9F));
         len = 1.7F * r;
         baseY = r * (0.12F + height * 0.35F + 0.04F * (b % 2));
         curtain = r * 1.5F * size;
         if (layer == 1) {
            offset *= 1.07F;
            curtain *= 1.3F;
            baseY -= r * 0.05F;
            strength *= 0.4F;
         }
      } else {
         offset = r * (0.8F + 0.08F * RealSky.fastSin(t * 0.04F + b * 1.9F));
         len = 1.5F * r;
         baseY = r * (0.22F + height * 0.5F + 0.05F * (b % 2));
         curtain = r * 0.6F * size;
      }

      int seg = big && layer == 1 ? 36 : 72;
      float[] xs = XS;
      float[] zs = ZS;
      float[] ys = YS;
      float[] hs = HS;
      float[] alpha = ALPHA;
      float[] hue = HUE;

      for (int i = 0; i <= seg; i++) {
         float s = (float)i / seg;
         float x = (s * 2.0F - 1.0F) * len;
         float k = x / r;
         float wave = big
            ? 0.34F * RealSky.fastSin(1.3F * k + t * 0.2F + b * 1.3F)
               + 0.16F * RealSky.fastSin(3.4F * k - t * 0.33F + b * 2.1F)
               + 0.05F * RealSky.fastSin(9.2F * k + t * 0.8F + b * 0.7F)
            : 0.24F * RealSky.fastSin(1.6F * k + t * 0.22F + b * 1.3F)
               + 0.1F * RealSky.fastSin(4.3F * k - t * 0.37F + b * 2.1F)
               + 0.035F * RealSky.fastSin(10.1F * k + t * 0.85F + b * 0.7F);
         float z = offset + wave * r;
         xs[i] = dx * x + px * z;
         zs[i] = dz * x + pz * z;
         ys[i] = baseY + r * 0.05F * RealSky.fastSin(2.2F * k + t * 0.15F + b);
         hs[i] = curtain * (0.75F + 0.3F * RealSky.fastSin(3.1F * k - t * 0.3F + b * 2.7F));
         float ends = smooth(s / 0.2F) * smooth((1.0F - s) / 0.2F);
         float pulse = 0.55F + 0.45F * RealSky.fastSin(2.7F * k + t * 0.5F + b * 1.1F) * RealSky.fastSin(1.3F * k - t * 0.21F + b);
         alpha[i] = big ? Math.min(1.0F, strength * 1.2F * ends * Math.max(0.35F, pulse)) : strength * ends * Math.max(0.12F, pulse);
         hue[i] = s * 0.55F + b * 0.17F + t * 0.03F;
      }

      float scroll = t * 0.015F + b * 0.31F + layer * 0.37F;
      float[] rowY = big ? ROW_Y_BIG : ROW_Y;
      float[] rowV = big ? ROW_V_BIG : ROW_V;
      int rows = rowY.length - 1;
      boolean[][] out = OUT;
      boolean[][] vis = VIS;
      boolean any = false;
      if (big && noCullForTest) {
         for (int i = 0; i < seg; i++) {
            for (int row = 0; row < rows; row++) {
               vis[row][i] = true;
            }
         }

         any = true;
      } else if (big) {
         float lx = RealSky.viewX;
         float ly = RealSky.viewY;
         float lz = RealSky.viewZ;
         float cull = RealSky.cullQuad;
         boolean[] edge = EDGE_IN;

         for (int i = 0; i <= seg; i++) {
            edge[i] = edgeVisible(xs[i], zs[i], ys[i], ys[i] + hs[i], lx, ly, lz, cull);
         }

         for (int i = 0; i < seg; i++) {
            boolean v = edge[i] || edge[i + 1];

            for (int row = 0; row < rows; row++) {
               vis[row][i] = v;
            }

            any |= v;
         }
      } else {
         float lx = RealSky.viewX;
         float ly = RealSky.viewY;
         float lz = RealSky.viewZ;
         float cull = RealSky.cullQuad;

         for (int i = 0; i <= seg; i++) {
            for (int r2 = 0; r2 < rowY.length; r2++) {
               float y = ys[i] + hs[i] * rowY[r2];
               float len2 = xs[i] * xs[i] + y * y + zs[i] * zs[i];
               out[r2][i] = xs[i] * lx + y * ly + zs[i] * lz < cull * (float)Math.sqrt(len2);
            }
         }

         for (int i = 0; i < seg; i++) {
            for (int row = 0; row < rows; row++) {
               vis[row][i] = !out[row][i] || !out[row][i + 1] || !out[row + 1][i] || !out[row + 1][i + 1];
               any |= vis[row][i];
            }
         }
      }

      if (any) {
         int[][] cols = COLS;

         for (int i = 0; i <= seg; i++) {
            boolean need = false;

            for (int row = 0; row < rows && !need; row++) {
               need = i < seg && vis[row][i] || i > 0 && vis[row][i - 1];
            }

            if (need) {
               for (int r2 = 0; r2 < rowY.length; r2++) {
                  cols[r2][i] = colorAt(c, hue[i], rowY[r2]);
               }
            }
         }

         emitBand(vc, pose, seg, rows, rowY, rowV, scroll, 1.0F);
         if (big && layer == 0) {
            emitBand(vc, pose, seg, rows, rowY, rowV, t * 0.022F + b * 0.31F + 0.74F, 0.8F);
         }
      }
   }

   private static void emitBand(VertexConsumer vc, Pose pose, int seg, int rows, float[] rowY, float[] rowV, float scroll, float alphaMul) {
      float[] xs = XS;
      float[] zs = ZS;
      float[] ys = YS;
      float[] hs = HS;
      float[] alpha = ALPHA;
      int[][] cols = COLS;
      boolean[][] vis = VIS;

      for (int i = 0; i < seg; i++) {
         float u0 = (float)i / seg * 5.0F + scroll;
         float u1 = (float)(i + 1) / seg * 5.0F + scroll;

         for (int row = 0; row < rows; row++) {
            if (vis[row][i]) {
               int ca0 = cols[row][i];
               int ca1 = cols[row][i + 1];
               int cb0 = cols[row + 1][i];
               int cb1 = cols[row + 1][i + 1];
               float ya0 = ys[i] + hs[i] * rowY[row];
               float ya1 = ys[i + 1] + hs[i + 1] * rowY[row];
               float yb0 = ys[i] + hs[i] * rowY[row + 1];
               float yb1 = ys[i + 1] + hs[i + 1] * rowY[row + 1];
               float[][] q = Q;
               set(q[0], xs[i], ya0, zs[i], u0, rowV[row], alpha[i] * alphaMul);
               set(q[1], xs[i + 1], ya1, zs[i + 1], u1, rowV[row], alpha[i + 1] * alphaMul);
               set(q[2], xs[i + 1], yb1, zs[i + 1], u1, rowV[row + 1], alpha[i + 1] * alphaMul);
               set(q[3], xs[i], yb0, zs[i], u0, rowV[row + 1], alpha[i] * alphaMul);
               int[] qc = QC;
               qc[0] = ca0;
               qc[1] = ca1;
               qc[2] = cb1;
               qc[3] = cb0;
               float uStart = u0 - (float)Math.floor(u0);
               float uEnd = uStart + (u1 - u0);
               if (uEnd <= 1.0F) {
                  emit(vc, pose, q, qc, uStart, uEnd);
               } else {
                  float f = (1.0F - uStart) / (uEnd - uStart);
                  float[] m0 = lerpV(q[0], q[1], f, SEAM[0]);
                  float[] m1 = lerpV(q[3], q[2], f, SEAM[1]);
                  int cm0 = lerp(qc[0], qc[1], f);
                  int cm1 = lerp(qc[3], qc[2], f);
                  float[][] part = PART;
                  int[] pc = PART_C;
                  part[0] = q[0];
                  part[1] = m0;
                  part[2] = m1;
                  part[3] = q[3];
                  pc[0] = qc[0];
                  pc[1] = cm0;
                  pc[2] = cm1;
                  pc[3] = qc[3];
                  emit(vc, pose, part, pc, uStart, 1.0F);
                  part[0] = m0;
                  part[1] = q[1];
                  part[2] = q[2];
                  part[3] = m1;
                  pc[0] = cm0;
                  pc[1] = qc[1];
                  pc[2] = qc[2];
                  pc[3] = cm1;
                  emit(vc, pose, part, pc, 0.0F, uEnd - 1.0F);
               }
            }
         }
      }
   }

   static boolean edgeVisible(float x, float z, float y0, float y1, float lx, float ly, float lz, float cull) {
      float a = x * lx + z * lz;
      float h2 = x * x + z * z;
      if (cosAt(a, h2, y0, ly) >= cull || cosAt(a, h2, y1, ly) >= cull) {
         return true;
      } else if (!(a > 1.0E-6F)) {
         return false;
      } else {
         float best = ly * h2 / a;
         return best > y0 && best < y1 && cosAt(a, h2, best, ly) >= cull;
      }
   }

   private static float cosAt(float a, float h2, float y, float ly) {
      return (a + y * ly) / (float)Math.sqrt(Math.max(1.0E-6F, h2 + y * y));
   }

   private static void set(float[] v, float x, float y, float z, float u, float vv, float a) {
      v[0] = x;
      v[1] = y;
      v[2] = z;
      v[3] = u;
      v[4] = vv;
      v[5] = a;
   }

   private static float[] lerpV(float[] a, float[] b, float t, float[] o) {
      for (int i = 0; i < a.length; i++) {
         o[i] = a[i] + (b[i] - a[i]) * t;
      }

      return o;
   }

   private static void emit(VertexConsumer vc, Pose pose, float[][] q, int[] qc, float uL, float uR) {
      float ex = q[1][0] - q[0][0];
      float ez = q[1][2] - q[0][2];
      float nx = -ez;
      float cx = (q[0][0] + q[1][0]) * 0.5F;
      float cz = (q[0][2] + q[1][2]) * 0.5F;
      boolean flip = nx * cx + ex * cz > 0.0F;

      for (int k = 0; k < 4; k++) {
         int idx = flip ? 3 - k : k;
         float[] v = q[idx];
         int col = qc[idx];
         int a = Math.max(0, Math.min(255, Math.round(v[5] * 255.0F)));
         float u = idx != 0 && idx != 3 ? uR : uL;
         RealSky.put(vc, v[0], v[1], v[2], a << 24 | col & 16777215, RealSky.auroraU(u), RealSky.auroraV(v[4]));
      }
   }

   private static int colorAt(ModConfig c, float h, float up) {
      int col = switch (c.auroraColorMode) {
         case 0 -> c.auroraColorA;
         default -> lerp(c.auroraColorA, c.auroraColorB, Math.min(1.0F, up * 1.8F));
         case 2 -> Color.HSBtoRGB(((h + up * 0.12F) % 1.0F + 1.0F) % 1.0F, 0.8F, 1.0F);
         case 3 -> natural(up, h, c.auroraStyle == 1);
      };
      return col & 16777215;
   }

   private static int natural(float up, float h, boolean big) {
      int[] stops = big ? NATURAL_BIG : NATURAL;
      float t = Math.max(0.0F, Math.min(1.0F, up * (big ? 1.7F : 1.5F) + 0.12F * RealSky.fastSin(h * 9.0F)));
      float f = t * (stops.length - 1);
      int i = Math.min(stops.length - 2, (int)f);
      return lerp(stops[i], stops[i + 1], f - i);
   }

   public static int previewColor(float along, float up) {
      ModConfig c = ModConfig.get();
      float t = (float)(Util.getMillis() % 3600000L) / 1000.0F * Math.max(0.1F, Math.min(3.0F, c.auroraSpeed));
      return colorAt(c, along * 0.55F + t * 0.03F, up) | 0xFF000000;
   }

   private static int lerp(int a, int b, float t) {
      t = Math.max(0.0F, Math.min(1.0F, t));
      int r = Math.round((a >> 16 & 0xFF) + ((b >> 16 & 0xFF) - (a >> 16 & 0xFF)) * t);
      int g = Math.round((a >> 8 & 0xFF) + ((b >> 8 & 0xFF) - (a >> 8 & 0xFF)) * t);
      int bl = Math.round((a & 0xFF) + ((b & 0xFF) - (a & 0xFF)) * t);
      return r << 16 | g << 8 | bl;
   }

   private static float smooth(float x) {
      x = Math.max(0.0F, Math.min(1.0F, x));
      return x * x * (3.0F - 2.0F * x);
   }

   private Aurora() {
   }
}
