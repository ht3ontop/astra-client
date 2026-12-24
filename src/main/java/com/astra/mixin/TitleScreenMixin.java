package com.astra.mixin;

import com.astra.Effects;
import com.astra.TitleBackground;
import com.astra.compat.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.SplashRenderer;
import net.minecraft.client.gui.screens.TitleScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(TitleScreen.class)
public class TitleScreenMixin {
   @Shadow
   private SplashRenderer splash;
   @Unique
   private String astra$splash;

   /** The version line in the bottom left corner, smaller (the copyright line is drawn by GlassMenus). */
   @com.llamalad7.mixinextras.injector.v2.WrapWithCondition(
      method = "render",
      //#if MC >= 26.1
      //$$ at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;text(Lnet/minecraft/client/gui/Font;Ljava/lang/String;III)V")
      //#else
      at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;drawString(Lnet/minecraft/client/gui/Font;Ljava/lang/String;III)V")
      //#endif
   )
   private boolean astra$smallVersion(GuiGraphics ctx, net.minecraft.client.gui.Font font, String text, int x, int y, int color) {
      if (!Effects.customTitle) {
         return true;
      }
      com.astra.GlassMenus.smallText(ctx, font, text, x, ((net.minecraft.client.gui.screens.Screen)(Object)this).height - 7);
      return false;
   }

   @Inject(method = "render", at = @At("HEAD"))
   private void astra$splashes(GuiGraphics ctx, int mx, int my, float delta, CallbackInfo ci) {
      // The glass title screen has no splash (the astra logo stands alone).
      if (Effects.customTitle) {
         this.splash = null;
         // Buttons fade in with the logo when the title screen opens.
         float fade = com.astra.TitleSnow.fade();
         for (net.minecraft.client.gui.components.AbstractWidget w : net.fabricmc.fabric.api.client.screen.v1.Screens.getButtons((net.minecraft.client.gui.screens.Screen)(Object)this)) {
            w.setAlpha(fade);
         }
      }
   }
}
