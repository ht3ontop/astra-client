package com.astra.mixin;

import com.astra.Effects;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Better Screens: container textures see-through (the picture behind the slots). */
@Mixin(GuiGraphics.class)
public abstract class BetterScreensMiscMixin {
   @Unique
   private boolean astra$inBlit;

   @Inject(method = "blit(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIFFIIII)V", at = @At("HEAD"), cancellable = true)
   private void astra$textureOpacity(RenderPipeline pipeline, Identifier texture, int x, int y, float u, float v, int w, int h, int tw, int th, CallbackInfo ci) {
      if (this.astra$inBlit || !com.astra.BetterScreens.on() || Effects.bsTexOpacity >= 100 || !texture.getPath().startsWith("textures/gui/container/")
         || !(net.minecraft.client.Minecraft.getInstance().screen instanceof net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?>)) {
         return;
      }

      ci.cancel();
      int alpha = Math.round(Math.max(0, Effects.bsTexOpacity) * 2.55F);
      this.astra$inBlit = true;
      try {
         ((GuiGraphics)(Object)this).blit(pipeline, texture, x, y, u, v, w, h, tw, th, alpha << 24 | 0xFFFFFF);
      } finally {
         this.astra$inBlit = false;
      }
   }
}
