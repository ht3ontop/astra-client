package com.astra.studio.importer;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.ArrayDeque;

public final class SkinTotem {
   public static final int SIZE = 32;
   private static final int WORK = 256;

   public static BufferedImage make(BufferedImage skin) {
      int w = skin.getWidth();
      int h = skin.getHeight();
      if (w >= 64 && w % 64 == 0 && (h == w || h * 2 == w)) {
         SkinTotem.Skin s = new SkinTotem.Skin(skin, w / 64, h == w);
         BufferedImage out = new BufferedImage(32, 32, 2);
         int armW = s.slim() ? 3 : 4;

         for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
               put(out, 8 + x, y, s.layered(8 + x / 2, 8 + y / 2, 40 + x / 2, 8 + y / 2));
            }
         }

         for (int y = 0; y < 12; y++) {
            for (int x = 0; x < 8; x++) {
               put(out, 12 + x, 16 + y, s.layered(20 + x, 20 + y, 20 + x, 36 + y));
            }
         }

         for (int a = 0; a < 12; a++) {
            for (int c = 0; c < armW; c++) {
               put(out, 12 - armW + c, 16 + a, s.layered(44 + c, 20 + a, 44 + c, 36 + a));
               int left = s.modern() ? s.layered(36 + c, 52 + a, 52 + c, 52 + a) : s.layered(44 + (armW - 1 - c), 20 + a, -1, -1);
               put(out, 20 + c, 16 + a, left);
            }
         }

         int[] rows = new int[]{0, 4, 8, 11};

         for (int r = 0; r < rows.length; r++) {
            for (int x = 0; x < 4; x++) {
               put(out, 12 + x, 28 + r, s.layered(4 + x, 20 + rows[r], 4 + x, 36 + rows[r]));
               int left = s.modern() ? s.layered(20 + x, 52 + rows[r], 4 + x, 52 + rows[r]) : s.layered(4 + (3 - x), 20 + rows[r], -1, -1);
               put(out, 16 + x, 28 + r, left);
            }
         }

