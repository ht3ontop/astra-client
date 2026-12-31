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
//#if MC >= 26.1
//$$ // 26.x: the screen is drawn from Gui.extractRenderState (net.minecraft.client.gui.Gui, see renames-26.txt).
//$$ @Mixin(net.minecraft.client.gui.Gui.class)
//#else
@Mixin(GameRenderer.class)
//#endif
public class MenuAnimMixin {
   //#if MC >= 26.4
   //$$ @WrapOperation(method = "extractRenderState", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/Screen;extractRenderStateWithTooltipAndSubtitles(Lnet/minecraft/client/gui/GuiGraphics;)V"))
   //$$ private void astra$animate(Screen screen, GuiGraphics ctx, Operation<Void> original) {
   //$$    boolean pushed = MenuAnim.begin(ctx, screen);
   //$$    try {
   //$$       original.call(screen, ctx);
   //#elseif MC >= 26.1
   //$$ @WrapOperation(method = "extractRenderState", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/Screen;extractRenderStateWithTooltipAndSubtitles(Lnet/minecraft/client/gui/GuiGraphics;IIF)V"))
   //$$ private void astra$animate(Screen screen, GuiGraphics ctx, int mx, int my, float delta, Operation<Void> original) {
   //$$    boolean pushed = MenuAnim.begin(ctx, screen);
   //$$    try {
   //$$       original.call(screen, ctx, mx, my, delta);
   //#else
   @WrapOperation(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/Screen;renderWithTooltipAndSubtitles(Lnet/minecraft/client/gui/GuiGraphics;IIF)V"))
   private void astra$animate(Screen screen, GuiGraphics ctx, int mx, int my, float delta, Operation<Void> original) {
      boolean pushed = MenuAnim.begin(ctx, screen);
      try {
         original.call(screen, ctx, mx, my, delta);
   //#endif
      } finally {
         MenuAnim.end(ctx, pushed);
      }

      if (com.astra.AccountSwitchFx.active()) {
         ctx.nextStratum();
         com.astra.AccountSwitchFx.render(ctx);
      }
   }
}
