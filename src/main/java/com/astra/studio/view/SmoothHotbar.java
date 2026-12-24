package com.astra.studio.view;

import com.astra.studio.access.AccessControl;
import com.astra.studio.config.ModConfig;
import net.minecraft.util.Util;

public final class SmoothHotbar {
   private static float current = Float.NaN;
   private static long last;

   public static boolean active() {
      return ModConfig.get().smoothHotbar && AccessControl.isAllowed();
   }

   public static float x(int target) {
      long now = Util.getMillis();
      float dt = last == 0L ? 0.0F : Math.min(0.1F, (float)(now - last) / 1000.0F);
      last = now;
      if (Float.isNaN(current) || Math.abs(current - target) > 200.0F) {
         current = target;
      }

      float tau = 0.12F - 0.095F * ModConfig.get().smoothHotbarSpeed;
      current = current + (target - current) * (1.0F - (float)Math.exp(-dt / tau));
      if (Math.abs(current - target) < 0.05F) {
         current = target;
      }

      return current;
   }

   private SmoothHotbar() {
   }
}
