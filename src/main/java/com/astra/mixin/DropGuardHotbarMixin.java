package com.astra.mixin;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Drop Guard: tells the lock mixin when the hotbar (and not the inventory) is being drawn. */
@Mixin(net.minecraft.client.gui.Gui.class)
public abstract class DropGuardHotbarMixin {
   @Inject(method = "renderItemHotbar", at = @At("HEAD"))
   private void astra$hotbarStart(GuiGraphics g, DeltaTracker t, CallbackInfo ci) {
      com.astra.DropGuard.inHotbar = true;
   }

   @Inject(method = "renderItemHotbar", at = @At("RETURN"))
   private void astra$hotbarEnd(GuiGraphics g, DeltaTracker t, CallbackInfo ci) {
      com.astra.DropGuard.inHotbar = false;
   }
}
