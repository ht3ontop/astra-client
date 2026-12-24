package com.astra.studio.view;

import java.util.LinkedHashSet;
import java.util.Set;
import com.astra.studio.access.AccessControl;
import com.astra.studio.compat.Compat;
import com.astra.studio.config.ModConfig;
import com.astra.studio.hit.HitColor;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.util.Util;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.resources.Identifier;
import net.minecraft.client.Minecraft;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.LightTexture;
import com.mojang.blaze3d.vertex.PoseStack.Pose;

public final class CobwebFrame {
   private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath("astrax", "cobweb_frame");
   private static final int RADIUS = 24;
   private static final int HEIGHT = 12;
   private static final int MAX = 600;
   private static Set<BlockPos> webs = new LinkedHashSet<>();
   private static int tickCount;
   private static boolean textureReady;

   public static boolean active() {
      return ModConfig.get().cobwebFrameOn && AccessControl.isAllowed();
   }

   public static int color() {
      ModConfig c = ModConfig.get();
      return c.cobwebFrameRainbow ? HitColor.rainbow((float)Util.getMillis() / 1000.0F) : c.cobwebFrameColor | 0xFF000000;
   }

   public static void onBlock(Level level, BlockPos pos, BlockState state) {
      boolean web = state.is(Blocks.COBWEB);
      if ((web || !webs.isEmpty()) && active()) {
         Minecraft mc = Minecraft.getInstance();
         if (level == mc.level && mc.player != null && mc.isSameThread()) {
            if (!web) {
               webs.remove(pos);
            } else {
               BlockPos me = mc.player.blockPosition();
               if (webs.size() < 600
                  && Math.abs(pos.getX() - me.getX()) <= 24
                  && Math.abs(pos.getZ() - me.getZ()) <= 24
                  && Math.abs(pos.getY() - me.getY()) <= 12) {
                  webs.add(pos.immutable());
               }
            }
         }
      }
   }

   public static boolean framedForTest(BlockPos pos) {
      return webs.contains(pos);
   }

   public static void tick(Minecraft mc) {
      if (active() && mc.level != null && mc.player != null) {
         if (++tickCount % 5 == 0) {
            BlockPos center = mc.player.blockPosition();
            Set<BlockPos> found = new LinkedHashSet<>();
            int x0 = center.getX() - 24;
            int x1 = center.getX() + 24;
            int z0 = center.getZ() - 24;
            int z1 = center.getZ() + 24;
            int y0 = Math.max(center.getY() - 12, mc.level.getMinY());
            int y1 = Math.min(center.getY() + 12, mc.level.getMaxY());

            for (int cx = x0 >> 4; cx <= x1 >> 4 && found.size() < 600; cx++) {
               for (int cz = z0 >> 4; cz <= z1 >> 4 && found.size() < 600; cz++) {
                  LevelChunk chunk = mc.level.getChunk(cx, cz);
                  LevelChunkSection[] sections = chunk.getSections();

                  for (int sy = y0 >> 4; sy <= y1 >> 4 && found.size() < 600; sy++) {
                     int index = chunk.getSectionIndexFromSectionY(sy);
                     if (index >= 0 && index < sections.length) {
                        LevelChunkSection s = sections[index];
                        if (s != null && !s.hasOnlyAir() && s.maybeHas(st -> st.is(Blocks.COBWEB))) {
                           int bx0 = Math.max(x0, cx << 4);
                           int bx1 = Math.min(x1, (cx << 4) + 15);
                           int by0 = Math.max(y0, sy << 4);
                           int by1 = Math.min(y1, (sy << 4) + 15);
                           int bz0 = Math.max(z0, cz << 4);
                           int bz1 = Math.min(z1, (cz << 4) + 15);

                           for (int y = by0; y <= by1 && found.size() < 600; y++) {
                              for (int x = bx0; x <= bx1 && found.size() < 600; x++) {
                                 for (int z = bz0; z <= bz1; z++) {
                                    if (s.getBlockState(x & 15, y & 15, z & 15).is(Blocks.COBWEB)) {
                                       found.add(new BlockPos(x, y, z));
                                       if (found.size() >= 600) {
                                          break;
                                       }
                                    }
                                 }
                              }
                           }
                        }
                     }
                  }
               }
            }

            webs = found;
         }
      } else {
         if (!webs.isEmpty()) {
            webs = new LinkedHashSet<>();
         }
      }
   }

