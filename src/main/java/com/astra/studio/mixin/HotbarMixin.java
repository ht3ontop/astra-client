package com.astra.studio.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.astra.studio.view.SmoothHotbar;
import net.minecraft.resources.Identifier;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin({Gui.class})
public abstract class HotbarMixin {
   @WrapOperation(
      method = {"renderItemHotbar"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/gui/GuiGraphics;blitSprite(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIII)V"
      )}
   )
   private void astra$smoothSelection(GuiGraphics ctx, RenderPipeline pipeline, Identifier sprite, int x, int y, int w, int h, Operation<Void> original) {
      if (sprite.getPath().endsWith("hud/hotbar_selection") && SmoothHotbar.active()) {
         float sx = SmoothHotbar.x(x);
         int base = (int)Math.floor(sx);
         ctx.pose().pushMatrix();
         ctx.pose().translate(sx - base, 0.0F);
         original.call(new Object[]{ctx, pipeline, sprite, base, y, w, h});
         ctx.pose().popMatrix();
      } else {
         original.call(new Object[]{ctx, pipeline, sprite, x, y, w, h});
      }
   }
}
