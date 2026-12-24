package com.astra.studio.mixin;

import com.astra.studio.glow.BlastGlint;
import net.minecraft.client.renderer.SubmitNodeCollection;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin({SubmitNodeCollection.class})
public abstract class BlastGlintSubmitMixin {
   @ModifyVariable(
      method = {"submitItem(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/world/item/ItemDisplayContext;III[ILjava/util/List;Lnet/minecraft/client/renderer/rendertype/RenderType;Lnet/minecraft/client/renderer/item/ItemStackRenderState$FoilType;)V"},
      at = {@At("HEAD")},
      argsOnly = true
   )
   private int[] astra$markBlast(int[] tints) {
      return BlastGlint.submitting != 0 ? BlastGlint.mark(tints, BlastGlint.submitting) : tints;
   }
}
