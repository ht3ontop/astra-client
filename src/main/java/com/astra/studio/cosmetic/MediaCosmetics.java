package com.astra.studio.cosmetic;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D.Double;
import com.astra.studio.online.DiscordLink;
import com.astra.studio.ui.Lang;
import com.astra.studio.view.RoleSign;

public final class MediaCosmetics {
   public static final String PREFIX = "media_";
   private static final String MEDIA_CAPE = "media_cape";
   private static final String VIP_CAPE = "media_vip_cape";
   private static final Cosmetics.Mat SHELL = Cosmetics.dye(Cosmetics.m(-9814076, -11916650, Cosmetics.Pattern.SHINE));
   private static final Cosmetics.Mat DARK = Cosmetics.m(-14936026, -14015432, Cosmetics.Pattern.NOISE);
   private static final Cosmetics.Mat ARM = Cosmetics.m(-13752256, -14541518, Cosmetics.Pattern.STRIPES);
   private static final Cosmetics.Mat BLADE = Cosmetics.m(-1448714, -4344618, Cosmetics.Pattern.STRIPES);
   private static final Cosmetics.Mat LIGHT = Cosmetics.dye(Cosmetics.glow(-3904513, -993025, Cosmetics.Pattern.SHINE));
   private static final Cosmetics.Mat GLASS = Cosmetics.glow(-13645569, -2557697, Cosmetics.Pattern.SHINE);
   private static final Cosmetics.Mat REC = Cosmetics.glow(-53441, -20298, Cosmetics.Pattern.SHINE);

   private MediaCosmetics() {
   }

   public static boolean is(String id) {
      return id != null && (id.startsWith("media_") || vipOnly(id) || premiumOnly(id));
   }

   private static boolean vipOnly(String id) {
      return id != null && id.startsWith("vip_");
   }

   private static boolean premiumOnly(String id) {
      return id != null && (id.startsWith("prem_") || LightArmor.is(id));
   }

   public static boolean exclusive(String id) {
      return vipOnly(id) || premiumOnly(id);
   }

   public static boolean colorLocked(String id) {
      return exclusive(id) && !LightArmor.is(id) && !DiscordLink.has(16);
   }

   public static boolean freeColor(String id) {
      return "lightarmor".equals(id) || exclusive(id) && DiscordLink.has(16);
   }

   public static boolean locked(String id) {
      if (premiumOnly(id)) {
         return !DiscordLink.has(32);
      } else {
         return vipOnly(id) ? !DiscordLink.has(16) : is(id) && (!DiscordLink.has(8) || "media_cape".equals(id) && vip());
      }
   }

   private static boolean vip() {
      DiscordLink.Role top = DiscordLink.top();
      return top != null && "VIP".equalsIgnoreCase(RoleSign.clean(top.name()));
   }

   public static String tag(String id) {
      if (premiumOnly(id)) {
         return "PREMIUM";
      } else {
         return !vipOnly(id) && !"media_vip_cape".equals(id) && ("media_cape".equals(id) || !vip()) ? "MEDIA" : "VIP";
      }
   }

   public static String who(String id) {
      if (premiumOnly(id)) {
         return Lang.t("Only for Premium and VIP", "Nur für Premium und VIP");
      } else if (vipOnly(id)) {
         return Lang.t("Only for VIP", "Nur für VIP");
      } else {
         return "media_cape".equals(id)
            ? Lang.t("Only for the Media role", "Nur für die Media-Rolle")
            : Lang.t("Only with VIP or Media", "Nur mit VIP oder Media");
      }
   }

   public static boolean locked(Cosmetics.Def def) {
      return def != null && locked(def.id());
   }

   static void register() {
      Cosmetics.artCape("media_cape", "Media Cape", "Media-Cape", -14808520, MediaCosmetics::cape, true);
      Cosmetics.artCape("media_vip_cape", "VIP Cape", "VIP-Cape", -15396854, VipCape::paint, true);
      Cosmetics.artWings("media_wings", "Equalizer Wings", "Equalizer-Flügel", -5223169, MediaCosmetics::equalizer, true, 0.3F, 0.12F, 0.11F);
      drone();
      VipCosmetics.register();
      VipWeapons.register();
      PremiumWave.register();
      PetHats.register();
      VipSets.register();
      OwnCape.register();
      OwnWings.register();
   }

