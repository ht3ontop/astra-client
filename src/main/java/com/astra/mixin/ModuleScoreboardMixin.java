package com.astra.mixin;

import com.astra.Effects;
import com.astra.compat.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.scores.Objective;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Scoreboard Tweaks: hide the sidebar, or draw it bigger/smaller and higher/lower (scaled at the right edge). */
@Mixin(net.minecraft.client.gui.Gui.class)
public class ModuleScoreboardMixin {
   @Inject(method = "displayScoreboardSidebar", at = @At("HEAD"), cancellable = true)
   private void astra$scoreboardStart(GuiGraphics ctx, Objective objective, CallbackInfo ci) {
      if (Effects.scoreboardHide) {
         ci.cancel();
         return;
      }

      float s = Effects.scoreboardScale / 100.0F;
      Gui.push(ctx);
      Gui.translate(ctx, ctx.guiWidth(), ctx.guiHeight() / 2.0F + Effects.scoreboardY);
      Gui.scale(ctx, s, s);
      Gui.translate(ctx, -ctx.guiWidth(), -ctx.guiHeight() / 2.0F);
   }

   @Inject(method = "displayScoreboardSidebar", at = @At("RETURN"))
   private void astra$scoreboardEnd(GuiGraphics ctx, Objective objective, CallbackInfo ci) {
      if (!Effects.scoreboardHide) {
         Gui.pop(ctx);
      }
   }
}
