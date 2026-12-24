package com.astra;

import net.minecraft.client.Minecraft;

/** GUI Tweaks › Crosshair size as a factor of the current GUI scale (1 = unchanged). */
public final class CrosshairScale {
   private CrosshairScale() {
   }

   public static float factor() {
      int size = AstraConfig.crosshairSize();
      if (size <= 0) {
         return 1.0F;
      }

      double gui = GuiScales.scaleFor(Minecraft.getInstance());
      return gui <= 0.0 ? 1.0F : (float)(size / gui);
   }
}
