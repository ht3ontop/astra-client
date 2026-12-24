package com.astra;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Block Overlay working like the Simple Block Overlay mod (its behaviour rebuilt; the mod is LGPL, no
 * code taken): instead of Minecraft's outline, a see-through filled box and lines in your colours
 * (default both black at 40 %, lines 2.5 wide), optionally chroma (rainbow), plus when the outline
 * shows at all (always, in adventure / spectator, with the HUD hidden, never on barriers or grass).
 */
public final class BlockOverlay {
   private static final double GROW = 0.001;

   private BlockOverlay() {
   }

   private static int rainbow(float alpha01) {
      double state = Math.ceil(System.currentTimeMillis()) * Effects.blockChromaSpeed / 2.0 % 360.0;
      int rgb = java.awt.Color.HSBtoRGB((float)(state / 360.0), 1.0F, 1.0F) & 0xFFFFFF;
      return (int)(alpha01 * 255.0F) << 24 | rgb;
   }

   static int lineColour() {
      float a = Math.max(0, Math.min(100, Effects.blockOutlineOpacity)) / 100.0F;
      return Effects.blockOutlineChroma ? rainbow(a) : (int)(a * 255.0F) << 24 | Effects.blockOutlineColor & 0xFFFFFF;
   }

   static int fillColour() {
      float a = Math.max(0, Math.min(100, Effects.blockFillOpacity)) / 100.0F;
      return Effects.blockFillChroma ? rainbow(a) : (int)(a * 255.0F) << 24 | Effects.blockFillColor & 0xFFFFFF;
   }

   /** GameRenderer.shouldRenderBlockOutline: when the outline (and so the overlay) shows at all. */
   public static boolean shouldRender(boolean original) {
      if (!MiniMods.blockOverlay()) {
         return original;
      }

      if (Effects.blockAlways) {
         return true;
      }

      Minecraft mc = Minecraft.getInstance();
      HitResult hit = mc.hitResult;
      if (hit == null || hit.getType() != HitResult.Type.BLOCK || mc.level == null || mc.gameMode == null) {
         return original;
      }

      BlockState state = mc.level.getBlockState(((BlockHitResult)hit).getBlockPos());
      if (state.is(Blocks.BARRIER) && Effects.blockHideBarrier) {
         return false;
      }

      if ((state.is(Blocks.SHORT_GRASS) || state.is(Blocks.TALL_GRASS)) && Effects.blockHideGrass) {
         return false;
      }

      boolean adventure = mc.gameMode.getPlayerMode() == GameType.ADVENTURE;
      boolean spectator = mc.gameMode.getPlayerMode() == GameType.SPECTATOR;
      boolean hiddenHud = mc.options.hideGui;
      if (adventure || spectator || hiddenHud) {
         if (adventure && Effects.blockAdventure || spectator && Effects.blockSpectator) {
            return !hiddenHud || Effects.blockHiddenHud;
         }

         if (hiddenHud && Effects.blockHiddenHud) {
            return true;
         }
      }

      return original;
   }

   /** Before Minecraft draws the outline: draw ours instead (false = no vanilla outline). */
   public static boolean draw(net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext ctx) {
      if (!MiniMods.blockOverlay()) {
         return true;
      }

      Minecraft mc = Minecraft.getInstance();
      HitResult hit = mc.hitResult;
      if (!(hit instanceof BlockHitResult bh) || hit.getType() == HitResult.Type.MISS || mc.level == null) {
         return false;
      }

      BlockPos pos = bh.getBlockPos();
      BlockState state = mc.level.getBlockState(pos);
      if (state.isAir()) {
         return false;
      }

      VoxelShape shape = state.getShape(mc.level, pos, CollisionContext.of(mc.getCameraEntity()));
      if (shape.isEmpty()) {
         return false;
      }

      Vec3 cam = ctx.worldState().cameraRenderState.pos;
      PoseStack ms = ctx.matrices();
      ms.pushPose();
      ms.translate(pos.getX() - cam.x, pos.getY() - cam.y, pos.getZ() - cam.z);
      if (!Effects.blockNoFill) {
         int fill = fillColour();
         if (fill >>> 24 != 0) {
            ctx.commandQueue().submitCustomGeometry(ms, net.minecraft.client.renderer.rendertype.RenderTypes.debugFilledBox(), (e, vc) ->
               shape.forAllBoxes((x0, y0, z0, x1, y1, z1) -> box(e, vc, (float)(x0 - GROW), (float)(y0 - GROW), (float)(z0 - GROW), (float)(x1 + GROW), (float)(y1 + GROW), (float)(z1 + GROW), fill)));
         }
      }

      if (!Effects.blockNoOutline) {
         int line = lineColour();
         float width = Math.max(0.5F, Effects.blockOutlineWidth);
         ctx.commandQueue().submitCustomGeometry(ms, net.minecraft.client.renderer.rendertype.RenderTypes.lines(), (e, vc) ->
            shape.forAllBoxes((x0, y0, z0, x1, y1, z1) -> edges(e, vc, (float)(x0 - GROW), (float)(y0 - GROW), (float)(z0 - GROW), (float)(x1 + GROW), (float)(y1 + GROW), (float)(z1 + GROW), line, width)));
      }

      ms.popPose();
      return false;
   }

