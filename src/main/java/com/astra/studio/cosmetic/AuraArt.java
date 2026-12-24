package com.astra.studio.cosmetic;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.geom.Area;
import java.awt.geom.Path2D;
import java.awt.geom.Ellipse2D.Double;
import java.awt.image.BufferedImage;
import java.util.Random;
import com.mojang.blaze3d.platform.NativeImage;

final class AuraArt {
   static NativeImage yinYang() {
      int s = 256;
      BufferedImage img = new BufferedImage(s, s, 2);
      Graphics2D g = start(img);
      double c = s / 2.0;
      double r = s * 0.38;
      g.setPaint(
         new RadialGradientPaint(
            (float)c,
            (float)c,
            (float)(s / 2.0),
            new float[]{0.7F, 0.78F, 1.0F},
            new Color[]{new Color(255, 255, 255, 0), new Color(255, 255, 255, 120), new Color(255, 255, 255, 0)}
         )
      );
      g.fill(new Double(0.0, 0.0, s, s));
      g.setColor(new Color(245, 245, 250));
      g.fill(new Double(c - r, c - r, 2.0 * r, 2.0 * r));
      Area dark = new Area(new java.awt.geom.Arc2D.Double(c - r, c - r, 2.0 * r, 2.0 * r, 90.0, 180.0, 2));
      dark.add(new Area(new Double(c - r / 2.0, c - r, r, r)));
      dark.subtract(new Area(new Double(c - r / 2.0, c, r, r)));
      g.setColor(new Color(14, 14, 18));
      g.fill(dark);
      double d = r / 6.5;
      g.setColor(new Color(245, 245, 250));
      g.fill(new Double(c - d, c - r / 2.0 - d, 2.0 * d, 2.0 * d));
      g.setColor(new Color(14, 14, 18));
      g.fill(new Double(c - d, c + r / 2.0 - d, 2.0 * d, 2.0 * d));
      g.setStroke(new BasicStroke(7.0F));
      g.setColor(new Color(14, 14, 18));
      g.draw(new Double(c - r - 3.0, c - r - 3.0, 2.0 * r + 6.0, 2.0 * r + 6.0));
      g.setStroke(new BasicStroke(3.0F));
      g.setColor(new Color(255, 255, 255));
      g.draw(new Double(c - r - 8.0, c - r - 8.0, 2.0 * r + 16.0, 2.0 * r + 16.0));
      g.dispose();
      return toNative(img);
   }

   static NativeImage runes() {
      int s = 256;
      BufferedImage img = new BufferedImage(s, s, 2);
      Graphics2D g = start(img);
      double c = s / 2.0;

      for (int pass = 0; pass < 2; pass++) {
         float w = pass == 0 ? 7.0F : 2.2F;
         g.setColor(new Color(255, 255, 255, pass == 0 ? 60 : 255));
         g.setStroke(new BasicStroke(w, 1, 1));
         circle(g, c, 120.0);
         circle(g, c, 100.0);
         circle(g, c, 46.0);
         circle(g, c, 30.0);

         for (int tri = 0; tri < 2; tri++) {
            Path2D p = new java.awt.geom.Path2D.Double();

            for (int i = 0; i < 3; i++) {
               double a = Math.toRadians(-90 + tri * 60 + i * 120);
               double x = c + Math.cos(a) * 98.0;
               double y = c + Math.sin(a) * 98.0;
               if (i == 0) {
                  p.moveTo(x, y);
               } else {
                  p.lineTo(x, y);
               }
            }

            p.closePath();
            g.draw(p);
         }

         for (int ix = 0; ix < 28; ix++) {
            double a = ix * Math.PI * 2.0 / 28.0;
            double rx = c + Math.cos(a) * 110.0;
            double ry = c + Math.sin(a) * 110.0;
            double tx = -Math.sin(a);
            double ty = Math.cos(a);
            double nx = Math.cos(a);
            double ny = Math.sin(a);
            int h = ix * 2654435 + 977;
            double hw = 3.6;
            double hr = 5.5;
            g.draw(new java.awt.geom.Line2D.Double(rx - nx * hr, ry - ny * hr, rx + nx * hr, ry + ny * hr));
            if ((h & 1) != 0) {
               g.draw(new java.awt.geom.Line2D.Double(rx - nx * hr, ry - ny * hr, rx + tx * hw, ry + ty * hw));
            }

            if ((h & 2) != 0) {
               g.draw(new java.awt.geom.Line2D.Double(rx + nx * hr, ry + ny * hr, rx - tx * hw, ry - ty * hw));
            }

            if ((h & 4) != 0) {
               g.draw(new java.awt.geom.Line2D.Double(rx + tx * hw, ry + ty * hw, rx - tx * hw + nx * 2.0, ry - ty * hw + ny * 2.0));
            }
         }

         for (int ix = 0; ix < 6; ix++) {
            double ax = Math.toRadians(-90 + ix * 60);
            double x = c + Math.cos(ax) * 98.0;
            double y = c + Math.sin(ax) * 98.0;
            g.fill(new Double(x - 4.0, y - 4.0, 8.0, 8.0));
         }
      }

      g.dispose();
      return toNative(img);
   }

