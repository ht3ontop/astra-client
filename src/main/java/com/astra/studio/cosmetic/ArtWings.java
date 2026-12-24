package com.astra.studio.cosmetic;

import java.util.Random;

final class ArtWings {
   static ArtCapes.Art mirrored(ArtCapes.Art art) {
      return c -> {
         ArtCapes.Canvas tmp = new ArtCapes.Canvas(c.w, c.h);
         art.paint(tmp);

         for (int y = 0; y < c.h; y++) {
            for (int x = 0; x < c.w; x++) {
               c.px[y * c.w + x] = tmp.px[y * c.w + (c.w - 1 - x)];
            }
         }
      };
   }

   static void spreadFeathers(ArtCapes.Canvas c, int main, int dark, int light) {
      int w = c.w;
      int h = c.h;

      for (int i = 6; i >= 0; i--) {
         double t = 0.52 + 0.46 * i / 6.0;
         double[] a = arm(t, w, h, 0.05, 0.34, 0.8, 0.07, 0.07);
         feather(c, a[0], a[1], lerp(92.0, 78.0, i / 6.0), h * lerp(0.56, 0.5, i / 6.0), w * 0.11, main, dark, light, 31 + i);
      }

      for (int i = 6; i >= 0; i--) {
         double t = 0.04 + 0.5 * i / 6.0;
         double[] a = arm(t, w, h, 0.05, 0.34, 0.8, 0.07, 0.07);
         feather(c, a[0], a[1], lerp(97.0, 93.0, i / 6.0), h * lerp(0.55, 0.6, i / 6.0), w * 0.12, main, dark, light, 51 + i);
      }

      coverts(c, w, h, 0.05, 0.34, 0.8, 0.07, 0.07, main, dark, light, 100.0, 75.0);
      armBone(c, w, h, 0.05, 0.34, 0.8, 0.07, 0.07, light, dark);
      c.sparkle((int)(w * 0.44), (int)(h * 0.24), 3.0, -1);
   }

   static void upwardFeathers(ArtCapes.Canvas c, int main, int dark, int light) {
      int w = c.w;
      int h = c.h;
      double rx = w * 0.12;
      double ry = h * 0.86;

      for (int i = 0; i < 9; i++) {
         double k = i / 8.0;
         double ang = lerp(-98.0, -38.0, k);
         double ax = rx + Math.cos(Math.toRadians(ang)) * h * 0.1;
         double ay = ry + Math.sin(Math.toRadians(ang)) * h * 0.1;
         double len = h * (0.82 - 0.3 * Math.pow(k, 1.6));
         feather(c, ax, ay, ang, len, w * 0.12, main, dark, light, 70 + i);
      }

      for (int i = 0; i < 8; i++) {
         double k = i / 7.0;
         double ang = lerp(-100.0, -30.0, k);
         double ax = rx + Math.cos(Math.toRadians(ang)) * h * 0.06;
         double ay = ry + Math.sin(Math.toRadians(ang)) * h * 0.06;
         feather(c, ax, ay, ang, h * (0.5 - 0.15 * k), w * 0.11, mixc(main, light, 0.25), dark, light, 90 + i);
      }

      for (int i = 0; i < 7; i++) {
         double k = i / 6.0;
         double ang = lerp(-105.0, -25.0, k);
         feather(c, rx, ry, ang, h * (0.27 - 0.06 * k), w * 0.1, mixc(main, light, 0.5), dark, light, 110 + i);
      }

      c.sparkle((int)(w * 0.48), (int)(h * 0.45), 3.0, -1);
      c.sparkle((int)(w * 0.3), (int)(h * 0.3), 2.0, -1);
   }

