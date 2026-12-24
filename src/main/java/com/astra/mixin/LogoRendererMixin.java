package com.astra.mixin;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.LogoRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** On the glass title screen astra draws its own logo instead of the Minecraft one. */
@Mixin(LogoRenderer.class)
public class LogoRendererMixin {
   @Inject(method = "renderLogo(Lnet/minecraft/client/gui/GuiGraphics;IFI)V", at = @At("HEAD"), cancellable = true)
   private void astra$noLogo(GuiGraphics ctx, int width, float alpha, int y, CallbackInfo ci) {
      if (com.astra.Effects.customTitle && net.minecraft.client.Minecraft.getInstance().screen instanceof net.minecraft.client.gui.screens.TitleScreen) {
         ci.cancel();
      }
   }
}
