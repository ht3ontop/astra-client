package com.astra;

import java.util.Locale;

/**
 * Easing curves for emote keyframes, named like GeckoLib / Blockbench name them (easeOutBack,
 * easeInOutSine, ...). Own implementation of the standard formulas.
 */
public final class Easing {
   private static final float C1 = 1.70158F;
   private static final float C2 = C1 * 1.525F;
   private static final float C3 = C1 + 1.0F;
   private static final float C4 = (float)(2.0 * Math.PI / 3.0);

   private Easing() {
   }

   /** k (0..1) through the named curve; unknown names are linear. */
   public static float apply(String name, float k) {
      k = Math.max(0.0F, Math.min(1.0F, k));
      return switch (name.toLowerCase(Locale.ROOT)) {
         case "step" -> k < 1.0F ? 0.0F : 1.0F;
         case "easeinsine" -> 1.0F - (float)Math.cos(k * Math.PI / 2.0);
         case "easeoutsine" -> (float)Math.sin(k * Math.PI / 2.0);
         case "easeinoutsine" -> -((float)Math.cos(Math.PI * k) - 1.0F) / 2.0F;
         case "easeinquad" -> k * k;
         case "easeoutquad" -> 1.0F - (1.0F - k) * (1.0F - k);
         case "easeinoutquad" -> k < 0.5F ? 2.0F * k * k : 1.0F - (float)Math.pow(-2.0F * k + 2.0F, 2.0) / 2.0F;
         case "easeincubic" -> k * k * k;
         case "easeoutcubic" -> 1.0F - (float)Math.pow(1.0F - k, 3.0);
         case "easeinoutcubic" -> k < 0.5F ? 4.0F * k * k * k : 1.0F - (float)Math.pow(-2.0F * k + 2.0F, 3.0) / 2.0F;
         case "easeinexpo" -> k == 0.0F ? 0.0F : (float)Math.pow(2.0, 10.0 * k - 10.0);
         case "easeoutexpo" -> k == 1.0F ? 1.0F : 1.0F - (float)Math.pow(2.0, -10.0 * k);
         case "easeinback" -> C3 * k * k * k - C1 * k * k;
         case "easeoutback" -> 1.0F + C3 * (float)Math.pow(k - 1.0F, 3.0) + C1 * (float)Math.pow(k - 1.0F, 2.0);
         case "easeinoutback" -> k < 0.5F
            ? (float)(Math.pow(2.0 * k, 2.0) * ((C2 + 1.0F) * 2.0F * k - C2)) / 2.0F
            : (float)(Math.pow(2.0 * k - 2.0, 2.0) * ((C2 + 1.0F) * (k * 2.0F - 2.0F) + C2) + 2.0) / 2.0F;
         case "easeoutelastic" -> k == 0.0F ? 0.0F : k == 1.0F ? 1.0F : (float)(Math.pow(2.0, -10.0 * k) * Math.sin((k * 10.0 - 0.75) * C4) + 1.0);
         case "easeinelastic" -> k == 0.0F ? 0.0F : k == 1.0F ? 1.0F : (float)(-Math.pow(2.0, 10.0 * k - 10.0) * Math.sin((k * 10.0 - 10.75) * C4));
         case "easeoutbounce" -> bounce(k);
         case "easeinbounce" -> 1.0F - bounce(1.0F - k);
         default -> k;
      };
   }

   private static float bounce(float k) {
      float n = 7.5625F;
      float d = 2.75F;
      if (k < 1.0F / d) {
         return n * k * k;
      } else if (k < 2.0F / d) {
         k -= 1.5F / d;
         return n * k * k + 0.75F;
      } else if (k < 2.5F / d) {
         k -= 2.25F / d;
         return n * k * k + 0.9375F;
      } else {
         k -= 2.625F / d;
         return n * k * k + 0.984375F;
      }
   }
}
