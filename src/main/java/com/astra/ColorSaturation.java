package com.astra;

import com.mojang.blaze3d.resource.GraphicsResourceAllocator;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelTargetBundle;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.resources.Identifier;

/**
 * Color Saturation: the world is drawn with more or less colour (0 % = grey, 200 % = very colourful),
 * in steps of 10 %. A post effect after the world, before the HUD, so menus and text keep their colours.
 */
public final class ColorSaturation {
   private static boolean warned;
   private static boolean ran;

   private ColorSaturation() {
   }

   /** The saturation step actually used: 0..20 (x10 %), 10 = unchanged. */
   public static int step() {
      return Math.max(0, Math.min(20, Math.round(Effects.colorSaturation / 10.0F)));
   }

   public static void apply(GraphicsResourceAllocator pool) {
      Minecraft mc = Minecraft.getInstance();
      int s = step();
      if (!Effects.colorSaturationOn || s == 10 || mc.level == null) {
         return;
      }

      try {
         PostChain chain = mc.getShaderManager().getPostChain(Identifier.fromNamespaceAndPath("astra", "saturation_" + s), LevelTargetBundle.MAIN_TARGETS);
         if (chain != null) {
            chain.process(mc.getMainRenderTarget(), pool);
            ran = true;
         }
      } catch (RuntimeException e) {
         if (!warned) {
            warned = true;
            AstraClient.LOGGER.warn("Color saturation failed: {}", e.toString());
         }
      }
   }

   public static boolean workedForTest() {
      return ran && !warned;
   }
}