   public static void render(PoseStack matrices, SubmitNodeCollector collector) {
      if (active() && !webs.isEmpty()) {
         Minecraft mc = Minecraft.getInstance();
         if (mc.level != null) {
            ensureTexture(mc);
            ModConfig c = ModConfig.get();
            Vec3 cam = mc.gameRenderer.getMainCamera().position();
            int color = color();
            float t = Math.max(0.5F, Math.min(3.0F, c.cobwebFrameThickness)) / 16.0F;

            for (BlockPos pos : webs) {
               int light = c.cobwebFrameGlow
                  ? 15728880
                  : LightTexture.pack(mc.level.getBrightness(LightLayer.BLOCK, pos), mc.level.getBrightness(LightLayer.SKY, pos));
               matrices.pushPose();
               matrices.translate(pos.getX() - cam.x, pos.getY() - cam.y, pos.getZ() - cam.z);
               collector.submitCustomGeometry(matrices, Compat.entityCutoutNoCull(TEXTURE), (pose, vc) -> frame(vc, pose, t, color, light));
               matrices.popPose();
            }
         }
      }
   }

   private static void frame(VertexConsumer vc, Pose pose, float t, int color, int light) {
      float a = -0.002F;
      float b = 1.002F;

      for (int i = 0; i < 2; i++) {
         for (int j = 0; j < 2; j++) {
            float u = i == 0 ? a : b - t;
            float v = j == 0 ? a : b - t;
            box(vc, pose, u, a, v, u + t, b, v + t, color, light);
            box(vc, pose, a + t, u, v, b - t, u + t, v + t, color, light);
            box(vc, pose, u, v, a + t, u + t, v + t, b - t, color, light);
         }
      }
   }

   private static void box(VertexConsumer vc, Pose pose, float x0, float y0, float z0, float x1, float y1, float z1, int color, int light) {
      float[][][] faces = new float[][][]{
         {{x0, y1, z0}, {x0, y1, z1}, {x1, y1, z1}, {x1, y1, z0}, {0.0F, 1.0F, 0.0F}},
         {{x0, y0, z0}, {x1, y0, z0}, {x1, y0, z1}, {x0, y0, z1}, {0.0F, -1.0F, 0.0F}},
         {{x0, y0, z0}, {x0, y1, z0}, {x1, y1, z0}, {x1, y0, z0}, {0.0F, 0.0F, -1.0F}},
         {{x0, y0, z1}, {x1, y0, z1}, {x1, y1, z1}, {x0, y1, z1}, {0.0F, 0.0F, 1.0F}},
         {{x0, y0, z0}, {x0, y0, z1}, {x0, y1, z1}, {x0, y1, z0}, {-1.0F, 0.0F, 0.0F}},
         {{x1, y0, z0}, {x1, y1, z0}, {x1, y1, z1}, {x1, y0, z1}, {1.0F, 0.0F, 0.0F}}
      };
      float[][] uv = new float[][]{{0.0F, 0.0F}, {0.0F, 1.0F}, {1.0F, 1.0F}, {1.0F, 0.0F}};

      for (float[][] f : faces) {
         for (int k = 0; k < 4; k++) {
            vc.addVertex(pose, f[k][0], f[k][1], f[k][2])
               .setColor(color)
               .setUv(uv[k][0], uv[k][1])
               .setOverlay(OverlayTexture.NO_OVERLAY)
               .setLight(light)
               .setNormal(pose, f[4][0], f[4][1], f[4][2]);
         }
      }
   }

   private static void ensureTexture(Minecraft mc) {
      if (!textureReady) {
         NativeImage img = new NativeImage(8, 8, false);

         for (int y = 0; y < 8; y++) {
            for (int x = 0; x < 8; x++) {
               int edge = Math.min(Math.min(x, 7 - x), Math.min(y, 7 - y));
               int g = edge == 0 ? 200 : (edge == 1 ? 230 : 255);
               img.setPixel(x, y, 0xFF000000 | g << 16 | g << 8 | g);
            }
         }

         mc.getTextureManager().register(TEXTURE, Compat.previewTexture("cobweb frame", img));
         textureReady = true;
      }
   }

   private CobwebFrame() {
   }
}