   static NativeImage galaxy() {
      int s = 128;
      double[] v = new double[s * s];

      for (int y = 0; y < s; y++) {
         for (int x = 0; x < s; x++) {
            double dx = (x + 0.5) / s * 2.0 - 1.0;
            double dy = (y + 0.5) / s * 2.0 - 1.0;
            double r = Math.hypot(dx, dy);
            double a = Math.atan2(dy, dx);
            if (!(r >= 1.0)) {
               double arm = Math.pow(0.5 + 0.5 * Math.cos(2.0 * (a - 2.6 * Math.log(r + 0.08))), 2.2);
               double dust = 0.65 + 0.7 * ArtCapes.fbm(6.0 + dx * 5.0, 6.0 + dy * 5.0, 77);
               v[y * s + x] = (arm * 0.8 + 0.12) * dust * Math.exp(-r * 1.5) * Math.min(1.0, (1.0 - r) * 3.0)
                  + 0.95 * Math.exp(-r * r * 42.0)
                  + 0.3 * Math.exp(-r * r * 9.0);
            }
         }
      }

      Random rnd = new Random(4242L);

      for (int i = 0; i < 46; i++) {
         double f = 0.15 + 0.75 * rnd.nextDouble();
         double a = 2.6 * Math.log(f + 0.08) + i % 2 * Math.PI + rnd.nextGaussian() * 0.28;
         double size = 1.1 + rnd.nextDouble() * 1.1;
         double cx = (Math.cos(a) * f + 1.0) * s / 2.0;
         double cy = (Math.sin(a) * f + 1.0) * s / 2.0;
         double power = 0.5 + 0.5 * rnd.nextDouble();

         for (int y = (int)cy - 6; y <= cy + 6.0; y++) {
            for (int xx = (int)cx - 6; xx <= cx + 6.0; xx++) {
               if (xx >= 0 && y >= 0 && xx < s && y < s) {
                  v[y * s + xx] = v[y * s + xx] + power * Math.exp(-((xx + 0.5 - cx) * (xx + 0.5 - cx) + (y + 0.5 - cy) * (y + 0.5 - cy)) / (size * size));
               }
            }
         }
      }

      NativeImage img = new NativeImage(s, s, false);

      for (int i = 0; i < v.length; i++) {
         int c = (int)Math.round(255.0 * Math.min(1.0, v[i]));
         img.setPixel(i % s, i / s, c << 24 | c << 16 | c << 8 | c);
      }

      return img;
   }

   static NativeImage petal() {
      int s = 32;
      BufferedImage img = new BufferedImage(s, s, 2);
      Graphics2D g = start(img);
      Path2D p = new java.awt.geom.Path2D.Double();
      p.moveTo(16.0, 30.0);
      p.curveTo(2.0, 22.0, 3.0, 6.0, 11.0, 3.0);
      p.lineTo(16.0, 7.0);
      p.lineTo(21.0, 3.0);
      p.curveTo(29.0, 6.0, 30.0, 22.0, 16.0, 30.0);
      p.closePath();
      g.setColor(new Color(255, 255, 255, 215));
      g.fill(p);
      g.setColor(new Color(255, 255, 255, 255));
      g.fill(new Double(12.0, 14.0, 8.0, 12.0));
      g.dispose();
      return toNative(img);
   }

