package com.astra;

import com.astra.compat.Gui;
import com.astra.compat.Paths;
import com.mojang.blaze3d.platform.NativeImage;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.Util;

public final class WornAnimations {
   private static final Map<Identifier, WornAnimations.Animated> ACTIVE = new HashMap<>();

   private WornAnimations() {
   }

   public static synchronized void rebuild(ResourceManager resources) {
      Minecraft client = Minecraft.getInstance();

      for (Identifier id : ACTIVE.keySet()) {
         client.getTextureManager().release(id);
      }

      ACTIVE.clear();
      Map<String, List<Object[]>> byTexture = new LinkedHashMap<>();
      if (!AstraConfig.get(Toggle.NO_ANIMATIONS)) {
         for (Entry<String, Animations.Anim> e : Animations.all().entrySet()) {
            Category.Target worn = WornArmour.wornTarget(e.getKey());
            if (worn != null) {
               byTexture.computeIfAbsent(worn.path(), k -> new ArrayList<>()).add(new Object[]{worn, e.getValue()});
            }
         }

         for (Entry<String, List<Object[]>> t : byTexture.entrySet()) {
            Identifier id = Identifier.withDefaultNamespace("textures/" + Paths.game(t.getKey()));

            try {
               Resource res = resources.getResource(id).orElse(null);
               if (res != null) {
                  NativeImage img;
                  try (InputStream in = res.open()) {
                     img = NativeImage.read(in);
                  }

                  WornAnimations.Animated a = new WornAnimations.Animated();
                  a.w = img.getWidth();
                  a.h = img.getHeight();
                  a.base = new int[a.w * a.h];

                  for (int y = 0; y < a.h; y++) {
                     for (int x = 0; x < a.w; x++) {
                        a.base[y * a.w + x] = Gui.px(img, x, y);
                     }
                  }

                  for (Object[] p : t.getValue()) {
                     Category.Target worn = (Category.Target)p[0];
                     Animations.Anim anim = (Animations.Anim)p[1];
                     int[] r = worn.region() != null ? worn.region() : new int[]{0, 0, 64, 32};
                     int px = r[0] * a.w / 64;
                     int py = r[1] * a.h / 32;
                     int pw = r[2] * a.w / 64;
                     int ph = r[3] * a.h / 32;
                     int[] part = new int[pw * ph];

                     for (int y = 0; y < ph; y++) {
                        System.arraycopy(a.base, (py + y) * a.w + px, part, y * pw, pw);
                     }

                     a.pieces.add(new WornAnimations.Piece(px, py, pw, ph, Animations.frames(part, pw, ph, anim), Animations.frameTime(anim.speed())));
                  }

                  a.texture = Gui.dynamicTexture("Astra animated armour", img);
                  client.getTextureManager().register(id, a.texture);
                  a.shown = new int[a.pieces.size()];
                  Arrays.fill(a.shown, -1);
                  ACTIVE.put(id, a);
               }
            } catch (Exception ex) {
               AstraClient.LOGGER.warn("Couldn't animate the worn {}: {}", t.getKey(), ex.toString());
            }
         }
      }
   }

   public static synchronized void tick() {
      if (!ACTIVE.isEmpty()) {
         long ticks = Util.getMillis() / 50L;

         for (WornAnimations.Animated a : ACTIVE.values()) {
            boolean changed = false;

            for (int i = 0; i < a.pieces.size(); i++) {
               WornAnimations.Piece p = a.pieces.get(i);
               int f = (int)(ticks / p.frameTime() % p.frames().length);
               if (f != a.shown[i]) {
                  a.shown[i] = f;
                  changed = true;
                  NativeImage img = a.texture.getPixels();
                  if (img != null) {
                     int[] fr = p.frames()[f];

                     for (int y = 0; y < p.h(); y++) {
                        for (int x = 0; x < p.w(); x++) {
                           Gui.setPx(img, p.x() + x, p.y() + y, fr[y * p.w() + x]);
                        }
                     }
                  }
               }
            }

            if (changed) {
               a.texture.upload();
            }
         }
      }
   }

   private static final class Animated {
      DynamicTexture texture;
      int[] base;
      int w;
      int h;
      final List<WornAnimations.Piece> pieces = new ArrayList<>();
      int[] shown;
   }

   private record Piece(int x, int y, int w, int h, int[][] frames, int frameTime) {
   }
}
