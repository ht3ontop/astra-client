package com.astra.studio.cosmetic;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.LinearGradientPaint;
import java.awt.Paint;
import java.awt.RadialGradientPaint;
import java.awt.Shape;
import java.awt.font.GlyphVector;
import java.awt.geom.AffineTransform;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.Line2D.Double;

final class VipCape {
   private static final int GOLD = -868018;
   private static final int PALE = -3906;
   private static final int DEEP = -6660588;
   private static final int INK = -15594492;

   private VipCape() {
   }

   static void paint(ArtCapes.Canvas c) {
      c.vGradient(-15396593, -16448506);
      c.draw2d(VipCape::cloth);
      c.glow(40.0, 40.0, 46.0, -20448, 0.34);
      c.glow(40.0, 104.0, 30.0, -9447169, 0.16);
      c.draw2d(g -> {
         rays(g);
         border(g);
         crown(g);
         word(g);
         laurel(g);
         diamond(g);
      });
      c.smoothText("A", 40.0, 10.5, 9.0, -868018, 0.35);
      c.twinkles(9, 712, -5720, 8.0, 120.0);
      c.sparkle(21.5, 30.0, 5.0, -2344);
      c.sparkle(47.5, 97.5, 5.0, -1);
      ArtCapes.finish(c, 71, 0.22);
   }

   private static void cloth(Graphics2D g) {
      double w = 11.0;
      double h = 14.0;
      g.setStroke(round(0.45));

      for (int i = -12; i < 20; i++) {
         g.setColor(new Color(242, 193, 78, 40));
         g.draw(new Double(i * w, 0.0, i * w + 128.0 * w / h, 128.0));
         g.draw(new Double(i * w, 128.0, i * w + 128.0 * w / h, 0.0));
      }

      for (int row = 0; row <= 19; row++) {
         for (int i = -1; i < 9; i++) {
            double x = i * w + (row % 2 == 0 ? 0.0 : w / 2.0);
            double y = row * h / 2.0 + 1.0;
            g.setColor(new Color(242, 193, 78, 95));
            g.fill(new java.awt.geom.Ellipse2D.Double(x - 0.6, y - 0.6, 1.2, 1.2));
         }
      }
   }

   private static void rays(Graphics2D g) {
      Shape clip = g.getClip();
      g.clip(new java.awt.geom.Rectangle2D.Double(6.0, 6.0, 68.0, 116.0));

      for (int i = 0; i < 16; i++) {
         double a = i * Math.PI / 8.0 + 0.1;
         double d = 0.075;
         Path2D p = new java.awt.geom.Path2D.Double();
         p.moveTo(40.0, 41.0);
         p.lineTo(40.0 + Math.cos(a - d) * 46.0, 41.0 + Math.sin(a - d) * 46.0);
         p.lineTo(40.0 + Math.cos(a + d) * 46.0, 41.0 + Math.sin(a + d) * 46.0);
         p.closePath();
         g.setPaint(
            new RadialGradientPaint(
               40.0F,
               41.0F,
               46.0F,
               new float[]{0.0F, 0.45F, 1.0F},
               new Color[]{new Color(255, 205, 96, 90), new Color(255, 190, 70, 48), new Color(255, 180, 60, 0)}
            )
         );
         g.fill(p);
      }

      g.setClip(clip);
   }

   private static void border(Graphics2D g) {
      g.setStroke(new BasicStroke(1.9F, 0, 0));
      g.setPaint(gold(0.0, 0.0, 80.0, 128.0));
      g.draw(cut(3.0, 8.0));
      g.setStroke(new BasicStroke(0.6F, 0, 0));
      g.draw(cut(5.6, 7.2));

      for (int i = 0; i < 4; i++) {
         double x = i % 2 == 0 ? 5.0 : 75.0;
         double y = i < 2 ? 5.0 : 123.0;
         Shape s = rhomb(x, y, 2.1, 2.1);
         g.setPaint(gold(x - 2.0, y - 2.0, x + 2.0, y + 2.0));
         g.fill(s);
      }
   }