   static NativeImage snowflake() {
      int s = 64;
      BufferedImage img = new BufferedImage(s, s, 2);
      Graphics2D g = start(img);
      double c = s / 2.0;

      for (int pass = 0; pass < 2; pass++) {
         g.setColor(new Color(255, 255, 255, pass == 0 ? 70 : 255));
         g.setStroke(new BasicStroke(pass == 0 ? 6.5F : 2.6F, 1, 1));

         for (int arm = 0; arm < 6; arm++) {
            double a = Math.toRadians(-90 + arm * 60);
            double dx = Math.cos(a);
            double dy = Math.sin(a);
            g.draw(new java.awt.geom.Line2D.Double(c, c, c + dx * 26.0, c + dy * 26.0));
            double[][] twigs = new double[][]{{0.42, 9.0}, {0.7, 6.5}};

            for (double[] tw : twigs) {
               double bx = c + dx * 26.0 * tw[0];
               double by = c + dy * 26.0 * tw[0];

               for (int side = -1; side <= 1; side += 2) {
                  double ta = a + side * Math.toRadians(45.0);
                  g.draw(new java.awt.geom.Line2D.Double(bx, by, bx + Math.cos(ta) * tw[1], by + Math.sin(ta) * tw[1]));
               }
            }
         }

         Path2D hex = new java.awt.geom.Path2D.Double();

         for (int i = 0; i < 6; i++) {
            double a = Math.toRadians(i * 60);
            double x = c + Math.cos(a) * 4.5;
            double y = c + Math.sin(a) * 4.5;
            if (i == 0) {
               hex.moveTo(x, y);
            } else {
               hex.lineTo(x, y);
            }
         }

         hex.closePath();
         g.fill(hex);
      }

      g.dispose();
      return toNative(img);
   }

   static NativeImage flame() {
      int s = 64;
      NativeImage img = new NativeImage(s, s, false);

      for (int y = 0; y < s; y++) {
         for (int x = 0; x < s; x++) {
            double h = 1.0 - (y + 0.5) / s;
            double dx = (x + 0.5) / s * 2.0 - 1.0 + 0.16 * Math.sin(h * 5.5);
            double w = 1.35 * Math.sqrt(h) * Math.pow(1.0 - h, 0.85);
            double d = w < 0.02 ? 2.0 : Math.abs(dx) / w;
            double v = d >= 1.0 ? 0.0 : Math.pow(1.0 - d, 0.8) * Math.min(1.0, h * 7.0) * (1.0 - 0.4 * h);
            int c = (int)Math.round(255.0 * Math.min(1.0, v));
            img.setPixel(x, y, c << 24 | c << 16 | c << 8 | c);
         }
      }

      return img;
   }

   static NativeImage drop() {
      int s = 64;
      BufferedImage img = new BufferedImage(s, s, 2);
      Graphics2D g = start(img);
      Path2D p = new java.awt.geom.Path2D.Double();
      p.moveTo(32.0, 3.0);
      p.curveTo(36.0, 18.0, 52.0, 28.0, 52.0, 42.0);
      p.curveTo(52.0, 54.0, 43.0, 61.0, 32.0, 61.0);
      p.curveTo(21.0, 61.0, 12.0, 54.0, 12.0, 42.0);
      p.curveTo(12.0, 28.0, 28.0, 18.0, 32.0, 3.0);
      g.setPaint(new GradientPaint(14.0F, 10.0F, new Color(190, 190, 190), 46.0F, 60.0F, new Color(235, 235, 235)));
      g.fill(p);
      g.setColor(new Color(255, 255, 255));
      g.fill(new Double(18.0, 36.0, 9.0, 14.0));
      g.dispose();
      return toNative(img);
   }

   static NativeImage feather() {
      int s = 64;
      BufferedImage img = new BufferedImage(s, s * 2, 2);
      Graphics2D g = start(img);

      for (int i = 0; i < 86; i++) {
         double f = i / 85.0;
         double y = 8.0 + f * 92.0;
         double w = 25.0 * Math.pow(Math.sin(Math.PI * Math.min(1.0, 0.12 + f * 0.86)), 0.75);
         if ((i <= 52 || i >= 57) && (i <= 68 || i >= 72)) {
            int c = 225 + (int)(30.0 * Math.abs(Math.sin(i * 1.7)));
            g.setColor(new Color(c, c, c));
            g.setStroke(new BasicStroke(2.1F, 1, 1));
            double mid = 32.0 + 3.0 * Math.sin(f * 2.4);
            g.draw(new java.awt.geom.Line2D.Double(mid, y + 6.0, mid - w, y - 3.0 + 8.0 * f));
            g.draw(new java.awt.geom.Line2D.Double(mid, y + 6.0, mid + w * 0.8, y - 3.0 + 8.0 * f));
         }
      }

      g.setColor(new Color(196, 190, 176));
      g.setStroke(new BasicStroke(2.6F, 1, 1));
      Path2D kiel = new java.awt.geom.Path2D.Double();
      kiel.moveTo(32.0, 12.0);
      kiel.quadTo(37.0, 70.0, 34.0, 124.0);
      g.draw(kiel);
      g.dispose();
      return toNative(img);
   }