         outline(out);
         return out;
      } else {
         throw new IllegalArgumentException("kein Skin: " + w + "x" + h);
      }
   }

   public static boolean isSkin(BufferedImage img) {
      int w = img.getWidth();
      int h = img.getHeight();
      return w >= 64 && w % 64 == 0 && (h == w || h * 2 == w) && w <= 1024;
   }

   public static BufferedImage fromPicture(BufferedImage src, int cx, int cy, int side, boolean removeBackground) {
      BufferedImage work = new BufferedImage(256, 256, 2);
      Graphics2D g = work.createGraphics();
      g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
      g.drawImage(src, 0, 0, 256, 256, cx, cy, cx + side, cy + side, null);
      g.dispose();
      int[] px = work.getRGB(0, 0, 256, 256, null, 0, 256);
      if (removeBackground) {
         removeBackground(px, 256);
      }

      int b = 8;
      BufferedImage out = new BufferedImage(32, 32, 2);

      for (int y = 0; y < 32; y++) {
         for (int x = 0; x < 32; x++) {
            long r = 0L;
            long gg = 0L;
            long bb = 0L;
            int n = 0;

            for (int yy = 0; yy < b; yy++) {
               for (int xx = 0; xx < b; xx++) {
                  int p = px[(y * b + yy) * 256 + x * b + xx];
                  if (p >>> 24 >= 128) {
                     r += p >> 16 & 0xFF;
                     gg += p >> 8 & 0xFF;
                     bb += p & 0xFF;
                     n++;
                  }
               }
            }

            if (n * 2 > b * b) {
               out.setRGB(x, y, 0xFF000000 | (int)(r / n) << 16 | (int)(gg / n) << 8 | (int)(bb / n));
            }
         }
      }

      if (removeBackground) {
         outline(out);
      }

      return out;
   }

   private static void removeBackground(int[] px, int n) {
      boolean[] bg = new boolean[px.length];
      ArrayDeque<Integer> q = new ArrayDeque<>();

      for (int i = 0; i < n; i++) {
         q.add(i);
         q.add((n - 1) * n + i);
         q.add(i * n);
         q.add(i * n + n - 1);
      }

      for (int i : q) {
         bg[i] = true;
      }

      while (!q.isEmpty()) {
         int i = q.poll();
         int x = i % n;
         int y = i / n;
         int p = px[i];
         int[] nb = new int[]{x > 0 ? i - 1 : -1, x < n - 1 ? i + 1 : -1, y > 0 ? i - n : -1, y < n - 1 ? i + n : -1};

         for (int j : nb) {
            if (j >= 0 && !bg[j] && similar(p, px[j], 14)) {
               bg[j] = true;
               q.add(j);
            }
         }
      }

      for (int i = 0; i < px.length; i++) {
         if (bg[i]) {
            px[i] = 0;
         }
      }
   }

   private static boolean similar(int a, int b, int tol) {
      return Math.abs((a >> 16 & 0xFF) - (b >> 16 & 0xFF)) <= tol
         && Math.abs((a >> 8 & 0xFF) - (b >> 8 & 0xFF)) <= tol
         && Math.abs((a & 0xFF) - (b & 0xFF)) <= tol;
   }

   public static int[] autoCrop(BufferedImage src) {
      int w = src.getWidth();
      int h = src.getHeight();
      int s = Math.min(w, h);
      int[] fallback = new int[]{(w - s) / 2, (h - s) / 2, s};
      int n = 256;
      BufferedImage small = new BufferedImage(n, n, 2);
      Graphics2D g = small.createGraphics();
      g.drawImage(src, 0, 0, n, n, null);
      g.dispose();
      int[] px = small.getRGB(0, 0, n, n, null, 0, n);
      removeBackground(px, n);
      int[] label = new int[px.length];
      int best = -1;
      int labels = 0;
      double bestScore = 0.0;
      int[] box = null;
      ArrayDeque<Integer> q = new ArrayDeque<>();

      for (int start = 0; start < px.length; start++) {
         if (px[start] != 0 && label[start] == 0) {
            int id = ++labels;
            int count = 0;
            int bx1 = n;
            int by1 = n;
            int bx2 = -1;
            int by2 = -1;
            long sx = 0L;
            long sy = 0L;
            label[start] = labels;
            q.add(start);

            while (!q.isEmpty()) {
               int i = q.poll();
               int x = i % n;
               int y = i / n;
               count++;
               sx += x;
               sy += y;
               bx1 = Math.min(bx1, x);
               by1 = Math.min(by1, y);
               bx2 = Math.max(bx2, x);
               by2 = Math.max(by2, y);
               int[] nb = new int[]{x > 0 ? i - 1 : -1, x < n - 1 ? i + 1 : -1, y > 0 ? i - n : -1, y < n - 1 ? i + n : -1};

               for (int j : nb) {
                  if (j >= 0 && px[j] != 0 && label[j] == 0) {
                     label[j] = id;
                     q.add(j);
                  }
               }
            }

            if (count >= 30) {
               double dx = (double)sx / count - n / 2.0;
               double dy = (double)sy / count - n / 2.0;
               double dist = Math.sqrt(dx * dx + dy * dy) / n;
               boolean edge = bx1 <= 1 || by1 <= 1 || bx2 >= n - 2 || by2 >= n - 2;
               double score = count / (1.0 + dist * 6.0) * (edge ? 0.25 : 1.0);
               if (score > bestScore) {
                  bestScore = score;
                  best = id;
                  box = new int[]{bx1, by1, bx2, by2};
               }
            }
         }
      }

      if (best >= 0 && box != null) {
         int x1 = box[0];
         int y1 = box[1];
         int x2 = box[2];
         int y2 = box[3];
         double fx = (double)w / n;
         double fy = (double)h / n;
         double bx1 = x1 * fx;
         double by1 = y1 * fy;
         double bx2 = (x2 + 1) * fx;
         double by2 = (y2 + 1) * fy;
         int side = (int)Math.round(Math.max(bx2 - bx1, by2 - by1) * 1.1);
         side = Math.max(16, Math.min(Math.min(w, h), side));
         int cx = (int)Math.round((bx1 + bx2) / 2.0 - side / 2.0);
         int cy = (int)Math.round((by1 + by2) / 2.0 - side / 2.0);
         cx = Math.max(0, Math.min(w - side, cx));
         cy = Math.max(0, Math.min(h - side, cy));
         return new int[]{cx, cy, side};
      } else {
         return fallback;
      }
   }

   private static void put(BufferedImage img, int x, int y, int argb) {
      if (argb >>> 24 != 0) {
         img.setRGB(x, y, argb | 0xFF000000);
      }
   }

   private static void outline(BufferedImage img) {
      int n = 32;
      int[] px = img.getRGB(0, 0, n, n, null, 0, n);
      int[] out = (int[])px.clone();

      for (int y = 0; y < n; y++) {
         for (int x = 0; x < n; x++) {
            if (px[y * n + x] >>> 24 == 0) {
               long r = 0L;
               long g = 0L;
               long b = 0L;
               int k = 0;
               int[][] d = new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

               for (int[] o : d) {
                  int xx = x + o[0];
                  int yy = y + o[1];
                  if (xx >= 0 && yy >= 0 && xx < n && yy < n) {
                     int p = px[yy * n + xx];
                     if (p >>> 24 != 0) {
                        r += p >> 16 & 0xFF;
                        g += p >> 8 & 0xFF;
                        b += p & 0xFF;
                        k++;
                     }
                  }
               }

               if (k != 0) {
                  out[y * n + x] = 0xFF000000 | (int)(r / k * 0.35) << 16 | (int)(g / k * 0.35) << 8 | (int)(b / k * 0.35);
               }
            }
         }
      }

      img.setRGB(0, 0, n, n, out, 0, n);
   }

   private SkinTotem() {
   }

   private record Skin(BufferedImage img, int u, boolean modern) {
      int at(int x, int y) {
         if (x >= 0 && y >= 0) {
            int px = x * this.u + this.u / 2;
            int py = y * this.u + this.u / 2;
            return px < this.img.getWidth() && py < this.img.getHeight() ? this.img.getRGB(px, py) : 0;
         } else {
            return 0;
         }
      }

      int layered(int bx, int by, int ox, int oy) {
         int over = this.at(ox, oy);
         if (over >>> 24 >= 128) {
            return over;
         } else {
            int base = this.at(bx, by);
            return base >>> 24 == 0 ? -16777216 : base;
         }
      }

      boolean slim() {
         for (int y = 20; y < 32; y++) {
            if (this.at(47, y) >>> 24 != 0) {
               return false;
            }
         }

         return true;
      }
   }
}