   private static Path2D cut(double in, double c) {
      Path2D p = new java.awt.geom.Path2D.Double();
      double r = 80.0 - in;
      double b = 128.0 - in;
      p.moveTo(in + c, in);
      p.lineTo(r - c, in);
      p.lineTo(r, in + c);
      p.lineTo(r, b - c);
      p.lineTo(r - c, b);
      p.lineTo(in + c, b);
      p.lineTo(in, b - c);
      p.lineTo(in, in + c);
      p.closePath();
      return p;
   }

   private static void crown(Graphics2D g) {
      Path2D back = new java.awt.geom.Path2D.Double();
      back.moveTo(21.0, 50.0);
      back.curveTo(24.0, 38.0, 56.0, 38.0, 59.0, 50.0);
      back.closePath();
      g.setPaint(new GradientPaint(0.0F, 38.0F, col(-9564128), 0.0F, 50.0F, col(-14023412)));
      g.fill(back);
      Path2D p = new java.awt.geom.Path2D.Double();
      p.moveTo(21.5, 52.0);
      p.lineTo(16.5, 32.0);
      p.quadTo(23.5, 40.5, 28.0, 41.2);
      p.quadTo(30.0, 36.0, 29.4, 27.5);
      p.quadTo(34.0, 36.5, 36.2, 37.6);
      p.quadTo(39.0, 33.0, 40.0, 23.5);
      p.quadTo(41.0, 33.0, 43.8, 37.6);
      p.quadTo(46.0, 36.5, 50.6, 27.5);
      p.quadTo(50.0, 36.0, 52.0, 41.2);
      p.quadTo(56.5, 40.5, 63.5, 32.0);
      p.lineTo(58.5, 52.0);
      p.quadTo(40.0, 56.5, 21.5, 52.0);
      p.closePath();
      solid(g, p, 23.0, 54.0);
      g.setColor(new Color(255, 250, 225, 120));
      g.setStroke(round(0.8));
      g.draw(new Double(19.2, 37.0, 22.6, 48.0));
      g.draw(new Double(39.0, 31.0, 37.4, 43.0));
      g.draw(new Double(31.0, 34.0, 31.6, 43.0));
      Path2D band = new java.awt.geom.Path2D.Double();
      band.moveTo(21.0, 49.5);
      band.quadTo(40.0, 54.0, 59.0, 49.5);
      band.lineTo(58.2, 56.0);
      band.quadTo(40.0, 60.5, 21.8, 56.0);
      band.closePath();
      solid(g, band, 49.0, 60.0);
      double[][] tips = new double[][]{{16.9, 32.6, 2.0}, {29.5, 28.0, 2.0}, {40.0, 23.4, 2.6}, {50.5, 28.0, 2.0}, {63.1, 32.6, 2.0}};

      for (double[] t : tips) {
         ball(g, t[0], t[1], t[2], -3906, -868018, -6660588);
      }

      gem(g, 40.0, 54.9, 3.0, 2.2, -45718, -7468508);
      gem(g, 30.6, 54.1, 2.1, 1.7, -9445121, -16031832);
      gem(g, 49.4, 54.1, 2.1, 1.7, -9445121, -16031832);
      ball(g, 24.6, 53.0, 0.95, -1, -1186604, -6516868);
      ball(g, 55.4, 53.0, 0.95, -1, -1186604, -6516868);
      gem(g, 40.0, 43.6, 2.0, 3.0, -45718, -7468508);
   }

   private static void solid(Graphics2D g, Shape s, double top, double bottom) {
      g.setColor(new Color(0, 0, 0, 130));
      g.fill(AffineTransform.getTranslateInstance(0.7, 1.0).createTransformedShape(s));
      g.setPaint(
         new LinearGradientPaint(
            0.0F, (float)top, 0.0F, (float)bottom, new float[]{0.0F, 0.4F, 0.62F, 1.0F}, new Color[]{col(-3906), col(-868018), col(-3569114), col(-6660588)}
         )
      );
      g.fill(s);
      g.setColor(col(-10865656));
      g.setStroke(round(0.7));
      g.draw(s);
   }