   static NativeImage digits() {
      String[] rows = new String[]{".###..###.", "#...##...#", "#..##....#", "#.#.#..##.", "##..#.#...", "#...##....", ".###.#####"};
      BufferedImage img = new BufferedImage(96, 72, 2);
      Graphics2D g = start(img);
      g.setColor(new Color(26, 14, 44));

      for (int y = 0; y < rows.length; y++) {
         for (int x = 0; x < rows[y].length(); x++) {
            if (rows[y].charAt(x) == '#') {
               g.fillRect(3 + x * 9 - 3, 4 + y * 9 - 3, 15, 15);
            }
         }
      }

      g.setColor(Color.WHITE);

      for (int y = 0; y < rows.length; y++) {
         for (int xx = 0; xx < rows[y].length(); xx++) {
            if (rows[y].charAt(xx) == '#') {
               g.fillRect(3 + xx * 9, 4 + y * 9, 9, 9);
            }
         }
      }

      g.dispose();
      return toNative(img);
   }

   static NativeImage glyphs() {
      String[][] signs = new String[][]{
         {"#...#", "#...#", ".#.#.", "..#..", "..#..", "#####", "..#.."},
         {"..#..", ".#.#.", "#...#", "#.#.#", "#...#", ".#.#.", "..#.."},
         {"#####", "....#", "...#.", "..#..", ".####", "#....", "#...."},
         {"#.#.#", "#.#.#", "#####", "..#..", "..#..", ".#.#.", "#...#"},
         {"###..", "..#..", "..###", "....#", "#####", "#....", "#.###"},
         {"..#..", "..#..", "#.#.#", ".###.", "..#..", "..#..", "#####"},
         {"#...#", "##.##", "#.#.#", "#...#", "#...#", "..#..", ".#.#."},
         {".###.", "#...#", "..#..", "..#..", "#.#.#", "#...#", ".###."}
      };
      int cell = 64;
      BufferedImage img = new BufferedImage(cell * 8, cell, 2);
      Graphics2D g = start(img);

      for (int i = 0; i < 8; i++) {
         paint(g, signs[i], 7, i * cell + (cell - 35) / 2, (cell - 49) / 2);
      }

      g.dispose();
      return toNative(img);
   }

   private static void paint(Graphics2D g, String[] rows, int size, int x0, int y0) {
      for (int pass = 2; pass >= 0; pass--) {
         g.setColor(new Color(255, 255, 255, pass == 0 ? 255 : 38));

         for (int y = 0; y < rows.length; y++) {
            for (int x = 0; x < rows[y].length(); x++) {
               if (rows[y].charAt(x) == '#') {
                  g.fillRect(x0 + x * size - pass * 2, y0 + y * size - pass * 2, size + pass * 4, size + pass * 4);
               }
            }
         }
      }
   }

   static NativeImage blossom() {
      int s = 64;
      BufferedImage img = new BufferedImage(s, s, 2);
      Graphics2D g = start(img);

      for (int i = 0; i < 5; i++) {
         AffineTransform old = g.getTransform();
         g.rotate(Math.toRadians(i * 72), 32.0, 32.0);
         Path2D p = new java.awt.geom.Path2D.Double();
         p.moveTo(32.0, 33.0);
         p.curveTo(18.0, 24.0, 20.0, 6.0, 28.0, 3.0);
         p.lineTo(32.0, 8.0);
         p.lineTo(36.0, 3.0);
         p.curveTo(44.0, 6.0, 46.0, 24.0, 32.0, 33.0);
         g.setPaint(new GradientPaint(32.0F, 33.0F, new Color(255, 120, 178), 32.0F, 8.0F, new Color(255, 205, 228)));
         g.fill(p);
         g.setColor(new Color(240, 110, 165, 150));
         g.setStroke(new BasicStroke(1.2F));
         g.draw(p);
         g.setTransform(old);
      }

      g.setColor(new Color(255, 214, 90));

      for (int i = 0; i < 5; i++) {
         double a = Math.toRadians(i * 72 + 36);
         g.fill(new Double(32.0 + Math.cos(a) * 6.0 - 2.0, 32.0 + Math.sin(a) * 6.0 - 2.0, 4.0, 4.0));
      }

      g.fill(new Double(28.5, 28.5, 7.0, 7.0));
      g.dispose();
      return toNative(img);
   }

