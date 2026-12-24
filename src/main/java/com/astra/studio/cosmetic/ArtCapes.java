package com.astra.studio.cosmetic;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.font.GlyphVector;
import java.awt.geom.AffineTransform;
import java.awt.geom.Area;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.function.BiPredicate;
import java.util.function.Consumer;

final class ArtCapes {
   private static final Map<Character, String[]> FONT = Map.ofEntries(
      Map.entry('J', new String[]{"..###", "...#.", "...#.", "...#.", "#..#.", "#..#.", ".##.."}),
      Map.entry('E', new String[]{"#####", "#....", "#....", "####.", "#....", "#....", "#####"}),
      Map.entry('S', new String[]{".####", "#....", "#....", ".###.", "....#", "....#", "####."}),
      Map.entry('U', new String[]{"#...#", "#...#", "#...#", "#...#", "#...#", "#...#", ".###."}),
      Map.entry('I', new String[]{"#####", "..#..", "..#..", "..#..", "..#..", "..#..", "#####"}),
      Map.entry('K', new String[]{"#...#", "#..#.", "#.#..", "##...", "#.#..", "#..#.", "#...#"}),
      Map.entry('N', new String[]{"#...#", "##..#", "#.#.#", "#.#.#", "#..##", "#...#", "#...#"}),
      Map.entry('G', new String[]{".###.", "#...#", "#....", "#.###", "#...#", "#...#", ".###."}),
      Map.entry('M', new String[]{"#...#", "##.##", "#.#.#", "#.#.#", "#...#", "#...#", "#...#"}),
      Map.entry('A', new String[]{".###.", "#...#", "#...#", "#####", "#...#", "#...#", "#...#"}),
      Map.entry('X', new String[]{"#...#", "#...#", ".#.#.", "..#..", ".#.#.", "#...#", "#...#"}),
      Map.entry('0', new String[]{".###.", "#...#", "#..##", "#.#.#", "##..#", "#...#", ".###."}),
      Map.entry('1', new String[]{"..#..", ".##..", "..#..", "..#..", "..#..", "..#..", ".###."}),
      Map.entry('2', new String[]{".###.", "#...#", "....#", "...#.", "..#..", ".#...", "#####"}),
      Map.entry('$', new String[]{"..#..", ".####", "#.#..", ".###.", "..#.#", "####.", "..#.."})
   );

   static void fullMoon(ArtCapes.Canvas c) {
      c.vGradient(-16514042, -14803420);
      c.stars(260, 11, -4671292);
      c.twinkles(14, 12, -1);
      c.glow(40.0, 44.0, 44.0, -1, 0.22);
      c.glow(40.0, 44.0, 22.0, -1, 0.35);
      moon(c, 40.0, 44.0, 14.0, -1184275, -4671300, -7434604, 21);
      c.cloudsLit(21, 16.0, 0.55, -13750732, -7697770, 0.95, 64.0, 128.0);
      c.cloudsLit(5, 10.0, 0.6, -12105905, -4934464, 0.75, 74.0, 128.0);
      c.cloudsLit(9, 12.0, 0.66, -14277076, -9539974, 0.85, 18.0, 62.0);
      c.cloudsLit(33, 20.0, 0.5, -15329766, -12961214, 1.0, 100.0, 128.0);
      finish(c, 1, 0.22);
   }

   static void purpleNight(ArtCapes.Canvas c) {
      c.vGradient(-15858402, -11197297);
      c.shade((x, y, cur) -> mix(cur, -7712810, Math.max(0.0, 1.0 - Math.hypot(x - 52.0, y - 30.0) / 60.0) * 0.35));
      c.stars(300, 3, -1647361);
      c.twinkles(16, 4, -1);
      c.shootingStar(12.0, 18.0, 34.0, 30.0, -1);
      c.glow(52.0, 30.0, 30.0, -2504961, 0.35);
      moon(c, 52.0, 30.0, 8.5, -790785, -3160850, -5728042, 3);
      c.mountains(92.0, -14020016, -12969366, 7, 0.7, false);
      c.cloudsLit(14, 14.0, 0.5, -14544833, -8628800, 0.95, 80.0, 128.0);
      c.cloudsLit(15, 9.0, 0.6, -11916670, -5206800, 0.6, 86.0, 128.0);
      c.cloudsLit(16, 18.0, 0.62, -15398356, -12967836, 0.95, 100.0, 128.0);
      finish(c, 2, 0.2);
   }

   static void greenMoon(ArtCapes.Canvas c) {
      c.vGradient(-16708602, -15908320);
      c.shade((x, y, cur) -> {
         double band = Math.sin(x * 0.09 + Math.sin(y * 0.05) * 2.0) * 0.5 + 0.5;
         double a = Math.max(0.0, 1.0 - Math.abs(y - (40.0 + Math.sin(x * 0.07) * 10.0)) / 22.0) * band * 0.35;
         return mix(cur, -10682482, a);
      });
      c.stars(340, 7, -3604520);
      c.twinkles(20, 8, -1507346);
      c.glow(44.0, 38.0, 30.0, -4653158, 0.35);
      c.crescent(44.0, 38.0, 11.0, 4.5, -3.5, -1900608);
      c.shade((x, y, cur) -> {
         double d = Math.hypot(x - 44.0, y - 38.0);
         return !(d > 11.0) && !(Math.hypot(x - 48.5, y - 34.5) < 11.0) ? mix(cur, -6302070, fbm(x / 2.5, y / 2.5, 77) > 0.6 ? 0.35 : 0.0) : cur;
      });
      c.cloudsLit(31, 14.0, 0.52, -15314902, -10502022, 0.85, 84.0, 128.0);
      c.cloudsLit(32, 9.0, 0.6, -13731260, -6491984, 0.5, 92.0, 128.0);
      c.cloudsLit(34, 18.0, 0.58, -16242662, -14788044, 1.0, 104.0, 128.0);
      finish(c, 3, 0.2);
   }

   static void cherryBlossom(ArtCapes.Canvas c) {
      c.vGradient(-4363, -1905416);
      c.glow(58.0, 26.0, 26.0, -2336, 0.5);
      c.mountains(66.0, -7360806, -525569, 41, 1.0, true);
      c.mountains(82.0, -10582850, -1379587, 42, 0.75, true);
      c.rect(0.0, 100.0, 80.0, 112.0, -4665108);
      c.shade((x, y, cur) -> y >= 100.0 && y < 112.0 ? mix(cur, -1, Math.sin(x * 1.3 + y * 2.1) > 0.92 ? 0.6 : 0.0) : cur);
      c.rect(0.0, 112.0, 80.0, 128.0, -796186);
      c.shade((x, y, cur) -> y >= 112.0 ? mix(cur, -1590062, fbm(x / 3.0, y / 3.0, 5) * 0.6) : cur);
      int bark = -10798546;
      int barkDark = -12966884;
      double[][] branches = new double[][]{
         {30.0, 128.0, 33.0, 96.0, 5.0},
         {33.0, 96.0, 38.0, 70.0, 4.0},
         {38.0, 70.0, 24.0, 46.0, 2.4},
         {37.0, 78.0, 58.0, 52.0, 2.4},
         {38.0, 70.0, 42.0, 34.0, 2.2},
         {26.0, 50.0, 12.0, 40.0, 1.5},
         {55.0, 55.0, 68.0, 44.0, 1.5},
         {41.0, 40.0, 50.0, 28.0, 1.2},
         {24.0, 46.0, 20.0, 30.0, 1.2}
      };

      for (double[] b : branches) {
         c.line(b[0], b[1], b[2], b[3], b[4] + 0.8, barkDark);
      }

      for (double[] b : branches) {
         c.line(b[0] - 0.3, b[1], b[2] - 0.3, b[3], b[4] * 0.7, bark);
      }

      c.shade((x, y, cur) -> cur == bark && fbm(x * 1.5, y / 2.0, 9) > 0.62 ? barkDark : cur);
      Random r = new Random(77L);
      double[][] centers = new double[][]{
         {24.0, 42.0},
         {14.0, 38.0},
         {42.0, 30.0},
         {56.0, 48.0},
         {66.0, 42.0},
         {34.0, 50.0},
         {48.0, 38.0},
         {20.0, 54.0},
         {60.0, 58.0},
         {50.0, 26.0},
         {22.0, 30.0}
      };
      int[] pinks = new int[]{-544561, -1473103, -10520, -877374, -6416};

      for (double[] ce : centers) {
         c.circle(ce[0], ce[1], 9.0, 1441963202);

         for (int i = 0; i < 34; i++) {
            double a = r.nextDouble() * Math.PI * 2.0;
            double d = Math.sqrt(r.nextDouble()) * 9.5;
            blossom(c, ce[0] + Math.cos(a) * d, ce[1] + Math.sin(a) * d * 0.8, 1.1 + r.nextDouble() * 0.8, pinks[r.nextInt(pinks.length)], r);
         }
      }

      for (int i = 0; i < 40; i++) {
         c.ellipse(r.nextDouble() * 80.0, 56.0 + r.nextDouble() * 70.0, 1.0, 0.55, r.nextDouble() * 3.0, pinks[r.nextInt(pinks.length)]);
      }

      finish(c, 4, 0.12);
   }