   static void cosmicFeathers(ArtCapes.Canvas c) {
      spreadFeathers(c, -13751686, -16119260, -6649089);
      Random r = new Random(808L);

      for (int y = 0; y < c.h; y++) {
         for (int x = 0; x < c.w; x++) {
            int p = c.px[y * c.w + x];
            if (p != 0) {
               double n = ArtCapes.fbm(x / 18.0, y / 18.0, 81);
               double m = ArtCapes.fbm(x / 9.0, y / 9.0, 82);
               p = mixc(p, -5219073, Math.max(0.0, n - 0.5) * 1.2);
               p = mixc(p, -12932865, Math.max(0.0, m - 0.62) * 1.4);
               if (r.nextDouble() < 0.012) {
                  p = -1;
               }

               c.px[y * c.w + x] = p;
            }
         }
      }
   }

   static void crystalShards(ArtCapes.Canvas c, int color) {
      int w = c.w;
      int h = c.h;
      double rx = w * 0.08;
      double ry = h * 0.55;
      double[][] shards = new double[][]{
         {-82.0, 0.78, 0.07},
         {-62.0, 0.82, 0.08},
         {-42.0, 0.8, 0.08},
         {-22.0, 0.72, 0.08},
         {-2.0, 0.62, 0.07},
         {18.0, 0.52, 0.07},
         {38.0, 0.44, 0.06},
         {58.0, 0.36, 0.06},
         {-72.0, 0.5, 0.05},
         {-32.0, 0.55, 0.05},
         {8.0, 0.45, 0.05}
      };
      int light = mixc(color, -1, 0.55);
      int dark = mixc(color, -16777216, 0.35);

      for (double[] s : shards) {
         double a = Math.toRadians(s[0]);
         double len = h * s[1];
         double half = w * s[2];
         double tx = rx + Math.cos(a) * len;
         double ty = ry + Math.sin(a) * len;
         double nx = -Math.sin(a);
         double ny = Math.cos(a);
         double bx = rx + Math.cos(a) * len * 0.18;
         double by = ry + Math.sin(a) * len * 0.18;
         double[][] left = new double[][]{{rx, ry}, {bx + nx * half, by + ny * half}, {tx, ty}};
         double[][] right = new double[][]{{rx, ry}, {tx, ty}, {bx - nx * half, by - ny * half}};
         fillPoly(c, left, (x, y) -> mixc(light, color, Math.hypot(x - rx, y - ry) / len));
         fillPoly(c, right, (x, y) -> mixc(color, dark, Math.hypot(x - rx, y - ry) / len));
         c.line(rx, ry, tx, ty, 0.8, -855638017);
      }

      outlineAlpha(c, mixc(color, -1, 0.8));
      c.sparkle((int)(w * 0.35), (int)(h * 0.3), 3.0, -1);
      c.sparkle((int)(w * 0.6), (int)(h * 0.5), 2.0, -1);
   }

   private static void fillPoly(ArtCapes.Canvas c, double[][] poly, ArtWings.PixelColor col) {
      double minX = Double.MAX_VALUE;
      double maxX = -Double.MAX_VALUE;
      double minY = Double.MAX_VALUE;
      double maxY = -Double.MAX_VALUE;

      for (double[] p : poly) {
         minX = Math.min(minX, p[0]);
         maxX = Math.max(maxX, p[0]);
         minY = Math.min(minY, p[1]);
         maxY = Math.max(maxY, p[1]);
      }

      for (int y = (int)Math.max(0.0, minY); y <= Math.min((double)(c.h - 1), maxY); y++) {
         for (int x = (int)Math.max(0.0, minX); x <= Math.min((double)(c.w - 1), maxX); x++) {
            if (inside(poly, x + 0.5, y + 0.5)) {
               c.px[y * c.w + x] = col.at(x, y);
            }
         }
      }
   }

   private static void coverts(
      ArtCapes.Canvas c, int w, int h, double x0, double y0, double x1, double y1, double bulge, int main, int dark, int light, double angIn, double angOut
   ) {
      int mid = mixc(main, light, 0.3);
      int top = mixc(main, light, 0.55);

      for (int i = 9; i >= 0; i--) {
         double t = 0.04 + 0.92 * i / 9.0;
         double[] a = arm(t, w, h, x0, y0, x1, y1, bulge);
         feather(c, a[0], a[1], lerp(angIn, angOut, t), h * 0.27, w * 0.09, mid, dark, light, 130 + i);
      }

      for (int i = 12; i >= 0; i--) {
         double t = 0.03 + 0.95 * i / 12.0;
         double[] a = arm(t, w, h, x0, y0, x1, y1, bulge);
         feather(c, a[0], a[1], lerp(angIn + 5.0, angOut - 5.0, t), h * 0.15, w * 0.07, top, dark, light, 150 + i);
      }
   }

