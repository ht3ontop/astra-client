package com.astra.studio.glow;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderPipeline.Snippet;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.util.HashMap;
import java.util.Map;
import com.astra.studio.mixin.RenderPipelinesAccessor;
import com.astra.studio.mixin.RenderTypeAccessor;
import net.minecraft.client.renderer.rendertype.LayeringTransform;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import net.minecraft.resources.Identifier;

public final class AdditiveGlow {
   private static RenderPipeline pipeline;
   private static final Map<Identifier, RenderType> TYPES = new HashMap<>();
   private static final Map<Identifier, RenderType> SOFT = new HashMap<>();
   private static RenderPipeline softPipeline;

   public static RenderType of(Identifier texture) {
      return TYPES.computeIfAbsent(
         texture,
         t -> {
            if (pipeline == null) {
               pipeline = RenderPipeline.builder(new Snippet[]{RenderPipelinesAccessor.astra$matricesFog()})
                  .withLocation(Identifier.fromNamespaceAndPath("astrax", "pipeline/additive_glow"))
                  .withVertexShader("core/entity")
                  .withFragmentShader("core/entity")
                  .withShaderDefine("ALPHA_CUTOUT", 0.1F)
                  .withShaderDefine("EMISSIVE")
                  .withShaderDefine("NO_OVERLAY")
                  .withShaderDefine("NO_CARDINAL_LIGHTING")
                  .withSampler("Sampler0")
                  .withBlend(BlendFunction.ADDITIVE)
                  .withDepthWrite(false)
                  .withDepthBias(-1.0F, -10.0F)
                  .withVertexFormat(DefaultVertexFormat.NEW_ENTITY, Mode.QUADS)
                  .build();
            }

            RenderSetup setup = RenderSetup.builder(pipeline)
               .withTexture("Sampler0", t)
               .sortOnUpload()
               .setLayeringTransform(LayeringTransform.VIEW_OFFSET_Z_LAYERING)
               .createRenderSetup();
            return RenderTypeAccessor.astra$create("astrax_additive_glow", setup);
         }
      );
   }

   private static RenderPipeline softPipeline() {
      if (softPipeline == null) {
         softPipeline = RenderPipeline.builder(new Snippet[]{RenderPipelinesAccessor.astra$matricesFog()})
            .withLocation(Identifier.fromNamespaceAndPath("astrax", "pipeline/soft_glow"))
            .withVertexShader("core/entity")
            .withFragmentShader("core/entity")
            .withShaderDefine("ALPHA_CUTOUT", 0.006F)
            .withShaderDefine("EMISSIVE")
            .withShaderDefine("NO_OVERLAY")
            .withShaderDefine("NO_CARDINAL_LIGHTING")
            .withSampler("Sampler0")
            .withBlend(BlendFunction.ADDITIVE)
            .withDepthWrite(false)
            .withVertexFormat(DefaultVertexFormat.NEW_ENTITY, Mode.QUADS)
            .build();
      }

      return softPipeline;
   }

   public static RenderType soft(Identifier texture) {
      return SOFT.computeIfAbsent(
         texture,
         t -> RenderTypeAccessor.astra$create(
            "astrax_soft_glow", RenderSetup.builder(softPipeline()).withTexture("Sampler0", t).createRenderSetup()
         )
      );
   }

   public static boolean culls(RenderType type) {
      return SOFT.containsValue(type);
   }

   public static boolean additive() {
      return true;
   }

   private AdditiveGlow() {
   }
}
