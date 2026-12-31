package com.astra;

import com.astra.compat.Gui;
import com.mojang.blaze3d.platform.NativeImage;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.util.Util;

public final class DamageTint {
   private static final int VANILLA = -1291911168;
   public static DynamicTexture texture;
   private static String shown = "";
   public static final String SHADER_MARK = "MEDC_GRADIENT";
   private static boolean shaderReady;
   public static int currentGradient = -1;
   private static long shaderChecked;
   /** Does the entity shader carry Astra's patch? Read once per resource reload (null = read again). */
   private static volatile Boolean shaderPatched;
   private static boolean irisLooked;
   private static Object irisApi;
   private static java.lang.reflect.Method irisInUse;

   private DamageTint() {
   }

   public static float strength() {
      return Effects.tintOpacity / 100.0F;
   }

   public static void refresh() {
      if (texture != null) {
         boolean on = Effects.damageTint;
         String sig = on ? Effects.tintColor + "/" + Effects.tintColor2 + "/" + Effects.tintGradient + "/" + Effects.tintOpacity : "vanilla";
         if (!sig.equals(shown)) {
            NativeImage img = texture.getPixels();
            if (img != null) {
               int alpha = Math.round((1.0F - strength()) * 255.0F) << 24;

               for (int y = 0; y < 8; y++) {
                  int c = !on ? -1291911168 : alpha | (Effects.tintGradient ? Effects.mix(Effects.tintColor, Effects.tintColor2, y / 7.0F) : Effects.tintColor);

                  for (int x = 0; x < 16; x++) {
                     Gui.setPx(img, x, y, c);
                  }
               }

               texture.upload();
               shown = sig;
            }
         }
      }
   }

   public static boolean gradientActive() {
      if (Effects.damageTint && Effects.tintGradient) {
         long now = Util.getMillis();
         if (now - shaderChecked > 3000L) {
            shaderChecked = now;
            Boolean patched = shaderPatched;
            if (patched == null) {
               patched = shaderInUse();
               shaderPatched = patched;
            }

            shaderReady = patched && !irisShadersOn();
         }

         return shaderReady;
      } else {
         return false;
      }
   }

   public static int gradientOverlay(int whiteU, double feetY, float height) {
      int feet = (int)Math.round((Math.max(-64.0, Math.min(63.9, feetY)) + 64.0) * 16.0) & 2047;
      int h = Math.max(1, Math.min(15, Math.round(height * 4.0F)));
      int u = feet << 4 | whiteU & 15;
      int v = 2816 | h << 4 | 3;
      return u | v << 16;
   }

   /** A resource reload happened: the entity shader may have changed (see AstraClient). */
   public static void markDirty() {
      shaderPatched = null;
   }

   private static boolean shaderInUse() {
      try {
         Optional<Resource> res = Minecraft.getInstance().getResourceManager().getResource(Identifier.withDefaultNamespace("shaders/core/entity.vsh"));
         if (res.isEmpty()) {
            return false;
         }

         try (InputStream in = res.get().open()) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8).contains("MEDC_GRADIENT");
         }
      } catch (Exception e) {
         return false;
      }
   }

   private static boolean irisShadersOn() {
      try {
         if (!irisLooked) {
            // looked up once: without Iris this used to throw a ClassNotFoundException every 3 s
            Class<?> api;
            try {
               api = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
            } catch (ClassNotFoundException e) {
               irisLooked = true;
               return false;
            }

            irisApi = api.getMethod("getInstance").invoke(null);
            irisInUse = api.getMethod("isShaderPackInUse");
            irisLooked = true;
         }

         return irisInUse != null && (Boolean)irisInUse.invoke(irisApi);
      } catch (Throwable e) {
         return false;
      }
   }

   public static String patchShader(String vanilla) {
      String line = "overlayColor = texelFetch(Sampler1, UV1, 0);";
      if (vanilla != null && vanilla.contains(line)) {
         String patch = "// MEDC_GRADIENT: astra two-colour damage tint (vanilla otherwise)\n    ivec2 apeOverlay = UV1;\n    if ((apeOverlay.y >> 8) == 11) {\n        float apeFeet = float(apeOverlay.x >> 4) / 16.0 - 64.0;\n        float apeHeight = max(0.25, float((apeOverlay.y >> 4) & 15) / 4.0);\n        float apeT = clamp((Position.y - apeFeet) / apeHeight, 0.0, 1.0);\n        apeOverlay = ivec2(apeOverlay.x & 15, int(round((1.0 - apeT) * 7.0)));\n    }\n    overlayColor = texelFetch(Sampler1, apeOverlay, 0);";
         return vanilla.replace(line, patch);
      } else {
         return null;
      }
   }
}