   private static void armBone(ArtCapes.Canvas c, int w, int h, double x0, double y0, double x1, double y1, double bulge, int light, int dark) {
      for (int pass = 0; pass < 2; pass++) {
         double[] p = arm(0.0, w, h, x0, y0, x1, y1, bulge);

         for (int i = 1; i <= 40; i++) {
            double[] q = arm(i / 40.0, w, h, x0, y0, x1, y1, bulge);
            double thick = lerp(w * 0.06, w * 0.03, i / 40.0);
            if (pass == 0) {
               c.line(p[0], p[1] - 0.6, q[0], q[1] - 0.6, thick + 2.0, mixc(dark, -16777216, 0.25));
            } else {
               c.line(p[0], p[1], q[0], q[1], thick, light);
            }

            p = q;
         }
      }
   }

   private static double[] arm(double t, int w, int h, double x0, double y0, double x1, double y1, double bulge) {
      return new double[]{w * (x0 + (x1 - x0) * t), h * (y0 + (y1 - y0) * t - Math.sin(Math.PI * t) * bulge)};
   }

   static void feather(ArtCapes.Canvas c, double ax, double ay, double ang, double len, double wid, int col, int dark, int light, int seed) {
      double dx = Math.cos(Math.toRadians(ang));
      double dy = Math.sin(Math.toRadians(ang));
      double reach = len + wid;
      int minX = (int)Math.floor(Math.min(ax, ax + dx * len) - wid);
      int maxX = (int)Math.ceil(Math.max(ax, ax + dx * len) + wid);
      int minY = (int)Math.floor(Math.min(ay, ay + dy * len) - wid);
      int maxY = (int)Math.ceil(Math.max(ay, ay + dy * len) + wid);
      int outline = mixc(dark, -16777216, 0.35);

      for (int y = Math.max(0, minY); y <= Math.min(c.h - 1, maxY); y++) {
         for (int x = Math.max(0, minX); x <= Math.min(c.w - 1, maxX); x++) {
            double rx = x + 0.5 - ax;
            double ry = y + 0.5 - ay;
            double along = rx * dx + ry * dy;
            double across = -rx * dy + ry * dx;
            double s = along / len;
            if (!(s < 0.0) && !(s > 1.0) && !(reach <= 0.0)) {
               double profile = s < 0.12 ? 0.35 + s / 0.12 * 0.65 : Math.sqrt(Math.max(0.0, 1.0 - Math.pow((s - 0.12) / 0.88, 2.4)));
               double half = wid / 2.0 * profile;
               double dist = Math.abs(across);
               if (!(dist > half)) {
                  double edge = half - dist;
                  int base = mixc(dark, col, 0.45 + 0.55 * Math.min(1.0, s * 1.4));
                  if (across < 0.0) {
                     base = mixc(base, light, 0.18);
                  }

                  if ((int)Math.floor(along / 2.2 + dist / 1.6 + seed) % 3 == 0) {
                     base = mixc(base, dark, 0.18);
                  }

                  if (dist < 0.7 && s < 0.92) {
                     base = mixc(base, light, 0.55);
                  }

                  if (edge < 1.0) {
                     base = outline;
                  }

                  c.px[y * c.w + x] = base;
               }
            }
         }
      }
   }

