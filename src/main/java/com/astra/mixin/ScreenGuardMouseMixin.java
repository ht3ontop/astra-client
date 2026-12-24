package com.astra.mixin;

import com.astra.ScreenGuard;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Remembers when you last pressed a mouse button (see ScreenGuard). */
@Mixin(MouseHandler.class)
public class ScreenGuardMouseMixin {
   @Inject(method = "onButton", at = @At("HEAD"))
   private void astra$button(long window, net.minecraft.client.input.MouseButtonInfo info, int action, CallbackInfo ci) {
      ScreenGuard.input();
   }
}
