package com.astra.studio.view;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderPipeline.Builder;
import com.mojang.blaze3d.pipeline.RenderPipeline.Snippet;
import com.mojang.blaze3d.platform.DestFactor;
import com.mojang.blaze3d.platform.SourceFactor;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.systems.RenderSystem.AutoStorageIndexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import com.astra.studio.compat.Compat;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.texture.AbstractTexture;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import net.minecraft.resources.Identifier;
import net.minecraft.client.Minecraft;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.MeshData;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

final class SkyGpu {
   static final int ADD = 0;
   static final int SUBTRACT = 1;
   static final int MULTIPLY = 2;
   static final int DODGE = 3;
   static final int BURN = 4;
   static final int SCREEN = 5;
   static final int REPLACE = 6;
   static final int OVERLAY = 7;
   static final int ALPHA = 8;
   private static final RenderPipeline[] PIPELINES = new RenderPipeline[9];
   private static GpuBuffer cube;
   private static GpuBuffer cubeInset;
   private static final GpuBuffer[] QUADS = new GpuBuffer[9];
   private static final Matrix4f[] FACES = new Matrix4f[]{
      new Matrix4f().rotateY((float)Math.toRadians(90.0)),
      new Matrix4f().rotateX((float)Math.toRadians(180.0)).rotateY((float)Math.toRadians(-90.0)),
      new Matrix4f().rotateX((float)Math.toRadians(90.0)).rotateZ((float)Math.toRadians(90.0)),
      new Matrix4f().rotateX((float)Math.toRadians(90.0)).rotateZ((float)Math.toRadians(180.0)),
      new Matrix4f().rotateX((float)Math.toRadians(90.0)).rotateZ((float)Math.toRadians(-90.0)),
      new Matrix4f().rotateX((float)Math.toRadians(90.0))
   };
   private static final float[][] UV = new float[][]{
      {0.0F, 0.0F, 0.33333334F, 0.5F},
      {0.33333334F, 0.0F, 0.6666667F, 0.5F},
      {0.6666667F, 0.0F, 1.0F, 0.5F},
      {0.0F, 0.5F, 0.33333334F, 1.0F},
      {0.33333334F, 0.5F, 0.6666667F, 1.0F},
      {0.6666667F, 0.5F, 1.0F, 1.0F}
   };
   static final float INSET = 0.00390625F;

   static void color(int blend, float alpha, Vector4f out) {
      switch (blend) {
         case 0:
         case 6:
         case 8:
            out.set(1.0F, 1.0F, 1.0F, alpha);
            break;
         case 1:
         case 3:
         case 4:
         case 5:
         case 7:
         default:
            out.set(alpha, alpha, alpha, 1.0F);
            break;
         case 2:
            out.set(alpha, alpha, alpha, alpha);
      }
   }

   static void draw(Object pass, Matrix4f modelView, Vector4f color, Identifier textureId, int blend) {
      ensureCube();
      drawBuffer(pass, modelView, color, textureId, blend, cube, 36);
   }

   static void drawInset(Object pass, Matrix4f modelView, Vector4f color, Identifier textureId, int blend) {
      if (cubeInset == null) {
         cubeInset = buildCube(0.00390625F, "Astra sky cube (inset)");
      }

      drawBuffer(pass, modelView, color, textureId, blend, cubeInset, 36);
   }

   static void drawQuad(Object pass, Matrix4f modelView, Vector4f color, Identifier textureId, int quad) {
      ensureQuads();
      drawBuffer(pass, modelView, color, textureId, 0, QUADS[quad], 6);
   }

