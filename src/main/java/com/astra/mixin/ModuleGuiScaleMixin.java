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

/** GUI Tweaks: the hotbar (with hearts, hunger, XP) at its own GUI scale, grown from the bottom middle. */
@Mixin(net.minecraft.client.gui.Gui.class)
public class ModuleGuiScaleMixin {
   @Unique
   private boolean astra$scaled;

   @Inject(method = "renderHotbarAndDecorations", at = @At("HEAD"))
   private void astra$hotbarStart(GuiGraphics ctx, DeltaTracker delta, CallbackInfo ci) {
      float f = GuiScales.hotbar(Minecraft.getInstance());
      this.astra$scaled = Math.abs(f - 1.0F) > 0.001F;
      if (this.astra$scaled) {
         Gui.push(ctx);
         Gui.translate(ctx, ctx.guiWidth() / 2.0F, ctx.guiHeight());
         Gui.scale(ctx, f, f);
         Gui.translate(ctx, -ctx.guiWidth() / 2.0F, -ctx.guiHeight());
      }
   }

   @Inject(method = "renderHotbarAndDecorations", at = @At("RETURN"))
   private void astra$hotbarEnd(GuiGraphics ctx, DeltaTracker delta, CallbackInfo ci) {
      if (this.astra$scaled) {
         this.astra$scaled = false;
         Gui.pop(ctx);
      }
   }
}
