package com.astra.gui;

import com.astra.compat.Gui;
import com.mojang.blaze3d.platform.NativeImage;

final class PreviewImages {
   private PreviewImages() {
   }

   static NativeImage shieldFront(NativeImage tex) {
      int s = tex.getWidth() / 64;
      if (s < 1) {
         return tex;
      }

      int w = 12 * s;
      int h = 22 * s;
      NativeImage out = new NativeImage(w, h, true);

      for (int y = 0; y < h; y++) {
         for (int x = 0; x < w; x++) {
            Gui.setPx(out, x, y, Gui.px(tex, s + x, s + y));
         }
      }

      tex.close();
      return out;
   }

   private static final String[] ARMOR = {"netherite_helmet", "netherite_chestplate", "netherite_leggings", "netherite_boots"};

   /**
    * The glint as it looks in game: over the four netherite armour icons (as the current resource
    * packs draw them), added on top like the game's glint, slightly tilted.
    */
   static NativeImage glintArmor(NativeImage glint) {
      GlintAnim a = new GlintAnim(glint);
      NativeImage out = new NativeImage(GlintAnim.SIZE, GlintAnim.SIZE, true);
      a.draw(out, 0.0);
      a.close();
      return out;
   }

   /** The armour icons and the glint picture, kept to redraw the preview as the glint moves. */
   static final class GlintAnim {
      static final int SIZE = 68;
      private final NativeImage glint;
      private final NativeImage[] items = new NativeImage[ARMOR.length];

      GlintAnim(NativeImage glint) {
         this.glint = glint;
         for (int i = 0; i < ARMOR.length; i++) {
            this.items[i] = loadVanilla("textures/item/" + ARMOR[i] + ".png");
         }
      }

      /** Draws the four pieces with the glint scrolled to time t (seconds), like in game. */
      void draw(NativeImage out, double t) {
         int gw = this.glint.getWidth();
         int gh = this.glint.getHeight();
         // The game moves the glint diagonally, one texture every ~8 s.
         // Keep t small: seconds since 1970 overflow the int pixel maths below (the glint stood still).
         t %= 800.0;
         double sx = t * 0.125 * 96.0;
         double sy = t * 0.09 * 96.0;
         out.fillRect(0, 0, SIZE, SIZE, 0);
         for (int i = 0; i < this.items.length; i++) {
            NativeImage item = this.items[i];
            if (item == null) {
               continue;
            }

            int iw = item.getWidth();
            int ox = 2 + i % 2 * 34;
            int oy = 2 + i / 2 * 34;
            for (int y = 0; y < 32; y++) {
               for (int x = 0; x < 32; x++) {
                  int c = Gui.px(item, x * iw / 32, Math.min(item.getHeight() - 1, y * iw / 32));
                  if (c >>> 24 == 0) {
                     continue;
                  }

                  int X = ox + x;
                  int Y = oy + y;
                  int gx = Math.floorMod((int)((X * 0.94 + Y * 0.34 + sx) * gw / 96.0), gw);
                  int gy = Math.floorMod((int)((Y * 0.94 - X * 0.34 + sy) * gh / 96.0), gh);
                  int g = Gui.px(this.glint, gx, gy);
                  float ga = (g >>> 24) / 255.0F * 0.85F;
                  int r = Math.min(255, (c >> 16 & 255) + (int)((g >> 16 & 255) * ga));
                  int gr = Math.min(255, (c >> 8 & 255) + (int)((g >> 8 & 255) * ga));
                  int b = Math.min(255, (c & 255) + (int)((g & 255) * ga));
                  Gui.setPx(out, X, Y, c & 0xFF000000 | r << 16 | gr << 8 | b);
               }
            }
         }
      }

      void close() {
         this.glint.close();
         for (NativeImage item : this.items) {
            if (item != null) {
               item.close();
            }
         }
      }
   }

   private static NativeImage loadVanilla(String path) {
      try {
         var res = net.minecraft.client.Minecraft.getInstance().getResourceManager().getResource(net.minecraft.resources.Identifier.withDefaultNamespace(path));
         if (res.isEmpty()) {
            return null;
         }

         try (java.io.InputStream in = res.get().open()) {
            return NativeImage.read(in);
         }
      } catch (Exception e) {
         return null;
      }
   }

   static NativeImage firstFrame(NativeImage img) {
      int w = img.getWidth();
      int h = img.getHeight();
      if (h > w && h % w == 0) {
         NativeImage out = new NativeImage(w, w, true);

         for (int y = 0; y < w; y++) {
            for (int x = 0; x < w; x++) {
               Gui.setPx(out, x, y, Gui.px(img, x, y));
            }
         }

         img.close();
         return out;
      } else {
         return img;
      }
   }

   static NativeImage crystalIcon(NativeImage tex) {
      int s = tex.getWidth() / 64;
      if (s >= 1 && tex.getHeight() >= 16 * s) {
         int face = 8 * s;
         int size = face * 2;
         NativeImage out = new NativeImage(size, size, true);
         out.fillRect(0, 0, size, size, 0);
         int off = face / 2;

         for (int y = 0; y < face; y++) {
            for (int x = 0; x < face; x++) {
               blend(out, off + x, off + y, Gui.px(tex, 5 * face + x, face + y));
            }
         }

         for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
               blend(out, x, y, Gui.px(tex, face + x / 2, face + y / 2));
            }
         }

         tex.close();
         return out;
      } else {
         return tex;
      }
   }

   private static void blend(NativeImage img, int x, int y, int src) {
      int sa = src >>> 24;
      if (sa != 0) {
         if (sa == 255) {
            Gui.setPx(img, x, y, src);
         } else {
            int dst = Gui.px(img, x, y);
            int da = dst >>> 24;
            float a = sa / 255.0F;
            int outA = Math.min(255, sa + da * (255 - sa) / 255);
            int r = mix(src >> 16 & 0xFF, dst >> 16 & 0xFF, a, da);
            int g = mix(src >> 8 & 0xFF, dst >> 8 & 0xFF, a, da);
            int b = mix(src & 0xFF, dst & 0xFF, a, da);
            Gui.setPx(img, x, y, outA << 24 | r << 16 | g << 8 | b);
         }
      }
   }

   private static int mix(int s, int d, float a, int da) {
      return da == 0 ? s : Math.round(s * a + d * (1.0F - a));
   }
}
