package com.astra.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Vanilla sliders (FOV, volume, render distance...) in the Glass / Graphite look: rounded track that fills up to a
 * knob, and the knob glides to its new place. The value text stays vanilla. Off with "Themed buttons" or in the
 * Classic menu look.
 */
@Mixin(AbstractSliderButton.class)
public abstract class SliderLookMixin {
   @Shadow
   protected double value;
   @Unique
   private boolean astra$skin;

   //#if MC >= 26.2
   //$$ @Inject(method = "extractWidgetRenderState", at = @At("HEAD"), require = 0)
   //#else
   @Inject(method = "renderWidget", at = @At("HEAD"), require = 0)
   //#endif
   private void astra$sliderLook(GuiGraphics g, int mouseX, int mouseY, float delta, CallbackInfo ci) {
      String cls = this.getClass().getName();
      this.astra$skin = com.astra.gui.VanillaLook.on() && (cls.startsWith("net.minecraft.") || cls.startsWith("com.astra."));
      if (this.astra$skin) {
         AbstractWidget w = (AbstractWidget)(Object)this;
         com.astra.gui.VanillaLook.slider(g, w, this.value, ((AbstractWidgetAccessor)w).astra$alpha());
      }
   }

   /** Skips the stone track and handle sprites while the new look draws the slider. */
   //#if MC >= 26.2
   //$$ @WrapOperation(method = "extractWidgetRenderState", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;blitSprite(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIIII)V"), require = 0)
   //#else
   @WrapOperation(method = "renderWidget", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;blitSprite(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIIII)V"), require = 0)
   //#endif
   private void astra$skipSprite(GuiGraphics g, RenderPipeline pipeline, Identifier sprite, int x, int y, int w, int h, int color, Operation<Void> original) {
      if (!this.astra$skin) {
         original.call(g, pipeline, sprite, x, y, w, h, color);
      }
   }
}