   static void bloodMoon(ArtCapes.Canvas c) {
      c.vGradient(-15597566, -11271154);
      c.cloudsLit(51, 16.0, 0.5, -8779758, -2084806, 0.6, 0.0, 92.0);
      c.cloudsLit(52, 9.0, 0.62, -5236702, -38310, 0.35, 0.0, 92.0);
      c.stars(120, 53, -16192);
      c.glow(54.0, 30.0, 34.0, -54742, 0.45);
      moon(c, 54.0, 30.0, 12.0, -2086364, -5762022, -8779248, 61);
      c.shade((x, yx, cur) -> {
         double top = 80.0 + Math.abs(x - 34.0) * 0.95 + Math.sin(x * 0.7) * 1.2;
         if (x > 28.0 && x < 40.0) {
            top = Math.max(top, 84.0 + Math.sin(x) * 1.5);
         }

         if (yx < top) {
            return cur;
         } else {
            double n = fbm(x / 3.0, yx / 3.0, 66);
            return mix(-15465979, -12973556, n * 0.8);
         }
      });
      c.glow(34.0, 84.0, 18.0, -38370, 0.65);
      Random r = new Random(3L);
      double[][] lava = new double[][]{
         {32.0, 86.0, 26.0, 112.0}, {36.0, 86.0, 44.0, 108.0}, {34.0, 86.0, 33.0, 124.0}, {44.0, 108.0, 50.0, 126.0}, {26.0, 112.0, 20.0, 127.0}
      };

      for (double[] l : lava) {
         c.line(l[0], l[1], l[2], l[3], 3.2, 1728006672);
         c.wobblyLine(l[0], l[1], l[2], l[3], 1.2, -34258, r);
         c.wobblyLine(l[0], l[1], l[2], l[3], 0.5, -8054, r);
      }

      for (int i = 0; i < 40; i++) {
         double x = 34.0 + (r.nextDouble() - 0.5) * 30.0;
         double y = 40.0 + r.nextDouble() * 44.0;
         c.circle(x, y, 0.35 + r.nextDouble() * 0.4, r.nextBoolean() ? -20406 : -38370);
      }

      finish(c, 5, 0.2);
   }

   static void lightning(ArtCapes.Canvas c) {
      c.vGradient(-15465170, -11262065);
      c.cloudsLit(61, 12.0, 0.46, -14415026, -7445800, 0.95, 0.0, 128.0);
      c.cloudsLit(62, 8.0, 0.58, -10865760, -3626753, 0.45, 0.0, 128.0);
      Random rain = new Random(5L);

      for (int i = 0; i < 90; i++) {
         double x = rain.nextDouble() * 84.0;
         double y = rain.nextDouble() * 128.0;
         c.line(x, y, x - 1.6, y + 5.0, 0.25, 1724430591);
      }

      c.glow(40.0, 64.0, 50.0, -4616961, 0.25);
      List<double[]> segs = new ArrayList<>();
      bolt(segs, new Random(9L), 42.0, -2.0, 36.0, 130.0, 2.0, 2);
      bolt(segs, new Random(21L), 12.0, 10.0, 4.0, 70.0, 0.7, 1);
      c.draw2d(g -> {
         float[][] passes = new float[][]{{7.0F, 0.1F}, {3.6F, 0.25F}, {1.8F, 0.7F}, {0.7F, 1.0F}};
         int[] cols = new int[]{12160255, 13148415, 14996735, 16777215};

         for (int p = 0; p < passes.length; p++) {
            g.setColor(new Color(cols[p] | (int)(passes[p][1] * 255.0F) << 24, true));

            for (double[] s : segs) {
               g.setStroke(new BasicStroke((float)(passes[p][0] * s[4]), 1, 1));
               g.draw(new java.awt.geom.Line2D.Double(s[0], s[1], s[2], s[3]));
            }
         }
      });
      finish(c, 6, 0.18);
   }

   private static void bolt(List<double[]> segs, Random r, double x0, double y0, double x1, double y1, double thick, int depth) {
      double px = x0;
      double py = y0;
      int steps = 14;

      for (int i = 1; i <= steps; i++) {
         double t = (double)i / steps;
         double nx = x0 + (x1 - x0) * t + (i == steps ? 0.0 : (r.nextDouble() - 0.5) * 11.0);
         double ny = y0 + (y1 - y0) * t;
         segs.add(new double[]{px, py, nx, ny, thick});
         if (depth > 0 && r.nextDouble() < 0.22) {
            double bx = nx + (r.nextDouble() - 0.5) * 44.0;
            double by = ny + 14.0 + r.nextDouble() * 22.0;
            bolt(segs, r, nx, ny, bx, by, thick * 0.5, depth - 1);
         }

         px = nx;
         py = ny;
      }
   }

   static void crown(ArtCapes.Canvas c) {
      c.vGradient(-16382458, -15724528);
      c.shade((x, y, cur) -> mix(cur, -14013910, Math.max(0.0, 1.0 - Math.hypot(x - 40.0, y - 58.0) / 46.0) * 0.6));
      velvet(c);
      double baseY = 70.0;
      double top = 42.0;
      ArtCapes.Shader metal = (x, y, cur) -> {
         double v = 0.55 + 0.45 * Math.sin((y - top) * 0.35 + x * 0.05);
         return mix(-7566188, -723720, Math.max(0.0, Math.min(1.0, v)));
      };
      c.fill((x, y) -> {
         if (x < 14.0 || x > 66.0 || y > baseY + 10.0 || y < top) {
            return false;
         } else if (y >= baseY) {
            return true;
         } else {
            double phase = (x - 14.0) / 52.0 * 4.0;
            double f = phase - Math.floor(phase);
            double peak = top + 4.0 + Math.abs(f - 0.5) * 2.0 * (baseY - top - 8.0);
            return y >= peak;
         }
      }, metal);
      c.rect(13.0, baseY, 67.0, baseY + 2.0, -1);
      c.rect(13.0, baseY + 8.0, 67.0, baseY + 10.0, -9539978);

      for (int i = 0; i <= 4; i++) {
         double x = 14 + i * 13;
         c.circle(x, top + 2.0, 2.4, -1513234);
         c.circle(x - 0.7, top + 1.3, 0.8, -1);
      }

      int[] gems = new int[]{-2092705, -13669377, -15485590, -13669377, -2092705};

      for (int i = 0; i < 5; i++) {
         gem(c, 20 + i * 10, baseY + 5.0, 2.4, gems[i]);
      }

      c.twinkles(6, 70, -1, 28.0, 80.0);
      finish(c, 7, 0.2);
   }

   static void blackRose(ArtCapes.Canvas c) {
      c.vGradient(-16382458, -15329770);
      c.shade((x, y, cur) -> mix(cur, -12961222, Math.max(0.0, fbm(x / 9.0 + y / 30.0, y / 14.0, 8) - 0.55) * 1.2));
      c.glow(40.0, 46.0, 30.0, -1, 0.06);
      c.line(40.0, 58.0, 42.0, 120.0, 2.0, -13747664);
      c.line(39.6, 58.0, 41.6, 120.0, 0.8, -11114406);
      leaf(c, 33.0, 84.0, 7.0, 3.0, -0.5, -12167606, -9797522);
      leaf(c, 49.0, 98.0, 7.0, 3.0, 0.5, -12167606, -9797522);

      for (double[] t : new double[][]{{41.0, 74.0, 44.0, 72.0}, {42.0, 106.0, 39.0, 104.0}, {41.5, 90.0, 44.5, 89.0}}) {
         c.line(t[0], t[1], t[2], t[3], 0.8, -12167606);
      }

      double[][] petals = new double[][]{
         {40.0, 50.0, 13.0, 9.0, 0.0},
         {31.0, 45.0, 8.0, 7.0, -0.6},
         {49.0, 45.0, 8.0, 7.0, 0.6},
         {40.0, 54.0, 9.0, 6.0, 0.0},
         {35.0, 41.0, 7.0, 6.0, -0.3},
         {45.0, 41.0, 7.0, 6.0, 0.3},
         {40.0, 43.0, 7.0, 6.0, 0.0},
         {40.0, 40.0, 5.0, 4.5, 0.0}
      };

      for (int i = 0; i < petals.length; i++) {
         double[] p = petals[i];
         int dark = mix(-14935012, -12961222, (double)i / petals.length);
         int light = mix(-11645362, -7566196, (double)i / petals.length);
         c.fill((x, y) -> {
            double u = ((x - p[0]) * Math.cos(p[4]) + (y - p[1]) * Math.sin(p[4])) / p[2];
            double v = (-(x - p[0]) * Math.sin(p[4]) + (y - p[1]) * Math.cos(p[4])) / p[3];
            return u * u + v * v <= 1.0;
         }, (x, y, cur) -> {
            double u = ((x - p[0]) * Math.cos(p[4]) + (y - p[1]) * Math.sin(p[4])) / p[2];
            double v = (-(x - p[0]) * Math.sin(p[4]) + (y - p[1]) * Math.cos(p[4])) / p[3];
            double d = Math.sqrt(u * u + v * v);
            return mix(dark, light, Math.pow(d, 2.2) * (v < 0.0 ? 1.0 : 0.6));
         });
      }

      for (double a = 0.0; a < Math.PI * 5; a += 0.04) {
         double rr = 0.4 + a * 0.3;
         c.circle(40.0 + Math.cos(a) * rr, 40.0 + Math.sin(a) * rr * 0.8, 0.28, -15592942);
      }

      c.circle(34.0, 38.0, 0.7, -2565928);
      c.circle(46.5, 47.0, 0.5, -2565928);
      finish(c, 8, 0.25);
   }

