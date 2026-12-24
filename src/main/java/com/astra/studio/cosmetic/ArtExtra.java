package com.astra.studio.cosmetic;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.Rectangle;
import java.awt.Shape;
import java.awt.geom.Path2D;
import java.awt.geom.Path2D.Double;
import java.util.Random;

final class ArtExtra {
   private static void face(ArtCapes.Canvas c) {
      c.k = c.w / 100.0;
   }

   private static Color col(int argb) {
      return new Color(argb, true);
   }

   private static BasicStroke stroke(double w) {
      return new BasicStroke((float)w, 1, 1);
   }

   static Path2D heart(double cx, double cy, double w) {
      double h = w * 0.9;
      double top = cy - h / 2.0;
      double bottom = cy + h / 2.0;
      Path2D p = new Double();
      p.moveTo(cx, top + h * 0.28);
      p.curveTo(cx, top - h * 0.05, cx - w / 2.0, top - h * 0.05, cx - w / 2.0, top + h * 0.32);
      p.curveTo(cx - w / 2.0, top + h * 0.62, cx - w * 0.12, bottom - h * 0.2, cx, bottom);
      p.curveTo(cx + w * 0.12, bottom - h * 0.2, cx + w / 2.0, top + h * 0.62, cx + w / 2.0, top + h * 0.32);
      p.curveTo(cx + w / 2.0, top - h * 0.05, cx, top - h * 0.05, cx, top + h * 0.28);
      p.closePath();
      return p;
   }

   static Path2D star(double cx, double cy, double rOut, double rIn, int n, double rot) {
      Path2D p = new Double();

      for (int i = 0; i < n * 2; i++) {
         double r = i % 2 == 0 ? rOut : rIn;
         double a = rot + i * Math.PI / n - (Math.PI / 2);
         if (i == 0) {
            p.moveTo(cx + Math.cos(a) * r, cy + Math.sin(a) * r);
         } else {
            p.lineTo(cx + Math.cos(a) * r, cy + Math.sin(a) * r);
         }
      }

      p.closePath();
      return p;
   }

   private static void lens(Graphics2D g, Shape shape, int top, int bottom, int frame, double frameW) {
      Rectangle b = shape.getBounds();
      g.setPaint(new GradientPaint(0.0F, b.y, col(top), 0.0F, b.y + b.height, col(bottom)));
      g.fill(shape);
      Shape old = g.getClip();
      g.clip(shape);
      g.setColor(new Color(255, 255, 255, 120));
      g.setStroke(stroke(b.width * 0.12));
      g.draw(new java.awt.geom.Line2D.Double(b.x + b.width * 0.15, b.y + b.height * 0.9, b.x + b.width * 0.55, b.y - b.height * 0.1));
      g.setColor(new Color(255, 255, 255, 60));
      g.setStroke(stroke(b.width * 0.05));
      g.draw(new java.awt.geom.Line2D.Double(b.x + b.width * 0.45, b.y + b.height * 1.0, b.x + b.width * 0.8, b.y + b.height * 0.1));
      g.setClip(old);
      g.setColor(col(frame));
      g.setStroke(stroke(frameW));
      g.draw(shape);
   }

   private static void temples(Graphics2D g, int frame, double y) {
      g.setColor(col(frame));
      g.setStroke(stroke(2.2));
      g.draw(new java.awt.geom.Line2D.Double(1.0, y, 9.0, y));
      g.draw(new java.awt.geom.Line2D.Double(91.0, y, 99.0, y));
   }

   static void rainbowFeathers(ArtCapes.Canvas c) {
      feathered(c, i -> Color.HSBtoRGB(i / 14.0F, 0.65F, 1.0F) | 0xFF000000, 0.12, false);
   }

   static void leafWings(ArtCapes.Canvas c) {
      int[] greens = new int[]{-12605371, -10698162, -13727174, -8726950};
      feathered(c, i -> greens[i % greens.length], 0.15, true);
   }