   static void dragon(ArtCapes.Canvas c, int skin, int skinLight, int bone, boolean drips, int dripColor) {
      int w = c.w;
      int h = c.h;
      double[] s = new double[]{w * 0.03, h * 0.4};
      double[] e = new double[]{w * 0.24, h * 0.22};
      double[] p = new double[]{w * 0.46, h * 0.1};
      double[][] tips = new double[][]{{w * 0.98, h * 0.26}, {w * 0.92, h * 0.62}, {w * 0.68, h * 0.86}, {w * 0.38, h * 0.97}, {w * 0.05, h * 0.8}};
      double[][] poly = new double[3 + tips.length][];
      poly[0] = s;
      poly[1] = e;
      poly[2] = p;
      System.arraycopy(tips, 0, poly, 3, tips.length);

      for (int y = 0; y < h; y++) {
         for (int x = 0; x < w; x++) {
            if (inside(poly, x + 0.5, y + 0.5)) {
               double dd = Math.hypot(x - p[0], y - p[1]) / (h * 0.9);
               double n = ArtCapes.fbm(x / 9.0, y / 9.0, 404);
               int col = mixc(skinLight, skin, Math.min(1.0, dd * 1.2));
               col = mixc(col, mixc(skin, -16777216, 0.3), Math.max(0.0, n - 0.55) * 1.5);
               c.px[y * w + x] = col;
            }
         }
      }

      for (int i = 0; i + 1 < tips.length; i++) {
         double mx = (tips[i][0] + tips[i + 1][0]) / 2.0;
         double my = (tips[i][1] + tips[i + 1][1]) / 2.0;
         double len = Math.hypot(tips[i + 1][0] - tips[i][0], tips[i + 1][1] - tips[i][1]);
         double ox = mx - p[0];
         double oy = my - p[1];
         double ol = Math.hypot(ox, oy);
         double r = len * 0.42;
         double cx = mx + ox / ol * r * 0.72;
         double cy = my + oy / ol * r * 0.72;

         for (int y = (int)(cy - r - 1.0); y <= cy + r + 1.0; y++) {
            for (int xx = (int)(cx - r - 1.0); xx <= cx + r + 1.0; xx++) {
               if (xx >= 0 && y >= 0 && xx < w && y < h && Math.hypot(xx + 0.5 - cx, y + 0.5 - cy) < r) {
                  c.px[y * w + xx] = 0;
               }
            }
         }
      }

      int vein = mixc(skin, -16777216, 0.35);

      for (double[] t : tips) {
         for (int k = 1; k <= 2; k++) {
            double qx = p[0] + (t[0] - p[0]) * 0.55 + (k == 1 ? -6 : 6);
            double qy = p[1] + (t[1] - p[1]) * 0.55;
            lineIfSkin(c, p[0], p[1], qx, qy, 0.9, vein);
         }
      }

      outlineAlpha(c, mixc(skin, -16777216, 0.5));
      int boneDark = mixc(bone, -16777216, 0.45);
      int boneLight = mixc(bone, -1, 0.35);
      double[][] armPts = new double[][]{s, e, p};

      for (int i = 0; i + 1 < armPts.length; i++) {
         boneLine(c, armPts[i], armPts[i + 1], w * 0.065, bone, boneDark, boneLight);
      }

      for (double[] t : tips) {
         boneLine(c, p, t, w * 0.035, bone, boneDark, boneLight);
      }

      c.circle(e[0], e[1], w * 0.045, boneLight);
      c.circle(p[0], p[1], w * 0.05, boneLight);
      claw(c, p[0], p[1] - w * 0.04, -100.0, w * 0.09, boneDark);

      for (double[] t : tips) {
         claw(c, t[0], t[1], Math.toDegrees(Math.atan2(t[1] - p[1], t[0] - p[0])), w * 0.06, boneDark);
      }

      if (drips) {
         for (int i = 1; i < tips.length - 1; i++) {
            double xxx = tips[i][0] - 2.0;
            double y = tips[i][1] + 4.0;

            for (int k = 0; k < 3; k++) {
               c.circle(xxx, y + k * 6, 1.6 - k * 0.3, dripColor);
               c.line(xxx, y + k * 6 - 2.4, xxx, y + k * 6, 0.9, dripColor);
            }
         }
      }
   }

   private static void boneLine(ArtCapes.Canvas c, double[] a, double[] b, double thick, int bone, int dark, int light) {
      c.line(a[0], a[1], b[0], b[1], thick + 2.0, dark);
      c.line(a[0], a[1], b[0], b[1], thick, bone);
      c.line(a[0], a[1] - thick * 0.25, b[0], b[1] - thick * 0.25, Math.max(0.8, thick * 0.3), light);
   }

