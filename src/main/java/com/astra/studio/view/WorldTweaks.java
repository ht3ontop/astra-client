package com.astra.studio.view;

import com.astra.studio.access.AccessControl;
import com.astra.studio.config.ModConfig;

public final class WorldTweaks {
   public static volatile long previewTime = -1L;

   public static boolean hideWeather() {
      return AccessControl.isAllowed() && ModConfig.get().hideWeather;
   }

   public static long fixedTime() {
      if (!AccessControl.isAllowed()) {
         return -1L;
      } else if (previewTime >= 0L) {
         return previewTime;
      } else {
         return switch (ModConfig.get().timeMode) {
            case NORMAL -> -1L;
            case DAY -> 6000L;
            case NIGHT -> 18000L;
            case MORNING -> 23500L;
            case EVENING -> 12500L;
         };
      }
   }

   public static double gamma(double vanilla) {
      ModConfig c = ModConfig.get();
      return AccessControl.isAllowed() && c.fullbright ? Math.max(vanilla, 1.0 + c.fullbrightStrength * 14.0) : vanilla;
   }

   private WorldTweaks() {
   }
}
