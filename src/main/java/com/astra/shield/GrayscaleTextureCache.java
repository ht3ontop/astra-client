package com.astra.shield;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;

/**
 * Grayscale copies of textures, so a tint shows its true colour.
 * Port of GrayscaleTextureCache from ShieldStatus by Walksy (MIT License).
 */
public final class GrayscaleTextureCache {
   private static final Map<Identifier, Identifier> CACHE = new HashMap<>();

   private GrayscaleTextureCache() {
   }

   public static Identifier get(Identifier original) {
      return CACHE.computeIfAbsent(original, GrayscaleTextureCache::convert);
   }

   private static Identifier convert(Identifier original) {
      Minecraft client = Minecraft.getInstance();
      TextureManager textureManager = client.getTextureManager();
      NativeImage source = null;
      AbstractTexture texture = textureManager.getTexture(original);
      if (texture instanceof DynamicTexture dynamic && dynamic.getPixels() != null) {
         try {
            NativeImage copy = new NativeImage(dynamic.getPixels().getWidth(), dynamic.getPixels().getHeight(), false);
            copy.copyFrom(dynamic.getPixels());
            source = copy;
         } catch (Exception e) {
            System.err.println("[Astra] Shield Status: could not copy " + original + ": " + e);
         }
      }

      if (source == null) {
         try {
            Optional<Resource> res = client.getResourceManager().getResource(original);
            if (res.isPresent()) {
               try (InputStream in = res.get().open()) {
                  source = NativeImage.read(in);
               }
            }
         } catch (Exception e) {
            System.err.println("[Astra] Shield Status: could not read " + original + ": " + e);
         }
      }

      if (source == null) {
         return original;
      }

      NativeImage gray = new NativeImage(source.getWidth(), source.getHeight(), false);
      for (int y = 0; y < gray.getHeight(); y++) {
         for (int x = 0; x < gray.getWidth(); x++) {
            int argb = source.getPixel(x, y);
            int a = argb >> 24 & 0xFF;
            int r = argb >> 16 & 0xFF;
            int g = argb >> 8 & 0xFF;
            int b = argb & 0xFF;
            int v = (int)(r * 0.299F + g * 0.587F + b * 0.114F);
            gray.setPixel(x, y, a << 24 | v << 16 | v << 8 | v);
         }
      }
      source.close();

      Identifier id = Identifier.fromNamespaceAndPath("astra", "shieldstatus/grayscale/" + original.getPath());
      textureManager.register(id, new DynamicTexture(id::toString, gray));
      return id;
   }
}
