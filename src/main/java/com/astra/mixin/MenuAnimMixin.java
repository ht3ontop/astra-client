package com.astra.mixin;

import com.astra.MenuAnim;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Menu Animations: the open screen is drawn with its opening transform. */
@Mixin(GameRenderer.class)
public class MenuAnimMixin {
   @WrapOperation(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/Screen;renderWithTooltipAndSubtitles(Lnet/minecraft/client/gui/GuiGraphics;IIF)V"))
   private void astra$animate(Screen screen, GuiGraphics ctx, int mx, int my, float delta, Operation<Void> original) {
      boolean pushed = MenuAnim.begin(ctx, screen);
      try {
         original.call(screen, ctx, mx, my, delta);
      } finally {
         MenuAnim.end(ctx, pushed);
      }

      if (com.astra.AccountSwitchFx.active()) {
         ctx.nextStratum();
         com.astra.AccountSwitchFx.render(ctx);
      }
   }
}
