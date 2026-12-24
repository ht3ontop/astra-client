package com.astra.studio.view;

import java.awt.Color;
import java.util.ArrayDeque;
import java.util.List;
import com.astra.studio.access.AccessControl;
import com.astra.studio.compat.Compat;
import com.astra.studio.glow.AdditiveGlow;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.util.Util;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.resources.Identifier;
import net.minecraft.client.Minecraft;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.Direction.Axis;
import com.mojang.blaze3d.vertex.PoseStack.Pose;

public final class GroundFx {
   private static final Identifier STEP = Identifier.fromNamespaceAndPath("astrax", "fx/step");
   private static final Identifier SOFT = Identifier.fromNamespaceAndPath("astrax", "fx/soft");
   private static boolean texturesReady;
   private static final long STEP_TIME = 3000L;
   private static final double STEP_EVERY = 0.62;
   private static final ArrayDeque<GroundFx.Step> STEPS = new ArrayDeque<>();
   private static double stepX;
   private static double stepZ;
   private static double walked;
   private static boolean leftFoot;
   private static int stepNo;

   public static void walk(LocalPlayer p, double dx, double dz, double speed) {
      double jump = Math.hypot(p.getX() - stepX, p.getZ() - stepZ);
      stepX = p.getX();
      stepZ = p.getZ();
      if (jump > 3.0) {
         walked = 0.62;
      }

      walked += speed;
      if (!(walked < 0.62)) {
         walked = 0.0;
         leftFoot = !leftFoot;
         float fx = (float)(dx / speed);
         float fz = (float)(dz / speed);
         double side = leftFoot ? 0.14 : -0.14;
         double x = p.getX() + fz * side;
         double z = p.getZ() - fx * side;
         double y = ground(p.level(), x, p.getY() + 0.3, z, 0.6);
         if (!Double.isNaN(y)) {
            float hue = 0.66F + 0.17F * (float)Math.sin(stepNo++ * 0.22);
            if (STEPS.size() >= 40) {
               STEPS.pollFirst();
            }

            STEPS.addLast(new GroundFx.Step(x, y, z, fx, fz, leftFoot, Color.HSBtoRGB(hue, 0.75F, 1.0F) & 16777215, Util.getMillis()));
         }
      }
   }

   public static int stepsForTest() {
      return STEPS.size();
   }

   public static void tick(Minecraft mc) {
      if (mc.level == null) {
         STEPS.clear();
      } else {
         long now = Util.getMillis();

         while (!STEPS.isEmpty() && now - STEPS.peekFirst().at > 3000L) {
            STEPS.pollFirst();
         }
      }
   }

   static double ground(Level level, double x, double y, double z, double depth) {
      MutableBlockPos pos = new MutableBlockPos();

      for (int by = (int)Math.floor(y); by >= Math.floor(y - depth); by--) {
         pos.set((int)Math.floor(x), by, (int)Math.floor(z));
         VoxelShape shape = level.getBlockState(pos).getCollisionShape(level, pos);
         if (!shape.isEmpty()) {
            double top = by + shape.max(Axis.Y);
            if (top <= y && top >= y - depth) {
               return top;
            }
         }
      }

      return Double.NaN;
   }

   public static void render(PoseStack matrices, SubmitNodeCollector collector) {
      if (!STEPS.isEmpty()) {
         Minecraft mc = Minecraft.getInstance();
         if (mc.level != null && AccessControl.isAllowed()) {
            textures(mc);
            Vec3 cam = mc.gameRenderer.getMainCamera().position();
            long now = Util.getMillis();
            List<GroundFx.Step> steps = List.copyOf(STEPS);
            matrices.pushPose();
            collector.submitCustomGeometry(
               matrices,
               Compat.glow(STEP),
               (pose, vc) -> {
                  for (GroundFx.Step s : steps) {
                     float t = (float)(now - s.at) / 3000.0F;
                     if (!(t >= 1.0F)) {
                        float alpha = Math.min(1.0F, (1.0F - t) * 1.6F) * 0.95F;
                        float x = (float)(s.x - cam.x);
                        float y = (float)(s.y - cam.y) + 0.035F;
                        float z = (float)(s.z - cam.z);
                        float l = 0.21F;
                        float b = 0.115F * (s.left ? -1 : 1);
                        float fx = s.dx * l;
                        float fz = s.dz * l;
                        float qx = -s.dz * b;
                        float qz = s.dx * b;
                        flat(
                           vc,
                           pose,
                           x + fx - qx,
                           z + fz - qz,
                           x + fx + qx,
                           z + fz + qz,
                           x - fx + qx,
                           z - fz + qz,
                           x - fx - qx,
                           z - fz - qz,
                           y,
                           argb(s.rgb, alpha)
                        );
                     }
                  }
               }
            );
            matrices.popPose();
         }
      }
   }

