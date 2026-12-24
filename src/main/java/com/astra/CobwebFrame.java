package com.astra;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

/** Cobwebs page › Cobweb frame: every cobweb near you gets a thin frame in your accent colour, easy to see in fights. */
public final class CobwebFrame {
   private static final int RADIUS = 24;
   private static final int HEIGHT = 12;
   private static final int MAX = 600;
   private static List<BlockPos> webs = List.of();
   private static int ticks;

   private CobwebFrame() {
   }

   public static void register() {
      SafeTick.afterEntities(CobwebFrame::render);
   }

   public static boolean active() {
      return AstraConfig.toggles().getOrDefault(Toggle.COBWEB_FRAME, false) && Plus.allowed(Group.COBWEB, null);
   }

   /** Every 5 ticks: find the cobwebs around you (sections without cobwebs are skipped quickly). */
   public static void tick(Minecraft mc) {
      if (!active() || mc.level == null || mc.player == null) {
         webs = List.of();
         return;
      }

      if (++ticks % 5 != 0) {
         return;
      }

      BlockPos c = mc.player.blockPosition();
      List<BlockPos> found = new ArrayList<>();
      int x0 = c.getX() - RADIUS, x1 = c.getX() + RADIUS, z0 = c.getZ() - RADIUS, z1 = c.getZ() + RADIUS;
      int y0 = Math.max(c.getY() - HEIGHT, mc.level.getMinY()), y1 = Math.min(c.getY() + HEIGHT, mc.level.getMaxY());
      for (int cx = x0 >> 4; cx <= x1 >> 4 && found.size() < MAX; cx++) {
         for (int cz = z0 >> 4; cz <= z1 >> 4 && found.size() < MAX; cz++) {
            if (!mc.level.hasChunk(cx, cz)) {
               continue;
            }

            LevelChunk chunk = mc.level.getChunk(cx, cz);
            LevelChunkSection[] sections = chunk.getSections();
            for (int sy = y0 >> 4; sy <= y1 >> 4 && found.size() < MAX; sy++) {
               int idx = chunk.getSectionIndexFromSectionY(sy);
               if (idx < 0 || idx >= sections.length) {
                  continue;
               }

               LevelChunkSection s = sections[idx];
               if (s == null || s.hasOnlyAir() || !s.maybeHas(st -> st.is(Blocks.COBWEB))) {
                  continue;
               }

               for (int y = Math.max(y0, sy << 4); y <= Math.min(y1, (sy << 4) + 15) && found.size() < MAX; y++) {
                  for (int x = Math.max(x0, cx << 4); x <= Math.min(x1, (cx << 4) + 15) && found.size() < MAX; x++) {
                     for (int z = Math.max(z0, cz << 4); z <= Math.min(z1, (cz << 4) + 15) && found.size() < MAX; z++) {
                        if (s.getBlockState(x & 15, y & 15, z & 15).is(Blocks.COBWEB)) {
                           found.add(new BlockPos(x, y, z));
                        }
                     }
                  }
               }
            }
         }
      }

      webs = found;
   }

   public static int countForTest() {
      return webs.size();
   }

   private static void render(WorldRenderContext ctx) {
      List<BlockPos> list = webs;
      if (list.isEmpty() || !active()) {
         return;
      }

      Vec3 cam = ctx.worldState().cameraRenderState.pos;
      PoseStack ms = ctx.matrices();
      int col = 0xFF000000 | MenuTheme.accent() & 0xFFFFFF;
      float t = 1.0F / 16.0F;
      Quaternionf none = new Quaternionf();
      ms.pushPose();
      ms.translate(-cam.x, -cam.y, -cam.z);
      ctx.commandQueue().submitCustomGeometry(ms, RenderTypes.entityTranslucent(SongPanel.white()), (e, vc) -> {
         for (BlockPos p : list) {
            float x = p.getX(), y = p.getY(), z = p.getZ();
            float a = -0.002F, b = 1.002F;
            // 12 edges of the block as thin bars
            for (int i = 0; i < 2; i++) {
               for (int j = 0; j < 2; j++) {
                  float u = i == 0 ? a : b - t;
                  float v = j == 0 ? a : b - t;
                  Companions.box(e.pose(), e, vc, none, x + a, y + u, z + v, x + b, y + u + t, z + v + t, col, Companions.FULL);
                  Companions.box(e.pose(), e, vc, none, x + u, y + a, z + v, x + u + t, y + b, z + v + t, col, Companions.FULL);
                  Companions.box(e.pose(), e, vc, none, x + u, y + v, z + a, x + u + t, y + v + t, z + b, col, Companions.FULL);
               }
            }
         }
      });
      ms.popPose();
   }
}
