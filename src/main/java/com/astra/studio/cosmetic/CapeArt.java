package com.astra.studio.cosmetic;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Paint;
import java.awt.geom.AffineTransform;
import java.awt.geom.Path2D;
import java.awt.geom.Path2D.Double;
import java.util.Random;

final class CapeArt {
   static final int BLACK = -16777216;
   static final int WHITE = -1;
   static final double GX = 40.0;
   static final double GY = 50.0;
   static final double HORIZON = 72.0;
   static final double HX = 40.0;
   static final double HY = 52.0;
   static final double HR = 9.0;
   static final double HTILT = -0.35;

   private CapeArt() {
   }

   private static Color col(int argb) {
      return new Color(argb, true);
   }

   private static BasicStroke round(double w) {
      return new BasicStroke((float)w, 1, 1);
   }

   private static Paint metal(boolean mask, int dark, int light) {
      return (Paint)(mask ? col(-1) : new GradientPaint(0.0F, 0.0F, col(dark), 9.0F, 13.0F, col(light), true));
   }

   private static void black(ArtCapes.Canvas c) {
      c.vGradient(-16777216, -16777216);
   }

   static Path2D star(double cx, double cy, double outer, double inner, int n, double turn) {
      Path2D p = new Double();

      for (int i = 0; i < n * 2; i++) {
         double a = turn + Math.PI * i / n;
         double r = i % 2 == 0 ? outer : inner;
         double x = cx + Math.sin(a) * r;
         double y = cy - Math.cos(a) * r;
         if (i == 0) {
            p.moveTo(x, y);
         } else {
            p.lineTo(x, y);
         }
      }

      p.closePath();
      return p;
   }

   static void gold(ArtCapes.Canvas c, boolean mask) {
      if (mask) {
         black(c);
      } else {
         c.vGradient(-15002352, -16251387);
         c.shade((x, y, cur) -> ArtCapes.mix(cur, -9811428, 0.55 * Math.max(0.0, 1.0 - Math.hypot(x - 40.0, y - 48.0) / 44.0)));
         ArtCapes.velvet(c);
      }

      c.draw2d(g -> {
         g.setPaint(metal(mask, -5871082, -5208));
         g.setStroke(round(1.5));
         g.draw(new java.awt.geom.Rectangle2D.Double(3.0, 3.0, 74.0, 122.0));
         g.setStroke(round(0.6));
         g.draw(new java.awt.geom.Rectangle2D.Double(6.0, 6.0, 68.0, 116.0));

         for (int corner = 0; corner < 4; corner++) {
            double x = corner % 2 == 0 ? 6.0 : 74.0;
            double y = corner < 2 ? 6.0 : 122.0;
            double sx = corner % 2 == 0 ? 1.0 : -1.0;
            double sy = corner < 2 ? 1.0 : -1.0;

            for (int i = 0; i < 4; i++) {
               double r = 5.0 + i * 3.4;
               g.setStroke(round(i == 3 ? 1.1 : 0.6));
               g.draw(new java.awt.geom.Arc2D.Double(x - r, y - r, 2.0 * r, 2.0 * r, sx > 0.0 ? (sy > 0.0 ? 270.0 : 0.0) : (sy > 0.0 ? 180.0 : 90.0), 90.0, 0));
            }
         }

         double cx = 40.0;
         double cy = 48.0;

         for (int i = 0; i < 32; i++) {
            double a = (Math.PI * 2) * i / 32.0;
            double r0 = 17.2;
            double r1 = i % 4 == 0 ? 30.0 : (i % 2 == 0 ? 25.0 : 21.0);
            double half = i % 4 == 0 ? 0.075 : 0.05;
            Path2D ray = new Double();
            ray.moveTo(cx + Math.sin(a - half) * r0, cy - Math.cos(a - half) * r0);
            ray.lineTo(cx + Math.sin(a) * r1, cy - Math.cos(a) * r1);
            ray.lineTo(cx + Math.sin(a + half) * r0, cy - Math.cos(a + half) * r0);
            ray.closePath();
            g.fill(ray);
         }

         g.setStroke(round(1.4));
         g.draw(new java.awt.geom.Ellipse2D.Double(cx - 15.6, cy - 15.6, 31.2, 31.2));
         g.setStroke(round(0.5));
         g.draw(new java.awt.geom.Ellipse2D.Double(cx - 13.0, cy - 13.0, 26.0, 26.0));
         g.fill(star(cx, cy, 12.0, 4.6, 8, 0.0));
         if (!mask) {
            g.setPaint(col(-2008405496));

            for (int i = 0; i < 8; i++) {
               double a = (Math.PI * 2) * i / 8.0;
               double b = a + (Math.PI / 8);
               Path2D f = new Double();
               f.moveTo(cx, cy);
               f.lineTo(cx + Math.sin(a) * 12.0, cy - Math.cos(a) * 12.0);
               f.lineTo(cx + Math.sin(b) * 4.6, cy - Math.cos(b) * 4.6);
               f.closePath();
               g.fill(f);
            }
         }

         g.setPaint(metal(mask, -7448046, -601478));

         for (int row = 0; row < 3; row++) {
            int n = row % 2 == 0 ? 5 : 4;

            for (int i = 0; i < n; i++) {
               double x = 40.0 + (i - (n - 1) / 2.0) * 13.2;
               double y = 121.0 - row * 9.5;

               for (int k = 0; k < 4; k++) {
                  double r = 6.4 - k * 1.7;
                  g.setStroke(round(k == 0 ? 0.9 : 0.45));
                  g.draw(new java.awt.geom.Arc2D.Double(x - r, y - r * 1.25, 2.0 * r, 2.5 * r, 0.0, 180.0, 0));
               }
            }
         }
      });
      if (!mask) {
         ArtCapes.gem(c, 40.0, 48.0, 2.6, -11174);
         c.twinkles(7, 12, -2872, 10.0, 80.0);
         ArtCapes.finish(c, 301, 0.22);
      }
   }

