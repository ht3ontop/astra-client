package com.astra;

/**
 * Smooth Hotbar: where the selection frame is, in slots (0-8, fractions while it glides). Works in slot steps
 * instead of pixels, so a change of GUI scale or window size never makes it jump, and going from slot 9 to 1
 * (or back) with the scroll wheel glides out on one side and in on the other instead of sliding across the bar.
 */
public final class HotbarGlide {
   /** The in-game hotbar. */
   public static final HotbarGlide GAME = new HotbarGlide();
   /** Previews in menus. */
   public static final HotbarGlide PREVIEW = new HotbarGlide();

   private float pos = Float.NaN;
   private int target;
   private long last;

   /** Is the glide on (Astra's Smooth Hotbar module, or the studio setting)? */
   public static boolean on() {
      if (Effects.smoothHotbar) {
         return true;
      }

      try {
         return com.astra.studio.view.SmoothHotbar.active();
      } catch (RuntimeException e) {
         return false;
      }
   }

   /** Speed 0..1 (Astra's slider, else the studio one). */
   public static float speed() {
      if (Effects.smoothHotbar) {
         return Math.max(0, Math.min(100, Effects.smoothHotbarSpeed)) / 100.0F;
      }

      try {
         return com.astra.studio.config.ModConfig.get().smoothHotbarSpeed;
      } catch (RuntimeException e) {
         return 0.5F;
      }
   }

   public float step(int slot) {
      return this.step(slot, net.minecraft.util.Util.getMillis(), speed());
   }

   public float step(int slot, long now, float speed) {
      long gap = now - this.last;
      this.last = now;
      if (Float.isNaN(this.pos) || gap > 400L || gap < 0L) {
         // first frame, or the hotbar wasn't drawn for a while (menu, F1): no glide from an old place
         this.target = slot;
         this.pos = slot;
         return this.pos;
      }

      if (slot != this.target) {
         if (this.target - slot == 8) {
            this.pos -= 9.0F; // 9 -> 1: keep going right, come in from the left
         } else if (slot - this.target == 8) {
            this.pos += 9.0F;
         }

         this.target = slot;
      }

      // time constant 70 ms (slow) to 12 ms (fast); frame-rate independent
      float tau = 70.0F - 58.0F * Math.max(0.0F, Math.min(1.0F, speed));
      this.pos += (this.target - this.pos) * (1.0F - (float)Math.exp(-gap / tau));
      if (Math.abs(this.pos - this.target) < 0.02F) {
         this.pos = this.target;
      }

      return this.pos;
   }
}
