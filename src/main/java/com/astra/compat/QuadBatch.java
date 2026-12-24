package com.astra.compat;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.gui.render.state.GuiElementRenderState;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.resources.Identifier;
import org.joml.Matrix3x2f;

/**
 * Many small rectangles (or pieces of one texture) as ONE gui element. The game checks every new gui element against
 * the ones before it (to layer them), so hundreds of tiny fills / blits cost far more than the pixels: snow, aurora
 * ribbons and the like go through here instead.
 */
public final class QuadBatch {
   private static final int STRIDE = 10; // x0 y0 x1 y1 u0 v0 u1 v1 colourTop colourBottom
   private float[] data = new float[STRIDE * 64];
   private int count;
   private float minX = Float.MAX_VALUE;
   private float minY = Float.MAX_VALUE;
   private float maxX = -Float.MAX_VALUE;
   private float maxY = -Float.MAX_VALUE;

   public QuadBatch clear() {
      count = 0;
      minX = minY = Float.MAX_VALUE;
      maxX = maxY = -Float.MAX_VALUE;
      return this;
   }

   public boolean isEmpty() {
      return count == 0;
   }

   public void fill(int x0, int y0, int x1, int y1, int color) {
      gradient(x0, y0, x1, y1, color, color);
   }

   public void gradient(int x0, int y0, int x1, int y1, int top, int bottom) {
      if ((top >>> 24) == 0 && (bottom >>> 24) == 0 || x1 <= x0 || y1 <= y0) {
         return;
      }

      put(x0, y0, x1, y1, 0.0F, 0.0F, 0.0F, 0.0F, top, bottom);
   }

   /** Like Gui.region: the part (u, v, rw x rh) of a texW x texH texture stretched to w x h. */
   public void region(int x, int y, int w, int h, float u, float v, int rw, int rh, int texW, int texH, int tint) {
      if ((tint >>> 24) == 0) {
         return;
      }

      put(x, y, x + w, y + h, u / texW, v / texH, (u + rw) / texW, (v + rh) / texH, tint, tint);
   }

   private void put(float x0, float y0, float x1, float y1, float u0, float v0, float u1, float v1, int c0, int c1) {
      if ((count + 1) * STRIDE > data.length) {
         data = java.util.Arrays.copyOf(data, data.length * 2);
      }

      int o = count++ * STRIDE;
      data[o] = x0;
      data[o + 1] = y0;
      data[o + 2] = x1;
      data[o + 3] = y1;
      data[o + 4] = u0;
      data[o + 5] = v0;
      data[o + 6] = u1;
      data[o + 7] = v1;
      data[o + 8] = Float.intBitsToFloat(c0);
      data[o + 9] = Float.intBitsToFloat(c1);
      minX = Math.min(minX, x0);
      minY = Math.min(minY, y0);
      maxX = Math.max(maxX, x1);
      maxY = Math.max(maxY, y1);
   }

   /** Plain coloured rectangles. */
   public void submit(GuiGraphics g) {
      submit(g, RenderPipelines.GUI, TextureSetup.noTexture(), false);
   }

   /** Pieces of one texture. */
   public void submit(GuiGraphics g, Identifier texture) {
      AbstractTexture t = Minecraft.getInstance().getTextureManager().getTexture(texture);
      submit(g, RenderPipelines.GUI_TEXTURED, TextureSetup.singleTexture(t.getTextureView(), t.getSampler()), true);
   }

   private void submit(GuiGraphics g, RenderPipeline pipeline, TextureSetup tex, boolean uv) {
      if (count == 0) {
         return;
      }

      Matrix3x2f pose = new Matrix3x2f(g.pose());
      ScreenRectangle scissor = g.scissorStack.peek();
      ScreenRectangle area = new ScreenRectangle((int)Math.floor(minX), (int)Math.floor(minY),
         Math.max(1, (int)Math.ceil(maxX - Math.floor(minX))), Math.max(1, (int)Math.ceil(maxY - Math.floor(minY)))).transformMaxBounds(pose);
      ScreenRectangle bounds = scissor != null ? scissor.intersection(area) : area;
      if (bounds == null) {
         clear();
         return;
      }

      g.guiRenderState.submitGuiElement(new State(pipeline, tex, pose, java.util.Arrays.copyOf(data, count * STRIDE), uv, scissor, bounds));
      clear();
   }

   private record State(RenderPipeline pipeline, TextureSetup textureSetup, Matrix3x2f pose, float[] q, boolean uv,
                        ScreenRectangle scissorArea, ScreenRectangle bounds) implements GuiElementRenderState {
      @Override
      public void buildVertices(VertexConsumer v) {
         for (int o = 0; o < q.length; o += STRIDE) {
            int top = Float.floatToRawIntBits(q[o + 8]);
            int bottom = Float.floatToRawIntBits(q[o + 9]);
            if (uv) {
               v.addVertexWith2DPose(pose, q[o], q[o + 1]).setUv(q[o + 4], q[o + 5]).setColor(top);
               v.addVertexWith2DPose(pose, q[o], q[o + 3]).setUv(q[o + 4], q[o + 7]).setColor(bottom);
               v.addVertexWith2DPose(pose, q[o + 2], q[o + 3]).setUv(q[o + 6], q[o + 7]).setColor(bottom);
               v.addVertexWith2DPose(pose, q[o + 2], q[o + 1]).setUv(q[o + 6], q[o + 5]).setColor(top);
            } else {
               v.addVertexWith2DPose(pose, q[o], q[o + 1]).setColor(top);
               v.addVertexWith2DPose(pose, q[o], q[o + 3]).setColor(bottom);
               v.addVertexWith2DPose(pose, q[o + 2], q[o + 3]).setColor(bottom);
               v.addVertexWith2DPose(pose, q[o + 2], q[o + 1]).setColor(top);
            }
         }
      }
   }
}