   static void galaxy(ArtCapes.Canvas c) {
      c.vGradient(-16382952, -15070404);
      c.shade((x, y, cur) -> {
         double n = ArtCapes.fbm(x / 20.0, y / 20.0, 611);
         double m = ArtCapes.fbm(x / 13.0 + 5.0, y / 13.0, 612);
         double q = ArtCapes.fbm(x / 7.0, y / 7.0, 613);
         int col = ArtCapes.mix(cur, -9819192, Math.max(0.0, n - 0.42) * 1.5);
         col = ArtCapes.mix(col, -14774344, Math.max(0.0, m - 0.5) * 1.7);
         col = ArtCapes.mix(col, -2073936, Math.max(0.0, n * q - 0.3) * 1.9);
         return ArtCapes.mix(col, -12966800, 0.5 * Math.exp(-Math.hypot(x - 40.0, y - 50.0) / 18.0));
      });
      c.stars(330, 614, -1513217);
      c.twinkles(9, 615, -1);
      planet(c, 59.0, 104.0, 9.5, -13920, -5222262, -12970416, -0.4, -993025);
      ArtCapes.moon(c, 15.0, 92.0, 3.6, -1511169, -6641448, -14012584, 616);
      ArtCapes.finish(c, 617, 0.25);
   }

   static void planet(ArtCapes.Canvas c, double cx, double cy, double r, int light, int mid, int dark, double tilt, int ring) {
      for (int pass = 0; pass < 2; pass++) {
         if (ring != 0) {
            boolean front = pass == 1;
            c.draw2d(g -> {
               AffineTransform old = g.getTransform();
               g.translate(cx, cy);
               g.rotate(tilt);

               for (int i = 0; i < 3; i++) {
                  double a = r * (1.5 + i * 0.2);
                  double b = a * 0.3;
                  g.setColor(col(ArtCapes.mix(ring, dark, i == 1 ? 0.45 : 0.1)));
                  g.setStroke(new BasicStroke((float)(r * 0.13)));
                  g.draw(new java.awt.geom.Arc2D.Double(-a, -b, 2.0 * a, 2.0 * b, front ? 180.0 : 0.0, 180.0, 0));
               }

               g.setTransform(old);
            });
         }

         if (pass == 0) {
            c.fill((x, y) -> Math.hypot(x - cx, y - cy) <= r, (x, y, cur) -> {
               double dx = (x - cx) / r;
               double dy = (y - cy) / r;
               double band = Math.sin((dy * 5.0 + dx * Math.tan(tilt) * 2.0) * 2.2 + ArtCapes.fbm(x / 3.0, y / 3.0, 620) * 3.0);
               int col = ArtCapes.mix(mid, light, 0.5 + 0.5 * band);
               double shadow = Math.max(0.0, Math.min(1.0, (dx * 0.75 + dy * 0.65) * 0.9 + 0.35));
               return ArtCapes.mix(col, dark, shadow);
            });
         }
      }
   }

   static void spiral(ArtCapes.Canvas c) {
      black(c);
      c.shade((x, y, cur) -> {
         double dx = x - 40.0;
         double dy = y - 40.0;
         double r = Math.hypot(dx, dy);
         double a = Math.atan2(dy, dx);
         if (r > 39.0) {
            return -16777216;
         } else {
            double edge = Math.min(1.0, (39.0 - r) / 12.0);
            double arm = Math.pow(0.5 + 0.5 * Math.cos(a * 2.0 - Math.log(r + 1.5) * 5.2), 2.6);
            double dust = 0.45 + 0.9 * ArtCapes.fbm(x / 4.0, y / 4.0, 621) * ArtCapes.fbm(x / 1.6, y / 1.6, 622) * 2.0;
            double v = arm * dust * Math.exp(-r / 22.0) * 1.35 + Math.exp(-r * r / 26.0) * 1.1;
            if (ArtCapes.hash((int)(x * 3.2), (int)(y * 3.2), 623) > 0.985) {
               v += 0.7 * arm;
            }

            int g = (int)Math.max(0.0, Math.min(255.0, 255.0 * v * edge));
            return 0xFF000000 | g << 16 | g << 8 | g;
         }
      });
   }

   private static void cells(double x, double y, double size, int seed, double[] out) {
      int gx = (int)Math.floor(x / size);
      int gy = (int)Math.floor(y / size);
      double f1 = 1.0E9;
      double f2 = 1.0E9;
      double id = 0.0;

      for (int j = -1; j <= 1; j++) {
         for (int i = -1; i <= 1; i++) {
            int cx = gx + i;
            int cy = gy + j;
            double px = (cx + 0.15 + 0.7 * ArtCapes.hash(cx, cy, seed)) * size;
            double py = (cy + 0.15 + 0.7 * ArtCapes.hash(cx, cy, seed + 1)) * size;
            double d = Math.hypot(x - px, y - py);
            if (d < f1) {
               f2 = f1;
               f1 = d;
               id = ArtCapes.hash(cx, cy, seed + 2);
            } else if (d < f2) {
               f2 = d;
            }
         }
      }

      out[0] = f2 - f1;
      out[1] = id;
   }

   static void lava(ArtCapes.Canvas c, boolean mask) {
      black(c);
      c.shade((x, y, cur) -> {
         double[] o = new double[2];
         double wx = x + (ArtCapes.fbm(x / 8.0, y / 8.0, 631) - 0.5) * 7.0;
         double wy = y + (ArtCapes.fbm(x / 8.0 + 9.0, y / 8.0, 632) - 0.5) * 7.0;
         cells(wx, wy, 14.0, 633, o);
         double wide = 0.9 + 2.6 * Math.pow(y / 128.0, 1.6);
         double heat = Math.max(0.0, 1.0 - o[0] / wide);
         double halo = Math.max(0.0, 1.0 - o[0] / (wide * 2.6));
         if (mask) {
            int g = (int)Math.min(255.0, 255.0 * (Math.pow(heat, 0.8) + 0.28 * halo * halo));
            return 0xFF000000 | g << 16 | g << 8 | g;
         } else {
            double n = ArtCapes.fbm(x / 3.0, y / 3.0, 634);
            int rock = ArtCapes.mix(-15265521, -11912652, 0.15 + 0.5 * o[1] + (n - 0.5) * 0.9);
            if (o[0] > wide && o[0] < wide + 1.1) {
               rock = ArtCapes.mix(rock, -8756646, 0.35);
            }

            rock = ArtCapes.mix(rock, -7725560, 0.75 * halo * halo);
            int hot = heat > 0.6 ? ArtCapes.mix(-30178, -8054, (heat - 0.6) / 0.4) : ArtCapes.mix(-4710906, -30178, heat / 0.6);
            return heat > 0.0 ? ArtCapes.mix(rock, hot, Math.min(1.0, heat * 2.2)) : rock;
         }
      });
      if (!mask) {
         ArtCapes.finish(c, 635, 0.18);
      }
   }

