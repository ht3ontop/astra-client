package com.astra.mixin;

import com.astra.SmoothScrollAccess;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Each frame a scroll list is drawn, it glides one step on (see SmoothScrollMixin). */
@Mixin(AbstractWidget.class)
public abstract class SmoothScrollTickMixin {
   @Inject(method = "render", at = @At("HEAD"))
   private void astra$glide(GuiGraphics ctx, int mx, int my, float delta, CallbackInfo ci) {
      if (this instanceof com.astra.SmoothScrollAccess s) {
         s.astra$smoothStep();
      }
   }
}
