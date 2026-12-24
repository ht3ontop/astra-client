package com.astra.mixin;

import com.astra.ScreenGuard;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Chat and your inventory only close when you do it (see ScreenGuard). */
@Mixin(Minecraft.class)
public class ScreenGuardMixin {
   @Inject(method = "setScreen", at = @At("HEAD"), cancellable = true)
   private void astra$keepOpen(Screen next, CallbackInfo ci) {
      if (ScreenGuard.blockClose((Minecraft)(Object)this, next)) {
         ci.cancel();
      }
   }
}
