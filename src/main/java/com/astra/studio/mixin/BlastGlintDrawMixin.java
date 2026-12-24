package com.astra.studio.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.List;
import com.astra.studio.glow.BlastGlint;
import net.minecraft.client.renderer.rendertype.RenderType;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.item.ItemStackRenderState.FoilType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({ItemRenderer.class})
public abstract class BlastGlintDrawMixin {
   @Inject(
      method = {"renderItem"},
      at = {@At("HEAD")}
   )
   private static void astra$blastStart(
      ItemDisplayContext context,
      PoseStack matrices,
      MultiBufferSource buffers,
      int light,
      int overlay,
      int[] tints,
      List<?> quads,
      RenderType type,
      FoilType foil,
      CallbackInfo ci
   ) {
      BlastGlint.drawing = BlastGlint.marked(tints);
   }

   @Inject(
      method = {"renderItem"},
      at = {@At("RETURN")}
   )
   private static void astra$blastEnd(
      ItemDisplayContext context,
      PoseStack matrices,
      MultiBufferSource buffers,
      int light,
      int overlay,
      int[] tints,
      List<?> quads,
      RenderType type,
      FoilType foil,
      CallbackInfo ci
   ) {
      BlastGlint.drawing = 0;
   }

   @WrapOperation(
      method = {"getFoilBuffer", "getSpecialFoilBuffer"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/renderer/MultiBufferSource;getBuffer(Lnet/minecraft/client/renderer/rendertype/RenderType;)Lcom/mojang/blaze3d/vertex/VertexConsumer;"
      )}
   )
   private static VertexConsumer astra$blastBuffer(MultiBufferSource source, RenderType type, Operation<VertexConsumer> original) {
      return (VertexConsumer)original.call(new Object[]{source, BlastGlint.itemBuffer(source, type)});
   }
}