   static void darkHeart(ArtCapes.Canvas c) {
      c.vGradient(-15987700, -13750738);
      c.cloudsLit(71, 12.0, 0.55, -13750738, -9803158, 0.8, 84.0, 128.0);
      c.cloudsLit(72, 16.0, 0.6, -15066598, -12698050, 0.9, 100.0, 128.0);
      c.glow(40.0, 54.0, 40.0, -1, 0.12);
      c.draw2d(
         g -> {
            double cx = 40.0;
            double top = 34.0;
            double w = 26.0;
            double bottom = 84.0;
            Path2D heart = new java.awt.geom.Path2D.Double();
            heart.moveTo(cx, top + 8.0);
            heart.curveTo(cx, top - 4.0, cx - w, top - 6.0, cx - w, top + 10.0);
            heart.curveTo(cx - w, top + 24.0, cx - w * 0.3, bottom - 16.0, cx, bottom);
            heart.curveTo(cx + w * 0.3, bottom - 16.0, cx + w, top + 24.0, cx + w, top + 10.0);
            heart.curveTo(cx + w, top - 6.0, cx, top - 4.0, cx, top + 8.0);
            heart.closePath();

            for (int i = 6; i >= 1; i--) {
               g.setColor(new Color(255, 255, 255, 6 * i));
               g.setStroke(new BasicStroke(i * 1.6F, 1, 1));
               g.draw(heart);
            }

            g.setPaint(
               new RadialGradientPaint(
                  new java.awt.geom.Point2D.Double(cx - 9.0, top + 10.0),
                  46.0F,
                  new float[]{0.0F, 0.45F, 1.0F},
                  new Color[]{new Color(-9803154), new Color(-14013906), new Color(-16119284)}
               )
            );
            g.fill(heart);
            g.setColor(new Color(-16382458));
            g.setStroke(new BasicStroke(1.3F));
            g.draw(heart);
            g.setPaint(
               new GradientPaint(
                  (float)(cx - 18.0), (float)(top + 2.0), new Color(255, 255, 255, 170), (float)(cx - 8.0), (float)(top + 14.0), new Color(255, 255, 255, 0)
               )
            );
            g.fill(new java.awt.geom.Ellipse2D.Double(cx - 20.0, top + 1.0, 13.0, 9.0));
         }
      );
      c.twinkles(4, 73, -1, 30.0, 60.0);
      c.stars(60, 72, -6645094);
      finish(c, 9, 0.25);
   }

   static void katana(ArtCapes.Canvas c) {
      c.vGradient(-855830, -3159102);
      Random f = new Random(4L);

      for (int i = 0; i < 70; i++) {
         double x = f.nextDouble() * 80.0;
         double y = f.nextDouble() * 128.0;
         double a = f.nextDouble() * Math.PI;
         c.line(x, y, x + Math.cos(a) * 3.0, y + Math.sin(a) * 3.0, 0.2, 866163342);
      }

      c.cloudsLit(81, 14.0, 0.5, -1, -1, 0.45, 0.0, 128.0);
      c.circle(56.0, 30.0, 13.0, 1724393514);
      Random r = new Random(31L);

      for (int i = 0; i < 30; i++) {
         double t = r.nextDouble();
         double x = 60.0 - 33.0 * t * 0.45 + (r.nextDouble() - 0.5) * 26.0;
         double y = 6.0 + 94.0 * t * 0.45 + (r.nextDouble() - 0.5) * 20.0;
         c.circle(x, y, 0.4 + r.nextDouble() * 2.4, -15461356);
         if (r.nextDouble() < 0.4) {
            c.line(x, y, x + (r.nextDouble() - 0.5) * 9.0, y + 3.0 + r.nextDouble() * 12.0, 0.5, -15461356);
         }
      }

      double bx0 = 60.0;
      double by0 = 6.0;
      double bx1 = 27.5;
      double by1 = 99.0;
      c.line(bx0, by0, bx1, by1, 3.6, -9539982);
      c.line(bx0 + 0.3, by0, bx1 + 0.3, by1, 2.6, -3618098);

      for (int ix = 0; ix <= 60; ix++) {
         double t = ix / 60.0;
         double x = bx0 + (bx1 - bx0) * t;
         double y = by0 + (by1 - by0) * t;
         c.circle(x + 0.6 + Math.sin(t * 40.0) * 0.35, y + 0.2, 0.55, -723206);
      }

      c.line(bx0 + 1.0, by0, bx1 + 1.0, by1, 0.35, -1);
      c.line(28.0, 98.0, 26.6, 102.0, 3.2, -3562948);
      c.ellipse(25.5, 103.5, 6.0, 2.4, -1.22, -15329770);
      c.ellipse(25.5, 103.5, 4.5, 1.4, -1.22, -13750738);
      c.line(25.0, 104.5, 18.0, 124.0, 3.4, -15724528);

      for (int ix = 0; ix < 7; ix++) {
         double cx = 24.2 - ix * 1.0;
         double cy = 107.0 + ix * 2.6;
         c.ellipse(cx, cy, 1.3, 0.7, -1.22, -1645864);
         c.circle(cx, cy, 0.35, -15724528);
      }

      c.circle(17.6, 125.0, 1.6, -3562948);
      finish(c, 10, 0.12);
   }

   static void mace(ArtCapes.Canvas c) {
      c.vGradient(-16381420, -14931904);
      c.shade((xx, y, cur) -> mix(cur, -11900248, Math.max(0.0, 1.0 - Math.hypot(xx - 50.0, y - 40.0) / 50.0) * 0.35));

      for (int k = 0; k < 4; k++) {
         double cx = 18 + k * 16;
         double cy = 90 + k % 2 * 14;

         for (double a = 0.0; a < Math.PI * 3; a += 0.05) {
            double rr = 1.0 + a * 1.6;
            c.circle(cx + Math.cos(a) * rr, cy + Math.sin(a) * rr * 0.6, 0.3, 1437124863);
         }
      }

      c.line(14.0, 118.0, 46.0, 52.0, 4.2, -14802388);
      c.line(14.0, 118.0, 46.0, 52.0, 3.0, -11841184);

      for (int i = 0; i < 10; i++) {
         double t = 0.08 + i * 0.07;
         double x = 14.0 + 32.0 * t;
         double y = 118.0 - 66.0 * t;
         c.line(x - 1.6, y - 0.4, x + 1.4, y + 1.0, 0.9, -14012614);
      }

      c.circle(13.0, 120.0, 3.0, -9537400);
      c.circle(12.3, 119.2, 1.0, -3616028);
      double hx = 50.0;
      double hy = 44.0;

      for (int i = 0; i < 8; i++) {
         double a = i * Math.PI / 4.0;
         double ex = hx + Math.cos(a) * 13.0;
         double ey = hy + Math.sin(a) * 13.0;
         c.line(hx, hy, ex, ey, 4.2, -12959664);
         c.line(hx, hy, ex, ey, 2.8, -7563610);
         c.circle(ex, ey, 1.6, -4668200);
      }

      c.fill((xx, y) -> Math.hypot(xx - hx, y - hy) < 9.0, (xx, y, cur) -> {
         double nx = (xx - hx) / 9.0;
         double ny = (y - hy) / 9.0;
         double light = Math.max(0.0, -nx * 0.5 - ny * 0.7 + Math.sqrt(Math.max(0.0, 1.0 - nx * nx - ny * ny)) * 0.6);
         return mix(-12959150, -1511169, Math.min(1.0, light));
      });
      c.circle(46.0, 40.0, 1.8, -1);
      c.ring(hx, hy, 9.0, 0.8, -14670802);
      c.twinkles(8, 90, -2561793);
      finish(c, 11, 0.2);
   }

