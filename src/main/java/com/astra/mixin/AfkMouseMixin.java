package com.astra.mixin;

import com.astra.AfkScreen;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.input.MouseButtonInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** AFK Screen: clicks, scrolling and moving the mouse count as activity. */
@Mixin(MouseHandler.class)
public class AfkMouseMixin {
   @Inject(method = "onButton", at = @At("HEAD"))
   private void astra$afkButton(long window, MouseButtonInfo info, int action, CallbackInfo ci) {
      AfkScreen.activity();
   }

   @Inject(method = "onScroll", at = @At("HEAD"))
   private void astra$afkScroll(long window, double dx, double dy, CallbackInfo ci) {
      AfkScreen.activity();
   }

   @Inject(method = "onMove", at = @At("HEAD"))
   private void astra$afkMove(long window, double x, double y, CallbackInfo ci) {
      AfkScreen.moved(x, y);
   }
}
