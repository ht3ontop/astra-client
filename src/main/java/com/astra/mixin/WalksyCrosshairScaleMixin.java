package com.astra.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * GUI Tweaks › Crosshair size also for Walksy's Crosshair Addons: its ring / indicators are WalksyLib
 * HUD spaces drawn at the normal GUI scale, so with a bigger crosshair they sat inside it. They're
 * scaled around the screen centre by the same factor as the crosshair; nothing else changes.
 */
@Pseudo
@Mixin(targets = "main.walksy.lib.core.hud.HudSpace", remap = false)
public class WalksyCrosshairScaleMixin {
   @Unique
   private Object astra$pose;

   @Inject(method = "render", at = @At("HEAD"), remap = false, require = 0)
   private void astra$scaleStart(CallbackInfo ci) {
      this.astra$pose = null;
      float s = com.astra.CrosshairScale.factor();
      if (s == 1.0F) {
         return;
      }

      try {
         String id = (String)this.getClass().getMethod("id").invoke(this);
         if (id == null || !id.startsWith("crosshairaddons:")) {
            return;
         }

         var field = Class.forName("main.walksy.lib.core.render.GuiContext").getDeclaredField("lastGraphics");
         field.setAccessible(true);
         Object g = field.get(null);
         if (g == null) {
            return;
         }

         org.joml.Matrix3x2fStack pose = (org.joml.Matrix3x2fStack)g.getClass().getMethod("pose").invoke(g);
         int w = (Integer)g.getClass().getMethod("guiWidth").invoke(g);
         int h = (Integer)g.getClass().getMethod("guiHeight").invoke(g);
         pose.pushMatrix();
         pose.translate(w / 2.0F, h / 2.0F);
         pose.scale(s, s);
         pose.translate(-w / 2.0F, -h / 2.0F);
         this.astra$pose = pose;
      } catch (Throwable ignored) {
      }
   }

   @Inject(method = "render", at = @At("RETURN"), remap = false, require = 0)
   private void astra$scaleEnd(CallbackInfo ci) {
      if (this.astra$pose instanceof org.joml.Matrix3x2fStack pose) {
         pose.popMatrix();
      }

      this.astra$pose = null;
   }
}
