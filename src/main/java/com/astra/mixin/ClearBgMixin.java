package com.astra.mixin;

import com.astra.Effects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Clear Background: no dark shade / blur behind the screens you pick (only with a world behind them). */
@Mixin(value = Screen.class, priority = 500)
public abstract class ClearBgMixin {
   @org.spongepowered.asm.mixin.Unique
   private boolean astra$hide() {
      if (!Effects.clearBg || Minecraft.getInstance().level == null) {
         return false;
      }

      Object self = this;
      if (self instanceof AbstractContainerScreen) {
         return Effects.clearBgContainers;
      }

      return self instanceof PauseScreen ? Effects.clearBgPause : Effects.clearBgMenus;
   }

   @Inject(method = "renderTransparentBackground", at = @At("HEAD"), cancellable = true)
   private void astra$noShade(GuiGraphics ctx, CallbackInfo ci) {
      if (this.astra$hide()) {
         ci.cancel();
      }
   }

   @Inject(method = "renderBlurredBackground", at = @At("HEAD"), cancellable = true)
   private void astra$noBlur(GuiGraphics ctx, CallbackInfo ci) {
      if (Effects.clearBg && Effects.clearBgBlur && Minecraft.getInstance().level != null) {
         ci.cancel();
      }
   }

   @Inject(method = "renderBackground", at = @At("HEAD"), cancellable = true)
   private void astra$noPauseShade(GuiGraphics ctx, int mx, int my, float delta, CallbackInfo ci) {
      if ((Object)this instanceof PauseScreen && this.astra$hide()) {
         ci.cancel();
      }
   }
}