   static void ice(ArtCapes.Canvas c, boolean mask) {
      black(c);
      c.shade((x, y, cur) -> {
         double[] o = new double[2];
         double[] p = new double[2];
         cells(x * 1.15 + y * 0.35, y * 0.8 - x * 0.25, 15.0, 641, o);
         double edge = Math.max(0.0, 1.0 - o[0] / 0.75);
         if (mask) {
            int g = (int)(150.0 * edge + 46.0 * o[1]);
            return 0xFF000000 | g << 16 | g << 8 | g;
         } else {
            cells(x + 40.0, y * 0.9, 6.5, 642, p);
            int deep = ArtCapes.mix(-13725736, -15843442, y / 128.0);
            int light = ArtCapes.mix(-2558209, -9648908, y / 128.0);
            double dir = o[1] * Math.PI * 2.0;
            double slope = 0.5 + 0.5 * Math.sin((x * Math.cos(dir) + y * Math.sin(dir)) * 0.17 + o[1] * 9.0);
            int col = ArtCapes.mix(deep, light, 0.18 + 0.45 * o[1] + 0.3 * slope);
            col = ArtCapes.mix(col, -4198401, 0.1 * Math.max(0.0, 1.0 - p[0] / 0.5));
            return ArtCapes.mix(col, -1, edge * 0.85);
         }
      });
      flake(c, 40.0, 52.0, 24.0, mask);
      c.draw2d(g -> {
         Random r = new Random(643L);

         for (int i = 0; i < 13; i++) {
            double x = 1.0 + i * 6.3 + r.nextDouble() * 2.0;
            double w = 2.0 + r.nextDouble() * 2.4;
            double len = 7.0 + r.nextDouble() * 15.0;
            Path2D z = new Double();
            z.moveTo(x - w, -1.0);
            z.quadTo(x - w * 0.2, len * 0.4, x, len);
            z.quadTo(x + w * 0.3, len * 0.4, x + w, -1.0);
            z.closePath();
            g.setPaint((Paint)(mask ? col(-10461088) : new GradientPaint(0.0F, 0.0F, col(-1), 0.0F, (float)len, col(-1063591937))));
            g.fill(z);
         }
      });
      if (!mask) {
         c.twinkles(12, 644, -1);
         ArtCapes.finish(c, 645, 0.15);
      }
   }

   static void flake(ArtCapes.Canvas c, double cx, double cy, double r, boolean mask) {
      for (int pass = mask ? 1 : 0; pass < 2; pass++) {
         boolean outline = pass == 0;
         c.draw2d(g -> {
            AffineTransform old = g.getTransform();
            g.setColor(col(outline ? -1341374584 : -1));

            for (int i = 0; i < 6; i++) {
               g.setTransform(old);
               g.translate(cx, cy);
               g.rotate(Math.PI * i / 3.0);
               double extra = outline ? 1.4 : 0.0;
               g.setStroke(round(1.5 + extra));
               g.draw(new java.awt.geom.Line2D.Double(0.0, 0.0, 0.0, -r));
               g.setStroke(round(1.0 + extra));

               for (double at : new double[]{0.38, 0.6, 0.82}) {
                  double len = r * (at < 0.5 ? 0.26 : (at < 0.7 ? 0.32 : 0.17));

                  for (int s = -1; s <= 1; s += 2) {
                     g.draw(new java.awt.geom.Line2D.Double(0.0, -r * at, s * len * 0.82, -r * at - len * 0.62));
                  }
               }

               g.draw(new java.awt.geom.Line2D.Double(0.0, -r * 0.2, Math.sin(Math.PI / 3) * r * 0.2, -Math.cos(Math.PI / 3) * r * 0.2));
               g.fill(new java.awt.geom.Ellipse2D.Double(-1.1 - extra / 2.0, -r - 1.1 - extra / 2.0, 2.2 + extra, 2.2 + extra));
            }

            g.setTransform(old);
         });
      }
   }

