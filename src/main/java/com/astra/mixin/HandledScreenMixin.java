package com.astra.mixin;

import com.astra.GuiThemes;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(AbstractContainerScreen.class)
public class HandledScreenMixin {
   @ModifyArg(
      method = "renderLabels",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;drawString(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;IIIZ)V"),
      index = 4
   )
   private int astra$lightTitles(int color) {
      return color == -12566464 && GuiThemes.lightText() ? -2039584 : color;
   }
}