   private static void claw(ArtCapes.Canvas c, double x, double y, double ang, double len, int color) {
      double dx = Math.cos(Math.toRadians(ang));
      double dy = Math.sin(Math.toRadians(ang));

      for (int i = 0; i < 6; i++) {
         double t = i / 6.0;
         c.circle(x + dx * len * t, y + dy * len * t, (1.0 - t) * len * 0.25 + 0.5, color);
      }
   }

   private static void lineIfSkin(ArtCapes.Canvas c, double x0, double y0, double x1, double y1, double thick, int color) {
      ArtCapes.Canvas tmp = new ArtCapes.Canvas(c.w, c.h);
      tmp.line(x0, y0, x1, y1, thick, color);

      for (int i = 0; i < c.px.length; i++) {
         if (tmp.px[i] != 0 && c.px[i] != 0) {
            c.px[i] = ArtCapes.mix(c.px[i], color, 0.7);
         }
      }
   }

   static void butterfly(ArtCapes.Canvas c, int inner, int outer, int edge, int detail, int style) {
      int w = c.w;
      int h = c.h;
      double rootX = w * 0.04;
      double rootY = h * 0.5;
      double[][] lobes = new double[][]{{w * 0.46, h * 0.3, w * 0.46, h * 0.27, -0.45}, {w * 0.34, h * 0.7, w * 0.31, h * 0.21, 0.4}};

      for (int y = 0; y < h; y++) {
         for (int x = 0; x < w; x++) {
            double best = 2.0;

            for (double[] l : lobes) {
               best = Math.min(best, ellipseDist(x + 0.5, y + 0.5, l));
            }

            if (!(best > 1.0)) {
               double fromRoot = Math.hypot(x - rootX, y - rootY) / (w * 0.95);
               int col = mixc(inner, outer, Math.min(1.0, fromRoot * 1.25));
               if (style == 2) {
                  col = mixc(col, -16777216, ArtCapes.fbm(x / 7.0, y / 7.0, 9) * 0.35);
               }

               if (best > 0.86) {
                  col = edge;
               }

               c.px[y * w + x] = col;
            }
         }
      }

      int vein = style == 2 ? -726785 : mixc(edge, -16777216, 0.2);
      Random r = new Random(style * 13 + 5);

      for (int i = 0; i < 9; i++) {
         double ang = Math.toRadians(-70 + i * 18);
         double len = w * (0.55 + r.nextDouble() * 0.35);
         double ex = rootX + Math.cos(ang) * len;
         double ey = rootY + Math.sin(ang) * len * 0.9;
         if (style == 2) {
            crackle(c, r, rootX, rootY, ex, ey, vein);
         } else {
            lineIfWing(c, rootX, rootY, ex, ey, 1.1, vein);
         }
      }

      if (style == 0) {
         for (double a = -2.6; a < 0.9; a += 0.22) {
            double[] l = lobes[0];
            double px = l[0] + Math.cos(a) * l[2] * 0.83;
            double py = l[1] + Math.sin(a) * l[3] * 0.83;
            dotIfWing(c, px, py, 1.6, detail);
         }
      } else if (style == 1) {
         for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
               if (c.px[y * w + x] != 0) {
                  double d = ellipseDist(x + 0.5, y + 0.5, lobes[0]);
                  if (d > 0.62 && y < lobes[0][1] && x > w * 0.12) {
                     c.px[y * w + x] = mixc(detail, -1, (d - 0.62) * 0.8);
                  }
               }
            }
         }

         double cx = w * 0.48;
         double cy = h * 0.36;

