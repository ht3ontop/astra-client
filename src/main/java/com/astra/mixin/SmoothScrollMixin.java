package com.astra.mixin;

import com.astra.SmoothScrollAccess;

import net.minecraft.client.gui.components.AbstractScrollArea;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Smooth scrolling for every scroll list (Minecraft's, Astra's and other mods'): the mouse wheel sets a
 * target and the list glides there, the same speed at any FPS. Dragging the bar or keys still jump.
 */
@Mixin(AbstractScrollArea.class)
public abstract class SmoothScrollMixin implements com.astra.SmoothScrollAccess {
   @Unique
   private double astra$target = Double.NaN;
   @Unique
   private long astra$last;
   @Unique
   private boolean astra$stepping;

   @Shadow
   public abstract double scrollAmount();

   @Shadow
   public abstract void setScrollAmount(double amount);

   @Shadow
   public abstract int maxScrollAmount();

   @Shadow
   protected abstract double scrollRate();

   @Inject(method = "mouseScrolled", at = @At("HEAD"), cancellable = true)
   private void astra$wheel(double mx, double my, double h, double v, CallbackInfoReturnable<Boolean> cir) {
      AbstractScrollArea self = (AbstractScrollArea)(Object)this;
      int max = this.maxScrollAmount();
      if (!self.visible || max <= 0 || v == 0.0) {
         return;
      }

      double base = Double.isNaN(this.astra$target) ? this.scrollAmount() : this.astra$target;
      this.astra$target = Math.max(0.0, Math.min(max, base - v * this.scrollRate()));
      this.astra$last = System.nanoTime();
      cir.setReturnValue(true);
   }

   @Inject(method = "setScrollAmount", at = @At("HEAD"))
   private void astra$jump(double amount, CallbackInfo ci) {
      if (!this.astra$stepping) {
         this.astra$target = Double.NaN;
      }
   }

   @Override
   public void astra$smoothStep() {
      if (Double.isNaN(this.astra$target)) {
         return;
      }

      long now = System.nanoTime();
      double dt = Math.min(0.1, (now - this.astra$last) / 1.0E9);
      this.astra$last = now;
      double target = Math.min(this.astra$target, this.maxScrollAmount());
      double cur = this.scrollAmount();
      double next = cur + (target - cur) * (1.0 - Math.exp(-dt * 18.0));
      boolean done = Math.abs(target - next) < 0.3;
      this.astra$stepping = true;
      try {
         this.setScrollAmount(done ? target : next);
      } finally {
         this.astra$stepping = false;
      }

      if (done) {
         this.astra$target = Double.NaN;
      }
   }
}