   static void code(ArtCapes.Canvas c) {
      c.vGradient(-15464916, -12773260);
      Random r = new Random(17L);

      for (int i = 0; i < 26; i++) {
         double x = r.nextInt(16) * 5;
         double y = r.nextInt(26) * 5;
         double x2 = x + (r.nextBoolean() ? 1 : -1) * (5 + r.nextInt(4) * 5);
         double y2 = y + (5 + r.nextInt(3) * 5);
         c.line(x, y, x2, y, 0.35, 1716136592);
         c.line(x2, y, x2, y2, 0.35, 1716136592);
         c.circle(x2, y2, 0.8, -2005250096);
      }

      for (int i = 0; i < 22; i++) {
         c.smoothText(r.nextBoolean() ? "0" : "1", 3 + r.nextInt(74), 2 + r.nextInt(118), 4.0, -11918202, 0.0);
      }

      int neon = -4158209;
      c.frame(2.0, -2001703681);
      double[][] lines = new double[][]{
         {30.0, 50.0, 20.0, 64.0}, {20.0, 64.0, 30.0, 78.0}, {45.0, 46.0, 36.0, 82.0}, {50.0, 50.0, 60.0, 64.0}, {60.0, 64.0, 50.0, 78.0}
      };

      for (double[] l : lines) {
         c.line(l[0], l[1], l[2], l[3], 12.0, 414215423);
      }

      for (double[] l : lines) {
         c.line(l[0], l[1], l[2], l[3], 6.0, 1085304063);
      }

      for (double[] l : lines) {
         c.line(l[0], l[1], l[2], l[3], 2.6, neon);
      }

      for (double[] l : lines) {
         c.line(l[0], l[1], l[2], l[3], 0.9, -726273);
      }

      c.shade((x, yx, cur) -> (int)Math.floor(yx * c.k) % 3 == 0 ? mix(cur, -16777216, 0.12) : cur);
      finish(c, 12, 0.15);
   }

   static void money(ArtCapes.Canvas c) {
      c.vGradient(-11748539, -13201615);

      for (int k = 0; k < 12; k++) {
         double py = 0.0;

         for (double x = 0.0; x <= 80.0; x += 0.5) {
            double y = 10.0 + k * 9.5 + Math.sin(x * 0.25 + k) * 2.5;
            if (x > 0.0) {
               c.line(x - 0.5, py, x, y, 0.25, 1428319776);
            }

            py = y;
         }
      }

      c.frame(3.0, -14258145);
      c.frame(4.0, -10497960);
      c.frame(6.0, -13661653);
      c.ellipseRing(40.0, 64.0, 22.0, 30.0, 1.6, -14258145);
      c.ellipseRing(40.0, 64.0, 19.5, 27.5, 0.6, -9512090);
      c.fill((x, yx) -> Math.pow((x - 40.0) / 19.0, 2.0) + Math.pow((yx - 64.0) / 27.0, 2.0) < 1.0, (x, yx, cur) -> mix(cur, -9512090, 0.25));

      for (int i = 0; i < 9; i++) {
         double a = (-Math.PI / 2) + (i - 4) * 0.27;
         c.line(40.0, 82.0, 40.0 + Math.cos(a) * 17.0, 82.0 + Math.sin(a) * 25.0, 1.0, -14258145);
      }

      c.ellipseRing(40.0, 66.0, 13.0, 15.0, 1.0, -14258145);

      for (double[] p : new double[][]{{19.0, 12.0}, {61.0, 12.0}, {19.0, 100.0}, {61.0, 100.0}}) {
         c.smoothText("$", p[0], p[1], 16.0, -14919142, 0.0);
      }

      c.smoothText("100", 40.0, 9.0, 7.0, -14919142, 0.0);
      c.smoothText("100", 40.0, 112.0, 7.0, -14919142, 0.0);
      finish(c, 13, 0.15);
   }

   static void jesusKing(ArtCapes.Canvas c) {
      c.vGradient(-16645630, -15987700);
      c.shade((x, y, cur) -> {
         double a = Math.atan2(y - 94.0, x - 40.0);
         double ray = Math.pow(Math.max(0.0, Math.sin(a * 9.0)), 8.0);
         return mix(cur, -1, ray * Math.max(0.0, 1.0 - Math.hypot(x - 40.0, y - 94.0) / 60.0) * 0.12);
      });
      c.smoothText("JESUS", 40.0, 10.0, 17.0, -1, 0.5);
      c.smoothText("IS", 40.0, 31.0, 17.0, -1, 0.5);
      c.smoothText("KING", 40.0, 52.0, 17.0, -1, 0.5);
      c.glow(40.0, 94.0, 26.0, -1, 0.3);
      c.draw2d(g -> {
         Area cross = new Area(new java.awt.geom.RoundRectangle2D.Double(37.3, 75.0, 5.4, 44.0, 1.5, 1.5));
         cross.add(new Area(new java.awt.geom.RoundRectangle2D.Double(28.0, 85.0, 24.0, 5.4, 1.5, 1.5)));

         for (int i = 5; i >= 1; i--) {
            g.setColor(new Color(255, 255, 255, 18 * i / 2));
            g.setStroke(new BasicStroke(i * 1.4F, 1, 1));
            g.draw(cross);
         }

         g.setPaint(new GradientPaint(28.0F, 75.0F, new Color(-1), 52.0F, 119.0F, new Color(-4209972)));
         g.fill(cross);
      });
      finish(c, 14, 0.2);
   }

   static void wingedCross(ArtCapes.Canvas c) {
      c.vGradient(-16119286, -13882324);
      c.glow(40.0, 54.0, 34.0, -1, 0.12);
      ArtCapes.Canvas wing = new ArtCapes.Canvas((int)Math.round(36.0 * c.k), (int)Math.round(48.0 * c.k));
      ArtWings.spreadFeathers(wing, -986892, -8750460, -1);
      c.paste(wing, 42.0, 22.0, false);
      c.paste(wing, 2.0, 22.0, true);
      c.rect(37.5, 20.0, 42.5, 96.0, -723724);
      c.rect(29.0, 33.0, 51.0, 38.0, -723724);
      c.rect(41.5, 20.0, 42.5, 96.0, -4671304);

      for (double[] e : new double[][]{{40.0, 20.0}, {29.0, 35.5}, {51.0, 35.5}, {40.0, 96.0}}) {
         c.circle(e[0], e[1], 2.6, -1);
      }

      c.ring(40.0, 104.0, 5.0, 0.8, -2434342);
      c.ring(40.0, 104.0, 2.5, 0.5, -2434342);
      finish(c, 15, 0.22);
   }

