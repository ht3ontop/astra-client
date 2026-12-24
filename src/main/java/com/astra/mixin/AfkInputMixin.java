package com.astra.mixin;

import com.astra.AfkScreen;
import net.minecraft.client.KeyboardHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** AFK Screen: every key press counts as activity. */
@Mixin(KeyboardHandler.class)
public class AfkInputMixin {
   @Inject(method = "keyPress", at = @At("HEAD"))
   private void astra$afkKey(CallbackInfo ci) {
      AfkScreen.activity();
   }

   @Inject(method = "charTyped", at = @At("HEAD"))
   private void astra$afkChar(CallbackInfo ci) {
      AfkScreen.activity();
   }
}
