package com.astra.mixin;

import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Better Screens › don't reset cursor: a menu opened right after the last one keeps the mouse where it was. */
@Mixin(MouseHandler.class)
public abstract class BetterScreensInputMixin {
   @Shadow
   private double xpos;
   @Shadow
   private double ypos;

   @Inject(method = "grabMouse", at = @At("HEAD"))
   private void astra$remember(CallbackInfo ci) {
      com.astra.BetterScreens.rememberCursor(this.xpos, this.ypos);
   }

   @Inject(method = "releaseMouse", at = @At("TAIL"))
   private void astra$restore(CallbackInfo ci) {
      double[] at = com.astra.BetterScreens.restoreCursor();
      if (at != null) {
         this.xpos = at[0];
         this.ypos = at[1];
      } else if (com.astra.CursorCenter.enabled()) {
         double[] c = com.astra.CursorCenter.center();
         if (c != null) {
            this.xpos = c[0];
            this.ypos = c[1];
         }
      }
   }
}