   static NativeImage wing() {
      int s = 64;
      BufferedImage img = new BufferedImage(s, s, 2);
      Graphics2D g = start(img);
      Path2D front = new java.awt.geom.Path2D.Double();
      Path2D back = new java.awt.geom.Path2D.Double();
      front.moveTo(1.0, 30.0);
      front.curveTo(10.0, 10.0, 34.0, 0.0, 58.0, 5.0);
      front.curveTo(64.0, 20.0, 48.0, 34.0, 1.0, 34.0);
      front.closePath();
      back.moveTo(1.0, 31.0);
      back.curveTo(26.0, 30.0, 46.0, 36.0, 43.0, 50.0);
      back.curveTo(40.0, 62.0, 24.0, 64.0, 14.0, 54.0);
      back.curveTo(6.0, 46.0, 2.0, 40.0, 1.0, 31.0);
      back.closePath();

      for (Path2D p : new Path2D[]{back, front}) {
         g.setPaint(new GradientPaint(2.0F, 32.0F, new Color(255, 255, 255), 56.0F, 20.0F, new Color(205, 205, 205)));
         g.fill(p);
         g.setColor(new Color(34, 30, 40));
         g.setStroke(new BasicStroke(4.5F, 1, 1));
         g.draw(p);
      }

      g.setStroke(new BasicStroke(1.6F));
      g.setColor(new Color(60, 54, 70, 170));

      for (int i = 0; i < 4; i++) {
         g.draw(new java.awt.geom.Line2D.Double(3.0, 31.0, 34 + i * 7, 8 + i * 7));
      }

      g.setColor(new Color(255, 255, 255));

      for (double[] d : new double[][]{{52.0, 9.0, 4.0}, {55.0, 16.0, 3.0}, {38.0, 53.0, 4.0}, {31.0, 57.0, 3.0}}) {
         g.fill(new Double(d[0] - d[2] / 2.0, d[1] - d[2] / 2.0, d[2], d[2]));
      }

      g.setColor(new Color(30, 26, 34));
      g.fill(new java.awt.geom.RoundRectangle2D.Double(-3.0, 14.0, 6.0, 36.0, 5.0, 5.0));
      g.dispose();
      return toNative(img);
   }

   static NativeImage leaf() {
      int s = 64;
      BufferedImage img = new BufferedImage(s, s, 2);
      Graphics2D g = start(img);
      double[][] half = new double[][]{
         {32.0, 2.0},
         {37.0, 14.0},
         {44.0, 11.0},
         {43.0, 24.0},
         {52.0, 17.0},
         {54.0, 23.0},
         {62.0, 23.0},
         {56.0, 33.0},
         {60.0, 36.0},
         {46.0, 46.0},
         {48.0, 51.0},
         {33.0, 48.0}
      };
      Path2D p = new java.awt.geom.Path2D.Double();
      p.moveTo(half[0][0], half[0][1]);

      for (int i = 1; i < half.length; i++) {
         p.lineTo(half[i][0], half[i][1]);
      }

      for (int i = half.length - 1; i > 0; i--) {
         p.lineTo(64.0 - half[i][0], half[i][1]);
      }

      p.closePath();
      g.setPaint(new GradientPaint(32.0F, 2.0F, new Color(255, 255, 255), 32.0F, 52.0F, new Color(205, 205, 205)));
      g.fill(p);
      g.setColor(new Color(150, 150, 150));
      g.setStroke(new BasicStroke(2.2F, 1, 1));
      g.draw(new java.awt.geom.Line2D.Double(32.0, 8.0, 32.0, 62.0));
      g.draw(new java.awt.geom.Line2D.Double(32.0, 44.0, 54.0, 26.0));
      g.draw(new java.awt.geom.Line2D.Double(32.0, 44.0, 10.0, 26.0));
      g.draw(new java.awt.geom.Line2D.Double(32.0, 30.0, 42.0, 16.0));
      g.draw(new java.awt.geom.Line2D.Double(32.0, 30.0, 22.0, 16.0));
      g.dispose();
      return toNative(img);
   }

