package com.astra.mixin;

import com.astra.ScreenGuard;
import net.minecraft.client.KeyboardHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Remembers when you last pressed a key (see ScreenGuard). */
@Mixin(KeyboardHandler.class)
public class ScreenGuardKeyMixin {
   @Inject(method = "keyPress", at = @At("HEAD"))
   private void astra$key(long window, int action, net.minecraft.client.input.KeyEvent event, CallbackInfo ci) {
      ScreenGuard.input();
   }

   @Inject(method = "charTyped", at = @At("HEAD"))
   private void astra$char(long window, net.minecraft.client.input.CharacterEvent event, CallbackInfo ci) {
      ScreenGuard.input();
   }
}