   static void sakuraWings(ArtCapes.Canvas c) {
      int[] pinks = new int[]{-544561, -10520, -877374, -15654};
      feathered(c, ix -> pinks[ix % pinks.length], 0.12, false);
      Random r = new Random(41L);

      for (int i = 0; i < 26; i++) {
         int x = r.nextInt(c.w);
         int y = r.nextInt(c.h);
         if (c.px[y * c.w + x] != 0) {
            double rr = c.w * (0.015 + r.nextDouble() * 0.015);

            for (int p = 0; p < 5; p++) {
               double a = p * Math.PI * 2.0 / 5.0 + r.nextDouble();
               c.circle(x + Math.cos(a) * rr, y + Math.sin(a) * rr, rr * 0.75, -1);
            }

            c.circle(x, y, rr * 0.45, -11205);
         }
      }
   }

   private static void feathered(ArtCapes.Canvas c, ArtExtra.FeatherColor colors, double widthFactor, boolean leaves) {
      int w = c.w;
      int h = c.h;
      int idx = 0;

      for (int i = 6; i >= 0; idx++) {
         double t = 0.52 + 0.46 * i / 6.0;
         double[] a = arm(t, w, h);
         int col = colors.at(idx);
         ArtWings.feather(
            c,
            a[0],
            a[1],
            92.0 - 14 * i / 6.0,
            h * (0.56 - 0.06 * i / 6.0),
            w * widthFactor,
            col,
            ArtCapes.mix(col, -16777216, 0.45),
            ArtCapes.mix(col, -1, 0.5),
            31 + i
         );
         i--;
      }

      for (int i = 6; i >= 0; idx++) {
         double t = 0.04 + 0.5 * i / 6.0;
         double[] a = arm(t, w, h);
         int col = colors.at(idx);
         ArtWings.feather(
            c,
            a[0],
            a[1],
            97.0 - 4 * i / 6.0,
            h * (0.55 + 0.05 * i / 6.0),
            w * (widthFactor + 0.01),
            col,
            ArtCapes.mix(col, -16777216, 0.45),
            ArtCapes.mix(col, -1, 0.5),
            51 + i
         );
         i--;
      }

      for (int i = 9; i >= 0; idx++) {
         double t = 0.04 + 0.92 * i / 9.0;
         double[] a = arm(t, w, h);
         int col = ArtCapes.mix(colors.at(idx), -1, 0.3);
         ArtWings.feather(c, a[0], a[1], 100.0 - 25.0 * t, h * 0.27, w * widthFactor * 0.8, col, ArtCapes.mix(col, -16777216, 0.45), -1, 130 + i);
         i--;
      }

      if (leaves) {
         Random r = new Random(7L);

         for (int i = 0; i < 40; i++) {
            int x = r.nextInt(w);
            int y = r.nextInt(h);
            if (c.px[y * w + x] != 0) {
               c.line(x, y, x + 4, y + 3, 0.6, 1728053247);
            }
         }
      }

      double[] p = arm(0.0, w, h);

      for (int ix = 1; ix <= 40; ix++) {
         double[] q = arm(ix / 40.0, w, h);
         c.line(p[0], p[1], q[0], q[1], w * 0.04, ArtCapes.mix(colors.at(ix), -1, 0.6));
         p = q;
      }
   }

   private static double[] arm(double t, int w, int h) {
      return new double[]{w * (0.05 + 0.75 * t), h * (0.34 - 0.27 * t - Math.sin(Math.PI * t) * 0.07)};
   }

