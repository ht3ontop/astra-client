package com.astra.mixin;

import com.astra.GuiScales;
import com.astra.compat.Gui;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * GUI scales: with an inventory, the chat or a menu open the HUD (hotbar, crosshair, chat lines…)
 * keeps its own size instead of taking the open screen's. Runs before the other HUD hooks.
 */
@Mixin(net.minecraft.client.gui.Gui.class)
public class GuiScaleHudMixin {
   @Unique
   private boolean astra$hudScaled;

   @Inject(method = "render", at = @At("HEAD"))
   private void astra$hudStart(GuiGraphics ctx, DeltaTracker delta, CallbackInfo ci) {
      float f = GuiScales.beginHud(Minecraft.getInstance());
      this.astra$hudScaled = f > 0.0F;
      if (this.astra$hudScaled) {
         Gui.push(ctx);
         Gui.scale(ctx, f, f);
      }
   }

   @Inject(method = "render", at = @At("RETURN"))
   private void astra$hudEnd(GuiGraphics ctx, DeltaTracker delta, CallbackInfo ci) {
      if (this.astra$hudScaled) {
         this.astra$hudScaled = false;
         Gui.pop(ctx);
         GuiScales.endHud(Minecraft.getInstance());
      }
   }
}
