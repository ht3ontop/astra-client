package com.astra.studio.mixin;

import com.mojang.blaze3d.pipeline.RenderPipeline.Snippet;
import net.minecraft.client.renderer.RenderPipelines;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin({RenderPipelines.class})
public interface RenderPipelinesAccessor {
   @Accessor("MATRICES_FOG_SNIPPET")
   static Snippet astra$matricesFog() {
      throw new AssertionError();
   }
}