   private static void ball(Graphics2D g, double x, double y, double r, int light, int mid, int dark) {
      g.setColor(new Color(0, 0, 0, 120));
      g.fill(new java.awt.geom.Ellipse2D.Double(x - r + 0.4, y - r + 0.6, r * 2.0, r * 2.0));
      g.setPaint(
         new RadialGradientPaint(
            (float)(x - r * 0.35), (float)(y - r * 0.4), (float)(r * 1.5), new float[]{0.0F, 0.5F, 1.0F}, new Color[]{col(light), col(mid), col(dark)}
         )
      );
      g.fill(new java.awt.geom.Ellipse2D.Double(x - r, y - r, r * 2.0, r * 2.0));
   }

   private static void gem(Graphics2D g, double x, double y, double rx, double ry, int light, int dark) {
      Shape s = rhomb(x, y, rx, ry);
      g.setColor(col(-10865656));
      g.setStroke(round(1.1));
      g.draw(s);
      g.setPaint(new GradientPaint((float)(x - rx), (float)(y - ry), col(light), (float)(x + rx), (float)(y + ry), col(dark)));
      g.fill(s);
      g.setColor(new Color(255, 255, 255, 190));
      g.fill(rhomb(x - rx * 0.28, y - ry * 0.3, rx * 0.26, ry * 0.26));
   }

   private static void word(Graphics2D g) {
      Font f = new Font("Serif", 1, 1).deriveFont(31.0F);
      GlyphVector gv = f.createGlyphVector(g.getFontRenderContext(), "VIP");
      Rectangle2D b = gv.getVisualBounds();
      double s = Math.min(1.1, 54.0 / b.getWidth());
      double top = 65.0;
      double h = b.getHeight() * s;
      AffineTransform at = new AffineTransform(s, 0.0, 0.0, s, 40.0 - (b.getX() + b.getWidth() / 2.0) * s, top - b.getY() * s);
      Shape t = at.createTransformedShape(gv.getOutline());

      for (int i = 5; i >= 1; i--) {
         g.setColor(new Color(255, 176, 32, 22));
         g.setStroke(round(1.0 + i * 1.5));
         g.draw(t);
      }

      g.setColor(col(-15594492));
      g.fill(AffineTransform.getTranslateInstance(0.9, 1.2).createTransformedShape(t));
      g.setStroke(round(1.7));
      g.draw(t);
      g.setPaint(
         new LinearGradientPaint(
            0.0F,
            (float)top,
            0.0F,
            (float)(top + h),
            new float[]{0.0F, 0.46F, 0.5F, 0.75F, 1.0F},
            new Color[]{col(-2350), col(-603818), col(-4622312), col(-1000376), col(-5722)}
         )
      );
      g.fill(t);
      g.setColor(new Color(255, 252, 235, 150));
      g.setStroke(round(0.35));
      g.draw(t);
   }

   private static void laurel(Graphics2D g) {
      for (int side = -1; side <= 1; side += 2) {
         Path2D stem = new java.awt.geom.Path2D.Double();

         for (int i = 0; i <= 24; i++) {
            double[] q = stem(i / 24.0, side);
            if (i == 0) {
               stem.moveTo(q[0], q[1]);
            } else {
               stem.lineTo(q[0], q[1]);
            }
         }

         g.setColor(col(-3569114));
         g.setStroke(round(0.8));
         g.draw(stem);

         for (int ix = 0; ix < 7; ix++) {
            double t = 0.1 + ix * 0.14;
            double[] q = stem(t, side);
            double[] q2 = stem(t + 0.02, side);
            double dir = Math.atan2(q2[1] - q[1], q2[0] - q[0]);

            for (int k = -1; k <= 1; k += 2) {
               leaf(g, q[0], q[1], dir + k * 0.62, 6.1 - ix * 0.3);
            }
         }

         double[] end = stem(1.0, side);
         double[] before = stem(0.97, side);
         leaf(g, end[0], end[1], Math.atan2(end[1] - before[1], end[0] - before[0]), 4.6);
      }

      ball(g, 40.0, 118.2, 1.4, -3906, -868018, -6660588);
   }

   private static double[] stem(double t, int side) {
      double a = (Math.PI / 2) - t * 2.05;
      return new double[]{40.0 + side * Math.cos(a) * 21.0, 104.0 + Math.sin(a) * 14.0};
   }