   private static void drone() {
      Cosmetics.Builder b = TailsAndPets.pet("media_drone", "Camera Drone", "Kamera-Drohne")
         .box(-1.5F, -0.9F, -2.0F, 3.0F, 1.4F, 4.0F, SHELL)
         .box(-1.1F, -1.3F, -1.4F, 2.2F, 0.4F, 2.8F, DARK)
         .box(-0.8F, -1.42F, 0.2F, 1.6F, 0.2F, 0.25F, LIGHT)
         .box(-0.8F, -1.42F, 0.7F, 1.6F, 0.2F, 0.25F, LIGHT)
         .box(-1.0F, -0.6F, -2.1F, 0.5F, 0.3F, 0.2F, LIGHT)
         .box(0.5F, -0.6F, -2.1F, 0.5F, 0.3F, 0.2F, LIGHT)
         .box(-1.55F, -0.35F, -1.5F, 3.1F, 0.3F, 3.0F, LIGHT)
         .box(-1.4F, 0.5F, -1.4F, 0.3F, 1.2F, 0.3F, DARK)
         .box(1.1F, 0.5F, -1.4F, 0.3F, 1.2F, 0.3F, DARK)
         .box(-1.4F, 0.5F, 1.1F, 0.3F, 1.2F, 0.3F, DARK)
         .box(1.1F, 0.5F, 1.1F, 0.3F, 1.2F, 0.3F, DARK)
         .box(-1.45F, 1.7F, -1.9F, 0.4F, 0.3F, 3.8F, DARK)
         .box(1.05F, 1.7F, -1.9F, 0.4F, 0.3F, 3.8F, DARK)
         .box(-0.3F, 0.3F, -2.2F, 0.6F, 0.5F, 0.6F, DARK)
         .child("cam", "pet", 0.0F, 1.0F, -2.1F, 0.0F, 0.0F, 0.0F)
         .box(-0.9F, -0.75F, -0.8F, 1.8F, 1.5F, 1.6F, DARK)
         .child("eyes", "cam", 0.0F, 0.0F, -0.8F, 0.0F, 0.0F, 0.0F)
         .box(-0.7F, -0.65F, -0.2F, 1.4F, 1.3F, 0.3F, ARM)
         .box(-0.55F, -0.5F, -0.35F, 1.1F, 1.0F, 0.4F, GLASS)
         .box(-0.25F, -0.2F, -0.39F, 0.5F, 0.5F, 0.1F, DARK)
         .box(-0.42F, -0.38F, -0.41F, 0.28F, 0.28F, 0.1F, WalkingPets.EYE_GLINT)
         .child("rec", "pet", 0.0F, -1.3F, -0.8F, 0.0F, 0.0F, 0.0F)
         .box(-0.35F, -0.55F, -0.35F, 0.7F, 0.6F, 0.7F, REC)
         .child("arms1", "pet", 0.0F, -0.4F, 0.0F, 0.0F, (float) (Math.PI / 4), 0.0F)
         .box(-3.8F, -0.25F, -0.3F, 7.6F, 0.45F, 0.6F, ARM)
         .child("arms2", "pet", 0.0F, -0.4F, 0.0F, 0.0F, (float) (-Math.PI / 4), 0.0F)
         .box(-3.8F, -0.25F, -0.3F, 7.6F, 0.45F, 0.6F, ARM);

      for (int i = 0; i < 4; i++) {
         float x = i % 2 == 0 ? -2.6F : 2.6F;
         float z = i < 2 ? -2.6F : 2.6F;
         b.child("motor" + i, "pet", x, -0.4F, z, 0.0F, 0.0F, 0.0F)
            .box(-0.45F, -0.6F, -0.45F, 0.9F, 1.0F, 0.9F, DARK)
            .box(-0.25F, 0.4F, -0.25F, 0.5F, 0.3F, 0.5F, LIGHT)
            .child("rotor" + i, "motor" + i, 0.0F, -0.8F, 0.0F, 0.0F, i * 0.8F, 0.0F)
            .box(-1.7F, -0.1F, -0.25F, 3.4F, 0.16F, 0.5F, BLADE)
            .box(-0.2F, -0.18F, -0.2F, 0.4F, 0.32F, 0.4F, DARK);
      }

      TailsAndPets.snore(b, -2.2F).anim(TailsAndPets.hover(1.0F, 0.09F, 0.45F, 2.0F, 0.0F, (p, age, walk) -> {
         float run = TailsAndPets.calm();

         for (int ix = 0; ix < 4; ix++) {
            float way = ix != 0 && ix != 3 ? -1.0F : 1.0F;
            p.get("rotor" + ix).yRot = ix * 0.8F + way * age * 1.15F * run;
         }

         p.get("cam").yRot = (float)Math.sin(age * 0.045F) * 0.5F * run;
         p.get("cam").xRot = (float)Math.sin(age * 0.031F) * 0.2F * run + 0.35F * (1.0F - run);
         float on = run > 0.5F && age % 24.0F < 14.0F ? 1.0F : 0.35F;
         p.get("rec").xScale = p.get("rec").yScale = p.get("rec").zScale = on;
      })).done();
   }

