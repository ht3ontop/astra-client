package com.astra.studio.view;

import com.astra.studio.access.AccessControl;
import com.astra.studio.config.ModConfig;

/** The studio's Smooth Hotbar setting; the glide itself is Astra's (com.astra.HotbarGlide, SmoothHotbarMixin). */
public final class SmoothHotbar {
   public static boolean active() {
      return ModConfig.get().smoothHotbar && AccessControl.isAllowed();
   }

   /** For the settings preview: the x of the frame for a target x (bar x + slot * 20). */
   public static float x(int target) {
      return target;
   }

   private SmoothHotbar() {
   }
}
