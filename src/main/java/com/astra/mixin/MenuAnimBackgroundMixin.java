package com.astra.mixin;

import com.astra.MenuAnim;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Menu Animations: a menu's background (the dark shade over the game) is drawn without the opening
 * transform, so it covers the whole screen from the first frame instead of growing from bright to dark.
 * The Astra menu draws its window in renderBackground too, so it keeps the shade still on its own.
 */
@Mixin(Screen.class)
public class MenuAnimBackgroundMixin {
   //#if MC >= 26.4
   //$$ @WrapOperation(method = "extractRenderStateWithTooltipAndSubtitles", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/Screen;extractBackground(Lnet/minecraft/client/gui/GuiGraphics;)V"))
   //$$ private void astra$stillBackground(Screen screen, GuiGraphics ctx, Operation<Void> original) {
   //$$    if (screen instanceof com.astra.gui.AstraScreen) {
   //$$       original.call(screen, ctx);
   //$$    } else {
   //$$       MenuAnim.flat(ctx, () -> original.call(screen, ctx));
   //$$    }
   //$$ }
   //#elseif MC >= 26.1
   //$$ @WrapOperation(method = "extractRenderStateWithTooltipAndSubtitles", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/Screen;extractBackground(Lnet/minecraft/client/gui/GuiGraphics;IIF)V"))
   //$$ private void astra$stillBackground(Screen screen, GuiGraphics ctx, int mx, int my, float delta, Operation<Void> original) {
   //$$    if (screen instanceof com.astra.gui.AstraScreen) {
   //$$       original.call(screen, ctx, mx, my, delta);
   //$$    } else {
   //$$       MenuAnim.flat(ctx, () -> original.call(screen, ctx, mx, my, delta));
   //$$    }
   //$$ }
   //#else
   @WrapOperation(method = "renderWithTooltipAndSubtitles", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/Screen;renderBackground(Lnet/minecraft/client/gui/GuiGraphics;IIF)V"))
   private void astra$stillBackground(Screen screen, GuiGraphics ctx, int mx, int my, float delta, Operation<Void> original) {
      if (screen instanceof com.astra.gui.AstraScreen) {
         original.call(screen, ctx, mx, my, delta);
      } else {
         MenuAnim.flat(ctx, () -> original.call(screen, ctx, mx, my, delta));
      }
   }
   //#endif
}
