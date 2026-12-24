package com.astra.studio.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.astra.studio.view.CustomCrosshair;
import net.minecraft.resources.Identifier;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin({Gui.class})
public abstract class InGameHudMixin {
   @WrapOperation(
      method = {"renderCrosshair"},
      at = {@At(
         value = "INVOKE",
         ordinal = 0,
         target = "Lnet/minecraft/client/gui/GuiGraphics;blitSprite(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIII)V"
      )}
   )
   private void astra$crosshair(GuiGraphics ctx, RenderPipeline pipeline, Identifier sprite, int x, int y, int w, int h, Operation<Void> original) {
      if (!CustomCrosshair.active()) {
         original.call(new Object[]{ctx, pipeline, sprite, x, y, w, h});
      } else {
         CustomCrosshair.render(ctx, w, (nx, ny, size) -> original.call(new Object[]{ctx, pipeline, sprite, nx, ny, size, size}));
      }
   }
}