   static void neon(ArtCapes.Canvas c, boolean mask) {
      if (mask) {
         black(c);
      } else {
         c.shade(
            (x, y, cur) -> y < 72.0
               ? ArtCapes.mix(ArtCapes.mix(-16055260, -12972964, y / 72.0), -2606454, Math.pow(y / 72.0, 5.0) * 0.75)
               : ArtCapes.mix(-14940618, -16317937, (y - 72.0) / 56.0)
         );
         c.stars(90, 651, -3151617);
         c.fill((x, y) -> y >= 72.0, (x, y, cur) -> ArtCapes.mix(-14284731, -16317937, (y - 72.0) / 56.0));
      }

      double sx = 40.0;
      double sy = 46.0;
      double sr = 22.0;
      c.fill((x, y) -> {
         if (!(Math.hypot(x - sx, y - sy) > sr) && !(y >= 72.0)) {
            double f = (y - sy + 4.0) / (sr - 4.0);
            if (f < 0.0) {
               return true;
            } else {
               double row = (y - sy + 4.0) / 4.2;
               return row - Math.floor(row) > 0.16 + 0.42 * f;
            }
         } else {
            return false;
         }
      }, (x, y, cur) -> mask ? ArtCapes.mix(-9408400, -13619152, (y - sy + sr) / (2.0 * sr)) : ArtCapes.mix(-7078, -53606, (y - sy + sr) / (2.0 * sr)));
      double[][] left = new double[][]{{-2.0, 72.0}, {-2.0, 60.0}, {6.0, 52.0}, {12.0, 59.0}, {19.0, 49.0}, {27.0, 63.0}, {32.0, 72.0}};
      double[][] right = new double[][]{{82.0, 72.0}, {82.0, 56.0}, {75.0, 47.0}, {67.0, 58.0}, {60.0, 53.0}, {52.0, 65.0}, {48.0, 72.0}};
      c.draw2d(g -> {
         for (double[][] pts : new double[][][]{left, right}) {
            Path2D m = new Double();
            m.moveTo(pts[0][0], pts[0][1]);

            for (double[] p : pts) {
               m.lineTo(p[0], p[1]);
            }

            m.closePath();
            g.setColor(col(mask ? -16777216 : -15727586));
            g.fill(m);
            g.setColor(col(mask ? -1 : -13244161));
            g.setStroke(round(0.9));
            g.draw(m);
            g.setStroke(round(0.35));

            for (int i = 2; i < pts.length - 1; i++) {
               g.draw(new java.awt.geom.Line2D.Double(pts[i][0], pts[i][1], (pts[i][0] + 40.0) / 2.0 + (pts[i][0] < 40.0 ? -16 : 16), 72.0));
            }
         }

         g.setClip(new java.awt.geom.Rectangle2D.Double(0.0, 72.0, 80.0, 60.0));
         g.setColor(col(mask ? -5197648 : -2082096));

         for (int i = -14; i <= 14; i++) {
            g.setStroke(round(0.55));
            g.draw(new java.awt.geom.Line2D.Double(40.0 + i * 2.6, 72.0, 40.0 + i * 13.5, 130.0));
         }

         g.setStroke(round(1.2));
         g.setColor(col(mask ? -1 : -25872));
         g.draw(new java.awt.geom.Line2D.Double(0.0, 72.4, 80.0, 72.4));
      });
      if (!mask) {
         ArtCapes.finish(c, 652, 0.12);
      }
   }

   static void kaiser(ArtCapes.Canvas c, boolean mask) {
      if (mask) {
         black(c);
      } else {
         c.vGradient(-6942690, -12253681);
         c.shade((x, y, cur) -> {
            double d = Math.abs((x + 400.0) % 14.0 - 7.0) / 7.0 + Math.abs((y + 400.0) % 20.0 - 10.0) / 10.0;
            int col = d < 0.34 ? ArtCapes.mix(cur, -1531840, 0.22) : (Math.abs(d - 1.0) < 0.07 ? ArtCapes.mix(cur, -1531840, 0.2) : cur);
            return ArtCapes.mix(col, -16777216, 0.16 * (0.5 + 0.5 * Math.sin(x * 0.5)));
         });
         ArtCapes.velvet(c);
         c.fill(
            (x, y) -> y < 15.0 + 1.2 * Math.sin(x * 0.8) || y > 111.0 - 1.2 * Math.sin(x * 0.8),
            (x, y, cur) -> ArtCapes.mix(-132108, -3160396, 0.85 * ArtCapes.fbm(x / 2.2, y / 3.6, 661) + (y > 100.0 ? 0.1 : 0.0))
         );
         c.draw2d(g -> {
            g.setColor(col(-15068142));

            for (int row = 0; row < 4; row++) {
               for (int ix = 0; ix < 8; ix++) {
                  double x = 4.0 + ix * 10.4 + row % 2 * 5.2;
                  double y = row == 0 ? 3.0 : (row == 1 ? 8.6 : (row == 2 ? 115.0 : 120.6));
                  Path2D t = new Double();
                  t.moveTo(x, y);
                  t.quadTo(x + 1.5, y + 2.4, x, y + 4.6);
                  t.quadTo(x - 1.5, y + 2.4, x, y);
                  g.fill(t);
                  g.fill(new java.awt.geom.Ellipse2D.Double(x - 0.9, y - 0.9, 0.8, 0.8));
                  g.fill(new java.awt.geom.Ellipse2D.Double(x + 0.1, y - 0.9, 0.8, 0.8));
               }
            }
         });
      }

      c.draw2d(g -> {
         Paint gold = metal(mask, -5740012, -3916);
         g.setPaint(gold);

         for (double y : new double[]{17.2, 108.8}) {
            g.setStroke(round(1.6));
            g.draw(new java.awt.geom.Line2D.Double(0.0, y, 80.0, y));
            g.setStroke(round(0.5));
            g.draw(new java.awt.geom.Line2D.Double(0.0, y + (y < 60.0 ? 2.2 : -2.2), 80.0, y + (y < 60.0 ? 2.2 : -2.2)));
         }

         for (int ix = 0; ix < 11; ix++) {
            g.fill(star(2.0 + ix * 7.6, 22.4, 1.5, 0.7, 4, 0.0));
         }

         laurel(g, 40.0, 64.0, 25.0);
         Path2D k = new Double();
         k.moveTo(27.0, 74.0);
         k.lineTo(24.5, 57.0);
         k.lineTo(32.0, 64.0);
         k.lineTo(40.0, 50.0);
         k.lineTo(48.0, 64.0);
         k.lineTo(55.5, 57.0);
         k.lineTo(53.0, 74.0);
         k.closePath();
         g.fill(k);
         g.fill(new java.awt.geom.Rectangle2D.Double(26.6, 75.4, 26.8, 4.4));
         g.fill(new java.awt.geom.Ellipse2D.Double(22.8, 53.6, 3.6, 3.6));
         g.fill(new java.awt.geom.Ellipse2D.Double(53.6, 53.6, 3.6, 3.6));
         g.fill(new java.awt.geom.Ellipse2D.Double(37.8, 45.8, 4.4, 4.4));
         g.fill(new java.awt.geom.Rectangle2D.Double(39.4, 40.4, 1.2, 5.6));
         g.fill(new java.awt.geom.Rectangle2D.Double(37.6, 42.0, 4.8, 1.2));
         if (!mask) {
            g.setColor(col(-10865656));
            g.setStroke(round(0.5));
            g.draw(k);
            g.draw(new java.awt.geom.Rectangle2D.Double(26.6, 75.4, 26.8, 4.4));
         }
      });
      if (!mask) {
         int[] gems = new int[]{-13669377, -2092705, -15485590, -2092705, -13669377};

         for (int i = 0; i < 5; i++) {
            ArtCapes.gem(c, 30 + i * 5, 77.6, 1.5, gems[i]);
         }

         ArtCapes.gem(c, 40.0, 67.0, 2.6, -2092705);
         ArtCapes.finish(c, 662, 0.2);
      }
   }