   static void mechaWings(ArtCapes.Canvas c) {
      int w = c.w;
      int h = c.h;
      c.k = 1.0;
      c.draw2d(g -> {
         for (int i = 0; i < 7; i++) {
            double t = i / 6.0;
            double ax = w * (0.06 + 0.72 * t);
            double ay = h * (0.36 - 0.26 * t);
            double len = h * (0.5 - 0.12 * t);
            double wid = w * 0.12;
            double ang = Math.toRadians(95.0 - 25.0 * t);
            double dx = Math.cos(ang);
            double dy = Math.sin(ang);
            double nx = -dy;
            Path2D plate = new Double();
            plate.moveTo(ax - nx * wid / 2.0, ay - dx * wid / 2.0);
            plate.lineTo(ax + nx * wid / 2.0, ay + dx * wid / 2.0);
            plate.lineTo(ax + dx * len + nx * wid * 0.3, ay + dy * len + dx * wid * 0.3);
            plate.lineTo(ax + dx * len * 1.08, ay + dy * len * 1.08);
            plate.lineTo(ax + dx * len - nx * wid * 0.3, ay + dy * len - dx * wid * 0.3);
            plate.closePath();
            g.setPaint(new GradientPaint((float)ax, (float)ay, col(-6641992), (float)(ax + dx * len), (float)(ay + dy * len), col(-12959150)));
            g.fill(plate);
            g.setColor(col(-15065562));
            g.setStroke(stroke(2.2));
            g.draw(plate);
            g.setColor(new Color(47, 224, 255, 90));
            g.setStroke(stroke(5.0));
            g.draw(new java.awt.geom.Line2D.Double(ax + dx * len * 0.15, ay + dy * len * 0.15, ax + dx * len * 0.9, ay + dy * len * 0.9));
            g.setColor(col(-4196609));
            g.setStroke(stroke(1.6));
            g.draw(new java.awt.geom.Line2D.Double(ax + dx * len * 0.15, ay + dy * len * 0.15, ax + dx * len * 0.9, ay + dy * len * 0.9));
            g.setColor(col(-2235154));
            g.fill(new java.awt.geom.Ellipse2D.Double(ax - 3.0, ay - 3.0, 6.0, 6.0));
         }

         g.setColor(col(-15065562));
         g.setStroke(stroke(w * 0.07));
         g.draw(new java.awt.geom.QuadCurve2D.Double(w * 0.04, h * 0.37, w * 0.4, h * 0.12, w * 0.8, h * 0.08));
         g.setColor(col(-7694680));
         g.setStroke(stroke(w * 0.045));
         g.draw(new java.awt.geom.QuadCurve2D.Double(w * 0.04, h * 0.37, w * 0.4, h * 0.12, w * 0.8, h * 0.08));
         g.setColor(col(-13639425));
         g.fill(new java.awt.geom.Ellipse2D.Double(w * 0.78, h * 0.06, w * 0.05, w * 0.05));
      });
   }

   static void aurora(ArtCapes.Canvas c) {
      c.vGradient(-16644072, -16112576);
      c.stars(260, 201, -2035457);
      c.shade((x, y, cur) -> {
         double band1 = Math.max(0.0, 1.0 - Math.abs(y - (40.0 + Math.sin(x * 0.08) * 12.0 + ArtCapes.fbm(x / 12.0, 1.0, 3) * 10.0)) / 26.0);
         double band2 = Math.max(0.0, 1.0 - Math.abs(y - (58.0 + Math.sin(x * 0.06 + 2.0) * 10.0)) / 20.0);
         double streak = 0.6 + 0.4 * Math.sin(x * 0.9 + ArtCapes.fbm(x / 6.0, y / 30.0, 4) * 6.0);
         int col = ArtCapes.mix(cur, -11731024, Math.pow(band1, 1.6) * streak * 0.75);
         return ArtCapes.mix(col, -5214977, Math.pow(band2, 1.8) * streak * 0.55);
      });
      c.twinkles(10, 202, -1, 0.0, 70.0);
      c.mountains(98.0, -15853010, -2233345, 9, 0.9, true);
      c.rect(0.0, 118.0, 80.0, 128.0, -16117216);
      ArtCapes.finish(c, 31, 0.22);
   }

