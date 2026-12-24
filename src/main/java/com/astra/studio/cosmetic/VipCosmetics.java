package com.astra.studio.cosmetic;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.geom.Path2D;
import java.awt.geom.Path2D.Double;

final class VipCosmetics {
   static final String PREFIX = "vip_";
   private static final Cosmetics.Mat GOLD = Cosmetics.m(-868018, -3633110, Cosmetics.Pattern.SHINE);
   private static final Cosmetics.Mat GOLD_DEEP = Cosmetics.m(-5211618, -7710188, Cosmetics.Pattern.NOISE);
   private static final Cosmetics.Mat GEM = Cosmetics.dye(Cosmetics.glow(-5223169, -1322241, Cosmetics.Pattern.SHINE));
   private static final Cosmetics.Mat DIAMOND = Cosmetics.glow(-7346433, -1, Cosmetics.Pattern.SHINE);

   private VipCosmetics() {
   }

   static void register() {
      crown();
      BlockGear.vipShades(Cosmetics.face("vip_shades", "VIP Shades", "VIP-Brille"));
      Cosmetics.artWings("vip_wings", "VIP Crystal Wings", "VIP-Kristallflügel", -868018, VipCosmetics::crystalWings, false, 0.3F, 0.11F, 0.09F);
   }

   private static void crown() {
      BlockWear.vipCrown(Cosmetics.hat("vip_crown", "Floating Crown", "Schwebende Krone"), GOLD, GOLD_DEEP, GEM, DIAMOND);
   }

   private static void crystalWings(ArtCapes.Canvas c) {
      double w = c.w;
      double h = c.h;
      c.k = 1.0;
      double rx = w * 0.07;
      double ry = h * 0.4;
      int n = 9;
      c.draw2d(g -> {
         for (int i = n - 1; i >= 0; i--) {
            double t = (double)i / (n - 1);
            double ex = w * (0.97 - 0.5 * t * t - 0.08 * t);
            double ey = h * (0.05 + 0.9 * t);
            int light = i % 2 == 0 ? -6240 : -601478;
            int mid = i % 2 == 0 ? -868018 : -2053830;
            shard(g, rx, ry, ex, ey, 0.12 - 0.03 * t, light, mid);
         }

         Path2D arm = new Double();
         arm.moveTo(rx - w * 0.03, ry + h * 0.02);
         arm.quadTo(w * 0.45, h * 0.12, w * 0.9, h * 0.07);
         g.setColor(col(-8762866));
         g.setStroke(round(w * 0.05));
         g.draw(arm);
         g.setPaint(new GradientPaint((float)rx, 0.0F, col(-5720), (float)(w * 0.9), 0.0F, col(-2844118)));
         g.setStroke(round(w * 0.03));
         g.draw(arm);
         double s = w * 0.075;
         Path2D gem = new Double();
         gem.moveTo(rx, ry - s * 1.3);
         gem.lineTo(rx + s, ry);
         gem.lineTo(rx, ry + s * 1.3);
         gem.lineTo(rx - s, ry);
         gem.closePath();
         g.setColor(col(-8762866));
         g.setStroke(round(w * 0.022));
         g.draw(gem);
         g.setPaint(new GradientPaint((float)(rx - s), (float)(ry - s), col(-1639425), (float)(rx + s), (float)(ry + s), col(-12602136)));
         g.fill(gem);
         g.setColor(new Color(255, 255, 255, 170));
         g.setStroke(round(w * 0.008));
         g.draw(new java.awt.geom.Line2D.Double(rx - s, ry, rx + s, ry));
         g.draw(new java.awt.geom.Line2D.Double(rx, ry - s * 1.3, rx, ry + s * 1.3));
      });
      c.sparkle(w * 0.8, h * 0.12, w * 0.03, -1);
      c.sparkle(w * 0.55, h * 0.5, w * 0.025, -2344);
      c.sparkle(w * 0.33, h * 0.86, w * 0.022, -1);
   }

   private static void shard(Graphics2D g, double x0, double y0, double x1, double y1, double width, int light, int mid) {
      double dx = x1 - x0;
      double dy = y1 - y0;
      double len = Math.hypot(dx, dy);
      double nx = -dy / len;
      double ny = dx / len;
      double half = len * width;
      double bx = x0 + dx * 0.3;
      double by = y0 + dy * 0.3;
      double ax = bx + nx * half;
      double ay = by + ny * half;
      double cx = bx - nx * half;
      double cy = by - ny * half;
      Path2D one = new Double();
      Path2D two = new Double();
      one.moveTo(x0, y0);
      one.lineTo(ax, ay);
      one.lineTo(x1, y1);
      one.closePath();
      two.moveTo(x0, y0);
      two.lineTo(cx, cy);
      two.lineTo(x1, y1);
      two.closePath();
      g.setPaint(new GradientPaint((float)x0, (float)y0, col(mid), (float)x1, (float)y1, col(light)));
      g.fill(one);
      g.setPaint(new GradientPaint((float)x0, (float)y0, col(ArtCapes.mix(mid, -10865144, 0.45)), (float)x1, (float)y1, col(mid)));
      g.fill(two);
      Path2D all = new Double();
      all.moveTo(x0, y0);
      all.lineTo(ax, ay);
      all.lineTo(x1, y1);
      all.lineTo(cx, cy);
      all.closePath();
      g.setColor(col(-9814262));
      g.setStroke(round(Math.max(1.2, len * 0.012)));
      g.draw(all);
      g.setColor(new Color(255, 250, 230, 190));
      g.setStroke(round(Math.max(0.8, len * 0.006)));
      g.draw(new java.awt.geom.Line2D.Double(x0 + dx * 0.08, y0 + dy * 0.08, x1 - dx * 0.04, y1 - dy * 0.04));
   }

   private static BasicStroke round(double width) {
      return new BasicStroke((float)width, 1, 1);
   }

   private static Color col(int argb) {
      return new Color(argb, true);
   }
}