   private static void laurel(Graphics2D g, double cx, double cy, double r) {
      AffineTransform old = g.getTransform();

      for (int side = -1; side <= 1; side += 2) {
         for (int i = 0; i < 11; i++) {
            double a = Math.toRadians(188.0 - i * 14.5);
            double x = cx + side * Math.sin(a) * r;
            double y = cy - Math.cos(a) * r;

            for (int k = -1; k <= 1; k += 2) {
               g.setTransform(old);
               g.translate(x, y);
               g.rotate(side * (a - (Math.PI / 2)) + k * 0.6);
               if (side < 0) {
                  g.scale(-1.0, 1.0);
               }

               Path2D leaf = new Double();
               leaf.moveTo(0.0, 0.0);
               leaf.quadTo(-2.1, -3.2, 0.0, -6.6 + i * 0.12);
               leaf.quadTo(2.1, -3.2, 0.0, 0.0);
               g.fill(leaf);
            }
         }
      }

      g.setTransform(old);
      g.setStroke(round(0.7));
      g.draw(new java.awt.geom.Arc2D.Double(cx - r, cy - r, 2.0 * r, 2.0 * r, -60.0, -60.0, 0));
   }

   static void daemon(ArtCapes.Canvas c, boolean mask) {
      black(c);
      c.shade(
         (x, y, cur) -> {
            double[] o = new double[2];
            cells(x + (ArtCapes.fbm(x / 6.0, y / 6.0, 671) - 0.5) * 9.0, y + (ArtCapes.fbm(x / 6.0, y / 6.0 + 7.0, 672) - 0.5) * 9.0, 19.0, 673, o);
            double crack = Math.max(0.0, 1.0 - o[0] / 0.7) * Math.min(1.0, Math.abs(y - 48.0) / 34.0);
            if (mask) {
               int g = (int)(150.0 * crack);
               return 0xFF000000 | g << 16 | g << 8 | g;
            } else {
               int col = ArtCapes.mix(-15923704, -13761014, Math.pow(y / 128.0, 1.4));
               col = ArtCapes.mix(col, -11924976, Math.max(0.0, ArtCapes.fbm(x / 11.0, y / 11.0, 674) - 0.5) * 1.3);
               double t = 1.0 - y / 128.0;
               double high = 0.16 + 0.2 * ArtCapes.fbm(x / 6.0, y / 14.0 - 2.0, 675);
               if (t < high) {
                  double heat = 1.0 - t / high;
                  col = ArtCapes.mix(
                     col,
                     heat > 0.6 ? ArtCapes.mix(-1562612, -24528, (heat - 0.6) / 0.4) : ArtCapes.mix(-9827830, -1562612, heat / 0.6),
                     Math.min(1.0, heat * 1.8)
                  );
               }

               return ArtCapes.mix(col, -2086380, crack * 0.8);
            }
         }
      );
      c.draw2d(g -> {
         for (int sxx = -1; sxx <= 1; sxx += 2) {
            Path2D h = new Double();
            h.moveTo(40 + sxx * 7, 40.0);
            h.curveTo(40 + sxx * 22, 38.0, 40 + sxx * 31, 28.0, 40 + sxx * 27, 10.0);
            h.curveTo(40 + sxx * 38, 28.0, 40 + sxx * 33, 48.0, 40 + sxx * 13, 50.0);
            h.closePath();
            g.setPaint((Paint)(mask ? col(-16777216) : new GradientPaint(40.0F, 48.0F, col(-14020588), 40 + sxx * 27, 12.0F, col(-7595490))));
            g.fill(h);
            g.setColor(col(mask ? -7697782 : -46550));
            g.setStroke(round(0.7));
            g.draw(h);
            if (!mask) {
               g.setColor(col(-1728053248));
               g.setStroke(round(0.6));

               for (int i = 0; i < 5; i++) {
                  g.draw(new java.awt.geom.Line2D.Double(40.0 + sxx * (15.0 + i * 3.1), 49 - i * 4, 40.0 + sxx * (13.0 + i * 3.6), 40.0 - i * 4.6));
               }
            }
         }

         for (int sx = -1; sx <= 1; sx += 2) {
            Path2D e = new Double();
            e.moveTo(40 + sx * 4, 61.0);
            e.quadTo(40 + sx * 10, 50.5, 40 + sx * 20, 50.0);
            e.quadTo(40 + sx * 16, 60.5, 40 + sx * 4, 61.0);
            g.setPaint((Paint)(mask ? col(-1) : new GradientPaint(40.0F, 50.0F, col(-8080), 40.0F, 62.0F, col(-50672))));
            g.fill(e);
            g.setColor(col(-16777216));
            g.fill(new java.awt.geom.Ellipse2D.Double(40.0 + sx * 11.6 - 0.9, 51.4, 1.8, 8.2));
         }

         Path2D m = new Double();
         m.moveTo(19.0, 71.0);
         m.quadTo(40.0, 84.0, 61.0, 71.0);

         for (int i = 10; i >= 0; i--) {
            double f = i / 10.0;
            double x = 19.0 + 42.0 * f;
            double low = 71.0 + 10.5 * Math.sin(f * Math.PI) + 5.5 * Math.sin(f * Math.PI);
            m.lineTo(x, i % 2 == 0 ? low - 3.6 * Math.sin(f * Math.PI) : low + 2.0);
         }

         m.closePath();
         g.setPaint((Paint)(mask ? col(-3618616) : new GradientPaint(40.0F, 72.0F, col(-20416), 40.0F, 90.0F, col(-1564660))));
         g.fill(m);
         g.setColor(col(-16777216));
         g.setStroke(round(0.8));

         for (int i = 1; i < 10; i++) {
            double f = i / 10.0;
            double x = 19.0 + 42.0 * f;
            double y = 71.0 + 6.4 * Math.sin(f * Math.PI);
            g.draw(new java.awt.geom.Line2D.Double(x, y - 1.0, x + (f - 0.5) * 2.0, y + 12.0));
         }
      });
      if (!mask) {
         for (int s = -1; s <= 1; s += 2) {
            c.glow(40 + s * 12, 56.0, 13.0, -50672, 0.35);
         }

         ArtCapes.finish(c, 676, 0.22);
      }
   }

