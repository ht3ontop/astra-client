package com.astra;

import com.mojang.blaze3d.platform.NativeImage;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * FPS check: how heavy a style is for your FPS, from its pictures (size and animation frames).
 * 0 = light (green), 1 = medium (yellow), 2 = heavy (red), -1 = not known yet (worked out in the background).
 */
public final class StyleWeight {
   private static final Map<String, Integer> CACHE = new ConcurrentHashMap<>();
   private static final ExecutorService WORKER = Executors.newSingleThreadExecutor(r -> {
      Thread t = new Thread(r, "Astra style weight");
      t.setDaemon(true);
      t.setPriority(Thread.MIN_PRIORITY);
      return t;
   });

   private StyleWeight() {
   }

   public static int of(Category c, Variant v) {
      if (v == null || v.isVanilla() || !(v instanceof Variant.PackVariant)) {
         return -1;
      }

      String key = c.name() + "|" + v.id;
      Integer w = CACHE.get(key);
      if (w != null) {
         return w;
      }

      if (CACHE.putIfAbsent(key, -1) == null) {
         WORKER.execute(() -> CACHE.put(key, compute(c, v)));
      }

      return -1;
   }

   private static int compute(Category c, Variant v) {
      int side = 0;
      int frames = 1;
      for (Category.Target t : c.targets) {
         try (NativeImage img = v.loadImage(t)) {
            if (img == null) {
               continue;
            }

            int a = Math.min(img.getWidth(), img.getHeight());
            int b = Math.max(img.getWidth(), img.getHeight());
            side = Math.max(side, a);
            frames = Math.max(frames, a == 0 ? 1 : b / a);
         } catch (Exception ignored) {
         }
      }

      if (side == 0) {
         return -1;
      }

      int level = side <= 32 ? 0 : side <= 128 ? 1 : 2;
      if (frames > 8 && level < 2) {
         level++; // long animations cost every tick
      }

      return level;
   }

   public static int colour(int level) {
      return level == 0 ? 0xFF3DDC84 : level == 1 ? 0xFFFFC53D : 0xFFFF4D4F;
   }

   public static String label(int level) {
      return level == 0 ? "Light for your FPS" : level == 1 ? "Medium for your FPS" : "Heavy for your FPS";
   }
}
