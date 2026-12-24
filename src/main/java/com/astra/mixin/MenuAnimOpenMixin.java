package com.astra.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Menu Animations: remembers when a menu was opened. */
@Mixin(Minecraft.class)
public class MenuAnimOpenMixin {
   @Shadow
   public Screen screen;

   @Inject(method = "setScreen", at = @At("HEAD"))
   private void astra$opened(Screen next, CallbackInfo ci) {
      com.astra.MenuAnim.opened(this.screen, next);
   }
}
