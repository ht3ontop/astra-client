package com.astra.mixin;

import com.astra.MenuAnim;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.Scoreboard;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Menu Animations › Tab list: unfolds from the top when you press Tab. */
@Mixin(PlayerTabOverlay.class)
public class MenuAnimTabMixin {
   @Unique
   private boolean astra$pushed;

   @Inject(method = "setVisible", at = @At("HEAD"))
   private void astra$visible(boolean visible, CallbackInfo ci) {
      MenuAnim.tabVisible(visible);
   }

   @Inject(method = "render", at = @At("HEAD"))
   private void astra$begin(GuiGraphics ctx, int width, Scoreboard scoreboard, Objective objective, CallbackInfo ci) {
      this.astra$pushed = MenuAnim.beginTab(ctx, width);
   }

   @Inject(method = "render", at = @At("RETURN"))
   private void astra$end(GuiGraphics ctx, int width, Scoreboard scoreboard, Objective objective, CallbackInfo ci) {
      MenuAnim.end(ctx, this.astra$pushed);
      this.astra$pushed = false;
   }
}
