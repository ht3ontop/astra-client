package com.astra.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** GUI scales between the whole steps (2.5…): the GUI's projection uses the exact scale (Precise GUI Scale, MIT). */
@Pseudo
@Mixin(targets = "net.minecraft.client.renderer.CachedOrthoProjectionMatrixBuffer")
public abstract class GuiScaleProjectionMixin {
   @ModifyVariable(method = "getBuffer(FF)Lcom/mojang/blaze3d/buffers/GpuBufferSlice;", at = @At("HEAD"), argsOnly = true, ordinal = 0, require = 0)
   private float astra$width(float width) {
      return com.astra.GuiScales.adjustedProjectionWidth(width);
   }

   @ModifyVariable(method = "getBuffer(FF)Lcom/mojang/blaze3d/buffers/GpuBufferSlice;", at = @At("HEAD"), argsOnly = true, ordinal = 1, require = 0)
   private float astra$height(float height) {
      return com.astra.GuiScales.adjustedProjectionHeight(height);
   }
}
