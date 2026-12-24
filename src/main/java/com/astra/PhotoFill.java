package com.astra;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import org.lwjgl.PointerBuffer;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.util.tinyfd.TinyFileDialogs;

/**
 * Puts a photo into Minecraft pictures: an item or block texture keeps its shape and shading and takes
 * the photo's pixels, a cape gets the photo on its back, the sky gets it all around.
 */
public final class PhotoFill {
   private PhotoFill() {
   }

   /** Opens the system file picker for a picture; calls back on the game thread (never with null). */
   public static void choose(String title, Consumer<Path> picked) {
      Thread t = new Thread(() -> {
         String chosen = null;
         try (MemoryStack stack = MemoryStack.stackPush()) {
            PointerBuffer filters = stack.mallocPointer(5);
            for (String ext : new String[]{"*.png", "*.jpg", "*.jpeg", "*.bmp", "*.gif"}) {
               filters.put(stack.UTF8(ext));
            }

            filters.flip();
            chosen = TinyFileDialogs.tinyfd_openFileDialog(title, startFolder(), filters, "Pictures", false);
         } catch (Throwable e) {
            AstraClient.LOGGER.warn("Picture picker failed", e);
         }

         String path = chosen;
         if (path != null) {
            Minecraft.getInstance().execute(() -> picked.accept(Path.of(path)));
         }
      }, "Astra photo picker");
      t.setDaemon(true);
      t.start();
   }

   private static String startFolder() {
      Path home = Path.of(System.getProperty("user.home"));
      Path pictures = home.resolve("Pictures");
      Path downloads = home.resolve("Downloads");
      Path start = Files.isDirectory(downloads) ? downloads : Files.isDirectory(pictures) ? pictures : home;
      return start.toAbsolutePath() + File.separator;
   }

   /**
    * The photo scaled to w x h: cropped from the middle to the same shape, each pixel the average of
    * the photo pixels it covers (so big photos don't turn into noise).
    */
   public static int[] sample(ImageColours.Pixels img, int w, int h) {
      double want = (double)w / h;
      double have = (double)img.w() / img.h();
      double cw = have > want ? img.h() * want : img.w();
      double ch = have > want ? img.h() : img.w() / want;
      double ox = (img.w() - cw) / 2.0;
      double oy = (img.h() - ch) / 2.0;
      int[] out = new int[w * h];
      for (int y = 0; y < h; y++) {
         for (int x = 0; x < w; x++) {
            int x0 = (int)(ox + cw * x / w);
            int x1 = Math.max(x0 + 1, (int)(ox + cw * (x + 1) / w));
            int y0 = (int)(oy + ch * y / h);
            int y1 = Math.max(y0 + 1, (int)(oy + ch * (y + 1) / h));
            long r = 0;
            long g = 0;
            long b = 0;
            long a = 0;
            int n = 0;
            for (int sy = y0; sy < Math.min(y1, img.h()); sy++) {
               for (int sx = x0; sx < Math.min(x1, img.w()); sx++) {
                  int c = img.argb()[sy * img.w() + sx];
                  a += c >>> 24;
                  r += c >> 16 & 0xFF;
                  g += c >> 8 & 0xFF;
                  b += c & 0xFF;
                  n++;
               }
            }

            n = Math.max(n, 1);
            out[y * w + x] = (int)(a / n) << 24 | (int)(r / n) << 16 | (int)(g / n) << 8 | (int)(b / n);
         }
      }

      return out;
   }

   private static double lum(int c) {
      return ((c >> 16 & 0xFF) * 0.299 + (c >> 8 & 0xFF) * 0.587 + (c & 0xFF) * 0.114) / 255.0;
   }

   /**
    * The template's shape (alpha) and light and shade, with the photo's colours. An empty template
    * just becomes the photo.
    */
   public static int[] fill(int[] template, int w, int h, ImageColours.Pixels photo) {
      int[] pic = sample(photo, w, h);
      double sum = 0.0;
      int opaque = 0;
      for (int c : template) {
         if (c >>> 24 > 0) {
            sum += lum(c);
            opaque++;
         }
      }

      if (opaque == 0) {
         for (int i = 0; i < pic.length; i++) {
            pic[i] |= 0xFF000000;
         }

         return pic;
      }

      double mean = Math.max(0.05, sum / opaque);
      int[] out = new int[w * h];
      for (int i = 0; i < out.length; i++) {
         int t = template[i];
         int a = t >>> 24;
         if (a == 0) {
            continue;
         }

         double l = lum(t);
         // Keep the template's shading around the photo's own brightness, and its dark outlines.
         double shade = Math.max(0.45, Math.min(1.45, 0.6 + 0.4 * l / mean));
         int p = pic[i];
         int r = clamp((p >> 16 & 0xFF) * shade);
         int g = clamp((p >> 8 & 0xFF) * shade);
         int b = clamp((p & 0xFF) * shade);
         if (l < 0.12) {
            r = (r + (t >> 16 & 0xFF)) / 2;
            g = (g + (t >> 8 & 0xFF)) / 2;
            b = (b + (t & 0xFF)) / 2;
         }

         out[i] = a << 24 | r << 16 | g << 8 | b;
      }

      return out;
   }

   private static int clamp(double v) {
      return (int)Math.max(0.0, Math.min(255.0, v));
   }

   /**
    * A full cape sheet (64 x 32 times scale): the photo on the outside of the cape (what people behind
    * you see), a darker copy on the inside, and the photo's edge colours on the rims.
    */
   public static int[] capeSheet(ImageColours.Pixels photo, int scale) {
      int sw = 64 * scale;
      int sh = 32 * scale;
      int[] out = new int[sw * sh];
      int fw = 10 * scale;
      int fh = 16 * scale;
      int[] front = sample(photo, fw, fh);
      // Outside of the cape: (1,1)-(11,17). Inside: (12,1)-(22,17), mirrored so it lines up.
      for (int y = 0; y < fh; y++) {
         for (int x = 0; x < fw; x++) {
            int c = front[y * fw + x] | 0xFF000000;
            out[(scale + y) * sw + scale + x] = c;
            out[(scale + y) * sw + 12 * scale + (fw - 1 - x)] = darker(c, 0.7);
         }
      }

      // Rims: left (0,1) and right (11,1) columns, top (1,0) and bottom (11,0) rows.
      for (int y = 0; y < fh; y++) {
         for (int k = 0; k < scale; k++) {
            out[(scale + y) * sw + k] = darker(front[y * fw] | 0xFF000000, 0.85);
            out[(scale + y) * sw + 11 * scale + k] = darker(front[y * fw + fw - 1] | 0xFF000000, 0.85);
         }
      }

      for (int x = 0; x < fw; x++) {
         for (int k = 0; k < scale; k++) {
            out[k * sw + scale + x] = darker(front[x] | 0xFF000000, 0.85);
            out[k * sw + 11 * scale + x] = darker(front[(fh - 1) * fw + x] | 0xFF000000, 0.85);
         }
      }

      return out;
   }

   private static int darker(int c, double f) {
      return c & 0xFF000000 | clamp((c >> 16 & 0xFF) * f) << 16 | clamp((c >> 8 & 0xFF) * f) << 8 | clamp((c & 0xFF) * f);
   }
}