   static void hole(ArtCapes.Canvas c) {
      c.vGradient(-16514292, -16054752);
      c.shade((x, y, cur) -> {
         double n = ArtCapes.fbm(x / 18.0 + 3.0, y / 18.0, 681);
         double m = ArtCapes.fbm(x / 10.0, y / 10.0, 682);
         int col = ArtCapes.mix(cur, -14019480, Math.max(0.0, n - 0.45) * 1.7);
         col = ArtCapes.mix(col, -15836536, Math.max(0.0, m - 0.55) * 1.4);
         return ArtCapes.mix(col, -7718384, 0.45 * Math.exp(-Math.hypot(x - 40.0, y - 52.0) / 13.0));
      });
      c.stars(380, 683, -1);
      c.twinkles(8, 684, -4202241);
      c.glow(40.0, 52.0, 20.7, -20384, 0.7);
      c.circle(40.0, 52.0, 9.9, -7504);
      c.circle(40.0, 52.0, 9.0, -16777216);
      planet(c, 18.0, 106.0, 8.0, -6622977, -13728040, -16246200, 0.3, 0);
      planet(c, 62.0, 93.0, 4.6, -12112, -2596806, -12972524, -0.5, -8000);
      planet(c, 63.0, 16.0, 5.6, -1521409, -6662944, -14546358, 0.6, 0);
      ArtCapes.finish(c, 685, 0.2);
   }

   static void disk(ArtCapes.Canvas c) {
      black(c);
      c.shade((x, y, cur) -> {
         double dx = x - 40.0;
         double dy = y - 40.0;
         double r = Math.hypot(dx, dy) / 39.0;
         double a = Math.atan2(dy, dx);
         if (!(r > 1.0) && !(r < 0.3)) {
            double band = Math.min(1.0, (r - 0.3) / 0.06) * Math.pow(1.0 - r, 0.9);
            double swirl = a + r * 5.0;
            double n = 0.5 + 0.5 * Math.sin(swirl * 3.0 + 4.0 * ArtCapes.fbm(r * 14.0, Math.cos(swirl) * 2.0 + 3.0, 686));
            double thread = 0.55 + 0.45 * Math.sin(r * 70.0 + Math.sin(swirl * 2.0) * 4.0);
            int g = (int)Math.max(0.0, Math.min(255.0, 255.0 * band * 1.5 * (0.35 + 0.65 * n) * (0.6 + 0.4 * thread)));
            return 0xFF000000 | g << 16 | g << 8 | g;
         } else {
            return -16777216;
         }
      });
   }

   static void frost(ArtCapes.Canvas c) {
      c.vGradient(-16510418, -15050100);
      c.stars(170, 691, -1509633);
      c.shade((x, y, cur) -> {
         double band = Math.exp(-Math.pow((y - 34.0 - 9.0 * Math.sin(x * 0.09 + 1.0)) / 17.0, 2.0)) * (0.5 + 0.5 * ArtCapes.fbm(x / 3.0, 0.5, 692));
         return ArtCapes.mix(cur, ArtCapes.mix(-14690656, -8758017, Math.max(0.0, Math.min(1.0, (40.0 - y) / 34.0))), 0.42 * band);
      });
      ArtCapes.moon(c, 60.0, 15.0, 5.5, -721921, -4663056, -12948840, 693);
      c.draw2d(g -> {
         Random r = new Random(694L);

         for (int layer = 0; layer < 3; layer++) {
            int n = 9 - layer * 2;

            for (int i = 0; i < n; i++) {
               double x = -2.0 + 84.0 * (i + 0.2 + 0.6 * r.nextDouble()) / n;
               double h = (34.0 + r.nextDouble() * 30.0) * (1.0 - layer * 0.16);
               double w = 3.4 + layer * 1.9 + r.nextDouble() * 2.0;
               double lean = (x - 40.0) * 0.16 + (r.nextDouble() - 0.5) * 8.0;
               double top = 129.0 - h;
               int lo = layer == 0 ? -14918506 : (layer == 1 ? -13660981 : -10962708);
               int hi = layer == 0 ? -9653024 : (layer == 1 ? -5709062 : -1049345);
               Path2D a = new Double();
               Path2D b = new Double();
               a.moveTo(x - w, 130.0);
               a.lineTo(x - w + lean * 0.8, top + w * 2.2);
               a.lineTo(x + lean, top);
               a.lineTo(x + w * 0.25, 130.0);
               a.closePath();
               b.moveTo(x + w * 0.25, 130.0);
               b.lineTo(x + lean, top);
               b.lineTo(x + w + lean * 0.8, top + w * 2.6);
               b.lineTo(x + w, 130.0);
               b.closePath();
               g.setPaint(new GradientPaint(0.0F, (float)top, col(hi), 0.0F, 130.0F, col(lo)));
               g.fill(a);
               g.setPaint(new GradientPaint(0.0F, (float)top, col(ArtCapes.mix(hi, lo, 0.45)), 0.0F, 130.0F, col(ArtCapes.mix(lo, -16111014, 0.5))));
               g.fill(b);
               g.setColor(col(-1325400065));
               g.setStroke(round(0.4));
               g.draw(new java.awt.geom.Line2D.Double(x + lean, top, x + w * 0.25, 130.0));
            }
         }
      });
      c.twinkles(10, 695, -1, 74.0, 122.0);
      ArtCapes.finish(c, 696, 0.16);
   }

