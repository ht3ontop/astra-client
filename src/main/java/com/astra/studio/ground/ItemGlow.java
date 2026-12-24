package com.astra.studio.ground;

import com.astra.studio.access.AccessControl;
import com.astra.studio.config.ModConfig;
import com.astra.studio.hit.HitColor;
import com.astra.studio.perf.FpsSaver;
import net.minecraft.util.Util;

public final class ItemGlow {
   public static int outline() {
      ModConfig c = ModConfig.get();
      if (c.itemGlowOn && AccessControl.isAllowed() && !FpsSaver.off("glow")) {
         int rgb = (c.itemGlowRainbow ? HitColor.rainbow((float)Util.getMillis() / 1000.0F) : c.itemGlowColor) & 16777215;
         if (rgb == 0) {
            rgb = 65793;
         }

         return 0xFF000000 | rgb;
      } else {
         return 0;
      }
   }

   private ItemGlow() {
   }
}
