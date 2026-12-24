package com.astra.studio.view;

import com.astra.studio.access.AccessControl;
import com.astra.studio.config.ModConfig;
import net.minecraft.util.Util;
import net.minecraft.client.Minecraft;

public final class GrassColor {
   private static long changedAt = -1L;

   public static boolean active() {
      return ModConfig.get().grassColorOn && AccessControl.isAllowed();
   }

   public static int color(int vanilla) {
      return active() ? ModConfig.get().grassColor & 16777215 | vanilla & 0xFF000000 : vanilla;
   }

   public static int previewColor(int vanilla) {
      return active() ? ModConfig.get().grassColor | 0xFF000000 : vanilla;
   }

   public static void changed() {
      changedAt = Util.getMillis();
   }

   public static void tick(Minecraft client) {
      if (changedAt >= 0L && Util.getMillis() - changedAt >= 250L) {
         changedAt = -1L;
         if (client.level != null) {
            client.levelRenderer.allChanged();
         }
      }
   }

   private GrassColor() {
   }
}