   static NativeImage notes() {
      int s = 64;
      BufferedImage img = new BufferedImage(s * 2, s, 2);
      Graphics2D g = start(img);

      for (int pass = 0; pass < 2; pass++) {
         float o = pass == 0 ? 3.4F : 0.0F;
         g.setColor(pass == 0 ? new Color(30, 26, 40) : Color.WHITE);
         note(g, 22.0, 50.0, o);
         g.setStroke(new BasicStroke(5.0F + 2.0F * o, 1, 1));
         g.draw(new java.awt.geom.Line2D.Double(30.0, 48.0, 30.0, 10.0));
         Path2D flag = new java.awt.geom.Path2D.Double();
         flag.moveTo(30.0, 10.0);
         flag.curveTo(34.0, 22.0, 46.0, 22.0, 44.0, 36.0);
         g.draw(flag);
         note(g, 81.0, 52.0, o);
         note(g, 107.0, 47.0, o);
         g.draw(new java.awt.geom.Line2D.Double(89.0, 50.0, 89.0, 15.0));
         g.draw(new java.awt.geom.Line2D.Double(115.0, 45.0, 115.0, 10.0));
         g.setStroke(new BasicStroke(8.0F + 2.0F * o, 1, 1));
         g.draw(new java.awt.geom.Line2D.Double(89.0, 16.0, 115.0, 11.0));
      }

      g.dispose();
      return toNative(img);
   }

   private static void note(Graphics2D g, double x, double y, double o) {
      AffineTransform old = g.getTransform();
      g.rotate(Math.toRadians(-20.0), x, y);
      g.fill(new Double(x - 10.0 - o, y - 7.0 - o, 20.0 + 2.0 * o, 14.0 + 2.0 * o));
      g.setTransform(old);
   }

   static NativeImage ghost() {
      int s = 64;
      BufferedImage img = new BufferedImage(s * 2, s, 2);
      Graphics2D g = start(img);

      for (int i = 0; i < 2; i++) {
         int x = i * s;
         Path2D p = new java.awt.geom.Path2D.Double();
         p.moveTo(x + 10, 58.0);
         p.lineTo(x + 10, 28.0);
         p.curveTo(x + 10, -4.0, x + 54, -4.0, x + 54, 28.0);
         p.lineTo(x + 54, 58.0);
         p.quadTo(x + 49, 63.0, x + 43, 55.0);
         p.quadTo(x + 37, 49.0, x + 32, 56.0);
         p.quadTo(x + 26, 63.0, x + 21, 55.0);
         p.quadTo(x + 15, 50.0, x + 10, 58.0);
         p.closePath();
         g.setPaint(new GradientPaint(0.0F, 6.0F, new Color(255, 255, 255, 250), 0.0F, 62.0F, new Color(200, 215, 235, 170)));
         g.fill(p);
         g.setColor(new Color(24, 22, 38));
         if (i == 0) {
            g.fill(new Double(x + 20, 20.0, 8.0, 12.0));
            g.fill(new Double(x + 37, 20.0, 8.0, 12.0));
            g.fill(new Double(x + 28.5, 36.0, 8.0, 7.0));
            g.setColor(Color.WHITE);
            g.fill(new Double(x + 24, 22.0, 3.0, 4.0));
            g.fill(new Double(x + 41, 22.0, 3.0, 4.0));
         } else {
            g.setStroke(new BasicStroke(2.6F, 1, 1));
            g.draw(new java.awt.geom.Line2D.Double(x + 20, 27.0, x + 28, 27.0));
            g.draw(new java.awt.geom.Line2D.Double(x + 37, 27.0, x + 45, 27.0));
            g.fill(new Double(x + 29.5, 36.0, 6.0, 5.0));
         }

         g.setColor(new Color(255, 150, 180, 150));
         g.fill(new Double(x + 14, 32.0, 7.0, 4.5));
         g.fill(new Double(x + 44, 32.0, 7.0, 4.5));
      }

      g.dispose();
      return toNative(img);
   }

   private static Graphics2D start(BufferedImage img) {
      Graphics2D g = img.createGraphics();
      g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
      g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
      return g;
   }

   private static void circle(Graphics2D g, double c, double r) {
      g.draw(new Double(c - r, c - r, 2.0 * r, 2.0 * r));
   }

   private static NativeImage toNative(BufferedImage img) {
      NativeImage ni = new NativeImage(img.getWidth(), img.getHeight(), false);

      for (int y = 0; y < img.getHeight(); y++) {
         for (int x = 0; x < img.getWidth(); x++) {
            ni.setPixel(x, y, img.getRGB(x, y));
         }
      }

      return ni;
   }

   private AuraArt() {
   }
}
