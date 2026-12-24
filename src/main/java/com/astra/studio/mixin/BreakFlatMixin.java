package com.astra.studio.mixin;

import com.astra.studio.view.BreakColor;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin({LevelRenderer.class})
public abstract class BreakFlatMixin {
   @ModifyArg(
      method = {"renderBlockDestroyAnimation"},
      require = 0,
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/renderer/MultiBufferSource$BufferSource;getBuffer(Lnet/minecraft/client/renderer/rendertype/RenderType;)Lcom/mojang/blaze3d/vertex/VertexConsumer;"
      )}
   )
   private RenderType astra$ownCrumbling(RenderType type) {
      return BreakColor.own(type);
   }
}