   static void balloon(ArtCapes.Canvas c) {
      c.rect(0.0, 0.0, 80.0, 128.0, -263176);
      c.shade((xx, yx, cur) -> mix(cur, -1513762, fbm(xx / 2.0, yx / 2.0, 3) * 0.25));
      c.frame(1.0, -14535846);

      for (double[] cl : new double[][]{{14.0, 16.0}, {64.0, 100.0}}) {
         c.ring(cl[0], cl[1], 3.0, 0.5, -7693640);
         c.ring(cl[0] + 4.0, cl[1] - 1.0, 4.0, 0.5, -7693640);
         c.ring(cl[0] + 8.0, cl[1], 3.0, 0.5, -7693640);
      }

      double sx = 36.0;
      double sy = 74.0;
      double px = 56.0;
      double py = 42.0;

      for (int i = 1; i <= 20; i++) {
         double t = i / 20.0;
         double x = 56.0 + (sx - 56.0) * t + Math.sin(t * Math.PI * 2.0) * 2.0;
         double y = 42.0 + (sy - 42.0) * t;
         c.line(px, py, x, y, 0.5, -13421773);
         px = x;
         py = y;
      }

      c.fill((xx, yx) -> Math.pow((xx - 56.0) / 10.5, 2.0) + Math.pow((yx - 30.0) / 12.0, 2.0) < 1.0, (xx, yx, cur) -> {
         double d = Math.hypot((xx - 52.0) / 10.0, (yx - 25.0) / 12.0);
         return mix(-42406, -5236712, Math.min(1.0, d));
      });
      c.ellipse(51.5, 24.0, 2.4, 3.6, 0.4, -14136);
      c.line(56.0, 42.0, 54.5, 44.0, 1.2, -5236712);
      c.ring(26.0, 52.0, 9.0, 1.1, -14540254);
      c.circle(23.0, 51.0, 1.0, -14540254);
      c.circle(29.0, 51.0, 1.0, -14540254);
      c.circle(21.0, 54.0, 1.2, 1442810506);
      c.circle(31.0, 54.0, 1.2, 1442810506);
      c.arc(26.0, 54.0, 4.0, 0.3, 2.8415926535897933, 0.9, -14540254);
      int[] cap = new int[]{-1754827, -14776091, -141259, -12345273};
      c.fill((xx, yx) -> Math.hypot(xx - 26.0, yx - 47.0) <= 9.0 && yx <= 47.0 && yx >= 40.0, (xx, yx, cur) -> {
         int col = cap[Math.min(3, Math.max(0, (int)((xx - 17.0) * 4.0 / 19.0)))];
         return yx > 45.6 ? mix(col, -16777216, 0.25) : col;
      });
      c.line(26.0, 40.0, 26.0, 36.0, 0.8, -14540254);
      c.ellipse(26.0, 35.6, 6.0, 0.9, 0.0, -141259);
      c.ring(26.0, 76.0, 13.0, 1.1, -14540254);
      c.line(37.0, 70.0, 37.0, 74.0, 1.1, -14540254);
      c.line(14.0, 72.0, 8.0, 66.0, 1.1, -14540254);
      c.line(21.0, 88.0, 18.0, 110.0, 1.1, -14540254);
      c.line(31.0, 88.0, 34.0, 110.0, 1.1, -14540254);
      c.line(18.0, 110.0, 13.0, 111.0, 1.1, -14540254);
      c.line(34.0, 110.0, 39.0, 111.0, 1.1, -14540254);
      finish(c, 16, 0.06);
   }

   static void neon02(ArtCapes.Canvas c) {
      c.vGradient(-8696592, -1028966);
      c.shade((x, y, cur) -> mix(cur, -1, Math.pow(Math.max(0.0, Math.sin((x + y * 0.6) * 0.12)), 18.0) * 0.25));
      c.cloudsLit(101, 12.0, 0.55, -1, -1, 0.14, 0.0, 128.0);
      c.frame(2.0, -1996488705);

      for (int d = 8; d >= 1; d--) {
         c.smoothText("A", 40.0 + d * 0.35, 26.0 + d * 0.35, 46.0, mix(-12969366, -8766800, d / 8.0), 0.0);
      }

      c.smoothText("A", 40.0, 26.0, 46.0, -1, 0.6);
      c.smoothText("MAX", 40.0, 84.0, 20.0, -1, 0.55);
      c.twinkles(10, 102, -1);
      finish(c, 17, 0.15);
   }

   static void rune(ArtCapes.Canvas c) {
      c.shade((x, y, cur) -> {
         double sw = fbm(x / 13.0 + Math.sin(y / 17.0) * 0.8, y / 13.0 + Math.cos(x / 19.0) * 0.8, 123);
         double sw2 = fbm(x / 5.0, y / 5.0, 124);
         int col = mix(-16109520, -13726584, sw);
         col = mix(col, -10495796, Math.max(0.0, sw2 - 0.62) * 1.6);
         double edge = Math.min(Math.min(x, 80.0 - x), Math.min(y, 128.0 - y)) / 10.0;
         return mix(-16508904, col, Math.min(1.0, edge));
      });
      double[][][] runes = new double[][][]{
         {{2.0, 0.0, 2.0, 10.0}, {8.0, 0.0, 8.0, 10.0}, {2.0, 5.0, 8.0, 5.0}, {2.0, 0.0, 8.0, 10.0}},
         {{5.0, 0.0, 5.0, 10.0}, {5.0, 3.0, 9.0, 0.0}, {5.0, 6.0, 1.0, 3.0}},
         {{1.0, 0.0, 9.0, 10.0}, {9.0, 0.0, 1.0, 10.0}, {5.0, 0.0, 5.0, 10.0}},
         {{5.0, 0.0, 5.0, 10.0}, {1.0, 4.0, 5.0, 0.0}, {9.0, 4.0, 5.0, 0.0}, {2.0, 8.0, 8.0, 8.0}},
         {{1.0, 1.0, 9.0, 1.0}, {5.0, 1.0, 5.0, 9.0}, {1.0, 9.0, 9.0, 9.0}, {2.0, 5.0, 8.0, 5.0}},
         {{2.0, 0.0, 2.0, 10.0}, {2.0, 0.0, 8.0, 4.0}, {8.0, 4.0, 2.0, 7.0}, {2.0, 7.0, 8.0, 10.0}}
      };
      double[] ys = new double[]{10.0, 27.0, 44.0, 61.0, 78.0, 95.0};

      for (int i = 0; i < runes.length; i++) {
         c.glow(40.0, ys[i] + 5.0, 14.0, -6291472, 0.25);
      }

      c.draw2d(g -> {
         for (int ix = 0; ix < runes.length; ix++) {
            for (int pass = 0; pass < 3; pass++) {
               float width = pass == 0 ? 3.2F : (pass == 1 ? 1.8F : 0.9F);
               g.setColor(pass == 0 ? new Color(1084227568, true) : (pass == 1 ? new Color(-1868562448, true) : new Color(-1507333)));
               g.setStroke(new BasicStroke(width, 1, 1));

               for (double[] l : runes[ix]) {
                  g.draw(new java.awt.geom.Line2D.Double(35.0 + l[0], ys[ix] + l[1], 35.0 + l[2], ys[ix] + l[3]));
               }
            }
         }
      });
      c.stars(80, 125, -6291472);
      finish(c, 18, 0.2);
   }

   static void galaxy(ArtCapes.Canvas c) {
      c.vGradient(-16514022, -15594960);
      c.shade((x, y, cur) -> {
         double dx = x - 40.0;
         double dy = (y - 58.0) * 1.4;
         double r = Math.hypot(dx, dy);
         double a = Math.atan2(dy, dx);
         double arm = Math.pow(Math.max(0.0, Math.cos(a * 2.0 - r * 0.18)), 3.0) * Math.exp(-r / 26.0);
         double core = Math.exp(-r / 5.0);
         int col = mix(cur, -7709441, arm * 0.9);
         col = mix(col, -34096, arm * 0.4 * fbm(x / 4.0, y / 4.0, 5));
         return mix(col, -2840, Math.min(1.0, core * 1.2));
      });
      c.shade((x, y, cur) -> mix(cur, -13997313, Math.max(0.0, fbm(x / 14.0, y / 14.0, 6) - 0.6) * 0.8));
      c.stars(420, 41, -1513217);
      c.twinkles(18, 42, -1);
      finish(c, 19, 0.2);
   }

   static void flame(ArtCapes.Canvas c) {
      c.vGradient(-14023678, -7726586);
      c.shade(
         (x, y, cur) -> {
            double t = 1.0 - y / 128.0;
            double n = fbm(x / 7.0, y / 11.0 - 3.0, 33);
            double flameHeight = 0.35 + 0.45 * n + 0.12 * Math.sin(x * 0.4);
            if (t > flameHeight) {
               return cur;
            } else {
               double heat = 1.0 - t / flameHeight;
               return heat > 0.8
                  ? mix(-15814, -2880, (heat - 0.8) * 5.0)
                  : (heat > 0.45 ? mix(-42476, -15814, (heat - 0.45) / 0.35) : mix(-7726586, -42476, heat / 0.45));
            }
         }
      );
      Random r = new Random(44L);

      for (int i = 0; i < 50; i++) {
         c.circle(r.nextDouble() * 80.0, r.nextDouble() * 70.0, 0.3 + r.nextDouble() * 0.4, r.nextBoolean() ? -15814 : -34258);
      }

      finish(c, 20, 0.2);
   }

