package com.astra.mixin;

import net.minecraft.client.MouseHandler;
import net.minecraft.client.input.MouseButtonInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** CPS Counter / Keystrokes Overlay: every mouse press and release, counted exactly (also in menus). */
@Mixin(MouseHandler.class)
public abstract class HudModsMouseMixin {
   @Inject(method = "onButton", at = @At("HEAD"))
   private void astra$click(long window, MouseButtonInfo info, int action, CallbackInfo ci) {
      com.astra.HudMods.onButton(info.button(), action);
   }
}
