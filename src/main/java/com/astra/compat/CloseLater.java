package com.astra.compat;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.renderer.texture.AbstractTexture;

/** Textures waiting to be closed (see TextureCloseLaterMixin). Game thread only. */
public final class CloseLater {
   private static final int TICKS = 3;
   private static final List<AbstractTexture> WAITING = new ArrayList<>();
   private static final List<Integer> AGE = new ArrayList<>();

   private CloseLater() {
   }

   public static void add(AbstractTexture t) {
      if (t != null && !WAITING.contains(t)) {
         WAITING.add(t);
         AGE.add(0);
      }
   }

   public static void tick() {
      for (int i = WAITING.size() - 1; i >= 0; i--) {
         int age = AGE.get(i) + 1;
         if (age < TICKS) {
            AGE.set(i, age);
            continue;
         }

         AbstractTexture t = WAITING.remove(i);
         AGE.remove(i);
         try {
            t.close();
         } catch (Exception e) {
            com.astra.AstraClient.LOGGER.warn("Couldn't close a texture: {}", e.toString());
         }
      }
   }
}