   static void ocean(ArtCapes.Canvas c) {
      c.vGradient(-10497793, -16375202);
      c.shade((xx, yx, cur) -> {
         double wave = Math.sin(xx * 0.35 + yx * 0.12) + Math.sin(xx * 0.17 - yx * 0.25) * 0.6;
         double caustic = Math.pow(Math.max(0.0, Math.sin(wave * 3.0 + fbm(xx / 6.0, yx / 6.0, 3) * 4.0)), 10.0);
         return mix(cur, -1, caustic * 0.25 * (1.0 - yx / 140.0));
      });

      for (int k = 0; k < 9; k++) {
         double baseY = 8 + k * 13;
         double py = 0.0;

         for (double x = 0.0; x <= 80.0; x += 0.5) {
            double y = baseY + Math.sin(x * 0.3 + k * 1.7) * 2.0 + Math.sin(x * 0.11 + k) * 1.5;
            if (x > 0.0) {
               c.line(x - 0.5, py, x, y, 1.6, 1442840575);
               c.line(x - 0.5, py, x, y, 0.5, -855638017);
            }

            py = y;
         }
      }

      Random r = new Random(9L);

      for (int i = 0; i < 30; i++) {
         double x = r.nextDouble() * 80.0;
         double y = 40.0 + r.nextDouble() * 88.0;
         double rr = 0.5 + r.nextDouble() * 1.2;
         c.ring(x, y, rr, 0.3, -1427571969);
         c.circle(x - rr * 0.35, y - rr * 0.35, rr * 0.25, -855638017);
      }

      finish(c, 21, 0.2);
   }

   static void astra(ArtCapes.Canvas c) {
      c.vGradient(-7643914, -1292135);
      c.shade((x, y, cur) -> mix(cur, -1, Math.pow(Math.max(0.0, Math.sin((x - y * 0.5) * 0.1)), 20.0) * 0.2));
      c.frame(2.0, -1436931426);
      c.frame(3.0, 1728053247);

      for (int d = 5; d >= 1; d--) {
         c.smoothText("A", 40.0 + d * 0.3, 42.0 + d * 0.3, 38.0, -10868066, 0.0);
      }

      c.smoothText("A", 40.0, 42.0, 38.0, -1, 0.35);
      finish(c, 22, 0.15);
   }

   static void moon(ArtCapes.Canvas c, double cx, double cy, double r, int light, int mid, int dark, int seed) {
      c.fill((xx, yx) -> Math.hypot(xx - cx, yx - cy) <= r, (xx, yx, cur) -> {
         double nx = (xx - cx) / r;
         double ny = (yx - cy) / r;
         double dx = Math.hypot(nx, ny);
         double maria = fbm(xx / (r * 0.35), yx / (r * 0.35), seed);
         int col = mix(light, mid, Math.max(0.0, maria - 0.45) * 2.2);
         col = mix(col, dark, Math.pow(dx, 4.0) * 0.55);
         return mix(col, -1, Math.max(0.0, -nx * 0.3 - ny * 0.3) * 0.25);
      });
      Random rnd = new Random(seed);

      for (int i = 0; i < 12; i++) {
         double a = rnd.nextDouble() * Math.PI * 2.0;
         double d = Math.sqrt(rnd.nextDouble()) * r * 0.8;
         double cr = r * (0.06 + rnd.nextDouble() * 0.12);
         double x = cx + Math.cos(a) * d;
         double y = cy + Math.sin(a) * d;
         c.circle(x, y, cr, mix(mid, dark, 0.4));
         c.circle(x - cr * 0.25, y - cr * 0.25, cr * 0.7, mix(light, mid, 0.5));
      }
   }

   static void blossom(ArtCapes.Canvas c, double x, double y, double r, int color, Random rnd) {
      double rot = rnd.nextDouble() * Math.PI;

      for (int i = 0; i < 5; i++) {
         double a = rot + i * Math.PI * 2.0 / 5.0;
         c.circle(x + Math.cos(a) * r * 0.6, y + Math.sin(a) * r * 0.6, r * 0.55, color);
      }

      c.circle(x, y, r * 0.3, -3408);
   }

   static void leaf(ArtCapes.Canvas c, double x, double y, double rx, double ry, double rot, int dark, int light) {
      c.ellipse(x, y, rx, ry, rot, dark);
      c.ellipse(x - 0.4, y - 0.4, rx * 0.85, ry * 0.7, rot, light);
      c.line(x - Math.cos(rot) * rx * 0.9, y - Math.sin(rot) * rx * 0.9, x + Math.cos(rot) * rx * 0.9, y + Math.sin(rot) * rx * 0.9, 0.4, dark);
   }

   static void gem(ArtCapes.Canvas c, double x, double y, double r, int color) {
      c.circle(x, y, r + 0.6, mix(color, -16777216, 0.6));
      c.circle(x, y, r, color);
      c.circle(x - r * 0.3, y - r * 0.3, r * 0.45, mix(color, -1, 0.55));
      c.circle(x - r * 0.4, y - r * 0.45, r * 0.15, -1);
   }

   static void velvet(ArtCapes.Canvas c) {
      c.shade((x, y, cur) -> mix(cur, -16777216, (fbm(x * 1.6, y * 0.4, 70) - 0.5) * 0.35));
   }

   static void finish(ArtCapes.Canvas c, int seed, double vignette) {
      for (int py = 0; py < c.h; py++) {
         for (int px = 0; px < c.w; px++) {
            int cur = c.px[py * c.w + px];
            if (cur != 0) {
               double x = px / c.k;
               double y = py / c.k;
               double weave = ((px + py) % 4 < 2 ? 1.025 : 0.975) * (0.97 + hash(px, py, seed) * 0.06);
               double light = 1.05 - (x / 80.0 + y / 128.0) * 0.05;
               double vig = 1.0 - vignette * Math.pow(Math.max(Math.abs(x - 40.0) / 40.0, Math.abs(y - 64.0) / 64.0), 3.0);
               c.px[py * c.w + px] = scale(cur, weave * light * vig);
            }
         }
      }
   }

   static int mix(int a, int b, double t) {
      t = Math.max(0.0, Math.min(1.0, t));
      int r = (int)Math.round((a >> 16 & 0xFF) * (1.0 - t) + (b >> 16 & 0xFF) * t);
      int g = (int)Math.round((a >> 8 & 0xFF) * (1.0 - t) + (b >> 8 & 0xFF) * t);
      int bl = (int)Math.round((a & 0xFF) * (1.0 - t) + (b & 0xFF) * t);
      return 0xFF000000 | r << 16 | g << 8 | bl;
   }

   static int scale(int argb, double f) {
      int r = (int)Math.max(0L, Math.min(255L, Math.round((argb >> 16 & 0xFF) * f)));
      int g = (int)Math.max(0L, Math.min(255L, Math.round((argb >> 8 & 0xFF) * f)));
      int b = (int)Math.max(0L, Math.min(255L, Math.round((argb & 0xFF) * f)));
      return argb & 0xFF000000 | r << 16 | g << 8 | b;
   }

   static double hash(int x, int y, int seed) {
      int h = x * 374761393 + y * 668265263 + seed * 1442695041;
      h = (h ^ h >>> 13) * 1274126177;
      h ^= h >>> 16;
      return (h & 16777215) / 1.6777216E7;
   }

   private static double vnoise(double x, double y, int seed) {
      int xi = (int)Math.floor(x);
      int yi = (int)Math.floor(y);
      double fx = x - xi;
      double fy = y - yi;
      fx = fx * fx * (3.0 - 2.0 * fx);
      fy = fy * fy * (3.0 - 2.0 * fy);
      double a = hash(xi, yi, seed);
      double b = hash(xi + 1, yi, seed);
      double c = hash(xi, yi + 1, seed);
      double d = hash(xi + 1, yi + 1, seed);
      return a + (b - a) * fx + (c - a) * fy + (a - b - c + d) * fx * fy;
   }

   static double fbm(double x, double y, int seed) {
      double v = 0.0;
      double amp = 0.5;
      double f = 1.0;

      for (int i = 0; i < 5; i++) {
         v += vnoise(x * f, y * f, seed + i * 17) * amp;
         f *= 2.0;
         amp *= 0.5;
      }

      return v / 0.96875;
   }

   private ArtCapes() {
   }

   interface Art {
      void paint(ArtCapes.Canvas var1);
   }

   static final class Canvas {
      final int w;
      final int h;
      final int[] px;
      double k = 1.0;

      Canvas(int w, int h) {
         this.w = w;
         this.h = h;
         this.px = new int[w * h];
      }

      static ArtCapes.Canvas design(int w, int h) {
         ArtCapes.Canvas c = new ArtCapes.Canvas(w, h);
         c.k = w / 80.0;
         return c;
      }

      void set(int x, int y, int argb) {
         if (x >= 0 && y >= 0 && x < this.w && y < this.h) {
            int a = argb >>> 24;
            if (a >= 255) {
               this.px[y * this.w + x] = argb;
            } else if (a > 0) {
               this.px[y * this.w + x] = ArtCapes.mix(this.px[y * this.w + x], argb | 0xFF000000, a / 255.0);
            }
         }
      }

      void blendPx(int x, int y, int rgb, double alpha) {
         if (x >= 0 && y >= 0 && x < this.w && y < this.h && !(alpha <= 0.0)) {
            this.px[y * this.w + x] = ArtCapes.mix(this.px[y * this.w + x], rgb | 0xFF000000, Math.min(1.0, alpha));
         }
      }

