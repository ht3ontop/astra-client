package com.astra.studio.view;

import com.astra.studio.access.AccessControl;
import com.astra.studio.compat.Compat;
import com.astra.studio.config.ModConfig;
import com.astra.studio.hit.HitColor;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.util.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.resources.Identifier;
import net.minecraft.client.Minecraft;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import com.mojang.blaze3d.vertex.PoseStack.Pose;

public final class BlockOverlay {
   private static final Identifier WHITE = Identifier.fromNamespaceAndPath("astrax", "block_overlay_white");
   private static boolean textureReady;

   public static boolean active() {
      return ModConfig.get().blockOverlayOn && AccessControl.isAllowed();
   }

   public static int color() {
      ModConfig c = ModConfig.get();
      return c.blockOverlayRainbow ? HitColor.rainbow((float)Util.getMillis() / 1000.0F) : c.blockOverlayColor | 0xFF000000;
   }

   public static boolean render(PoseStack matrices, SubmitNodeCollector collector, BlockPos pos, VoxelShape shape) {
      if (active() && !shape.isEmpty()) {
         Minecraft mc = Minecraft.getInstance();
         if (!textureReady) {
            NativeImage img = new NativeImage(2, 2, false);

            for (int i = 0; i < 4; i++) {
               img.setPixel(i % 2, i / 2, -1);
            }

            mc.getTextureManager().register(WHITE, Compat.previewTexture("block overlay", img));
            textureReady = true;
         }

         ModConfig c = ModConfig.get();
         Vec3 cam = mc.gameRenderer.getMainCamera().position();
         int col = color();
         float t = c.blockOverlayThickness * 0.008F;
         int fillAlpha = Math.round(c.blockOverlayFill * 255.0F);
         matrices.pushPose();
         matrices.translate(pos.getX() - cam.x, pos.getY() - cam.y, pos.getZ() - cam.z);

         for (AABB box : shape.toAabbs()) {
            AABB b = box.inflate(0.002);
            collector.submitCustomGeometry(matrices, Compat.entityCutoutNoCull(WHITE), (pose, vc) -> edges(vc, pose, b, t, col));
            if (fillAlpha > 2) {
               int fill = fillAlpha << 24 | col & 16777215;
               collector.submitCustomGeometry(
                  matrices,
                  Compat.translucent(WHITE),
                  (pose, vc) -> box(
                     vc,
                     pose,
                     (float)b.minX,
                     (float)b.minY,
                     (float)b.minZ,
                     (float)b.maxX,
                     (float)b.maxY,
                     (float)b.maxZ,
                     fill
                  )
               );
            }
         }

         matrices.popPose();
         return true;
      } else {
         return false;
      }
   }

   private static void edges(VertexConsumer vc, Pose pose, AABB b, float t, int col) {
      float x0 = (float)b.minX;
      float y0 = (float)b.minY;
      float z0 = (float)b.minZ;
      float x1 = (float)b.maxX;
      float y1 = (float)b.maxY;
      float z1 = (float)b.maxZ;

      for (float y : new float[]{y0, y1 - t}) {
         box(vc, pose, x0, y, z0, x1, y + t, z0 + t, col);
         box(vc, pose, x0, y, z1 - t, x1, y + t, z1, col);
         box(vc, pose, x0, y, z0, x0 + t, y + t, z1, col);
         box(vc, pose, x1 - t, y, z0, x1, y + t, z1, col);
      }

      for (float x : new float[]{x0, x1 - t}) {
         for (float z : new float[]{z0, z1 - t}) {
            box(vc, pose, x, y0, z, x + t, y1, z + t, col);
         }
      }
   }

   private static void box(VertexConsumer vc, Pose pose, float x0, float y0, float z0, float x1, float y1, float z1, int col) {
      float[][][] faces = new float[][][]{
         {{x0, y1, z0}, {x0, y1, z1}, {x1, y1, z1}, {x1, y1, z0}, {0.0F, 1.0F, 0.0F}},
         {{x0, y0, z0}, {x1, y0, z0}, {x1, y0, z1}, {x0, y0, z1}, {0.0F, -1.0F, 0.0F}},
         {{x0, y0, z0}, {x0, y1, z0}, {x1, y1, z0}, {x1, y0, z0}, {0.0F, 0.0F, -1.0F}},
         {{x0, y0, z1}, {x1, y0, z1}, {x1, y1, z1}, {x0, y1, z1}, {0.0F, 0.0F, 1.0F}},
         {{x0, y0, z0}, {x0, y0, z1}, {x0, y1, z1}, {x0, y1, z0}, {-1.0F, 0.0F, 0.0F}},
         {{x1, y0, z0}, {x1, y1, z0}, {x1, y1, z1}, {x1, y0, z1}, {1.0F, 0.0F, 0.0F}}
      };

      for (float[][] f : faces) {
         for (int k = 0; k < 4; k++) {
            vc.addVertex(pose, f[k][0], f[k][1], f[k][2])
               .setColor(col)
               .setUv(0.5F, 0.5F)
               .setOverlay(OverlayTexture.NO_OVERLAY)
               .setLight(15728880)
               .setNormal(pose, f[4][0], f[4][1], f[4][2]);
         }
      }
   }

   private BlockOverlay() {
   }
}