   private static void drawBuffer(Object pass, Matrix4f modelView, Vector4f color, Identifier textureId, int blend, GpuBuffer cube, int indexCount) {
      AbstractTexture texture = Minecraft.getInstance().getTextureManager().getTexture(textureId);
      RenderPipeline pipeline = pipeline(blend);
      GpuBufferSlice transform = RenderSystem.getDynamicUniforms().writeTransform(modelView, color, new Vector3f(), new Matrix4f());
      AutoStorageIndexBuffer indices = RenderSystem.getSequentialBuffer(Mode.QUADS);
      GpuBuffer indexBuffer = indices.getBuffer(indexCount);
      RenderTarget target = Minecraft.getInstance().getMainRenderTarget();
      RenderPass rp = RenderSystem.getDevice()
         .createCommandEncoder()
         .createRenderPass(() -> "Astra sky", target.getColorTextureView(), OptionalInt.empty(), target.getDepthTextureView(), OptionalDouble.empty());

      try {
         rp.setPipeline(pipeline);
         RenderSystem.bindDefaultUniforms(rp);
         rp.setUniform("DynamicTransforms", transform);
         rp.bindTexture("Sampler0", texture.getTextureView(), texture.getSampler());
         rp.setVertexBuffer(0, cube);
         rp.setIndexBuffer(indexBuffer, indices.type());
         rp.drawIndexed(0, 0, indexCount, 1);
      } catch (Throwable var17) {
         if (rp != null) {
            try {
               rp.close();
            } catch (Throwable var16) {
               var17.addSuppressed(var16);
            }
         }

         throw var17;
      }

      if (rp != null) {
         rp.close();
      }
   }

   static Matrix4f viewMatrix() {
      return new Matrix4f(RenderSystem.getModelViewMatrix());
   }

   static AbstractTexture texture(String name, NativeImage image) {
      return Compat.clampTexture(name, image);
   }

   private static RenderPipeline pipeline(int blend) {
      RenderPipeline p = PIPELINES[blend];
      if (p != null) {
         return p;
      } else {
         Identifier location = Identifier.fromNamespaceAndPath("astrax", "pipeline/sky_pack_" + blend);
         Builder b = RenderPipeline.builder(new Snippet[0])
            .withUniform("DynamicTransforms", UniformType.UNIFORM_BUFFER)
            .withUniform("Projection", UniformType.UNIFORM_BUFFER)
            .withLocation(location)
            .withVertexShader("core/position_tex_color")
            .withFragmentShader("core/position_tex_color")
            .withSampler("Sampler0")
            //#if MC < 26.1
            .withColorWrite(true, false)
            //#endif
            .withDepthWrite(false)
            .withVertexFormat(DefaultVertexFormat.POSITION_TEX_COLOR, Mode.QUADS);
         BlendFunction f = blendFunction(blend);
         //#if MC >= 26.1
         //$$ b.withColorTargetState(new com.mojang.blaze3d.pipeline.ColorTargetState(java.util.Optional.ofNullable(f),
         //$$    com.mojang.blaze3d.GpuFormat.RGBA8_UNORM, com.mojang.blaze3d.pipeline.ColorTargetState.WRITE_COLOR));
         //#else
         if (f != null) {
            b.withBlend(f);
         } else {
            b.withoutBlend();
         }
         //#endif

         p = b.build();
         PIPELINES[blend] = p;
         return p;
      }
   }

   private static BlendFunction blendFunction(int blend) {
      return switch (blend) {
         case 0 -> new BlendFunction(SourceFactor.SRC_ALPHA, DestFactor.ONE);
         case 1 -> new BlendFunction(SourceFactor.ONE_MINUS_DST_COLOR, DestFactor.ZERO);
         case 2 -> new BlendFunction(SourceFactor.DST_COLOR, DestFactor.ONE_MINUS_SRC_ALPHA);
         case 3 -> new BlendFunction(SourceFactor.ONE, DestFactor.ONE);
         case 4 -> new BlendFunction(SourceFactor.ZERO, DestFactor.ONE_MINUS_SRC_COLOR);
         case 5 -> new BlendFunction(SourceFactor.ONE, DestFactor.ONE_MINUS_SRC_COLOR);
         case 6 -> null;
         case 7 -> new BlendFunction(SourceFactor.DST_COLOR, DestFactor.SRC_COLOR);
         default -> new BlendFunction(SourceFactor.SRC_ALPHA, DestFactor.ONE_MINUS_SRC_ALPHA);
      };
   }