         for (double a = 0.0; a < 13.194689145077131; a += 0.05) {
            double rr = 2.0 + a * 2.6;
            dotIfWing(c, cx + Math.cos(a) * rr, cy + Math.sin(a) * rr * 0.8, 1.2, mixc(detail, -1, 0.3));
         }
      } else {
         double gx = rootX + w * 0.2;
         double gr = w * 0.5;

         for (int y = 0; y < h; y++) {
            for (int xx = 0; xx < w; xx++) {
               if (c.px[y * w + xx] != 0) {
                  double d = Math.hypot(xx - gx, y - rootY) / gr;
                  if (d < 1.0) {
                     c.px[y * w + xx] = mixc(c.px[y * w + xx], -1, Math.pow(1.0 - d, 2.0) * 0.3);
                  }
               }
            }
         }
      }

      outlineAlpha(c, mixc(edge, -16777216, 0.5));
   }

   private static void crackle(ArtCapes.Canvas c, Random r, double x0, double y0, double x1, double y1, int color) {
      double px = x0;
      double py = y0;

      for (int i = 1; i <= 12; i++) {
         double t = i / 12.0;
         double nx = x0 + (x1 - x0) * t + (r.nextDouble() - 0.5) * 6.0;
         double ny = y0 + (y1 - y0) * t + (r.nextDouble() - 0.5) * 6.0;
         lineIfWing(c, px, py, nx, ny, 2.6, mixc(color, -6595329, 0.6));
         lineIfWing(c, px, py, nx, ny, 1.0, color);
         if (r.nextDouble() < 0.25) {
            lineIfWing(c, nx, ny, nx + (r.nextDouble() - 0.5) * 16.0, ny + (r.nextDouble() - 0.5) * 16.0, 0.8, color);
         }

         px = nx;
         py = ny;
      }
   }

   private static double ellipseDist(double x, double y, double[] l) {
      double cos = Math.cos(l[4]);
      double sin = Math.sin(l[4]);
      double dx = x - l[0];
      double dy = y - l[1];
      double u = (dx * cos + dy * sin) / l[2];
      double v = (-dx * sin + dy * cos) / l[3];
      return Math.sqrt(u * u + v * v);
   }

   private static void lineIfWing(ArtCapes.Canvas c, double x0, double y0, double x1, double y1, double thick, int color) {
      lineIfSkin(c, x0, y0, x1, y1, thick, color);
   }

   private static void dotIfWing(ArtCapes.Canvas c, double x, double y, double r, int color) {
      for (int yy = (int)(y - r); yy <= y + r; yy++) {
         for (int xx = (int)(x - r); xx <= x + r; xx++) {
            if (xx >= 0 && yy >= 0 && xx < c.w && yy < c.h && c.px[yy * c.w + xx] != 0 && Math.hypot(xx + 0.5 - x, yy + 0.5 - y) <= r) {
               c.px[yy * c.w + xx] = color;
            }
         }
      }
   }

   static void outlineAlpha(ArtCapes.Canvas c, int color) {
      int[] copy = (int[])c.px.clone();

      for (int y = 0; y < c.h; y++) {
         for (int x = 0; x < c.w; x++) {
            if (copy[y * c.w + x] != 0) {
               boolean border = x == 0
                  || y == 0
                  || x == c.w - 1
                  || y == c.h - 1
                  || copy[y * c.w + x - 1] == 0
                  || copy[y * c.w + x + 1] == 0
                  || copy[(y - 1) * c.w + x] == 0
                  || copy[(y + 1) * c.w + x] == 0;
               if (border) {
                  c.px[y * c.w + x] = color;
               }
            }
         }
      }
   }

   private static boolean inside(double[][] poly, double x, double y) {
      boolean in = false;
      int i = 0;

      for (int j = poly.length - 1; i < poly.length; j = i++) {
         if (poly[i][1] > y != poly[j][1] > y && x < (poly[j][0] - poly[i][0]) * (y - poly[i][1]) / (poly[j][1] - poly[i][1]) + poly[i][0]) {
            in = !in;
         }
      }

      return in;
   }

   private static double lerp(double a, double b, double t) {
      return a + (b - a) * t;
   }

   private static int mixc(int a, int b, double t) {
      return ArtCapes.mix(a, b, t);
   }

   private ArtWings() {
   }

   private interface PixelColor {
      int at(double var1, double var3);
   }
}