   private static void leaf(Graphics2D g, double x, double y, double dir, double len) {
      Path2D p = new java.awt.geom.Path2D.Double();
      p.moveTo(0.0, 0.0);
      p.quadTo(len * 0.45, -len * 0.3, len, 0.0);
      p.quadTo(len * 0.45, len * 0.3, 0.0, 0.0);
      p.closePath();
      AffineTransform at = AffineTransform.getTranslateInstance(x, y);
      at.rotate(dir);
      Shape s = at.createTransformedShape(p);
      g.setPaint(new GradientPaint((float)x, (float)y, col(-4622312), (float)(x + Math.cos(dir) * len), (float)(y + Math.sin(dir) * len), col(-8054)));
      g.fill(s);
      g.setColor(new Color(70, 40, 6, 200));
      g.setStroke(round(0.3));
      g.draw(s);
   }

   private static void diamond(Graphics2D g) {
      double x = 40.0;
      double y = 97.0;
      double w = 9.5;
      double[] top = new double[]{-0.58, -0.2, 0.2, 0.58};
      double[] girdle = new double[]{-1.0, -0.5, 0.0, 0.5, 1.0};
      double yt = y - 1.0;
      double yg = y + 4.0;
      double yb = y + 14.5;
      Path2D body = new java.awt.geom.Path2D.Double();
      body.moveTo(x + top[0] * w, yt);
      body.lineTo(x + top[3] * w, yt);
      body.lineTo(x + w, yg);
      body.lineTo(x, yb);
      body.lineTo(x - w, yg);
      body.closePath();
      g.setColor(new Color(111, 216, 255, 40));

      for (int i = 3; i >= 1; i--) {
         g.setStroke(round(i * 2.2));
         g.draw(body);
      }

      int[] upper = new int[]{-4197633, -1, -6298369, -1508353, -8400136, -3279617, -10503960};
      poly(g, upper[0], x - w, yg, x + top[0] * w, yt, x - w * 0.5, yg);
      poly(g, upper[1], x + top[0] * w, yt, x + top[1] * w, yt, x - w * 0.5, yg);
      poly(g, upper[2], x + top[1] * w, yt, x, yg, x - w * 0.5, yg);
      poly(g, upper[3], x + top[1] * w, yt, x + top[2] * w, yt, x, yg);
      poly(g, upper[4], x + top[2] * w, yt, x + w * 0.5, yg, x, yg);
      poly(g, upper[5], x + top[2] * w, yt, x + top[3] * w, yt, x + w * 0.5, yg);
      poly(g, upper[6], x + top[3] * w, yt, x + w, yg, x + w * 0.5, yg);
      int[] lower = new int[]{-7348993, -1902081, -10043668, -12809020};

      for (int i = 0; i < 4; i++) {
         poly(g, lower[i], x + girdle[i] * w, yg, x + girdle[i + 1] * w, yg, x, yb);
      }

      g.setColor(new Color(255, 255, 255, 200));
      g.setStroke(round(0.45));
      g.draw(new Double(x - w, yg, x + w, yg));
      g.setColor(col(-15579538));
      g.setStroke(round(0.6));
      g.draw(body);
   }

   private static void poly(Graphics2D g, int color, double... p) {
      Path2D s = new java.awt.geom.Path2D.Double();
      s.moveTo(p[0], p[1]);

      for (int i = 2; i < p.length; i += 2) {
         s.lineTo(p[i], p[i + 1]);
      }

      s.closePath();
      g.setColor(col(color));
      g.fill(s);
      g.setStroke(round(0.15));
      g.draw(s);
   }

   private static Shape rhomb(double x, double y, double rx, double ry) {
      Path2D p = new java.awt.geom.Path2D.Double();
      p.moveTo(x, y - ry);
      p.lineTo(x + rx, y);
      p.lineTo(x, y + ry);
      p.lineTo(x - rx, y);
      p.closePath();
      return p;
   }

   private static Paint gold(double x0, double y0, double x1, double y1) {
      return new LinearGradientPaint(
         (float)x0,
         (float)y0,
         (float)x1,
         (float)y1,
         new float[]{0.0F, 0.25F, 0.5F, 0.75F, 1.0F},
         new Color[]{col(-3906), col(-3569114), col(-8054), col(-6660588), col(-868018)}
      );
   }

   private static BasicStroke round(double width) {
      return new BasicStroke((float)width, 1, 1);
   }

   private static Color col(int argb) {
      return new Color(argb, true);
   }
}
