package com.astra;

import com.mojang.blaze3d.platform.NativeImage;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

/**
 * Shapes drawn once into a texture and then shown with one draw call. Every small fill() is a separate GUI element and
 * Minecraft checks each new element against all earlier ones, so hundreds of one-pixel rows (anti-aliased corners,
 * snow caps) made the menu slow.
 */
public final class Baked {
   private static final Map<Integer, Identifier> DISCS = new HashMap<>();
   private static final java.util.Map<Long, Identifier> RINGS = new java.util.HashMap<>();
   private static final Map<String, Identifier> CAPS = new LinkedHashMap<>(64, 0.75F, true);
   private static int next;

   private Baked() {
   }

   private static Identifier register(String what, NativeImage img) {
      Identifier id = Identifier.fromNamespaceAndPath("astra", "baked/" + what + "_" + next++);
      Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(() -> "astra " + what, img));
      return id;
   }

   private static final Map<Integer, Identifier> GLOWS = new HashMap<>();

   /** A white soft radial glow of radius k (2k x 2k): full in the middle, fading smoothly to nothing at the edge. */
   public static Identifier glow(int k) {
      return GLOWS.computeIfAbsent(k, r -> {
         int d = 2 * r;
         NativeImage img = new NativeImage(d, d, true);
         for (int y = 0; y < d; y++) {
            for (int x = 0; x < d; x++) {
               double px = x + 0.5 - r;
               double py = y + 0.5 - r;
               double f = Math.max(0.0, 1.0 - Math.sqrt(px * px + py * py) / r);
               // smoothstep: no hard rim, no hard centre
               double a = f * f * (3.0 - 2.0 * f);
               com.astra.compat.Gui.setPx(img, x, y, (int)Math.round(a * 255) << 24 | 0xFFFFFF);
            }
         }

         return register("glow", img);
      });
   }

   /** A white anti-aliased disc of radius r (texture 2r x 2r), for rounded corners. */
   public static Identifier disc(int r) {
      return DISCS.computeIfAbsent(r, k -> {
         int d = 2 * k;
         NativeImage img = new NativeImage(d, d, true);
         for (int y = 0; y < d; y++) {
            for (int x = 0; x < d; x++) {
               int in = 0;
               for (int sy = 0; sy < 4; sy++) {
                  for (int sx = 0; sx < 4; sx++) {
                     double px = x + (sx + 0.5) / 4.0 - k;
                     double py = y + (sy + 0.5) / 4.0 - k;
                     if (px * px + py * py <= (double)k * k) {
                        in++;
                     }
                  }
               }

               com.astra.compat.Gui.setPx(img, x, y, (in * 255 / 16) << 24 | 0xFFFFFF);
            }
         }

         return register("disc", img);
      });
   }

   /** A white anti-aliased ring (2r x 2r): outer radius r, line t pixels thick (outline corners). */
   public static Identifier ring(int r, int t) {
      return RINGS.computeIfAbsent((long)r << 16 | t, key -> {
         int d = 2 * r;
         double inner = Math.max(0, r - t);
         NativeImage img = new NativeImage(d, d, true);
         for (int y = 0; y < d; y++) {
            for (int x = 0; x < d; x++) {
               int in = 0;
               for (int sy = 0; sy < 4; sy++) {
                  for (int sx = 0; sx < 4; sx++) {
                     double px = x + (sx + 0.5) / 4.0 - r;
                     double py = y + (sy + 0.5) / 4.0 - r;
                     double dd = px * px + py * py;
                     if (dd <= (double)r * r && dd >= inner * inner) {
                        in++;
                     }
                  }
               }

               com.astra.compat.Gui.setPx(img, x, y, (in * 255 / 16) << 24 | 0xFFFFFF);
            }
         }

         return register("ring", img);
      });
   }

   /** A snow cap texture for a button at x, y of width w (the shape depends on where it is). */
   public static Identifier cap(int x, int y, int w, int snow, int shade) {
      String key = x + "," + y + "," + w;
      Identifier id = CAPS.get(key);
      if (id != null) {
         return id;
      }

      // 6 px above the button top, 6 px below (lumps hang over the edge).
      NativeImage img = new NativeImage(w, 12, true);
      for (int i = 2; i < w - 2; i++) {
         double px = x + i;
         double h = 2.3 + Math.sin(px * 0.11) * 1.0 + Math.sin(px * 0.37 + 1.3) * 0.6;
         double edge = Math.min(i - 2, w - 3 - i);
         if (edge < 6) {
            h *= edge / 6.0;
         }

         int top = (int)Math.round(y + 1 - h);
         if (top < y + 1) {
            for (int yy = top; yy < y + 1; yy++) {
               put(img, i, yy - y + 6, snow);
            }

            put(img, i, 7, shade);
         }
      }

      for (int k = 0; k < 3; k++) {
         int lx = (int)(w * (0.18 + 0.31 * k + 0.05 * Math.sin(x + k)));
         int lh = 2 + Math.abs(x / 7 + y / 3 + k) % 2;
         for (int yy = 1; yy < 1 + lh; yy++) {
            for (int xx = lx - 1; xx < lx + 2; xx++) {
               put(img, xx, yy + 6, snow);
            }
         }

         put(img, lx, 7 + lh, snow);
      }

      if (CAPS.size() >= 64) {
         var it = CAPS.entrySet().iterator();
         Identifier old = it.next().getValue();
         it.remove();
         Minecraft.getInstance().getTextureManager().release(old);
      }

      id = register("cap", img);
      CAPS.put(key, id);
      return id;
   }

   private static void put(NativeImage img, int x, int y, int argb) {
      if (x >= 0 && y >= 0 && x < img.getWidth() && y < img.getHeight()) {
         com.astra.compat.Gui.setPx(img, x, y, argb);
      }
   }
}