   static void sunset(ArtCapes.Canvas c) {
      c.shade((x, y, cur) -> {
         double t = y / 80.0;
         int col = t < 0.5 ? ArtCapes.mix(-12969366, -1555078, t * 2.0) : ArtCapes.mix(-1555078, -19641, (t - 0.5) * 2.0);
         return y > 80.0 ? -15062438 : col;
      });
      c.glow(40.0, 80.0, 40.0, -12160, 0.5);
      c.draw2d(
         g -> {
            Shape sun = new java.awt.geom.Ellipse2D.Double(18.0, 58.0, 44.0, 44.0);
            Shape old = g.getClip();
            g.clip(new java.awt.geom.Rectangle2D.Double(0.0, 0.0, 80.0, 80.0));
            g.setPaint(new GradientPaint(0.0F, 58.0F, col(-3936), 0.0F, 80.0F, col(-38342)));
            g.fill(sun);
            g.setColor(col(-1555078));

            for (int i = 0; i < 5; i++) {
               g.fill(new java.awt.geom.Rectangle2D.Double(18.0, 66.0 + i * 3.2, 44.0, 0.9 + i * 0.35));
            }

            g.setClip(old);
            g.setPaint(new GradientPaint(0.0F, 80.0F, col(-14009734), 0.0F, 128.0F, col(-16117712)));
            g.fill(new java.awt.geom.Rectangle2D.Double(0.0, 80.0, 80.0, 48.0));
            Random r = new Random(8L);

            for (int i = 0; i < 40; i++) {
               double y = 82.0 + Math.pow(r.nextDouble(), 1.5) * 44.0;
               double half = (1.0 - (y - 80.0) / 60.0) * 14.0 + 2.0;
               g.setColor(new Color(255, 190, 120, 120 + r.nextInt(100)));
               g.fill(new java.awt.geom.Rectangle2D.Double(40.0 - half * r.nextDouble(), y, half * (0.4 + r.nextDouble()), 0.6));
            }

            g.setColor(col(-15595496));
            g.setStroke(stroke(2.2));
            g.draw(new java.awt.geom.QuadCurve2D.Double(10.0, 128.0, 12.0, 100.0, 19.0, 74.0));

            for (int i = 0; i < 6; i++) {
               double a = Math.toRadians(-160 + i * 35);
               g.setStroke(stroke(1.6));
               g.draw(
                  new java.awt.geom.QuadCurve2D.Double(
                     19.0, 74.0, 19.0 + Math.cos(a) * 8.0, 74.0 + Math.sin(a) * 8.0 - 3.0, 19.0 + Math.cos(a) * 15.0, 74.0 + Math.sin(a) * 15.0 + 4.0
                  )
               );
            }
         }
      );
      ArtCapes.finish(c, 32, 0.18);
   }

   static void neonCity(ArtCapes.Canvas c) {
      c.vGradient(-16120800, -12973494);
      c.stars(120, 211, -1517313);
      c.glow(40.0, 70.0, 46.0, -45136, 0.25);
      c.draw2d(g -> {
         Random r = new Random(12L);
         double x = -2.0;

         while (x < 82.0) {
            double bw = 7.0 + r.nextDouble() * 9.0;
            double bh = 26.0 + r.nextDouble() * 46.0;
            double top = 104.0 - bh;
            g.setPaint(new GradientPaint(0.0F, (float)top, col(-15070672), 0.0F, 104.0F, col(-16120812)));
            g.fill(new java.awt.geom.Rectangle2D.Double(x, top, bw, bh));

            for (double wy = top + 3.0; wy < 102.0; wy += 3.4) {
               for (double wx = x + 1.4; wx < x + bw - 1.4; wx += 2.6) {
                  if (r.nextDouble() < 0.45) {
                     g.setColor(r.nextBoolean() ? new Color(255, 220, 140, 200) : new Color(140, 220, 255, 170));
                     g.fill(new java.awt.geom.Rectangle2D.Double(wx, wy, 1.1, 1.5));
                  }
               }
            }

            if (r.nextDouble() < 0.4) {
               Color neon = r.nextBoolean() ? col(-45136) : col(-13639425);
               g.setColor(new Color(neon.getRed(), neon.getGreen(), neon.getBlue(), 90));
               g.setStroke(stroke(3.0));
               g.draw(new java.awt.geom.Line2D.Double(x + 1.0, top + 6.0, x + bw - 1.0, top + 6.0));
               g.setColor(neon);
               g.setStroke(stroke(0.9));
               g.draw(new java.awt.geom.Line2D.Double(x + 1.0, top + 6.0, x + bw - 1.0, top + 6.0));
            }

            x += bw + 0.6;
         }

         g.setPaint(new GradientPaint(0.0F, 104.0F, col(-14022086), 0.0F, 128.0F, col(-16120812)));
         g.fill(new java.awt.geom.Rectangle2D.Double(0.0, 104.0, 80.0, 24.0));

         for (int i = 0; i < 30; i++) {
            g.setColor(i % 2 == 0 ? new Color(255, 79, 176, 70) : new Color(47, 224, 255, 60));
            double xx = r.nextDouble() * 80.0;
            double yy = 106.0 + r.nextDouble() * 20.0;
            g.fill(new java.awt.geom.Rectangle2D.Double(xx, yy, 0.8, 3.0 + r.nextDouble() * 5.0));
         }
      });
      ArtCapes.finish(c, 33, 0.2);
   }