      void vGradient(int top, int bottom) {
         for (int y = 0; y < this.h; y++) {
            int c = ArtCapes.mix(top, bottom, (double)y / (this.h - 1));

            for (int x = 0; x < this.w; x++) {
               this.px[y * this.w + x] = c;
            }
         }
      }

      void shade(ArtCapes.Shader s) {
         for (int y = 0; y < this.h; y++) {
            for (int x = 0; x < this.w; x++) {
               this.px[y * this.w + x] = s.apply((x + 0.5) / this.k, (y + 0.5) / this.k, this.px[y * this.w + x]);
            }
         }
      }

      void fill(BiPredicate<Double, Double> inside, ArtCapes.Shader s) {
         for (int y = 0; y < this.h; y++) {
            for (int x = 0; x < this.w; x++) {
               int hits = 0;

               for (int sy = 0; sy < 2; sy++) {
                  for (int sx = 0; sx < 2; sx++) {
                     if (inside.test((x + 0.25 + sx * 0.5) / this.k, (y + 0.25 + sy * 0.5) / this.k)) {
                        hits++;
                     }
                  }
               }

               if (hits != 0) {
                  int col = s.apply((x + 0.5) / this.k, (y + 0.5) / this.k, this.px[y * this.w + x]);
                  this.px[y * this.w + x] = hits == 4 ? col : ArtCapes.mix(this.px[y * this.w + x], col, hits / 4.0);
               }
            }
         }
      }

      void rect(double x0, double y0, double x1, double y1, int argb) {
         for (int y = (int)Math.round(y0 * this.k); y < Math.round(y1 * this.k); y++) {
            for (int x = (int)Math.round(x0 * this.k); x < Math.round(x1 * this.k); x++) {
               this.set(x, y, argb);
            }
         }
      }

      void frame(double inset, int argb) {
         double t = 1.0;
         this.rect(inset, inset, 80.0 - inset, inset + t, argb);
         this.rect(inset, this.h / this.k - inset - t, 80.0 - inset, this.h / this.k - inset, argb);
         this.rect(inset, inset + t, inset + t, this.h / this.k - inset - t, argb);
         this.rect(80.0 - inset - t, inset + t, 80.0 - inset, this.h / this.k - inset - t, argb);
      }

      void circle(double cx, double cy, double r, int argb) {
         double alpha = (argb >>> 24) / 255.0;
         double R = r * this.k;
         double CX = cx * this.k;
         double CY = cy * this.k;

         for (int y = (int)(CY - R - 1.0); y <= CY + R + 1.0; y++) {
            for (int x = (int)(CX - R - 1.0); x <= CX + R + 1.0; x++) {
               double d = Math.hypot(x + 0.5 - CX, y + 0.5 - CY);
               this.blendPx(x, y, argb, Math.max(0.0, Math.min(1.0, R - d + 0.5)) * alpha);
            }
         }
      }

      void ring(double cx, double cy, double r, double thick, int argb) {
         double alpha = (argb >>> 24) / 255.0;
         double R = r * this.k;
         double T = thick * this.k;
         double CX = cx * this.k;
         double CY = cy * this.k;

         for (int y = (int)(CY - R - T - 1.0); y <= CY + R + T + 1.0; y++) {
            for (int x = (int)(CX - R - T - 1.0); x <= CX + R + T + 1.0; x++) {
               double d = Math.abs(Math.hypot(x + 0.5 - CX, y + 0.5 - CY) - R);
               this.blendPx(x, y, argb, Math.max(0.0, Math.min(1.0, T / 2.0 - d + 0.5)) * alpha);
            }
         }
      }

      void arc(double cx, double cy, double r, double from, double to, double thick, int argb) {
         double px0 = cx + Math.cos(from) * r;
         double py0 = cy + Math.sin(from) * r;

         for (double a = from + 0.08; a <= to; a += 0.08) {
            double nx = cx + Math.cos(a) * r;
            double ny = cy + Math.sin(a) * r;
            this.line(px0, py0, nx, ny, thick, argb);
            px0 = nx;
            py0 = ny;
         }
      }

      void ellipse(double cx, double cy, double rx, double ry, double rot, int argb) {
         double alpha = (argb >>> 24) / 255.0;
         double cos = Math.cos(rot);
         double sin = Math.sin(rot);
         double CX = cx * this.k;
         double CY = cy * this.k;
         double RX = rx * this.k;
         double RY = ry * this.k;
         double m = Math.max(RX, RY) + 1.0;

         for (int y = (int)(CY - m); y <= CY + m; y++) {
            for (int x = (int)(CX - m); x <= CX + m; x++) {
               double dx = x + 0.5 - CX;
               double dy = y + 0.5 - CY;
               double u = (dx * cos + dy * sin) / RX;
               double v = (-dx * sin + dy * cos) / RY;
               double d = Math.sqrt(u * u + v * v);
               this.blendPx(x, y, argb, Math.max(0.0, Math.min(1.0, (1.0 - d) * Math.min(RX, RY) + 0.5)) * alpha);
            }
         }
      }

      void ellipseRing(double cx, double cy, double rx, double ry, double thick, int argb) {
         int steps = (int)(Math.max(rx, ry) * this.k * 8.0);

         for (int i = 0; i < steps; i++) {
            double a = i * Math.PI * 2.0 / steps;
            this.circle(cx + Math.cos(a) * rx, cy + Math.sin(a) * ry, thick / 2.0, argb);
         }
      }

      void line(double x0, double y0, double x1, double y1, double thick, int argb) {
         double alpha = (argb >>> 24) / 255.0;
         double r = Math.max(0.35, thick * this.k / 2.0);
         double X0 = x0 * this.k;
         double Y0 = y0 * this.k;
         double X1 = x1 * this.k;
         double Y1 = y1 * this.k;
         int minX = (int)(Math.min(X0, X1) - r - 1.0);
         int maxX = (int)(Math.max(X0, X1) + r + 1.0);
         int minY = (int)(Math.min(Y0, Y1) - r - 1.0);
         int maxY = (int)(Math.max(Y0, Y1) + r + 1.0);
         double dx = X1 - X0;
         double dy = Y1 - Y0;
         double len2 = Math.max(1.0E-6, dx * dx + dy * dy);

         for (int y = minY; y <= maxY; y++) {
            for (int x = minX; x <= maxX; x++) {
               double t = Math.max(0.0, Math.min(1.0, ((x + 0.5 - X0) * dx + (y + 0.5 - Y0) * dy) / len2));
               double d = Math.hypot(x + 0.5 - (X0 + dx * t), y + 0.5 - (Y0 + dy * t));
               this.blendPx(x, y, argb, Math.max(0.0, Math.min(1.0, r - d + 0.5)) * alpha);
            }
         }
      }

      void wobblyLine(double x0, double y0, double x1, double y1, double thick, int argb, Random r) {
         double px0 = x0;
         double py0 = y0;

         for (int i = 1; i <= 10; i++) {
            double t = i / 10.0;
            double nx = x0 + (x1 - x0) * t + (i == 10 ? 0.0 : (r.nextDouble() - 0.5) * 2.5);
            double ny = y0 + (y1 - y0) * t;
            this.line(px0, py0, nx, ny, thick, argb);
            px0 = nx;
            py0 = ny;
         }
      }

      void glow(double cx, double cy, double r, int rgb, double strength) {
         double CX = cx * this.k;
         double CY = cy * this.k;
         double R = r * this.k;

         for (int y = (int)(CY - R); y <= CY + R; y++) {
            for (int x = (int)(CX - R); x <= CX + R; x++) {
               double d = Math.hypot(x + 0.5 - CX, y + 0.5 - CY) / R;
               if (d < 1.0) {
                  this.blendPx(x, y, rgb, Math.pow(1.0 - d, 2.0) * strength);
               }
            }
         }
      }

      void crescent(double cx, double cy, double r, double dx, double dy, int argb) {
         double CX = cx * this.k;
         double CY = cy * this.k;
         double R = r * this.k;
         double DX = dx * this.k;
         double DY = dy * this.k;

         for (int y = (int)(CY - R - 1.0); y <= CY + R + 1.0; y++) {
            for (int x = (int)(CX - R - 1.0); x <= CX + R + 1.0; x++) {
               double a = Math.max(0.0, Math.min(1.0, R - Math.hypot(x + 0.5 - CX, y + 0.5 - CY) + 0.5));
               double b = Math.max(0.0, Math.min(1.0, R - Math.hypot(x + 0.5 - CX - DX, y + 0.5 - CY - DY) + 0.5));
               this.blendPx(x, y, argb, a * (1.0 - b));
            }
         }
      }

