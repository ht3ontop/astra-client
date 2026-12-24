package com.astra.mixin;

import com.astra.Effects;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Better Screens: how dark the background behind menus is (0 % = none). */
@Mixin(Screen.class)
public abstract class BetterScreensBgMixin {
   @Inject(method = "renderTransparentBackground", at = @At("HEAD"), cancellable = true)
   private void astra$opacity(GuiGraphics ctx, CallbackInfo ci) {
      if (!com.astra.BetterScreens.on() || Effects.bsBgOpacity < 0) {
         return;
      }

      ci.cancel();
      float o = Effects.bsBgOpacity / 100.0F;
      if (o <= 0.0F) {
         return;
      }

      int from = Math.round(Math.max(0.0F, o - 0.0627451F) * 255.0F) << 24 | 0x101010;
      int to = Math.round(o * 255.0F) << 24 | 0x101010;
      Screen self = (Screen)(Object)this;
      ctx.fillGradient(0, 0, self.width, self.height, from, to);
   }
}