   private static void cape(ArtCapes.Canvas c) {
      c.vGradient(-15596257, -11857290);
      c.cloudsLit(601, 15.0, 0.5, -8770360, -4956929, 0.22, 0.0, 128.0);
      c.glow(40.0, 48.0, 44.0, -49240, 0.42);
      c.glow(40.0, 112.0, 34.0, -13645569, 0.22);
      c.stars(120, 602, -990977);
      c.draw2d(g -> {
         for (int side = 0; side < 2; side++) {
            double x = side == 0 ? 0.0 : 70.0;
            g.setColor(col(-16251889));
            g.fill(new Double(x, 0.0, 10.0, 128.0));
            g.setColor(new Color(196, 107, 255, 150));
            double line = side == 0 ? 10.0 : 70.0;
            g.setStroke(round(0.7));
            g.draw(new java.awt.geom.Line2D.Double(line, 0.0, line, 128.0));

            for (double y = 3.0; y < 126.0; y += 8.0) {
               g.setPaint(new GradientPaint(0.0F, (float)y, col(-1385217), 0.0F, (float)(y + 4.6), col(-6653240)));
               g.fill(new java.awt.geom.RoundRectangle2D.Double(x + 2.6, y, 4.8, 4.6, 1.6, 1.6));
            }
         }

         Ellipse2D ring = new java.awt.geom.Ellipse2D.Double(21.0, 29.0, 38.0, 38.0);

         for (int i = 6; i >= 1; i--) {
            g.setColor(new Color(255, 79, 176, 22));
            g.setStroke(round(1.8 + i * 2.2));
            g.draw(ring);
         }

         g.setPaint(new GradientPaint(21.0F, 29.0F, col(-41040), 59.0F, 67.0F, col(-10696449)));
         g.setStroke(round(2.6));
         g.draw(ring);
         g.setColor(new Color(255, 255, 255, 190));
         g.setStroke(round(0.7));
         g.draw(ring);

         for (int i = 0; i < 2; i++) {
            double r = 23.5 + i * 3.6;
            g.setColor(new Color(196, 107, 255, 190 - i * 80));
            g.setStroke(round(1.3));
            g.draw(new java.awt.geom.Arc2D.Double(40.0 - r, 48.0 - r, r * 2.0, r * 2.0, -24.0, 48.0, 0));
            g.draw(new java.awt.geom.Arc2D.Double(40.0 - r, 48.0 - r, r * 2.0, r * 2.0, 156.0, 48.0, 0));
         }

         Path2D play = new java.awt.geom.Path2D.Double();
         play.moveTo(35.2, 39.4);
         play.lineTo(50.0, 48.0);
         play.lineTo(35.2, 56.6);
         play.closePath();
         g.setColor(new Color(20, 4, 40, 170));
         g.setStroke(round(3.4));
         g.draw(AffineTransform.getTranslateInstance(0.8, 1.1).createTransformedShape(play));
         g.setPaint(new GradientPaint(0.0F, 38.0F, col(-1), 0.0F, 58.0F, col(-1652481)));
         g.setStroke(round(3.0));
         g.draw(play);
         g.fill(play);
         double[] bars = new double[]{5.0, 9.0, 14.0, 10.0, 17.0, 22.0, 15.0, 24.0, 15.0, 22.0, 17.0, 10.0, 14.0, 9.0, 5.0};

         for (int i = 0; i < bars.length; i++) {
            double x = 13.2 + i * 3.64;
            double h = bars[i];
            g.setColor(new Color(47, 200, 255, 40));
            g.fill(new java.awt.geom.RoundRectangle2D.Double(x - 0.7, 121.3 - h, 4.0, h + 1.4, 2.0, 2.0));
            g.setPaint(new GradientPaint(0.0F, (float)(122.0 - h), col(-36928), 0.0F, 122.0F, col(-12599041)));
            g.fill(new java.awt.geom.RoundRectangle2D.Double(x, 122.0 - h, 2.6, h, 1.6, 1.6));
         }
      });
      c.smoothText("A", 40.0, 10.0, 11.0, -3562753, 0.5);
      c.smoothText("MEDIA", 40.0, 76.0, 14.0, -1, 0.5);
      c.twinkles(7, 604, -1, 0.0, 100.0);
      ArtCapes.finish(c, 61, 0.2);
   }

