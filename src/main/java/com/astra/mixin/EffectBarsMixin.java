package com.astra.mixin;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Status Effect Bars: time bars under the effect icons. */
@Mixin(Gui.class)
public class EffectBarsMixin {
   @Inject(method = "renderEffects", at = @At("TAIL"))
   private void astra$bars(GuiGraphics ctx, DeltaTracker delta, CallbackInfo ci) {
      com.astra.EffectBars.render(ctx);
   }
}