   static void snowflakes(ArtCapes.Canvas c) {
      c.vGradient(-6301441, -13997384);
      c.cloudsLit(301, 14.0, 0.55, -1, -1, 0.3, 0.0, 128.0);
      Random r = new Random(17L);
      c.draw2d(g -> {
         for (int i = 0; i < 26; i++) {
            double x = r.nextDouble() * 80.0;
            double y = r.nextDouble() * 128.0;
            double s = 2.0 + Math.pow(r.nextDouble(), 2.0) * 9.0;
            int alpha = 140 + r.nextInt(115);
            g.setColor(new Color(255, 255, 255, alpha));
            g.setStroke(stroke(Math.max(0.35, s * 0.09)));

            for (int k = 0; k < 6; k++) {
               double a = k * Math.PI / 3.0 + r.nextDouble() * 0.01;
               double ex = x + Math.cos(a) * s;
               double ey = y + Math.sin(a) * s;
               g.draw(new java.awt.geom.Line2D.Double(x, y, ex, ey));

               for (double f : new double[]{0.45, 0.7}) {
                  double bx = x + Math.cos(a) * s * f;
                  double by = y + Math.sin(a) * s * f;
                  double bl = s * 0.28 * (1.1 - f);
                  g.draw(new java.awt.geom.Line2D.Double(bx, by, bx + Math.cos(a + 0.7) * bl, by + Math.sin(a + 0.7) * bl));
                  g.draw(new java.awt.geom.Line2D.Double(bx, by, bx + Math.cos(a - 0.7) * bl, by + Math.sin(a - 0.7) * bl));
               }
            }
         }
      });
      c.twinkles(12, 302, -1);
      ArtCapes.finish(c, 34, 0.18);
   }

   static void wave(ArtCapes.Canvas c) {
      c.vGradient(-726318, -1648972);
      c.circle(58.0, 26.0, 9.0, -2537686);
      c.draw2d(g -> {
         Path2D body = new Double();
         body.moveTo(0.0, 128.0);
         body.lineTo(0.0, 70.0);
         body.curveTo(10.0, 40.0, 40.0, 28.0, 58.0, 44.0);
         body.curveTo(66.0, 52.0, 60.0, 64.0, 50.0, 60.0);
         body.curveTo(44.0, 58.0, 46.0, 50.0, 52.0, 50.0);
         body.curveTo(40.0, 46.0, 26.0, 60.0, 30.0, 80.0);
         body.curveTo(36.0, 100.0, 62.0, 98.0, 80.0, 92.0);
         body.lineTo(80.0, 128.0);
         body.closePath();
         g.setPaint(new GradientPaint(0.0F, 40.0F, col(-14791030), 0.0F, 128.0F, col(-16114108)));
         g.fill(body);
         g.setColor(col(-9459496));
         g.setStroke(stroke(0.9));

         for (int i = 1; i <= 6; i++) {
            double o = i * 4.2;
            g.draw(new java.awt.geom.CubicCurve2D.Double(0.0, 74.0 + o, 12.0, 48.0 + o, 38.0, 36.0 + o, 56.0, 48.0 + o * 0.5));
         }

         g.setColor(col(-461590));
         Random r = new Random(4L);

         for (int i = 0; i < 18; i++) {
            double t = i / 17.0;
            double x = 6.0 + t * 54.0;
            double y = 60.0 - Math.sin(t * Math.PI) * 28.0 + (t > 0.85 ? (t - 0.85) * 60.0 : 0.0);
            g.fill(new java.awt.geom.Ellipse2D.Double(x - 1.6, y - 1.6, 3.2 + r.nextDouble() * 1.5, 3.2));
            g.setStroke(stroke(0.8));
            g.draw(new java.awt.geom.Line2D.Double(x, y, x + 2.5, y - 2.5 - r.nextDouble() * 2.0));
         }

         for (int i = 0; i < 60; i++) {
            g.fill(new java.awt.geom.Ellipse2D.Double(r.nextDouble() * 80.0, 92.0 + r.nextDouble() * 36.0, 0.8, 0.8));
         }
      });
      ArtCapes.finish(c, 35, 0.15);
   }