   private static void equalizer(ArtCapes.Canvas c) {
      c.draw2d(g -> columns(g, c.w, c.h));
   }

   private static void columns(Graphics2D g, double w, double h) {
      int n = 8;
      g.setColor(col(-14020024));

      for (int k = 0; k < 2; k++) {
         Path2D p = new java.awt.geom.Path2D.Double();

         for (int i = 0; i <= 20; i++) {
            double t = i / 20.0;
            double top = top(t);
            double bottom = bottom(t);
            double y = h * (top + (bottom - top) * (k == 0 ? 0.36 : 0.66));
            double x = w * (0.02 + 0.93 * t);
            if (i == 0) {
               p.moveTo(x, y);
            } else {
               p.lineTo(x, y);
            }
         }

         g.setStroke(round(w * 0.018));
         g.draw(p);
      }

      double step = 0.117;
      double seg = 0.0365;
      double gap = 0.0065;

      for (int ix = 0; ix < n; ix++) {
         double t = (double)ix / (n - 1);
         double cx = w * (0.065 + ix * step);
         double half = w * 0.053;
         double lean = Math.toRadians(1.0 + 11.0 * t);
         double top = top(t);
         double bottom = bottom(t);
         AffineTransform at = AffineTransform.getRotateInstance(lean, cx, h * (top + bottom) / 2.0);
         int rows = (int)Math.round((bottom - top) / (seg + gap));

         for (int r = 0; r < rows; r++) {
            double y = h * (top + r * (seg + gap));
            double sh = h * seg;
            double v = (double)r / Math.max(1, rows - 1);
            double grow = r == rows - 1 ? 0.72 : (r == rows - 2 ? 0.88 : 1.0);
            int c = v < 0.45 ? ArtCapes.mix(-41032, -5223169, v / 0.45) : ArtCapes.mix(-5223169, -13056257, (v - 0.45) / 0.55);
            segment(g, at, cx, y, half * grow, sh, w, c);
         }

         segment(g, at, cx, h * (top - 0.036 - (ix % 3 == 1 ? 0.012 : 0.0)), half * 0.9, h * 0.019, w, -594689);
      }
   }

   private static void segment(Graphics2D g, AffineTransform at, double cx, double y, double half, double sh, double w, int c) {
      double r = w * 0.022;
      g.setColor(col(ArtCapes.mix(c, -15333844, 0.55)));
      g.fill(at.createTransformedShape(new java.awt.geom.RoundRectangle2D.Double(cx - half, y, half * 2.0, sh, r, r)));
      double in = w * 0.0075;
      g.setColor(col(c));
      g.fill(
         at.createTransformedShape(new java.awt.geom.RoundRectangle2D.Double(cx - half + in, y + in, half * 2.0 - in * 2.0, sh - in * 2.0, r * 0.7, r * 0.7))
      );
      g.setColor(col(ArtCapes.mix(c, -1, 0.6)));
      g.fill(at.createTransformedShape(new java.awt.geom.RoundRectangle2D.Double(cx - half * 0.62, y + sh * 0.26, half * 1.24, sh * 0.24, r * 0.4, r * 0.4)));
   }

   private static double top(double t) {
      return 0.47 - 0.4 * Math.sin(Math.min(1.0, t / 0.8) * Math.PI / 2.0) + (t > 0.8 ? (t - 0.8) * 0.28 : 0.0);
   }

   private static double bottom(double t) {
      return 0.66 + 0.27 * Math.sin(Math.PI * Math.min(1.0, t * 1.05)) - 0.22 * t * t;
   }

   private static BasicStroke round(double width) {
      return new BasicStroke((float)width, 1, 1);
   }

   private static Color col(int argb) {
      return new Color(argb, true);
   }
}