   static void aurora(ArtCapes.Canvas c) {
      black(c);
      c.shade((x, y, cur) -> {
         double f = y / 128.0;
         double ray = 0.25 + 0.75 * Math.pow(ArtCapes.fbm(x / 2.4, 0.3, 697), 1.5) * 1.7;
         double v = f > 0.55 ? Math.exp(-Math.pow((f - 0.55) / 0.035, 2.0)) : Math.exp(-Math.pow((0.55 - f) / 0.3, 1.5));
         int g = (int)Math.max(0.0, Math.min(255.0, 255.0 * v * ray * Math.min(1.0, Math.min(x, 80.0 - x) / 4.0)));
         return 0xFF000000 | g << 16 | g << 8 | g;
      });
   }

   static void angelWing(ArtCapes.Canvas c) {
      ArtWings.spreadFeathers(c, -1197243, -7711728, -2354);
      double w = c.w;
      double h = c.h;

      for (int y = 0; y < c.h; y++) {
         for (int x = 0; x < c.w; x++) {
            int p = c.px[y * c.w + x];
            if (p != 0) {
               c.px[y * c.w + x] = ArtCapes.mix(p, -1828, 0.55 * Math.max(0.0, Math.min(1.0, (y / h - 0.42) / 0.4)));
            }
         }
      }

      for (int i = 0; i < 6; i++) {
         double t = 0.1 + i * 0.16;
         double xx = w * (0.05 + 0.75 * t);
         double y = h * (0.34 - 0.27 * t - 0.07 * Math.sin(Math.PI * t));
         ArtCapes.gem(c, xx, y, w * 0.02, i % 2 == 0 ? -1 : -19154);
      }
   }

   static void dragonWing(ArtCapes.Canvas c, int skin, int skinLight, int bone, int crack, int seed, boolean mask) {
      ArtWings.dragon(c, skin, skinLight, bone, false, 0);

      for (int y = 0; y < c.h; y++) {
         for (int x = 0; x < c.w; x++) {
            int p = c.px[y * c.w + x];
            if (p != 0) {
               double[] o = new double[2];
               double wx = x + (ArtCapes.fbm(x / 20.0, y / 20.0, seed) - 0.5) * 60.0;
               double wy = y + (ArtCapes.fbm(x / 20.0 + 8.0, y / 20.0, seed + 1) - 0.5) * 60.0;
               cells(wx, wy, 62.0, seed + 2, o);
               double skinPart = skinness(p, skin, skinLight);
               double line = Math.max(0.0, 1.0 - o[0] / 5.5) * skinPart;
               double halo = Math.max(0.0, 1.0 - o[0] / 22.0) * skinPart;
               if (mask) {
                  int g = (int)Math.min(255.0, 255.0 * line + 60.0 * halo * halo);
                  c.px[y * c.w + x] = 0xFF000000 | g << 16 | g << 8 | g;
               } else {
                  c.px[y * c.w + x] = ArtCapes.mix(ArtCapes.mix(p, crack, 0.35 * halo * halo), ArtCapes.mix(crack, -1, 0.25), line * 0.9);
               }
            }
         }
      }
   }

   private static double skinness(int p, int a, int b) {
      double best = 1.0E9;

      for (int i = 0; i <= 4; i++) {
         int m = ArtCapes.mix(a, b, i / 4.0);
         best = Math.min(
            best, (double)(Math.abs((p >> 16 & 0xFF) - (m >> 16 & 0xFF)) + Math.abs((p >> 8 & 0xFF) - (m >> 8 & 0xFF)) + Math.abs((p & 0xFF) - (m & 0xFF)))
         );
      }

      return best < 60.0 ? 1.0 : (best < 100.0 ? (100.0 - best) / 40.0 : 0.0);
   }

   static void shadowWing(ArtCapes.Canvas c, boolean mask) {
      ArtWings.spreadFeathers(c, -14017984, -16251634, -8762160);
      int w = c.w;
      int h = c.h;

      for (int y = 0; y < h; y++) {
         for (int x = 0; x < w; x++) {
            if (c.px[y * w + x] != 0) {
               double f = (double)y / h;
               double n = ArtCapes.fbm(x / 26.0, y / 34.0, 701) * 0.7 + ArtCapes.fbm(x / 9.0, y / 13.0, 702) * 0.3;
               if (n < (f - 0.38) * 0.95) {
                  c.px[y * w + x] = 0;
               }
            }
         }
      }

      int[] copy = (int[])c.px.clone();

      for (int y = 0; y < h; y++) {
         for (int xx = 0; xx < w; xx++) {
            int p = copy[y * w + xx];
            if (p != 0) {
               int near = 99;

               for (int r = 1; r <= 5 && near == 99; r++) {
                  if (empty(copy, w, h, xx - r, y) || empty(copy, w, h, xx + r, y) || empty(copy, w, h, xx, y - r) || empty(copy, w, h, xx, y + r)) {
                     near = r;
                  }
               }

               double rim = near == 99 ? 0.0 : 1.0 - (near - 1) / 5.0;
               if (mask) {
                  int g = (int)(255.0 * rim);
                  c.px[y * w + xx] = 0xFF000000 | g << 16 | g << 8 | g;
               } else {
                  c.px[y * w + xx] = ArtCapes.mix(p, -6660865, rim * 0.8);
               }
            }
         }
      }
   }

   private static boolean empty(int[] px, int w, int h, int x, int y) {
      return x < 0 || y < 0 || x >= w || y >= h || px[y * w + x] == 0;
   }

   static void kaiserWing(ArtCapes.Canvas c) {
      ArtWings.upwardFeathers(c, -790814, -4611470, -1);
      double w = c.w;
      double h = c.h;
      double rx = w * 0.12;
      double ry = h * 0.86;

      for (int y = 0; y < c.h; y++) {
         for (int x = 0; x < c.w; x++) {
            int p = c.px[y * c.w + x];
            if (p != 0) {
               double d = Math.hypot((x - rx) / w, (y - ry) / h);
               double tip = Math.max(0.0, Math.min(1.0, (d - 0.5) / 0.22));
               int shade = p >> 8 & 0xFF;
               int gold = ArtCapes.mix(-8762868, -8578, shade / 255.0);
               c.px[y * c.w + x] = ArtCapes.mix(p, gold, tip * 0.95);
            }
         }
      }

      c.draw2d(g -> {
         g.setPaint(new GradientPaint((float)rx, (float)ry, col(-3916), (float)(w * 0.6), (float)(h * 0.6), col(-4687848), true));

         for (int i = 0; i < 3; i++) {
            double r = w * (0.17 + i * 0.1);
            g.setStroke(round(w * (0.028 - i * 0.006)));
            g.draw(new java.awt.geom.Arc2D.Double(rx - r, ry - r * 1.3, 2.0 * r, 2.6 * r, 12.0, 86.0, 0));
         }

         g.fill(new java.awt.geom.Ellipse2D.Double(rx - w * 0.075, ry - w * 0.075, w * 0.15, w * 0.15));
      });
      ArtCapes.gem(c, rx, ry, w * 0.045, -2092705);
   }

