package com.astra.studio.view;

import com.astra.studio.access.AccessControl;
import com.astra.studio.compat.Compat;
import com.astra.studio.config.ModConfig;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.resources.Identifier;
import net.minecraft.client.Minecraft;
import com.mojang.blaze3d.resource.GraphicsResourceAllocator;
import net.minecraft.client.renderer.LevelTargetBundle;

public final class ColorGrade {
   private static final Identifier CHAIN = Identifier.fromNamespaceAndPath("astrax", "color_grade");
   private static final Identifier PARAMS = Identifier.fromNamespaceAndPath("astrax", "textures/effect/color_grade_params.png");
   private static DynamicTexture params;
   private static int lastValue;
   private static boolean failed;

   public static boolean active() {
      ModConfig c = ModConfig.get();
      boolean changed = Math.abs(c.colorHue) > 0.5F
         || Math.abs(c.colorSaturation - 1.0F) > 0.01F
         || Math.abs(c.colorBrightness - 1.0F) > 0.01F
         || Math.abs(c.colorContrast - 1.0F) > 0.01F;
      return c.colorGradeOn && changed && !failed && AccessControl.isAllowed();
   }

   public static void apply(GraphicsResourceAllocator pool) {
      Minecraft mc = Minecraft.getInstance();
      if (active() && mc.level != null) {
         try {
            ModConfig c = ModConfig.get();
            int r = byteOf((c.colorHue / 180.0F + 1.0F) / 2.0F);
            int g = byteOf(c.colorSaturation / 2.0F);
            int b = byteOf(c.colorBrightness / 2.0F);
            int a = byteOf(c.colorContrast / 2.0F);
            int v = a << 24 | r << 16 | g << 8 | b;
            if (params == null) {
               params = (DynamicTexture)Compat.smoothTexture("color grade", new NativeImage(1, 1, true));
               mc.getTextureManager().register(PARAMS, params);
               lastValue = ~v;
            }

            if (v != lastValue) {
               lastValue = v;
               params.getPixels().setPixel(0, 0, v);
               params.upload();
            }

            PostChain chain = mc.getShaderManager().getPostChain(CHAIN, LevelTargetBundle.MAIN_TARGETS);
            if (chain == null) {
               failed = true;
               System.err.println("[Astra] Farben aus: Shader laesst sich nicht laden");
               return;
            }

            chain.process(mc.getMainRenderTarget(), pool);
         } catch (Exception var9) {
            failed = true;
            System.err.println("[Astra] Farben aus: " + var9);
         }
      }
   }

   private static int byteOf(float v) {
      return Math.round(Math.max(0.0F, Math.min(1.0F, v)) * 255.0F);
   }

   private ColorGrade() {
   }
}
