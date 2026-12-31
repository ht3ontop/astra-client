package com.astra.mixin;

import com.astra.GuiScales;
import com.mojang.blaze3d.platform.Window;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;

/**
 * GUI Tweaks › GUI scales (after Precise GUI Scale by Zexn, MIT): the window reports the scale of
 * what's on screen right now (HUD, chat, inventory or menu) and the scaled size worked out from it.
 * Does nothing while every scale is "Normal" or the Precise GUI Scale mod is installed.
 */
@Mixin(value = Window.class, priority = 2000)
public abstract class InventoryScaleWindowMixin implements GuiScales.Fractional {
   @Shadow
   private int framebufferWidth;
   @Shadow
   private int framebufferHeight;
   @Shadow
   private int guiScaledWidth;
   @Shadow
   private int guiScaledHeight;

   // @ModifyReturnValue (these getters are asked many times per frame): no CallbackInfoReturnable per call.
   @ModifyReturnValue(method = "getGuiScale", at = @At("RETURN"))
   private int astra$scale(int scale) {
      return GuiScales.active() ? GuiScales.integerScaleFor(Minecraft.getInstance()) : scale;
   }

   @Inject(method = "setGuiScale", at = @At("TAIL"))
   private void astra$vanillaScale(int scale, CallbackInfo ci) {
      // The normal scale always comes from the video setting: a mod (or a pack reload) that sets the scale it just read
      // from getGuiScale() would otherwise hand us the inventory / menu scale, and the whole GUI stayed that big.
      GuiScales.setVanilla(GuiScales.vanillaFromOptions(scale));
      if (GuiScales.active()) {
         this.astra$refreshScale();
      }
   }

   @ModifyReturnValue(method = "getGuiScaledWidth", at = @At("RETURN"))
   private int astra$width(int width) {
      return GuiScales.active() ? this.guiScaledWidth : width;
   }

   @ModifyReturnValue(method = "getGuiScaledHeight", at = @At("RETURN"))
   private int astra$height(int height) {
      return GuiScales.active() ? this.guiScaledHeight : height;
   }

   @Override
   public void astra$refreshScale() {
      double scale = GuiScales.scaleFor(Minecraft.getInstance());
      this.guiScaledWidth = GuiScales.scaledSize(this.framebufferWidth, scale);
      this.guiScaledHeight = GuiScales.scaledSize(this.framebufferHeight, scale);
   }
}
