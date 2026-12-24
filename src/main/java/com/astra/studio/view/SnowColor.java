package com.astra.studio.view;

import com.astra.studio.access.AccessControl;
import com.astra.studio.config.ModConfig;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.resources.Identifier;

public final class SnowColor {
   private static final String SNOW = "minecraft:block/snow";
   private static final String POWDER = "minecraft:block/powder_snow";
   private static final String GRASS_SIDE = "minecraft:block/grass_block_snow";
   private static volatile String builtKey;

   private static boolean active() {
      return ModConfig.get().snowColorOn && AccessControl.isAllowed();
   }

   private static String key() {
      return active() ? Integer.toHexString(ModConfig.get().snowColor & 16777215) : "off";
   }

   public static void onSpriteLoaded(Identifier name, NativeImage image) {
      String id = name.toString();
      boolean full = id.equals("minecraft:block/snow") || id.equals("minecraft:block/powder_snow");
      if (full || id.equals("minecraft:block/grass_block_snow")) {
         builtKey = key();
         if (active()) {
            tint(image, ModConfig.get().snowColor, !full);
         }
      }
   }

   public static boolean needsReload() {
      String built = builtKey;
      return built != null && !built.equals(key());
   }

   public static int previewColor() {
      ModConfig c = ModConfig.get();
      return c.snowColorOn ? c.snowColor | 0xFF000000 : -1;
   }

   private static void tint(NativeImage image, int color, boolean onlyWhite) {
      int cr = color >> 16 & 0xFF;
      int cg = color >> 8 & 0xFF;
      int cb = color & 0xFF;

      for (int y = 0; y < image.getHeight(); y++) {
         for (int x = 0; x < image.getWidth(); x++) {
            int p = image.getPixel(x, y);
            int a = p >>> 24;
            if (a != 0) {
               int r = p >> 16 & 0xFF;
               int g = p >> 8 & 0xFF;
               int b = p & 0xFF;
               int max = Math.max(r, Math.max(g, b));
               if (!onlyWhite || b >= r && b >= g - 20 && max >= 130) {
                  float light = max / 255.0F;
                  image.setPixel(x, y, a << 24 | shade(cr, light) << 16 | shade(cg, light) << 8 | shade(cb, light));
               }
            }
         }
      }
   }

   private static int shade(int channel, float light) {
      return Math.min(255, Math.round((channel + 18) * light));
   }

   private SnowColor() {
   }
}