   private static void quad(PoseStack.Pose e, VertexConsumer vc, float[] a, float[] b, float[] c, float[] d, int argb) {
      vc.addVertex(e, a[0], a[1], a[2]).setColor(argb);
      vc.addVertex(e, b[0], b[1], b[2]).setColor(argb);
      vc.addVertex(e, c[0], c[1], c[2]).setColor(argb);
      vc.addVertex(e, d[0], d[1], d[2]).setColor(argb);
   }

   private static void box(PoseStack.Pose e, VertexConsumer vc, float x0, float y0, float z0, float x1, float y1, float z1, int argb) {
      quad(e, vc, new float[]{x0, y0, z1}, new float[]{x1, y0, z1}, new float[]{x1, y1, z1}, new float[]{x0, y1, z1}, argb);
      quad(e, vc, new float[]{x1, y0, z0}, new float[]{x0, y0, z0}, new float[]{x0, y1, z0}, new float[]{x1, y1, z0}, argb);
      quad(e, vc, new float[]{x0, y0, z0}, new float[]{x0, y0, z1}, new float[]{x0, y1, z1}, new float[]{x0, y1, z0}, argb);
      quad(e, vc, new float[]{x1, y0, z1}, new float[]{x1, y0, z0}, new float[]{x1, y1, z0}, new float[]{x1, y1, z1}, argb);
      quad(e, vc, new float[]{x0, y1, z1}, new float[]{x1, y1, z1}, new float[]{x1, y1, z0}, new float[]{x0, y1, z0}, argb);
      quad(e, vc, new float[]{x0, y0, z0}, new float[]{x1, y0, z0}, new float[]{x1, y0, z1}, new float[]{x0, y0, z1}, argb);
   }

   private static void line(PoseStack.Pose e, VertexConsumer vc, float x0, float y0, float z0, float x1, float y1, float z1, int argb, float width) {
      float dx = x1 - x0;
      float dy = y1 - y0;
      float dz = z1 - z0;
      float len = (float)Math.sqrt(dx * dx + dy * dy + dz * dz);
      if (len < 1.0E-6F) {
         return;
      }

      dx /= len;
      dy /= len;
      dz /= len;
      vc.addVertex(e, x0, y0, z0).setColor(argb).setNormal(e, dx, dy, dz).setLineWidth(width);
      vc.addVertex(e, x1, y1, z1).setColor(argb).setNormal(e, dx, dy, dz).setLineWidth(width);
   }

   private static void edges(PoseStack.Pose e, VertexConsumer vc, float x0, float y0, float z0, float x1, float y1, float z1, int argb, float w) {
      line(e, vc, x0, y0, z0, x1, y0, z0, argb, w);
      line(e, vc, x0, y0, z1, x1, y0, z1, argb, w);
      line(e, vc, x0, y1, z0, x1, y1, z0, argb, w);
      line(e, vc, x0, y1, z1, x1, y1, z1, argb, w);
      line(e, vc, x0, y0, z0, x0, y1, z0, argb, w);
      line(e, vc, x1, y0, z0, x1, y1, z0, argb, w);
      line(e, vc, x0, y0, z1, x0, y1, z1, argb, w);
      line(e, vc, x1, y0, z1, x1, y1, z1, argb, w);
      line(e, vc, x0, y0, z0, x0, y0, z1, argb, w);
      line(e, vc, x1, y0, z0, x1, y0, z1, argb, w);
      line(e, vc, x0, y1, z0, x0, y1, z1, argb, w);
      line(e, vc, x1, y1, z0, x1, y1, z1, argb, w);
   }
}