   static void nebulaWing(ArtCapes.Canvas c, boolean mask) {
      ArtWings.spreadFeathers(c, -14804392, -16316900, -8738561);
      int w = c.w;
      int h = c.h;

      for (int y = 0; y < h; y++) {
         for (int x = 0; x < w; x++) {
            int p = c.px[y * w + x];
            if (p != 0) {
               double n = ArtCapes.fbm(x / 70.0, y / 70.0, 711);
               double m = ArtCapes.fbm(x / 45.0 + 4.0, y / 45.0, 712);
               double q = ArtCapes.fbm(x / 20.0, y / 20.0, 713);
               double pink = Math.max(0.0, n - 0.46) * 2.4 * q * 1.6;
               double cyan = Math.max(0.0, m - 0.5) * 2.4;
               if (mask) {
                  int g = (int)Math.min(120.0, 200.0 * pink * 0.6 + 130.0 * cyan * q);
                  p = 0xFF000000 | g << 16 | g << 8 | g;
               } else {
                  p = ArtCapes.mix(p, -2078016, Math.min(0.85, pink));
                  p = ArtCapes.mix(p, -14104336, Math.min(0.7, cyan));
               }

               if (ArtCapes.hash(x / 2, y / 2, 714) > 0.988) {
                  p = ArtCapes.mix(p, -1, 0.4 + 0.6 * ArtCapes.hash(x / 2, y / 2, 715));
               }

               c.px[y * w + x] = p;
            }
         }
      }

      double[][] pts = new double[][]{{0.2, 0.3}, {0.36, 0.22}, {0.5, 0.31}, {0.63, 0.2}, {0.78, 0.26}, {0.56, 0.5}, {0.38, 0.55}, {0.72, 0.48}};
      int[][] lines = new int[][]{{0, 1}, {1, 2}, {2, 3}, {3, 4}, {2, 5}, {5, 6}, {5, 7}, {7, 4}};
      c.draw2d(gx -> {
         gx.setColor(col(mask ? -6250336 : -4201217));
         gx.setStroke(round(w * 0.007));

         for (int[] l : lines) {
            gx.draw(new java.awt.geom.Line2D.Double(pts[l[0]][0] * w, pts[l[0]][1] * h, pts[l[1]][0] * w, pts[l[1]][1] * h));
         }

         gx.setColor(col(-1));

         for (double[] px : pts) {
            gx.fill(star(px[0] * w, px[1] * h, w * 0.032, w * 0.011, 4, 0.0));
         }
      });
   }

   static void iceWing(ArtCapes.Canvas c) {
      double w = c.w;
      double h = c.h;
      double rx = w * 0.06;
      double ry = h * 0.5;
      c.draw2d(
         g -> {
            double[][] big = new double[][]{
               {62.0, 0.56, 0.1},
               {40.0, 0.66, 0.1},
               {20.0, 0.8, 0.1},
               {2.0, 0.93, 0.105},
               {-16.0, 1.0, 0.11},
               {-32.0, 1.0, 0.11},
               {-48.0, 0.86, 0.1},
               {-66.0, 0.6, 0.09}
            };

            for (double[] s : big) {
               double a = Math.toRadians(s[0]);
               double len = w * 0.95 * s[1];
               double ex = rx + Math.cos(a) * len;
               double ey = ry + Math.sin(a) * len;

               for (int k = -1; k <= 1; k += 2) {
                  double at = 0.45;
                  double b = a + k * 0.55;
                  double l2 = len * 0.36;
                  double x0 = rx + Math.cos(a) * len * at;
                  double y0 = ry + Math.sin(a) * len * at;
                  crystal(g, x0, y0, x0 + Math.cos(b) * l2, y0 + Math.sin(b) * l2, 0.13, -6628104, -13729856);
               }

               crystal(g, rx, ry, ex, ey, s[2], -1770753, -11556636);
            }

            g.setPaint(
               new GradientPaint((float)(rx - w * 0.05), (float)(ry - w * 0.08), col(-1), (float)(rx + w * 0.08), (float)(ry + w * 0.1), col(-10832660))
            );
            g.fill(star(rx + w * 0.015, ry, w * 0.1, w * 0.045, 6, 0.2));
         }
      );
   }

   private static void crystal(Graphics2D g, double x0, double y0, double x1, double y1, double width, int light, int dark) {
      double dx = x1 - x0;
      double dy = y1 - y0;
      double len = Math.hypot(dx, dy);
      double nx = -dy / len * len * width;
      double ny = dx / len * len * width;
      double bx = x0 + dx * 0.62;
      double by = y0 + dy * 0.62;

      for (int s = -1; s <= 1; s += 2) {
         Path2D p = new Double();
         p.moveTo(x0, y0);
         p.lineTo(bx + s * nx, by + s * ny);
         p.lineTo(x1, y1);
         p.closePath();
         int a = s < 0 ? light : ArtCapes.mix(light, dark, 0.45);
         int b = s < 0 ? ArtCapes.mix(light, dark, 0.4) : dark;
         g.setPaint(new GradientPaint((float)x1, (float)y1, col(a), (float)x0, (float)y0, col(b)));
         g.fill(p);
      }

      g.setColor(col(-520093697));
      g.setStroke(round(Math.max(0.8, len * 0.008)));
      g.draw(new java.awt.geom.Line2D.Double(x0, y0, x1, y1));
      g.draw(new java.awt.geom.Line2D.Double(bx - nx, by - ny, x1, y1));
   }
}