   private static void ensureQuads() {
      if (QUADS[0] == null) {
         for (int q = 0; q < 9; q++) {
            float u0 = 0.0F;
            float v0 = 0.0F;
            float u1 = 1.0F;
            float v1 = 1.0F;
            if (q > 0) {
               int phase = q - 1;
               int col = phase % 4;
               int row = phase / 4 % 2;
               u0 = col / 4.0F;
               v0 = row / 2.0F;
               u1 = (col + 1) / 4.0F;
               v1 = (row + 1) / 2.0F;
            }

            ByteBufferBuilder bytes = ByteBufferBuilder.exactlySized(4 * DefaultVertexFormat.POSITION_TEX_COLOR.getVertexSize());

            try {
               BufferBuilder builder = new BufferBuilder(bytes, Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
               builder.addVertex(-1.0F, 0.0F, -1.0F).setUv(u0, v0).setColor(-1);
               builder.addVertex(1.0F, 0.0F, -1.0F).setUv(u1, v0).setColor(-1);
               builder.addVertex(1.0F, 0.0F, 1.0F).setUv(u1, v1).setColor(-1);
               builder.addVertex(-1.0F, 0.0F, 1.0F).setUv(u0, v1).setColor(-1);
               MeshData mesh = builder.buildOrThrow();

               try {
                  QUADS[q] = RenderSystem.getDevice().createBuffer(() -> "Astra sky body", 40, mesh.vertexBuffer());
               } catch (Throwable var15) {
                  if (mesh != null) {
                     try {
                        mesh.close();
                     } catch (Throwable var14) {
                        var15.addSuppressed(var14);
                     }
                  }

                  throw var15;
               }

               if (mesh != null) {
                  mesh.close();
               }
            } finally {
               bytes.close();
            }
         }
      }
   }

   private static void ensureCube() {
      if (cube == null) {
         cube = buildCube(0.0F, "Astra sky cube");
      }
   }

   private static GpuBuffer buildCube(float inset, String label) {
      float du = inset / 3.0F;
      float dv = inset / 2.0F;
      ByteBufferBuilder bytes = ByteBufferBuilder.exactlySized(24 * DefaultVertexFormat.POSITION_TEX_COLOR.getVertexSize());

      GpuBuffer var21;
      try {
         BufferBuilder builder = new BufferBuilder(bytes, Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);

         for (int i = 0; i < 6; i++) {
            Matrix4f m = FACES[i];
            float[] uv = UV[i];
            float u0 = uv[0] + du;
            float u1 = uv[2] - du;
            float v0 = uv[1] + dv;
            float v1 = uv[3] - dv;
            builder.addVertex(m, -100.0F, -100.0F, -100.0F).setUv(u0, v0).setColor(-1);
            builder.addVertex(m, -100.0F, -100.0F, 100.0F).setUv(u0, v1).setColor(-1);
            builder.addVertex(m, 100.0F, -100.0F, 100.0F).setUv(u1, v1).setColor(-1);
            builder.addVertex(m, 100.0F, -100.0F, -100.0F).setUv(u1, v0).setColor(-1);
         }

         MeshData mesh = builder.buildOrThrow();

         try {
            var21 = RenderSystem.getDevice().createBuffer(() -> label, 40, mesh.vertexBuffer());
         } catch (Throwable var18) {
            if (mesh != null) {
               try {
                  mesh.close();
               } catch (Throwable var17) {
                  var18.addSuppressed(var17);
               }
            }

            throw var18;
         }

         if (mesh != null) {
            mesh.close();
         }
      } finally {
         bytes.close();
      }

      return var21;
   }

   private SkyGpu() {
   }
}