      void stars(int count, int seed, int rgb) {
         Random r = new Random(seed);

         for (int i = 0; i < count; i++) {
            this.blendPx(r.nextInt(this.w), r.nextInt(this.h), rgb, 0.25 + r.nextDouble() * 0.75);
         }
      }

      void twinkles(int count, int seed, int rgb) {
         this.twinkles(count, seed, rgb, 0.0, 128.0);
      }

      void twinkles(int count, int seed, int rgb, double yFrom, double yTo) {
         Random r = new Random(seed);

         for (int i = 0; i < count; i++) {
            double x = r.nextDouble() * 80.0;
            double y = yFrom + r.nextDouble() * (yTo - yFrom);
            double s = 0.8 + r.nextDouble() * 1.8;
            this.glow(x, y, s * 1.6, rgb, 0.35);
            this.sparkle(x, y, s, rgb);
         }
      }

      void sparkle(double x, double y, double size, int rgb) {
         int X = (int)Math.round(x * this.k);
         int Y = (int)Math.round(y * this.k);
         int S = (int)Math.max(1L, Math.round(size * this.k));

         for (int i = -S; i <= S; i++) {
            double a = 1.0 - (double)Math.abs(i) / (S + 1);
            this.blendPx(X + i, Y, rgb, a);
            this.blendPx(X, Y + i, rgb, a);
         }
      }

      void shootingStar(double x0, double y0, double x1, double y1, int rgb) {
         for (int i = 0; i < 20; i++) {
            double t = i / 20.0;
            this.line(
               x0 + (x1 - x0) * t,
               y0 + (y1 - y0) * t,
               x0 + (x1 - x0) * (t + 0.05),
               y0 + (y1 - y0) * (t + 0.05),
               0.2 + t * 0.6,
               (int)(t * 200.0) << 24 | rgb & 16777215
            );
         }

         this.glow(x1, y1, 2.5, rgb, 0.6);
      }

      void cloudsLit(int seed, double scale, double threshold, int rgb, int lit, double alpha, double yFrom, double yTo) {
         int y0 = (int)Math.max(0.0, yFrom * this.k);
         int y1 = (int)Math.min((double)this.h, yTo * this.k);

         for (int y = y0; y < y1; y++) {
            double edge = Math.min(1.0, Math.min(y - yFrom * this.k, yTo * this.k - y) / (8.0 * this.k));

            for (int x = 0; x < this.w; x++) {
               double X = x / this.k;
               double Y = y / this.k;
               double v = ArtCapes.fbm(X / scale, Y / scale * 1.7, seed);
               if (!(v <= threshold)) {
                  double above = ArtCapes.fbm(X / scale, (Y - 1.2) / scale * 1.7, seed);
                  double a = Math.min(1.0, (v - threshold) * 5.0) * alpha * Math.max(0.2, edge);
                  int col = above <= threshold + 0.02 ? lit : ArtCapes.mix(rgb, lit, Math.max(0.0, 0.06 - (v - above)) * 4.0);
                  this.blendPx(x, y, col, a);
               }
            }
         }
      }

      void mountains(double baseY, int rock, int snow, int seed, double rough, boolean withSnow) {
         for (int x = 0; x < this.w; x++) {
            double X = x / this.k;
            double top = baseY - 26.0 * Math.abs(Math.sin(X * 0.045 + seed)) * rough - ArtCapes.fbm(X / 9.0, seed, seed) * 10.0;
            double slope = baseY - 26.0 * Math.abs(Math.sin((X + 0.5) * 0.045 + seed)) * rough - (baseY - 26.0 * Math.abs(Math.sin(X * 0.045 + seed)) * rough);

            for (int y = (int)Math.max(0.0, top * this.k); y < this.h; y++) {
               double depth = y / this.k - top;
               int col = ArtCapes.mix(rock, ArtCapes.mix(rock, -16777216, 0.5), Math.min(1.0, depth / 60.0));
               if (slope > 0.0) {
                  col = ArtCapes.mix(col, -16777216, 0.15);
               }

               col = ArtCapes.mix(col, -16777216, (ArtCapes.fbm(X / 2.0, y / this.k / 2.0, seed + 5) - 0.5) * 0.3);
               if (withSnow && depth < 4.0 + 3.0 * ArtCapes.fbm(X / 3.0, y / this.k / 3.0, seed + 1)) {
                  col = slope > 0.0 ? ArtCapes.mix(snow, rock, 0.25) : snow;
               }

               this.px[y * this.w + x] = col;
            }
         }
      }

      void pixels(String[] rows, double x0, double y0, double scale, Map<Character, Integer> colors) {
         for (int ry = 0; ry < rows.length; ry++) {
            for (int rx = 0; rx < rows[ry].length(); rx++) {
               Integer col = colors.get(rows[ry].charAt(rx));
               if (col != null) {
                  this.rect(x0 + rx * scale, y0 + ry * scale, x0 + (rx + 1) * scale, y0 + (ry + 1) * scale, col);
               }
            }
         }
      }

      void paste(ArtCapes.Canvas o, double x, double y, boolean mirror) {
         int X = (int)Math.round(x * this.k);
         int Y = (int)Math.round(y * this.k);

         for (int yy = 0; yy < o.h; yy++) {
            for (int xx = 0; xx < o.w; xx++) {
               int c = o.px[yy * o.w + (mirror ? o.w - 1 - xx : xx)];
               if (c != 0) {
                  this.set(X + xx, Y + yy, c | 0xFF000000);
               }
            }
         }
      }

      void draw2d(Consumer<Graphics2D> painter) {
         BufferedImage img = new BufferedImage(this.w, this.h, 2);
         Graphics2D g = img.createGraphics();
         g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
         g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
         g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
         g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
         g.scale(this.k, this.k);
         painter.accept(g);
         g.dispose();
         int[] data = ((DataBufferInt)img.getRaster().getDataBuffer()).getData();

         for (int i = 0; i < data.length; i++) {
            int a = data[i] >>> 24;
            if (a != 0) {
               if (this.px[i] == 0) {
                  this.px[i] = a > 110 ? data[i] | 0xFF000000 : 0;
               } else {
                  this.px[i] = ArtCapes.mix(this.px[i], data[i] | 0xFF000000, a / 255.0);
               }
            }
         }
      }

      void smoothText(String s, double cx, double y, double size, int argb, double glow) {
         this.draw2d(
            g -> {
               Font f = new Font("SansSerif", 1, 1).deriveFont((float)size);
               GlyphVector gv = f.createGlyphVector(g.getFontRenderContext(), s);
               Rectangle2D b = gv.getVisualBounds();
               Shape shape = gv.getOutline((float)(cx - b.getWidth() / 2.0 - b.getX()), (float)(y - b.getY()));
               int rgb = argb & 16777215;

               for (int i = 6; i >= 1 && glow > 0.0; i--) {
                  g.setColor(new Color(rgb | (int)Math.min(255.0, glow * 255.0 / (i * 2.2)) << 24, true));
                  g.setStroke(new BasicStroke((float)(i * size * 0.06), 1, 1));
                  g.draw(shape);
               }

               g.setColor(new Color(ArtCapes.mix(argb, -16777216, 0.75) & 16777215 | -1073741824, true));
               g.fill(AffineTransform.getTranslateInstance(size * 0.05, size * 0.06).createTransformedShape(shape));
               g.setPaint(
                  new GradientPaint(
                     0.0F,
                     (float)y,
                     new Color(ArtCapes.mix(argb, -1, 0.35), true),
                     0.0F,
                     (float)(y + b.getHeight()),
                     new Color(ArtCapes.mix(argb, -16777216, 0.12), true)
                  )
               );
               g.fill(shape);
            }
         );
      }

      int textWidth(String s, int scale) {
         return s.length() * 6 * scale - scale;
      }

      void text(String s, double x, double y, double scale, int argb) {
         for (int i = 0; i < s.length(); i++) {
            String[] g = ArtCapes.FONT.get(s.charAt(i));
            if (g != null) {
               this.pixels(g, x + i * 6 * scale, y, scale, Map.of('#', argb));
            }
         }
      }

      void glowText(String s, double x, double y, double scale, int argb) {
         double width = this.textWidth(s, (int)scale);
         this.glow(x + width / 2.0, y + 3.5 * scale, Math.max(width, 7.0 * scale) * 0.7, argb, 0.18);
         this.text(s, x + scale * 0.35, y + scale * 0.35, scale, ArtCapes.mix(argb, -16777216, 0.75));
         this.text(s, x, y, scale, argb);
      }
   }

   interface Shader {
      int apply(double var1, double var3, int var5);
   }
}
