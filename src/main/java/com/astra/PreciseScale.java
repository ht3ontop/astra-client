package com.astra;

import java.lang.reflect.Method;
import net.minecraft.client.Minecraft;

/**
 * The "Precise GUI Scale" mod draws the hotbar (and the bars over it) bigger or smaller than the
 * rest of the HUD, scaled around the bottom middle of the screen. Astra's HUD parts that sit next
 * to the hotbar use the same factor so they move along. 1 when that mod isn't installed.
 */
public final class PreciseScale {
   private static Method factor;
   private static boolean looked;

   private PreciseScale() {
   }

   public static float hotbar(Minecraft mc) {
      if (!looked) {
         looked = true;
         try {
            factor = Class.forName("com.scale.preciseguiscale.ScaleController").getDeclaredMethod("hotbarScaleFactor", Minecraft.class);
            factor.setAccessible(true);
         } catch (Throwable e) {
            factor = null;
         }
      }

      float own = GuiScales.hotbar(mc);
      if (factor == null) {
         return own;
      }

      try {
         float f = ((Number)factor.invoke(null, mc)).floatValue();
         return (f > 0.05F && f < 20.0F ? f : 1.0F) * own;
      } catch (Throwable e) {
         return own;
      }
   }
}