   static void pinkNebula(ArtCapes.Canvas c) {
      c.vGradient(-16120296, -15070678);
      c.shade((x, y, cur) -> {
         double n1 = ArtCapes.fbm(x / 16.0, y / 16.0, 51);
         double n2 = ArtCapes.fbm(x / 8.0 + 3.0, y / 8.0, 52);
         int col = ArtCapes.mix(cur, -45144, Math.max(0.0, n1 - 0.45) * 1.6);
         col = ArtCapes.mix(col, -7709441, Math.max(0.0, n2 - 0.55) * 1.4);
         return ArtCapes.mix(col, -7952, Math.max(0.0, n1 - 0.72) * 2.0);
      });
      c.stars(380, 53, -1);
      c.twinkles(16, 54, -1);
      ArtCapes.finish(c, 36, 0.22);
   }

   static void liquid(ArtCapes.Canvas c) {
      c.shade((x, y, cur) -> {
         double v = 0.0;
         double[][] blobs = new double[][]{{20.0, 30.0, 16.0}, {58.0, 44.0, 20.0}, {30.0, 86.0, 18.0}, {64.0, 104.0, 14.0}, {44.0, 64.0, 12.0}};

         for (double[] b : blobs) {
            v += b[2] * b[2] / (Math.pow(x - b[0], 2.0) + Math.pow(y - b[1], 2.0) + 1.0);
         }

         double t = Math.min(1.0, v / 3.5);
         int base = ArtCapes.mix(-15594966, -14022070, y / 128.0);
         int blob = ArtCapes.mix(-13639425, -5214977, (Math.sin(x * 0.05 + y * 0.03) + 1.0) / 2.0);
         int col = ArtCapes.mix(base, blob, Math.pow(t, 2.2));
         double rim = Math.max(0.0, 1.0 - Math.abs(v - 1.2) * 3.0);
         return ArtCapes.mix(col, -1, rim * 0.35);
      });
      ArtCapes.finish(c, 37, 0.18);
   }

   static void hearts(ArtCapes.Canvas c) {
      c.vGradient(-19503, -41056);
      Random r = new Random(23L);
      c.draw2d(
         g -> {
            for (int i = 0; i < 34; i++) {
               double x = r.nextDouble() * 80.0;
               double y = r.nextDouble() * 128.0;
               double s = 4.0 + Math.pow(r.nextDouble(), 2.0) * 16.0;
               Path2D h = heart(x, y, s);
               int[] cols = new int[]{-53650, -1, -2092705, -30024};
               int col = cols[r.nextInt(cols.length)];
               g.setColor(new Color(col & 16777215 | 150 + r.nextInt(105) << 24, true));
               g.fill(h);
            }

            Path2D big = heart(40.0, 64.0, 40.0);

            for (int i = 6; i >= 1; i--) {
               g.setColor(new Color(255, 255, 255, 18 * i));
               g.setStroke(stroke(i * 1.8));
               g.draw(big);
            }

            g.setPaint(
               new RadialGradientPaint(new java.awt.geom.Point2D.Double(32.0, 54.0), 34.0F, new float[]{0.0F, 1.0F}, new Color[]{col(-38246), col(-3665846)})
            );
            g.fill(big);
            g.setPaint(new GradientPaint(24.0F, 48.0F, new Color(255, 255, 255, 170), 34.0F, 60.0F, new Color(255, 255, 255, 0)));
            g.fill(new java.awt.geom.Ellipse2D.Double(24.0, 48.0, 12.0, 8.0));
         }
      );
      c.twinkles(10, 24, -1);
      ArtCapes.finish(c, 38, 0.12);
   }

   private ArtExtra() {
   }

   private interface FeatherColor {
      int at(int var1);
   }
}
