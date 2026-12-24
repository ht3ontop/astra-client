package com.astra.mixin;

import com.astra.Effects;
import com.astra.MenuTheme;
import com.astra.TitleBackground;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Screen.class)
public abstract class ScreenMixin {
   @Shadow
   protected abstract void renderPanorama(GuiGraphics ctx, float delta);

   @Inject(method = "renderPanorama", at = @At("HEAD"), cancellable = true)
   private void astra$titleBackground(GuiGraphics ctx, float delta, CallbackInfo ci) {
      Screen self = (Screen)(Object)this;
      // The pause menu's "Stars" background is its own setting (it doesn't need the custom title screen).
      if (self instanceof PauseScreen && MenuTheme.pauseStyle == 1) {
         TitleBackground.render(ctx, self.width, self.height);
         ci.cancel();
      } else if (Effects.customTitle && self instanceof TitleScreen) {
         com.astra.AuroraScene.render(ctx, self.width, self.height);
         ci.cancel();
      } else if (com.astra.AstraBackdrop.covers(self)) {
         // Server list, options and every other menu without a world: Astra's own calm background.
         com.astra.AstraBackdrop.render(ctx, self.width, self.height);
         ci.cancel();
      } else if (Effects.customTitle && self instanceof net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen) {
         com.astra.AuroraScene.render(ctx, self.width, self.height);
         ci.cancel();
      }
   }

   /** Over Astra's menu background a light flat shade instead of the vanilla menu texture (keeps text readable). */
   @Inject(method = "renderMenuBackground(Lnet/minecraft/client/gui/GuiGraphics;)V", at = @At("HEAD"), cancellable = true, require = 0)
   private void astra$backdropShade(GuiGraphics ctx, CallbackInfo ci) {
      Screen self = (Screen)(Object)this;
      if (com.astra.AstraBackdrop.covers(self)) {
         ctx.fill(0, 0, self.width, self.height, 0x30000000);
         ci.cancel();
      }
   }

   // In a world the pause menu either shows the game behind it (no blur, a light shade so the
   // buttons stay readable) or the same starry background as the title screen.
   // GUI Tweaks: no blur behind menus.
   @Inject(method = "renderBlurredBackground", at = @At("HEAD"), cancellable = true)
   private void astra$noBlur(GuiGraphics ctx, CallbackInfo ci) {
      if (Effects.guiNoBlur) {
         ci.cancel();
      } else if (com.astra.AstraBackdrop.covers((Screen)(Object)this) && !this.getClass().getName().startsWith("com.astra.")) {
         // Astra's menu background is calm and dark already: skip the full-screen blur pass (saves GPU).
         ci.cancel();
      }
   }

   @Inject(method = "renderBackground", at = @At("HEAD"), cancellable = true)
   private void astra$pauseBackground(GuiGraphics ctx, int mouseX, int mouseY, float delta, CallbackInfo ci) {
      if (!((Object)this instanceof PauseScreen) || net.minecraft.client.Minecraft.getInstance().level == null) {
         return;
      }

      Screen self = (Screen)(Object)this;
      if (MenuTheme.pauseStyle == 0) {
         // A theme picked in Design tints the shade (darker at the bottom, in the theme's colour).
         int bottom = MenuTheme.themePicked() ? 0x60000000 | MenuTheme.mixDark(MenuTheme.accent() & 0xFFFFFF, 0.72F) : 0x60000000;
         ctx.fillGradient(0, 0, self.width, self.height, 0x30000000, bottom);
         ci.cancel();
      } else if (MenuTheme.pauseStyle == 1) {
         this.renderPanorama(ctx, delta);
         ci.cancel();
      }
   }
}