   static void flat(VertexConsumer vc, Pose pose, float x0, float z0, float x1, float z1, float x2, float z2, float x3, float z3, float y, int color) {
      float[][] p = new float[][]{{x0, z0, 0.0F, 0.0F}, {x1, z1, 1.0F, 0.0F}, {x2, z2, 1.0F, 1.0F}, {x3, z3, 0.0F, 1.0F}};

      for (int side = 0; side < 2; side++) {
         for (int i = 0; i < 4; i++) {
            int j = side == 0 ? i : 3 - i;
            vertex(vc, pose, p[j][0], y, p[j][1], p[j][2], p[j][3], color);
         }
      }
   }

   public static void vertex(VertexConsumer vc, Pose pose, float x, float y, float z, float u, float v, int color) {
      vc.addVertex(pose, x, y, z)
         .setColor(color)
         .setUv(u, v)
         .setOverlay(OverlayTexture.NO_OVERLAY)
         .setLight(15728880)
         .setNormal(pose, 0.0F, 1.0F, 0.0F);
   }

   public static void box(VertexConsumer vc, Pose pose, float x0, float y0, float z0, float x1, float y1, float z1, int color) {
      float[][] c = new float[][]{{x0, y0, z0}, {x1, y0, z0}, {x1, y1, z0}, {x0, y1, z0}, {x0, y0, z1}, {x1, y0, z1}, {x1, y1, z1}, {x0, y1, z1}};
      int[][] f = new int[][]{{3, 2, 1, 0}, {4, 5, 6, 7}, {0, 4, 7, 3}, {2, 6, 5, 1}, {3, 7, 6, 2}, {1, 5, 4, 0}};

      for (int[] q : f) {
         for (int i : q) {
            vertex(vc, pose, c[i][0], c[i][1], c[i][2], 0.5F, 0.5F, color);
         }
      }
   }

   public static int argb(int rgb, float alpha) {
      return Math.round(Math.max(0.0F, Math.min(1.0F, alpha)) * 255.0F) << 24 | rgb & 16777215;
   }

   public static int light(int rgb, float s) {
      s = Math.max(0.0F, Math.min(1.0F, s));
      return !AdditiveGlow.additive()
         ? argb(rgb, s)
         : 0xFF000000 | Math.round((rgb >> 16 & 0xFF) * s) << 16 | Math.round((rgb >> 8 & 0xFF) * s) << 8 | Math.round((rgb & 0xFF) * s);
   }

   public static int mix(int a, int b, float t) {
      return Math.round((a >> 16 & 0xFF) * (1.0F - t) + (b >> 16 & 0xFF) * t) << 16
         | Math.round((a >> 8 & 0xFF) * (1.0F - t) + (b >> 8 & 0xFF) * t) << 8
         | Math.round((a & 0xFF) * (1.0F - t) + (b & 0xFF) * t);
   }

   public static Identifier soft() {
      textures(Minecraft.getInstance());
      return SOFT;
   }

   private static void textures(Minecraft mc) {
      if (!texturesReady) {
         texturesReady = true;
         mc.getTextureManager().register(STEP, Compat.smoothTexture("fx step", stepImage()));
         NativeImage img = new NativeImage(32, 4, false);

         for (int x = 0; x < 32; x++) {
            double d = (x + 0.5 - 16.0) / 16.0;
            int a = (int)Math.round(255.0 * Math.exp(-d * d * 3.4));

            for (int y = 0; y < 4; y++) {
               img.setPixel(x, y, a << 24 | a << 16 | a << 8 | a);
            }
         }

         mc.getTextureManager().register(SOFT, Compat.smoothTexture("fx soft", img));
      }
   }

   private static NativeImage stepImage() {
      int w = 32;
      int h = 64;
      boolean[][] in = new boolean[h][w];

      for (int y = 0; y < h; y++) {
         for (int x = 0; x < w; x++) {
            double front = Math.pow((x - 15.5) / 9.5, 2.0) + Math.pow((y - 21) / 17.0, 2.0);
            double heel = Math.pow((x - 15.5) / 7.5, 2.0) + Math.pow((y - 51) / 8.0, 2.0);
            in[y][x] = front < 1.0 || heel < 1.0;
         }
      }

      return glowImage(in, w, h, 5);
   }

   private static NativeImage glowImage(boolean[][] in, int w, int h, int reach) {
      NativeImage img = new NativeImage(w, h, false);

      for (int y = 0; y < h; y++) {
         for (int x = 0; x < w; x++) {
            double best = in[y][x] ? 0.0 : 99.0;

            for (int dy = -reach; dy <= reach && best > 0.0; dy++) {
               for (int dx = -reach; dx <= reach; dx++) {
                  int px = x + dx;
                  int py = y + dy;
                  if (px >= 0 && py >= 0 && px < w && py < h && in[py][px]) {
                     best = Math.min(best, Math.hypot(dx, dy));
                  }
               }
            }

            double a = best == 0.0 ? 1.0 : (best > reach ? 0.0 : 0.45 * Math.pow(1.0 - best / (reach + 1), 1.6));
            if (x == 0 || y == 0 || x == w - 1 || y == h - 1) {
               a = 0.0;
            }

            img.setPixel(x, y, (int)Math.round(a * 255.0) << 24 | 16777215);
         }
      }

      return img;
   }

   private GroundFx() {
   }

   private record Step(double x, double y, double z, float dx, float dz, boolean left, int rgb, long at) {
   }
}
