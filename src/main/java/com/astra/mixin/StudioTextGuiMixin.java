package com.astra.mixin;

import com.astra.studio.ui.StudioText;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Studio screens in the Glass / Graphite look draw their text in the new font (see StudioText). */
@Mixin(GuiGraphics.class)
public abstract class StudioTextGuiMixin {
   @Inject(method = "blitSprite(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIII)V", at = @At("HEAD"), cancellable = true)
   private void astra$studioField(com.mojang.blaze3d.pipeline.RenderPipeline pipeline, net.minecraft.resources.Identifier sprite, int x, int y, int w, int h, CallbackInfo ci) {
      if (StudioText.active() && StudioText.field((GuiGraphics)(Object)this, sprite, x, y, w, h)) {
         ci.cancel();
      }
   }

   @Inject(method = "drawString(Lnet/minecraft/client/gui/Font;Lnet/minecraft/util/FormattedCharSequence;IIIZ)V", at = @At("HEAD"), cancellable = true)
   private void astra$studioText(Font font, FormattedCharSequence text, int x, int y, int color, boolean shadow, CallbackInfo ci) {
      if (StudioText.active() && StudioText.draw((GuiGraphics)(Object)this, font, text, x, y, color, shadow)) {
         ci.cancel();
      }
   }
}
