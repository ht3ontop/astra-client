package com.astra.studio.cosmetic;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.DoubleBinaryOperator;

final class RealWings {
   static final int W = 768;
   static final int H = 528;
   static final int STRIDE = 9;
   static final float SPAN = 18.0F;
   static final float TOP = -13.0F;
   static final float TALL = 23.0F;
   private final Consumer<RealWings.Sheet> plan;

   private RealWings(Consumer<RealWings.Sheet> plan) {
      this.plan = plan;
   }

   Sculpt.Made make(Integer dye, int base, int light, boolean lit, int coarse) {
      RealWings.Sheet s = new RealWings.Sheet();
      s.coarse = coarse;
      this.plan.accept(s);
      s.finish();
      return made(s, s.art.px, dye, base, light, lit);
   }

   static Sculpt.Made blend(RealWings one, RealWings two, DoubleBinaryOperator weight, int rim, int light, boolean lit, int coarse) {
      RealWings.Sheet a = new RealWings.Sheet();
      RealWings.Sheet b = new RealWings.Sheet();
      a.coarse = coarse;
      one.plan.accept(a);
      a.finish();
      two.plan.accept(b);
      b.finish();
      int[] px = a.art.px;
      boolean[] done = new boolean[px.length];

      for (RealWings.Quad q : a.quads) {
         double[] u = new double[4];
         double[] v = new double[4];

         for (int k = 0; k < 4; k++) {
            u[k] = q.patch.u(q.uv[k * 2]);
            v[k] = q.patch.v(q.uv[k * 2 + 1]);
         }

         for (int t = 0; t < 2; t++) {
            int i = 0;
            int j = t == 0 ? 1 : 2;
            int k = t == 0 ? 2 : 3;
            double den = (v[j] - v[k]) * (u[i] - u[k]) + (u[k] - u[j]) * (v[i] - v[k]);
            if (!(Math.abs(den) < 1.0E-9)) {
               int x0 = (int)Math.max(0.0, Math.min(u[i], Math.min(u[j], u[k])) - 1.0);
               int x1 = (int)Math.min(767.0, Math.max(u[i], Math.max(u[j], u[k])) + 1.0);
               int y0 = (int)Math.max(0.0, Math.min(v[i], Math.min(v[j], v[k])) - 1.0);
               int y1 = (int)Math.min(527.0, Math.max(v[i], Math.max(v[j], v[k])) + 1.0);

               for (int y = y0; y <= y1; y++) {
                  for (int x = x0; x <= x1; x++) {
                     int o = y * 768 + x;
                     if (!done[o] && px[o] != 0) {
                        double fx = x + 0.5;
                        double fy = y + 0.5;
                        double l = ((v[j] - v[k]) * (fx - u[k]) + (u[k] - u[j]) * (fy - v[k])) / den;
                        double e = ((v[k] - v[i]) * (fx - u[k]) + (u[i] - u[k]) * (fy - v[k])) / den;
                        double n = 1.0 - l - e;
                        if (!(l < -0.02) && !(e < -0.02) && !(n < -0.02)) {
                           done[o] = true;
                           double w = weight.applyAsDouble(q.pos[i].x * l + q.pos[j].x * e + q.pos[k].x * n, q.pos[i].y * l + q.pos[j].y * e + q.pos[k].y * n);
                           if (w > 0.0) {
                              px[o] = ArtCapes.mix(px[o], b.art.px[o] == 0 ? px[o] : b.art.px[o], Math.min(1.0, w));
                           }
                        }
                     }
                  }
               }
            }
         }
      }

      if (rim != 0) {
         int[] copy = (int[])px.clone();

         for (int y = 2; y < 526; y++) {
            for (int xx = 2; xx < 766; xx++) {
               int o = y * 768 + xx;
               if (copy[o] != 0) {
                  if (copy[o - 1] == 0 || copy[o + 1] == 0 || copy[o - 768] == 0 || copy[o + 768] == 0) {
                     px[o] = ArtCapes.mix(px[o], rim, 0.8);
                  } else if (copy[o - 2] == 0 || copy[o + 2] == 0 || copy[o - 1536] == 0 || copy[o + 1536] == 0) {
                     px[o] = ArtCapes.mix(px[o], rim, 0.45);
                  }
               }
            }
         }
      }

      return made(a, px, null, 0, light, lit);
   }

   private static Sculpt.Made made(RealWings.Sheet s, int[] px, Integer dye, int base, int light, boolean lit) {
      if (dye != null) {
         boolean pale = Math.max(base >> 16 & 0xFF, Math.max(base >> 8 & 0xFF, base & 0xFF))
               - Math.min(base >> 16 & 0xFF, Math.min(base >> 8 & 0xFF, base & 0xFF))
            < 38;

         for (int i = 0; i < px.length; i++) {
            if (px[i] != 0) {
               double v = Math.max(px[i] >> 16 & 0xFF, Math.max(px[i] >> 8 & 0xFF, px[i] & 0xFF)) / 255.0;
               int c = Cosmetics.dyePixel(pale ? shade(px[i], v * v) : px[i], base, dye);
               px[i] = pale ? ArtCapes.mix(c, -1, 0.35 * smooth(0.93, 1.0, v)) : c;
            }
         }
      }

      float[] all = s.array();
      int size = 36;
      int n = all.length / size;
      int dim = 0;
      boolean[] hot = new boolean[n];

      for (int q = 0; q < n; q++) {
         hot[q] = lit || bright(s.glow.px, px, all, q * size);
         if (!hot[q]) {
            dim++;
         }
      }

      List<Mold.Part> parts = new ArrayList<>();

      for (int side = 0; side < 2; side++) {
         for (int g = 0; g < 2; g++) {
            int count = g == 0 ? dim : n - dim;
            if (count != 0) {
               float[] v = new float[count * size];
               int o = 0;

               for (int qx = 0; qx < n; qx++) {
                  if (hot[qx] == (g == 1)) {
                     for (int k = 0; k < 4; k++) {
                        int from = qx * size + (side == 0 ? k : 3 - k) * 9;
                        System.arraycopy(all, from, v, o, 9);
                        v[o + 3] = v[o + 3] / 768.0F;
                        v[o + 4] = v[o + 4] / 528.0F;
                        if (side == 1) {
                           v[o] = -v[o];
                           v[o + 5] = -v[o + 5];
                        }

                        o += 9;
                     }
                  }
               }

               parts.add(new Mold.Part(side == 0 ? "left" : "right", g == 1, false, false, v));
            }
         }
      }

      int[] mask = null;
      if (light != 0) {
         mask = new int[px.length];

         for (int ix = 0; ix < px.length; ix++) {
            if (px[ix] != 0) {
               int gx = s.glow.px[ix] & 0xFF;
               double v = Math.max(px[ix] >> 16 & 0xFF, Math.max(px[ix] >> 8 & 0xFF, px[ix] & 0xFF)) / 255.0;
               mask[ix] = light == 1
                  ? gx
                  : (
                     light == 3
                        ? (int)Math.round(255.0 * (1.0 - 0.72 * v))
                        : (int)Math.round(255.0 * Math.max(gx / 255.0 * 0.8, Math.pow(Math.max(0.0, (v - 0.55) / 0.45), 1.6)))
                  );
            }
         }
      }

      return new Sculpt.Made(new Mold.Model(768, 528, px, parts), mask);
   }

   private static boolean bright(int[] glow, int[] px, float[] v, int at) {
      double sum = 0.0;
      int n = 0;

      for (int i = 0; i < 25; i++) {
         float a = (i % 5 + 0.5F) / 5.0F;
         float b = (i / 5 + 0.5F) / 5.0F;
         float x = 0.0F;
         float y = 0.0F;

         for (int k = 0; k < 4; k++) {
            float w = (k != 0 && k != 3 ? a : 1.0F - a) * (k < 2 ? 1.0F - b : b);
            x += v[at + k * 9 + 3] * w;
            y += v[at + k * 9 + 4] * w;
         }

         int o = Math.min(527, (int)y) * 768 + Math.min(767, (int)x);
         if (px[o] != 0) {
            sum += (glow[o] & 0xFF) / 255.0;
            n++;
         }
      }

      return n > 0 && sum / n > 0.34;
   }

   private static RealWings.V v(double x, double y, double z) {
      return new RealWings.V(x, y, z);
   }

   private static RealWings.V between(RealWings.V a, RealWings.V b, double t) {
      return new RealWings.V(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t, a.z + (b.z - a.z) * t);
   }

   private static RealWings.V path(RealWings.V[] p, double t) {
      double f = Math.max(0.0, Math.min(1.0, t)) * (p.length - 1);
      int i = Math.min(p.length - 2, (int)f);
      double u = f - i;
      double u2 = u * u;
      double u3 = u2 * u;
      RealWings.V b = p[i];
      RealWings.V c = p[i + 1];
      RealWings.V a = i > 0 ? p[i - 1] : b.mul(2.0).sub(c);
      RealWings.V d = i + 2 < p.length ? p[i + 2] : c.mul(2.0).sub(b);
      double k0 = -0.5 * u3 + u2 - 0.5 * u;
      double k1 = 1.5 * u3 - 2.5 * u2 + 1.0;
      double k2 = -1.5 * u3 + 2.0 * u2 + 0.5 * u;
      double k3 = 0.5 * u3 - 0.5 * u2;
      return a.mul(k0).add(b, k1).add(c, k2).add(d, k3);
   }

   private static double three(double a, double b, double c, double t) {
      double u = 1.0 - t;
      double m = 2.0 * b - 0.5 * (a + c);
      return u * u * a + 2.0 * u * t * m + t * t * c;
   }

   private static RealWings.Pose spread() {
      return new RealWings.Pose(
         new RealWings.V[]{v(0.2, 1.2, 0.1), v(2.4, -3.2, 0.9), v(5.8, -8.2, 1.3), v(9.4, -10.2, 0.9), v(11.8, -9.0, 0.2)},
         new double[]{88.0, 74.0, 30.0},
         new double[]{7.0, 12.4, 9.4},
         10.0,
         22,
         1.35
      );
   }

   private static RealWings.Pose raised() {
      return new RealWings.Pose(
         new RealWings.V[]{v(0.2, 2.6, 0.1), v(1.8, -0.6, 0.9), v(3.4, -4.0, 1.3), v(4.6, -7.0, 1.0), v(5.0, -9.0, 0.4)},
         new double[]{58.0, -6.0, -76.0},
         new double[]{6.4, 12.4, 8.8},
         -16.0,
         22,
         1.35
      );
   }

   private static void feathers(RealWings.Sheet s, RealWings.Pose pose, RealWings.Plume plume) {
      for (int i = 0; i < pose.count; i++) {
         quill(s, pose, plume, 0, i, lerp(0.04, 1.0, i / (pose.count - 1.0)), 1.0, 0.0, pose.width, 0.0, 5, 2, 1.0);
      }

      for (int i = 0; i < 20; i++) {
         quill(s, pose, plume, 1, i, lerp(0.03, 0.97, i / 19.0), 0.47, 5.0, 1.3, 0.42, 3, 2, 1.0);
      }

      for (int i = 0; i < 22; i++) {
         quill(s, pose, plume, 2, i, lerp(0.02, 0.97, i / 21.0), 0.29, 9.0, 1.15, 0.68, 2, 2, 1.0);
      }

      for (int i = 0; i < 24; i++) {
         quill(s, pose, plume, 3, i, lerp(0.02, 0.98, i / 23.0), 0.18, 13.0, 1.0, 0.88, 2, 1, 1.0);
      }

      for (int i = 0; i < 26; i++) {
         quill(s, pose, plume, 4, i, lerp(0.0, 0.99, i / 25.0), 0.105, 16.0, 0.86, 1.0, 1, 1, 1.0);
      }

      for (int i = 0; i < 18; i++) {
         quill(s, pose, plume, 1, 40 + i, lerp(0.03, 0.97, i / 17.0), 0.43, 4.0, 1.4, -0.34, 3, 1, -1.0);
      }

      for (int i = 0; i < 20; i++) {
         quill(s, pose, plume, 3, 40 + i, lerp(0.02, 0.98, i / 19.0), 0.2, 8.0, 1.15, -0.62, 2, 1, -1.0);
      }

      for (int i = 0; i < 3; i++) {
         quill(s, pose, plume, 2, 60 + i, 0.62 + 0.035 * i, 0.33 - 0.05 * i, -22 - 5 * i, 1.1, 1.0 + 0.08 * i, 2, 2, 1.0);
      }

      RealWings.Patch p = s.patch(3.2, 20.0, (u, w, light) -> {
         double row = w * 34.0;
         double col = u * 7.0 + Math.floor(row) % 2.0 * 0.5;
         double fr = frac(row);
         double fc = frac(col) - 0.5;
         RealWings.Feather f = new RealWings.Feather();
         f.row = 4;
         f.k = w;
         f.len = 1.0;
         f.seed = (int)Math.floor(row) * 13 + (int)Math.floor(col);
         RealWings.V q = path(pose.arm, w);
         f.spine = new RealWings.V[]{q, q};
         int c = plume.tint.at(f, 0.4 + 0.5 * fr, fc * 1.6, light);
         return tone(plume, c, 0.86 + 0.3 * fr - 0.5 * Math.abs(fc) * fr + 0.1 * (hash(f.seed, 3, 5) - 0.5));
      });
      s.tube(p, pose.arm, new double[]{0.95, 1.05, 1.0, 0.75, 0.35}, 12, 8);
   }

   private static void quill(
      RealWings.Sheet s,
      RealWings.Pose pose,
      RealWings.Plume plume,
      int row,
      int nr,
      double t,
      double size,
      double turn,
      double width,
      double lift,
      int seg,
      int cols,
      double side
   ) {
      RealWings.Feather f = new RealWings.Feather();
      f.row = row;
      f.k = t;
      f.seed = row * 101 + nr * 7 + 3;
      double j1 = hash(f.seed, 1, 9) - 0.5;
      double j2 = hash(f.seed, 2, 9) - 0.5;
      double ang = three(pose.angle[0], pose.angle[1], pose.angle[2], t) - turn + j1 * 3.0;
      f.len = three(pose.length[0], pose.length[1], pose.length[2], t) * size * (1.0 + j2 * 0.07);
      boolean hand = t > 0.52;
      double wide = width * (row == 0 && hand ? 0.94 : 1.0);
      f.left = wide * (row == 0 ? (hand ? 0.62 : 0.85) : 0.95);
      f.right = wide * (row == 0 ? (hand ? 1.2 : 1.05) : 0.95);
      int steps = 6;
      f.spine = new RealWings.V[steps + 1];
      double back = (row == 0 ? 0.2 : 0.1) + (row == 4 ? 0.35 : 0.0);
      double bend = pose.bend * (row == 0 ? 1.0 : 0.6);
      double a0 = Math.toRadians(ang);
      RealWings.V pos = path(pose.arm, t).add(v(Math.cos(a0), Math.sin(a0), 0.0), -back).add(v(0.0, 0.0, lift));

      for (int i = 0; i <= steps; i++) {
         double k = (double)i / steps;
         double a = Math.toRadians(ang + bend * (k - 0.2));
         f.spine[i] = pos;
         double dz = row == 0 ? -0.1 + 0.3 * k * k : (side > 0.0 ? 0.05 - 0.16 * k : -0.04 + 0.12 * k);
         pos = pos.add(v(Math.cos(a), Math.sin(a), dz), f.len / steps);
      }

      RealWings.Patch p = s.patch(f.left + f.right, f.len, (u, w, light) -> paintFeather(plume, f, u, w, light));
      RealWings.V[][] g = new RealWings.V[seg + 1][cols + 1];
      double mid = f.left / (f.left + f.right);
      double tilt = row == 0 ? 0.2 : 0.16;
      double camber = cols == 2 ? 0.16 : 0.0;

      for (int i = 0; i <= seg; i++) {
         double k = (double)i / seg;
         RealWings.V dir = f.at(Math.min(1.0, k + 0.05)).sub(f.at(Math.max(0.0, k - 0.05)));
         RealWings.V across = v(-dir.y, dir.x, 0.0).norm().add(v(0.0, 0.0, tilt));

         for (int q = 0; q <= cols; q++) {
            double o = q == 0 ? -f.left : (q == cols ? f.right : 0.0);
            g[i][q] = f.at(k).add(across, o).add(v(0.0, 0.0, -camber * Math.abs(o) * side));
         }
      }

      s.grid(p, g, side, cols == 2 ? new double[]{0.0, mid, 1.0} : null);
   }

   private static int paintFeather(RealWings.Plume plume, RealWings.Feather f, double u, double s, double[] light) {
      double x = u * (f.left + f.right) - f.left;
      boolean lead = x < 0.0;
      boolean hand = f.row == 0 && f.k > 0.52;
      double half = lead ? f.left : f.right;
      double l = Math.abs(x) / half;
      double p;
      if (plume.shape == 1) {
         p = Math.pow(Math.sin(Math.PI * Math.pow(Math.min(1.0, s * 0.96 + 0.04), 0.72)), 0.85) * (1.0 - 0.06 * saw(s * f.len * 2.4));
         if (s < 0.07) {
            p = 0.09;
         }
      } else if (plume.shape == 2) {
         p = Math.min(1.0, 0.22 + s * 1.5) * Math.pow(Math.max(0.0, 1.0 - Math.pow(Math.max(0.0, (s - 0.5) / 0.5), 3.2)), 0.5);
         if (s > 0.9 && l < (s - 0.9) * 3.4) {
            return 0;
         }
      } else {
         double tip = f.row == 0 && !hand ? 0.68 : 0.5;
         p = Math.min(1.0, 0.3 + s * 3.2) * Math.pow(Math.max(0.0, 1.0 - Math.pow(Math.max(0.0, (s - tip) / (1.0 - tip)), hand ? 1.9 : 2.6)), 0.62);
      }

      if (!(l > p) && !(p <= 0.0)) {
         double rel = l / p;
         double along = s * f.len;
         double root = along - l * half * 1.15;
         int side = lead ? 1 : 2;
         if (plume.shape == 0 && s > 0.12) {
            int cell = (int)Math.floor(root / 0.9);
            double where = (cell + 0.25 + 0.5 * hash(cell, f.seed, side)) * 0.9;
            if (hash(cell, f.seed, side + 4) > (f.row == 0 ? 0.62 : 0.74)) {
               double gap = (rel - 0.6) * 0.22 * (0.5 + hash(cell, f.seed, side + 8));
               if (gap > 0.0 && Math.abs(root - where) < gap) {
                  return 0;
               }
            }
         }

         int c = plume.tint.at(f, s, lead ? -rel : rel, light);
         double lum = 1.0;
         if (plume.shape == 1) {
            double vein = saw(root * 1.15);
            lum += 0.1 * (ArtCapes.fbm(x * 2.0 + f.seed, along * 2.0, 5) - 0.5) - (vein > 0.86 ? 0.16 : 0.0) + 0.08 * (1.0 - rel);
         } else {
            double fine = noise(root * 7.5, f.seed * 3 + side);
            double wide = noise(root * 2.1, f.seed * 5 + side);
            lum += plume.shape == 2 ? 0.1 * (fine - 0.5) : 0.24 * (fine - 0.5) + 0.16 * (wide - 0.5);
         }

         lum -= 0.34 * (1.0 - smooth(0.0, 0.55, s));
         lum += 0.12 * smooth(0.55, 1.0, s);
         lum -= 0.22 * smooth(0.45, 0.92, rel);
         if (rel > 0.93 && plume.shape != 1) {
            lum += 0.22;
         }

         if (lead) {
            lum += 0.07;
         }

         double q = Math.max(0.035, (f.row == 0 ? 0.13 : 0.09) * (1.0 - s * 0.75));
         if (Math.abs(x) < q && s < 0.96) {
            return ArtCapes.mix(c, tone(plume, plume.quill, lead ? 1.1 : 0.9), 0.75);
         } else {
            if (x > 0.0 && x < q * 2.4 && plume.shape != 2) {
               lum -= 0.16;
            }

            return tone(plume, c, lum);
         }
      } else {
         return 0;
      }
   }

   private static int tone(RealWings.Plume p, int c, double lum) {
      double d = (lum - 1.0) * p.contrast;
      return d < 0.0 ? ArtCapes.mix(c, p.shadow, Math.min(0.95, -d)) : ArtCapes.mix(c, p.sheen, Math.min(0.9, d));
   }

   private static void dragon(RealWings.Sheet s, RealWings.Skin k) {
      RealWings.V shoulder = v(0.1, 1.0, 0.2);
      RealWings.V elbow = v(4.6, -3.4, 1.5);
      RealWings.V wrist = v(7.6, -10.6, 0.9);
      RealWings.V[][] fingers = new RealWings.V[][]{
         {wrist, v(12.2, -11.6, 1.5), v(17.8, -7.6, 0.6)},
         {wrist, v(13.0, -7.4, 2.1), v(17.0, 0.4, 1.2)},
         {wrist, v(11.2, -4.4, 2.3), v(12.6, 6.0, 1.5)},
         {wrist, v(8.0, -2.6, 2.2), v(7.2, 9.0, 1.5)}
      };
      RealWings.V[] arm = new RealWings.V[]{shoulder, v(2.6, -1.0, 1.1), elbow, v(5.6, -7.2, 1.5), wrist};
      RealWings.V[] flank = new RealWings.V[]{shoulder, v(0.5, 4.2, 0.9), v(1.0, 8.0, 0.8)};

      for (int i = 0; i + 1 < fingers.length; i++) {
         membrane(s, k, fingers[i], fingers[i + 1], null, i);
      }

      membrane(s, k, fingers[3], flank, arm, 3);
      RealWings.V[][] g = new RealWings.V[7][4];

      for (int i = 0; i < 7; i++) {
         double t = i / 6.0;
         double bow = Math.sin(Math.PI * t);
         RealWings.V a = path(arm, t);
         RealWings.V b = between(shoulder, wrist, t).add(v(-0.9 * bow, -0.5 * bow, 0.0));

         for (int j = 0; j < 4; j++) {
            g[i][j] = between(a, b, j / 3.0).add(v(0.0, 0.0, 0.5 * Math.sin(Math.PI * j / 3.0) * bow));
         }
      }

      s.grid(s.patch(3.4, 13.0, (u, w, light) -> skin(k, u * 0.5 + 0.2, w, u * 3.4, w * 13.0, 9, light)), g, 1.0, null);
      s.tube(s.patch(3.6, 15.0, (u, w, light) -> bone(k, u, w, 22.0)), arm, new double[]{1.05, 0.9, 0.95, 0.72, 0.85}, 12, 8);
      RealWings.Patch thin = s.patch(2.2, 14.0, (u, w, light) -> bone(k, u, w, 15.0));

      for (RealWings.V[] f : fingers) {
         s.tube(thin, f, new double[]{0.62, 0.42, 0.36, 0.25, 0.1}, 9, 6);
      }

      RealWings.Patch horn = s.patch(1.6, 3.2, (u, w, light) -> {
         double ring = 0.5 + 0.5 * Math.sin(w * 46.0 + 2.0 * noise(u * 6.0, 4));
         int c = ArtCapes.mix(ArtCapes.mix(k.bone, k.claw, smooth(0.05, 0.5, w)), -1, 0.3 * Math.pow(Math.max(0.0, Math.sin(u * Math.PI * 2.0)), 4.0));
         return ArtCapes.mix(c, -16777216, 0.22 * ring * (1.0 - w));
      });
      s.tube(
         horn, new RealWings.V[]{wrist.add(v(0.1, 0.4, 0.0)), wrist.add(v(-0.5, -1.4, 0.3)), wrist.add(v(0.4, -3.4, 0.2))}, new double[]{0.85, 0.5, 0.02}, 6, 6
      );
      s.tube(
         horn, new RealWings.V[]{elbow.add(v(0.2, 0.2, 0.3)), elbow.add(v(0.9, 0.5, 1.5)), elbow.add(v(1.9, 0.2, 2.6))}, new double[]{0.75, 0.4, 0.02}, 5, 6
      );

      for (RealWings.V[] f : fingers) {
         RealWings.V end = f[2];
         RealWings.V dir = f[2].sub(f[1]).norm();
         s.tube(horn, new RealWings.V[]{end.add(dir, -0.5), end.add(dir, 0.8), end.add(dir, 1.7).add(v(0.0, 0.35, -0.5))}, new double[]{0.34, 0.2, 0.01}, 4, 5);
      }
   }

   private static void membrane(RealWings.Sheet s, RealWings.Skin k, RealWings.V[] a, RealWings.V[] b, RealWings.V[] top, int nr) {
      int n = 10;
      int m = 8;
      RealWings.V[][] g = new RealWings.V[n + 1][m + 1];

      for (int i = 0; i <= n; i++) {
         for (int j = 0; j <= m; j++) {
            double u = (double)j / m;
            double arc = Math.sin(Math.PI * u);
            double r = (double)i / n * (1.0 - 0.17 * Math.pow(Math.max(0.0, arc), 0.8));
            RealWings.V p = between(path(a, r), path(b, r), u);
            if (top != null) {
               p = p.add(path(top, 1.0 - u).sub(between(path(a, 0.0), path(b, 0.0), u)), 1.0 - r);
            }

            g[i][j] = p.add(v(0.0, 0.0, -1.15 * arc * Math.sin(Math.PI * Math.min(1.0, r * 0.8 + 0.12))));
         }
      }

      double wide = a[2].sub(b[2]).len();
      double tall = 12.0;
      RealWings.Patch p = s.patch(Math.max(6.0, wide * 0.95), tall, (u, w, light) -> {
         if (k.style == 2) {
            double rag = 0.1 * ArtCapes.fbm(u * 9.0, nr * 3, 31) + 0.12 * Math.pow(noise(u * 17.0 + nr * 9, 8), 3.0);
            if (w > 1.0 - rag) {
               return 0;
            }

            if (w > 0.45 && ArtCapes.fbm(u * 5.0 + nr * 7, w * 6.0, 77) > 0.77) {
               return 0;
            }
         }

         return skin(k, u, w, (u - 0.5) * lerp(1.0, wide, w), w * tall, nr, light);
      });
      s.grid(p, g, 1.0, null);
   }

   private static int skin(RealWings.Skin k, double u, double w, double x, double y, int nr, double[] light) {
      double edge = Math.min(u, 1.0 - u);
      double mid = smooth(0.0, 0.5, edge);
      double n = ArtCapes.fbm(x * 0.55 + nr * 11, y * 0.45, k.seed);
      double fine = ArtCapes.fbm(x * 2.6 + nr * 5, y * 2.2, k.seed + 1);
      int c = ArtCapes.mix(k.deep, k.lit, Math.max(0.0, Math.min(1.0, 0.08 + 0.62 * mid * smooth(0.0, 0.7, w) + 0.65 * (n - 0.5))));
      double fold = Math.sin(w * 60.0 + 5.0 * n + u * 8.0) * (1.0 - smooth(0.02, 0.22, edge));
      c = shade(c, 1.0 + 0.16 * fold + 0.34 * (fine - 0.5) - 0.28 * (1.0 - smooth(0.0, 0.1, edge)) - 0.25 * (1.0 - smooth(0.0, 0.18, w)));
      if (k.style == 1) {
         double d = cracks(x * 0.62 + nr * 13, y * 0.62, k.seed);
         double hot = 1.0 - smooth(0.0, 0.1, d);
         double warm = 1.0 - smooth(0.02, 0.34, d);
         double heat = 0.35 + 0.65 * smooth(0.1, 0.9, w * 0.6 + n * 0.6);
         c = ArtCapes.mix(c, k.hot, 0.42 * warm * heat);
         c = ArtCapes.mix(c, ArtCapes.mix(k.hot, -2880, 0.55 * hot), hot * heat);
         light[0] = Math.max(hot * heat, 0.22 * warm * heat);
      } else {
         double wx = x + 1.6 * (ArtCapes.fbm(x * 0.5 + 3.0, y * 0.5 + nr, k.seed + 2) - 0.5);
         double wy = y + 1.8 * (ArtCapes.fbm(x * 0.5 + 9.0, y * 0.5, k.seed + 3) - 0.5);
         double v1 = 1.0 - Math.abs(ArtCapes.fbm(wx * 0.62 + nr * 4, wy * 0.22, k.seed + 4) - 0.5) * 2.0;
         double v2 = 1.0 - Math.abs(ArtCapes.fbm(wx * 1.5, wy * 0.8 + nr, k.seed + 5) - 0.5) * 2.0;
         c = ArtCapes.mix(c, k.vein, 0.62 * Math.max(smooth(0.93, 0.985, v1), 0.55 * smooth(0.95, 0.99, v2)));
         if (k.style == 3) {
            double frost = smooth(0.62, 0.8, ArtCapes.fbm(x * 1.7, y * 1.7, k.seed + 9)) * smooth(0.2, 1.0, w);
            c = ArtCapes.mix(c, -852737, 0.6 * frost);
            light[0] = 0.4 * frost;
         }
      }

      return w > 0.975 ? shade(ArtCapes.mix(c, k.lit, 0.4), 1.15) : c;
   }

   private static int bone(RealWings.Skin k, double u, double w, double rows) {
      double row = w * rows * 1.6;
      double col = u * 8.0 + Math.floor(row) % 2.0 * 0.5;
      double fr = frac(row);
      double fc = frac(col) - 0.5;
      double scale = 1.0 - smooth(0.25, 0.62, Math.hypot(fc * 1.15, fr - 0.35));
      int c = shade(k.bone, 0.72 + 0.42 * scale + 0.35 * (ArtCapes.fbm(u * 8.0, w * 30.0, k.seed + 6) - 0.5));
      return ArtCapes.mix(c, -1, 0.16 * Math.pow(scale, 3.0));
   }

   private static double cracks(double x, double y, int seed) {
      double ax = x + 0.5 * (ArtCapes.fbm(x * 1.3, y * 1.3, seed + 21) - 0.5);
      double ay = y + 0.5 * (ArtCapes.fbm(x * 1.3 + 7.0, y * 1.3, seed + 22) - 0.5);
      int cx = (int)Math.floor(ax);
      int cy = (int)Math.floor(ay);
      double a = 9.0;
      double b = 9.0;

      for (int i = -1; i <= 1; i++) {
         for (int j = -1; j <= 1; j++) {
            double px = cx + i + 0.15 + 0.7 * hash(cx + i, cy + j, seed);
            double py = cy + j + 0.15 + 0.7 * hash(cx + i, cy + j, seed + 1);
            double d = Math.hypot(px - ax, py - ay);
            if (d < a) {
               b = a;
               a = d;
            } else if (d < b) {
               b = d;
            }
         }
      }

      return b - a;
   }

   private static void butterfly(RealWings.Sheet s, RealWings.Lepid k) {
      double[][] fore = new double[][]{
         {-84.0, 3.0}, {-74.0, 11.5}, {-62.0, 16.2}, {-50.0, 17.6}, {-38.0, 16.2}, {-24.0, 14.2}, {-10.0, 13.2}, {4.0, 11.6}, {18.0, 7.0}, {28.0, 2.0}
      };
      double[][] hind = k.style == 0
         ? new double[][]{
            {-16.0, 4.0},
            {0.0, 10.6},
            {14.0, 12.6},
            {30.0, 13.0},
            {44.0, 12.8},
            {54.0, 14.2},
            {62.0, 15.6},
            {68.0, 12.0},
            {78.0, 8.6},
            {90.0, 5.0},
            {100.0, 2.0}
         }
         : new double[][]{
            {-16.0, 4.0}, {0.0, 9.6}, {14.0, 11.6}, {28.0, 11.6}, {40.0, 11.2}, {50.0, 13.4}, {57.0, 17.6}, {63.0, 13.8}, {72.0, 8.6}, {86.0, 5.0}, {98.0, 2.0}
         };
      plate(s, k, hind, 0.35, 0.9, 1);
      plate(s, k, fore, 0.95, 1.7, 0);
      RealWings.Patch body = s.patch(1.6, 6.0, (u, w, light) -> shade(k.rim, 0.9 + 0.5 * noise(w * 30.0 + u * 4.0, 3)));
      s.tube(body, new RealWings.V[]{v(0.0, -2.4, 0.5), v(0.25, 0.2, 0.8), v(0.0, 3.4, 0.5)}, new double[]{0.25, 0.75, 0.2}, 6, 6);
   }

   private static void plate(RealWings.Sheet s, RealWings.Lepid k, double[][] out, double z, double cup, int nr) {
      double a0 = out[0][0];
      double a1 = out[out.length - 1][0];
      int n = 8;
      int m = 14;
      RealWings.V[][] g = new RealWings.V[n + 1][m + 1];

      for (int j = 0; j <= m; j++) {
         double ang = lerp(a0, a1, (double)j / m);
         double far = outline(out, ang);
         double a = Math.toRadians(ang);

         for (int i = 0; i <= n; i++) {
            double r = far * i / n;
            double f = r / 17.0;
            g[i][j] = v(
               r * Math.cos(a) + 0.2,
               r * Math.sin(a) + (nr == 0 ? -0.6 : 0.6),
               z + cup * Math.sin(Math.PI * Math.min(1.0, f * 0.8)) + 0.4 * (j % 2 == 0 ? f : -f)
            );
         }
      }

      RealWings.Patch p = s.patch(nr == 0 ? 22.0 : 17.0, nr == 0 ? 17.0 : 14.0, (u, w, light) -> {
         double angx = lerp(a0, a1, u);
         double rx = w * outline(out, angx);
         double ax = Math.toRadians(angx);
         return scales(k, Math.toRadians(a1 - a0), u, w, rx, rx * Math.cos(ax), rx * Math.sin(ax), nr, light);
      });
      s.grid(p, g, 1.0, null);
   }

   private static double outline(double[][] o, double ang) {
      for (int i = 0; i + 1 < o.length; i++) {
         if (ang <= o[i + 1][0]) {
            double t = (ang - o[i][0]) / (o[i + 1][0] - o[i][0]);
            double p0 = o[Math.max(0, i - 1)][1];
            double p1 = o[i][1];
            double p2 = o[i + 1][1];
            double p3 = o[Math.min(o.length - 1, i + 2)][1];
            return 0.5 * (2.0 * p1 + (p2 - p0) * t + (2.0 * p0 - 5.0 * p1 + 4.0 * p2 - p3) * t * t + (3.0 * p1 - p0 - 3.0 * p2 + p3) * t * t * t);
         }
      }

      return o[o.length - 1][1];
   }

   private static int scales(RealWings.Lepid k, double arc, double u, double w, double r, double x, double y, int nr, double[] light) {
      double veins = nr == 0 ? 8.0 : 7.0;
      double vu = u * veins + 0.18 * Math.sin(w * 5.0 + u * 9.0);
      double cell = Math.floor(vu);
      double gap = r * arc / veins;
      double fv = Math.abs(vu - Math.round(vu)) * gap;
      double rim = 1.0 - w;
      double side = Math.min(u, 1.0 - u) * r * arc;
      if (w > 1.0 - 0.028 * Math.abs(Math.sin(Math.PI * vu))) {
         return 0;
      } else {
         double n = ArtCapes.fbm(x * 0.9, y * 0.9, 61 + nr);
         double dust = ArtCapes.fbm(x * 7.0, y * 7.0, 62);
         int c = ArtCapes.mix(k.inner, k.outer, smooth(0.15, 0.85, w + 0.35 * (n - 0.5)));
         double line = k.style == 1 ? 0.07 : 0.12 + 0.1 * w;
         double disc = Math.abs(w - 0.46 - 0.05 * Math.cos(vu * Math.PI)) * 14.0;
         double vein = Math.max(1.0 - smooth(line, line + 0.1, fv), disc < 0.16 && u > 0.12 && u < 0.8 ? 0.9 : 0.0);
         double border = smooth(0.0, 0.05, 0.17 + 0.07 * n + 0.05 * Math.cos(vu * Math.PI * 2.0) - rim);
         if (nr == 0) {
            border = Math.max(border, (1.0 - smooth(0.35, 0.9, side)) * smooth(0.05, 0.3, w));
         }

         c = shade(c, 1.0 + 0.3 * (dust - 0.5) + 0.14 * smooth(0.0, 0.5, gap < 0.01 ? 0.0 : fv / gap));
         if (k.style == 0) {
            c = ArtCapes.mix(c, k.rim, Math.max(vein, border));

            for (int q = 0; q < 2; q++) {
               double cu = frac(q == 0 ? vu * 2.0 : vu) - 0.5;
               double size = q == 0 ? 0.22 : 0.34;
               double d = Math.hypot(cu * gap / (q == 0 ? 2 : 1), (w - (q == 0 ? 0.945 : 0.875)) * 16.0);
               if (border > 0.4) {
                  c = ArtCapes.mix(c, k.dots, 1.0 - smooth(size - 0.08, size + 0.04, d));
               }
            }
         } else if (k.style == 1) {
            double hue = 0.5 + 0.5 * Math.sin(w * 7.0 + u * 5.0 + 3.0 * n);
            double hem = 1.0 - smooth(0.03, 0.1, rim);
            c = ArtCapes.mix(c, -15116, 0.34 * hue);
            c = ArtCapes.mix(c, -1, 0.3 * smooth(0.45, 0.0, w));
            c = ArtCapes.mix(c, k.vein, 0.85 * vein);
            c = ArtCapes.mix(c, k.dots, 0.8 * hem);
            boolean star = hash((int)Math.floor(x * 5.0), (int)Math.floor(y * 5.0), 17) > 0.985;
            if (star) {
               c = -1;
            }

            light[0] = star ? 1.0 : Math.max(0.7 * vein, Math.max(0.9 * hem, 0.15 * hue));
         } else {
            double jag = Math.abs(fv - 0.25 * Math.abs(saw(w * 16.0 + cell * 3.0) - 0.5));
            double bolt = 1.0 - smooth(0.04, 0.16, jag);
            double halo = 1.0 - smooth(0.1, 1.0, jag);
            double crack = 1.0 - smooth(0.0, 0.07, cracks(x * 0.75, y * 0.75, 90));
            c = ArtCapes.mix(c, k.vein, 0.5 * halo + 0.35 * crack);
            c = ArtCapes.mix(c, -1, Math.max(bolt, 0.5 * crack));
            c = ArtCapes.mix(c, k.vein, 1.0 - smooth(0.02, 0.06, rim));
            light[0] = Math.max(bolt, Math.max(0.35 * halo, 0.5 * crack));
         }

         return c;
      }
   }

   private static void crystals(RealWings.Sheet s, int color, int bright, int deep, int seed) {
      RealWings.Patch[] looks = new RealWings.Patch[4];

      for (int i = 0; i < looks.length; i++) {
         final int ii = i;
         looks[i] = s.patch(7.0, 15.0, (u, w, light) -> facet(color, bright, deep, u, w, seed + ii * 5, light));
      }

      double[][] fan = new double[][]{
         {-80.0, 12.6, 1.0},
         {-64.0, 15.2, 1.2},
         {-47.0, 16.6, 1.35},
         {-30.0, 15.8, 1.3},
         {-13.0, 13.6, 1.2},
         {4.0, 11.4, 1.1},
         {21.0, 9.6, 1.0},
         {38.0, 8.2, 0.9},
         {56.0, 6.8, 0.8}
      };

      for (int i = 0; i < fan.length; i++) {
         for (int q = 0; q < 3; q++) {
            double a = Math.toRadians(fan[i][0] + (q == 0 ? 0.0 : (q == 1 ? 8.5 : -5.0)) + 3.0 * (hash(i, q, seed) - 0.5));
            double len = fan[i][1] * (q == 0 ? 1.0 : (q == 1 ? 0.68 : 0.42)) * (0.94 + 0.12 * hash(i, q + 3, seed));
            double size = fan[i][2] * (q == 0 ? 1.0 : (q == 1 ? 0.8 : 0.62));
            RealWings.V dir = v(Math.cos(a), Math.sin(a), q == 0 ? 0.1 : (q == 1 ? 0.02 : 0.24));
            s.shard(
               looks[(i + q) % 4], v(0.9, 0.6, q * 0.35).add(dir, 0.4 + q * 0.3), dir, len, size, 0.75, 6, 0.28 + 0.14 * hash(i, q + 7, seed), hash(i, q, 5)
            );
         }
      }

      for (int i = 0; i < 5; i++) {
         s.shard(looks[i % 4], v(0.5, 0.6, 0.4), v(Math.cos(i * 1.3) * 0.8 + 0.3, Math.sin(i * 1.3), 0.9), 3.1, 0.85, 1.0, 6, 0.4, i);
      }
   }

   private static int facet(int color, int bright, int deep, double u, double w, int seed, double[] light) {
      double side = u * 6.0;
      double f = frac(side);
      double tone = 0.5 + 0.5 * hash((int)Math.floor(side), 1, seed);
      int c = ArtCapes.mix(deep, color, smooth(0.0, 0.55, w) * 0.75 + 0.35 * (tone - 0.5) + 0.2);
      c = shade(ArtCapes.mix(c, bright, 0.75 * smooth(0.5, 1.0, w) * tone), 0.6 + 0.28 * smooth(0.0, 0.5, w) + 0.42 * (tone - 0.5));
      double n = ArtCapes.fbm(u * 10.0, w * 9.0, seed);
      double d = cracks(u * 5.0 + seed, w * 6.0, seed);
      c = shade(c, 0.94 + 0.34 * (n - 0.5) + 0.12 * (tone - 0.5));
      c = ArtCapes.mix(c, bright, 0.42 * (1.0 - smooth(0.0, 0.05, d)) * smooth(0.5, 0.62, n));
      double band = 1.0 - smooth(0.03, 0.09, Math.abs(frac(w * 1.3 + f * 0.35 + tone) - 0.5));
      double rim = 1.0 - smooth(0.02, 0.075, Math.min(f, 1.0 - f));
      c = ArtCapes.mix(c, -1, 0.4 * band * tone);
      light[0] = Math.max(0.55 * rim, 0.45 * band * tone) + 0.25 * smooth(0.8, 1.0, w);
      return ArtCapes.mix(c, -1, 0.72 * rim);
   }

   private static void machine(RealWings.Sheet s, int metal, int dark, int lamp) {
      RealWings.V[] line = new RealWings.V[]{v(0.2, 1.0, 0.2), v(2.8, -3.2, 0.9), v(6.0, -8.0, 1.2), v(9.4, -9.6, 0.9), v(11.4, -8.6, 0.4)};
      RealWings.Patch[] blade = new RealWings.Patch[3];

      for (int i = 0; i < 3; i++) {
         final int ii = i;
         blade[i] = s.patch(5.4, 13.0, (u, w, light) -> {
            double f = frac(u * 4.0);
            double edge = Math.min(f, 1.0 - f);
            double brush = noise(w * 90.0 + ii * 7, 5 + (int)(u * 4.0)) - 0.5;
            int c = shade(metal, 0.86 + 0.16 * brush + 0.3 * (ArtCapes.fbm(u * 6.0, w * 5.0, 40 + ii) - 0.5) + 0.22 * smooth(0.5, 1.0, w));
            double part = frac(w * 3.2 + 0.1);
            double seam = Math.abs(part - 0.5);
            double mid = Math.abs(f - 0.5);
            if (w < 0.2) {
               c = ArtCapes.mix(c, dark, 0.75);
            }

            if (seam > 0.47) {
               c = shade(dark, 0.8);
            } else if (seam > 0.44) {
               c = shade(c, 1.25);
            }

            if (edge < 0.05) {
               c = ArtCapes.mix(c, -1, 0.55);
            }

            if (Math.hypot((f - 0.25) * 1.35, (part - 0.2) * 4.0) < 0.1) {
               c = shade(dark, 1.3);
            }

            if (mid < 0.085 && w > 0.28 && w < 0.86) {
               double core = 1.0 - mid / 0.085;
               light[0] = 0.5 + 0.5 * core;
               return ArtCapes.mix(lamp, -1, 0.75 * core);
            } else {
               return mid < 0.13 && w > 0.26 && w < 0.88 ? shade(dark, 0.7) : c;
            }
         });
      }

      for (int i = 0; i < 9; i++) {
         double t = lerp(0.06, 1.0, i / 8.0);
         double a = Math.toRadians(three(86.0, 74.0, 26.0, t));
         s.shard(
            blade[i % 3],
            path(line, t).add(v(0.0, 0.0, -0.1 + 0.16 * (i % 2))),
            v(Math.cos(a), Math.sin(a), 0.1),
            three(7.0, 13.0, 9.4, t),
            1.12,
            0.26,
            4,
            0.3,
            0.0
         );
      }

      for (int i = 0; i < 8; i++) {
         double t = lerp(0.1, 0.96, i / 7.0);
         double a = Math.toRadians(three(80.0, 68.0, 16.0, t));
         s.shard(blade[(i + 1) % 3], path(line, t).add(v(0.0, 0.0, 0.75)), v(Math.cos(a), Math.sin(a), 0.02), three(3.6, 5.6, 4.4, t), 1.0, 0.3, 4, 0.35, 0.0);
      }

      RealWings.Patch arm = s.patch(4.0, 14.0, (u, w, light) -> {
         double seg = frac(w * 9.0);
         double half = frac(u * 2.0);
         if (seg > 0.5 && seg < 0.62 && half > 0.3 && half < 0.7) {
            light[0] = 1.0;
            return ArtCapes.mix(lamp, -1, 0.4);
         } else {
            return shade(seg < 0.12 ? dark : metal, 0.8 + 0.14 * (noise(w * 120.0, 9) - 0.5) + 0.25 * Math.sin(u * Math.PI * 2.0));
         }
      });
      s.tube(arm, line, new double[]{1.15, 1.0, 1.15, 0.9, 0.6}, 14, 8);
      RealWings.Patch joint = s.patch(4.0, 2.0, (u, w, light) -> shade(dark, 0.9 + 0.5 * Math.abs(Math.sin(u * 25.0))));

      for (double t : new double[]{0.02, 0.5}) {
         RealWings.V q = path(line, t);
         s.tube(joint, new RealWings.V[]{q.add(v(0.0, 0.0, -1.3)), q, q.add(v(0.0, 0.0, 1.5))}, new double[]{0.02, 1.25, 1.35, 1.2, 0.02}, 8, 8);
      }
   }

   private static void equalizer(RealWings.Sheet s) {
      RealWings.V[] line = spread().arm;
      s.tube(
         s.patch(3.0, 12.0, (u, w, light) -> shade(-14020024, 0.9 + 0.5 * Math.max(0.0, Math.sin(u * Math.PI * 2.0)))),
         line,
         new double[]{0.7, 0.65, 0.6, 0.5, 0.3},
         12,
         6
      );

      for (int i = 0; i < 9; i++) {
         double t = lerp(0.08, 1.0, i / 8.0);
         double a = Math.toRadians(three(88.0, 78.0, 42.0, t));
         double len = three(6.5, 12.5, 8.5, t) * (0.82 + 0.3 * hash(i, 4, 8));
         RealWings.V dir = v(Math.cos(a), Math.sin(a), 0.08).norm();
         RealWings.V root = path(line, t);
         int n = (int)Math.round(len / 0.95);

         for (int q = 0; q < n; q++) {
            double f = (double)q / (n - 1);
            int c = f < 0.45 ? ArtCapes.mix(-41032, -5223169, f / 0.45) : ArtCapes.mix(-5223169, -13056257, (f - 0.45) / 0.55);
            RealWings.Patch p = s.patch(1.5, 1.0, (u, w, light) -> {
               double fu = frac(u * 4.0);
               double e = Math.min(Math.min(fu, 1.0 - fu), Math.min(w, 1.0 - w));
               light[0] = 0.45 + 0.5 * smooth(0.05, 0.3, e);
               return ArtCapes.mix(shade(c, 0.72), ArtCapes.mix(c, -1, 0.45), smooth(0.05, 0.4, e));
            });
            boolean peak = q == n - 1;
            box(s, p, root.add(dir, 0.7 + q * 0.95 + (peak ? 0.35 : 0.0)), dir, peak ? 0.4 : 0.74, 0.56, 0.34);
         }
      }
   }

   private static void box(RealWings.Sheet s, RealWings.Patch p, RealWings.V base, RealWings.V dir, double len, double wide, double thick) {
      RealWings.V a = v(-dir.y, dir.x, 0.0).norm();
      RealWings.V b = dir.cross(a).norm();
      RealWings.V end = base.add(dir, len);
      RealWings.V mid = between(base, end, 0.5);
      double[][] c = new double[][]{{-1.0, -1.0}, {1.0, -1.0}, {1.0, 1.0}, {-1.0, 1.0}};
      RealWings.V[] lo = new RealWings.V[4];
      RealWings.V[] hi = new RealWings.V[4];

      for (int i = 0; i < 4; i++) {
         lo[i] = base.add(a, c[i][0] * wide).add(b, c[i][1] * thick);
         hi[i] = end.add(a, c[i][0] * wide).add(b, c[i][1] * thick);
      }

      for (int i = 0; i < 4; i++) {
         int j = (i + 1) % 4;
         double u0 = i / 4.0;
         double u1 = (i + 1) / 4.0;
         s.face(p, new RealWings.V[]{lo[i], lo[j], hi[j], hi[i]}, new double[]{u0, 0.0, u1, 0.0, u1, 1.0, u0, 1.0}, between(lo[i], hi[j], 0.5).sub(mid));
      }

      double[] uv = new double[]{0.02, 0.02, 0.23, 0.02, 0.23, 0.98, 0.02, 0.98};
      s.face(p, (RealWings.V[])hi.clone(), uv, dir);
      s.face(p, (RealWings.V[])lo.clone(), uv, dir.mul(-1.0));
   }

   private static RealWings.Tint plain(int main, int tip, int root) {
      return (f, s, a, light) -> {
         int c = ArtCapes.mix(ArtCapes.mix(root, main, smooth(0.0, 0.5, s)), tip, 0.75 * smooth(0.45, 1.0, s));
         return shade(c, 1.0 + 0.09 * (hash(f.seed, 6, 2) - 0.5));
      };
   }

   static RealWings angel() {
      return new RealWings(s -> feathers(s, spread(), new RealWings.Plume((f, p, a, light) -> {
         int c = ArtCapes.mix(ArtCapes.mix(-1446408, -1, smooth(0.1, 0.7, p)), -3878, 0.35 * hash(f.seed, 4, 4));
         return f.row == 0 ? ArtCapes.mix(c, -2235148, 0.35 * smooth(0.3, 1.0, Math.abs(a))) : c;
      }, -9536604, -1, -1647416, 1.0, 0)));
   }

   static RealWings plumes(int main, int dark, int light, boolean raised) {
      return new RealWings(
         s -> feathers(
            s,
            raised ? raised() : spread(),
            new RealWings.Plume(
               plain(main, ArtCapes.mix(main, light, 0.6), ArtCapes.mix(main, dark, 0.35)),
               ArtCapes.mix(dark, -16777216, 0.35),
               light,
               ArtCapes.mix(light, main, 0.3),
               1.1,
               0
            )
         )
      );
   }

   static RealWings gold(boolean raised) {
      return new RealWings(s -> feathers(s, raised ? raised() : spread(), new RealWings.Plume((f, p, a, light) -> {
         double ref = 0.5 + 0.5 * Math.sin(p * 7.0 + a * 1.6 + f.k * 9.0 + f.row * 1.7);
         double shine = Math.pow(ref, 7.0);
         light[0] = 0.8 * shine + (Math.abs(a) > 0.92 ? 0.35 : 0.0);
         return ArtCapes.mix(ArtCapes.mix(-4688358, -604086, 0.25 + 0.75 * ref), -2876, 0.75 * shine);
      }, -11917818, -2352, -5728, 1.15, 0)));
   }

   static RealWings phoenix() {
      return new RealWings(
         s -> feathers(
            s,
            raised(),
            new RealWings.Plume(
               (f, p, a, light) -> {
                  double far = p + 0.18 * Math.abs(a) - 0.12 * f.row + 0.22 * (ArtCapes.fbm(p * 5.0 + f.seed, a * 2.0, 12) - 0.5);
                  int c = far < 0.35
                     ? ArtCapes.mix(-8778232, -2609138, Math.max(0.0, far) / 0.35)
                     : (far < 0.72 ? ArtCapes.mix(-2609138, -30178, (far - 0.35) / 0.37) : ArtCapes.mix(-30178, -3936, Math.min(1.0, (far - 0.72) / 0.28)));
                  light[0] = smooth(0.4, 1.0, far);
                  if (f.row == 0) {
                     double d = Math.hypot((p - 0.8) * f.len * 0.55, a * 1.05);
                     c = ArtCapes.mix(c, -7728632, 0.8 * (smooth(0.75, 0.6, d) - smooth(0.5, 0.35, d)));
                     c = ArtCapes.mix(c, -1056, smooth(0.3, 0.15, d));
                  }

                  return c;
               },
               -10876410,
               -3408,
               -12176,
               0.9,
               0
            )
         )
      );
   }

   static RealWings raven(int sheen, int second, boolean glowing) {
      return new RealWings(s -> feathers(s, spread(), new RealWings.Plume((f, p, a, light) -> {
         double ref = Math.pow(0.5 + 0.5 * Math.sin(p * 5.0 + a * 2.2 + f.k * 7.0), 3.0);
         int c = ArtCapes.mix(-15724522, ArtCapes.mix(sheen, second, 0.5 + 0.5 * Math.sin(f.k * 11.0 + p * 3.0)), 0.12 + 0.42 * ref);
         if (glowing) {
            double rim = smooth(0.8, 1.0, Math.abs(a)) * smooth(0.2, 0.8, p);
            double smoke = ArtCapes.fbm(p * f.len * 0.8, a * 2.0 + f.seed, 33);
            light[0] = Math.max(1.26 * rim * smoke, 1.05 * smooth(0.72, 1.0, p) * smoke);
            c = ArtCapes.mix(ArtCapes.mix(c, sheen, light[0]), -992001, Math.max(0.0, light[0] - 0.6));
         }

         return c;
      }, -16777212, ArtCapes.mix(sheen, -1, 0.45), ArtCapes.mix(-14013900, sheen, 0.4), 0.85, 0)));
   }

   static RealWings cosmos(int deep, int cloudA, int cloudB, boolean vivid, int seed) {
      return new RealWings(
         s -> feathers(
            s,
            spread(),
            new RealWings.Plume(
               (f, p, a, light) -> {
                  RealWings.V q = f.at(p);
                  double x = q.x + a * 1.1;
                  double y = q.y + a * 0.5;
                  double n = ArtCapes.fbm(x * 0.16, y * 0.16, seed);
                  double m = ArtCapes.fbm(x * 0.22 + 9.0, y * 0.22, seed + 1);
                  double w = ArtCapes.fbm(x * 0.7, y * 0.7, seed + 2);
                  int c = ArtCapes.mix(deep, cloudA, Math.max(0.0, n - 0.36) * 2.4 * (0.6 + 0.8 * w));
                  c = ArtCapes.mix(c, cloudB, Math.max(0.0, m - 0.42) * 2.6 * (0.6 + 0.8 * w));
                  light[0] = Math.max(0.0, n + m + w * 0.6 - 1.25) * 1.2;
                  double gx = x * 2.4;
                  double gy = y * 2.4;
                  double h = hash((int)Math.floor(gx), (int)Math.floor(gy), seed + 3);
                  if (h > (vivid ? 0.86 : 0.9)) {
                     double dx = frac(gx) - 0.5;
                     double dy = frac(gy) - 0.5;
                     double size = 0.1 + 0.22 * hash((int)Math.floor(gx), (int)Math.floor(gy), seed + 4);
                     double cross = h > 0.97
                        ? Math.max(0.0, 1.0 - Math.abs(dx) * 14.0) * Math.max(0.0, 1.0 - Math.abs(dy) * 2.2)
                           + Math.max(0.0, 1.0 - Math.abs(dy) * 14.0) * Math.max(0.0, 1.0 - Math.abs(dx) * 2.2)
                        : 0.0;
                     double star = Math.min(1.0, Math.max(0.0, 1.0 - Math.hypot(dx, dy) / size) * 1.4 + cross);
                     c = ArtCapes.mix(c, -1, star);
                     light[0] = Math.max(light[0], star);
                  }

                  double rim = smooth(0.86, 1.0, Math.abs(a)) * smooth(0.25, 0.7, p);
                  light[0] = Math.max(light[0], 0.45 * rim);
                  return ArtCapes.mix(c, ArtCapes.mix(cloudA, -1, 0.35), 0.55 * rim);
               },
               -16448497,
               -3620609,
               ArtCapes.mix(cloudA, -1, 0.4),
               0.8,
               0
            )
         )
      );
   }

   static RealWings rainbow() {
      return new RealWings(
         s -> feathers(
            s,
            spread(),
            new RealWings.Plume(
               (f, p, a, light) -> 0xFF000000
                  | Color.HSBtoRGB((float)(f.k * 0.82 + p * 0.1 + f.row * 0.03), (float)(0.82 - 0.25 * smooth(0.5, 1.0, p)), (float)(0.86 + 0.14 * p)),
               -14019520,
               -1,
               -1,
               0.95,
               0
            )
         )
      );
   }

   static RealWings leaves() {
      int[] greens = new int[]{-12605371, -10700738, -13727174, -9125302, -11757008};
      return new RealWings(
         s -> feathers(s, new RealWings.Pose(spread().arm, spread().angle, spread().length, 14.0, 17, 1.9), new RealWings.Plume((f, p, a, light) -> {
            int c = ArtCapes.mix(greens[(int)(hash(f.seed, 9, 1) * greens.length)], -4663206, 0.4 * smooth(0.5, 1.0, p) * hash(f.seed, 8, 1));
            return ArtCapes.mix(c, -2506688, 0.9 * Math.max(0.0, ArtCapes.fbm(p * 6.0 + f.seed, a * 3.0, 18) - 0.55));
         }, -15583217, -1769560, -3610486, 1.15, 1))
      );
   }

   static RealWings sakura() {
      return new RealWings(
         s -> {
            feathers(
               s,
               new RealWings.Pose(spread().arm, spread().angle, new double[]{5.4, 9.6, 7.0}, 8.0, 18, 1.75),
               new RealWings.Plume(
                  (f, px, a, light) -> ArtCapes.mix(
                     ArtCapes.mix(-1547633, -15654, smooth(0.0, 0.6, px)), -4362, 0.8 * smooth(0.5, 1.0, px) * (0.5 + 0.5 * hash(f.seed, 8, 3))
                  ),
                  -6672542,
                  -1,
                  -681280,
                  0.9,
                  2
               )
            );
            RealWings.Patch p = s.patch(3.0, 3.0, (u, w, light) -> {
               double x = u * 2.0 - 1.0;
               double y = w * 2.0 - 1.0;
               double r = Math.hypot(x, y);
               double a = Math.atan2(y, x) / (Math.PI * 2) * 5.0;
               double fa = Math.abs(frac(a) - 0.5);
               if (r > 0.98 - 0.34 * Math.pow(fa * 2.0, 3.0) - 0.16 * Math.max(0.0, 1.0 - fa * 14.0)) {
                  return 0;
               } else {
                  int c = ArtCapes.mix(ArtCapes.mix(-2076545, -10522, smooth(0.05, 0.62, r)), -1, 0.6 * smooth(0.6, 1.0, r));
                  return !(r < 0.12) && !(Math.hypot(frac(a * 3.0) - 0.5, (r - 0.34) * 9.0) < 0.3) ? shade(c, 1.0 - 0.18 * smooth(0.36, 0.5, fa)) : -8080;
               }
            });

            for (int i = 0; i < 15; i++) {
               double size = 1.15 + 0.75 * hash(i, 1, 71);
               RealWings.V q = path(spread().arm, 0.02 + 0.96 * i / 14.0)
                  .add(v(hash(i, 2, 71) - 0.5, 1.8 * (hash(i, 3, 71) - 0.35), 1.35 + 0.5 * hash(i, 4, 71)));
               flower(s, p, q, size, hash(i, 5, 71) * 6.0, 1.0);
               if (i % 2 == 0) {
                  flower(s, p, v(q.x, q.y, -0.9 - 0.3 * hash(i, 6, 71)), size * 0.9, i, -1.0);
               }
            }
         }
      );
   }

   private static void flower(RealWings.Sheet s, RealWings.Patch p, RealWings.V at, double size, double turn, double side) {
      RealWings.V a = v(Math.cos(turn), Math.sin(turn), 0.25 * Math.cos(turn * 3.0));
      RealWings.V b = v(-Math.sin(turn), Math.cos(turn), 0.25 * Math.sin(turn * 2.0));
      RealWings.V[][] g = new RealWings.V[3][3];

      for (int i = 0; i < 3; i++) {
         for (int j = 0; j < 3; j++) {
            g[i][j] = at.add(a, (j - 1) * size).add(b, (i - 1) * size).add(v(0.0, 0.0, i == 1 && j == 1 ? 0.0 : 0.4 * side));
         }
      }

      s.grid(p, g, side, null);
   }

   static RealWings emperor() {
      return new RealWings(s -> {
         feathers(s, raised(), new RealWings.Plume((f, p, a, light) -> {
            int white = ArtCapes.mix(-1186090, -1, smooth(0.1, 0.6, p));
            double ref = 0.5 + 0.5 * Math.sin(p * 8.0 + a * 2.0 + f.k * 8.0);
            double shine = Math.pow(ref, 6.0);
            int goldx = ArtCapes.mix(ArtCapes.mix(-4688358, -604086, ref), -2876, 0.7 * shine);
            double g = f.row >= 4 ? 1.0 : Math.max(smooth(0.66, 0.8, p + 0.1 * Math.abs(a)), smooth(0.8, 0.9, Math.abs(a)) * smooth(0.1, 0.3, p));
            light[0] = g * (0.12 + 0.7 * shine);
            return ArtCapes.mix(white, goldx, g);
         }, -9811422, -1, -866728, 1.0, 0));
         RealWings.Patch ruby = s.patch(5.0, 4.0, (u, w, light) -> facet(-2090948, -25944, -9829352, u, w, 77, light));
         RealWings.Patch gold = s.patch(4.0, 2.0, (u, w, light) -> ArtCapes.mix(-6659566, -8054, 0.5 + 0.5 * Math.sin(u * 19.0 + w * 7.0)));
         RealWings.V at = v(0.9, 2.2, 1.25);
         s.tube(gold, new RealWings.V[]{at.add(v(0.0, 0.0, -0.5)), at, at.add(v(0.0, 0.0, 0.55))}, new double[]{1.5, 1.95, 1.9, 1.4, 0.4}, 6, 10);
         s.shard(ruby, at.add(v(0.0, 0.0, 0.1)), v(0.0, 0.0, 1.0), 1.75, 1.3, 1.0, 8, 0.45, 0.3);

         for (int i = 0; i < 4; i++) {
            RealWings.V q = path(raised().arm, 0.3 + 0.2 * i).add(v(0.0, 0.0, 1.25));
            s.tube(gold, new RealWings.V[]{q, q.add(v(0.0, 0.0, 0.2)), q.add(v(0.0, 0.0, 0.4))}, new double[]{0.7, 0.85, 0.3}, 3, 8);
            s.shard(ruby, q.add(v(0.0, 0.0, 0.1)), v(0.0, 0.0, 1.0), 0.95, 0.55, 1.0, 6, 0.4, 0.0);
         }
      });
   }

   static RealWings drake(int deep, int lit, int bone) {
      return new RealWings(
         s -> dragon(s, new RealWings.Skin(ArtCapes.mix(deep, -16777216, 0.35), lit, ArtCapes.mix(deep, -16777216, 0.55), bone, -14936544, 0, 0, 404))
      );
   }

   static RealWings frostDrake() {
      return new RealWings(s -> dragon(s, new RealWings.Skin(-15578490, -7346433, -2820353, -13865816, -1639681, 0, 3, 414)));
   }

   static RealWings demon() {
      return new RealWings(s -> dragon(s, new RealWings.Skin(-13892602, -4184040, -15203837, -13627378, -15989242, 0, 2, 424)));
   }

   static RealWings ember(int deep, int lit, int bone, int hot, int seed) {
      return new RealWings(s -> dragon(s, new RealWings.Skin(deep, lit, hot, bone, ArtCapes.mix(bone, -16777216, 0.55), hot, 1, seed)));
   }

   static RealWings monarch(int inner, int outer, int rim, int dots) {
      return new RealWings(s -> butterfly(s, new RealWings.Lepid(inner, outer, rim, rim, dots, 0)));
   }

   static RealWings fairy(int inner, int outer, int vein, int hem) {
      return new RealWings(s -> butterfly(s, new RealWings.Lepid(inner, outer, ArtCapes.mix(outer, -16777216, 0.4), vein, hem, 1)));
   }

   static RealWings lightning() {
      return new RealWings(s -> butterfly(s, new RealWings.Lepid(-11920238, -15464914, -15596246, -4945153, -1, 2)));
   }

   static RealWings crystal(int color, int bright, int deep, int seed) {
      return new RealWings(s -> crystals(s, color, bright, deep, seed));
   }

   static RealWings glacier() {
      return new RealWings(
         s -> {
            dragon(s, new RealWings.Skin(-15844228, -4656897, -1377281, -10836772, -721409, 0, 3, 434));
            RealWings.Patch[] looks = new RealWings.Patch[3];

            for (int i = 0; i < looks.length; i++) {
               final int ii = i;
               looks[i] = s.patch(5.0, 11.0, (u, wx, light) -> facet(-9647880, -721409, -14785868, u, wx, 90 + ii * 5, light));
            }

            RealWings.V[] line = new RealWings.V[]{v(0.4, 0.8, 0.8), v(3.0, -2.0, 1.4), v(5.4, -6.4, 1.6), v(7.6, -10.6, 1.0)};

            for (int i = 0; i < 13; i++) {
               double t = i / 12.0;
               double a = Math.toRadians(lerp(-128.0, -62.0, t) + 16.0 * (hash(i, 1, 93) - 0.5));
               double len = (3.6 + 4.4 * Math.sin(Math.PI * (0.15 + 0.8 * t))) * (0.75 + 0.5 * hash(i, 2, 93));
               s.shard(
                  looks[i % 3],
                  path(line, t).add(v(0.0, 0.0, i % 2 == 0 ? 0.2 : -0.5)),
                  v(Math.cos(a), Math.sin(a), i % 2 == 0 ? 0.22 : -0.12),
                  len,
                  0.5 + 0.14 * len * 0.62,
                  0.9,
                  6,
                  0.32,
                  i
               );
            }

            RealWings.V[][] ends = new RealWings.V[][]{
               {v(17.8, -7.6, 0.6), v(0.9, 0.35, 0.0)},
               {v(17.0, 0.4, 1.2), v(0.55, 0.85, 0.0)},
               {v(12.6, 6.0, 1.5), v(0.2, 1.0, 0.0)},
               {v(7.2, 9.0, 1.5), v(-0.05, 1.0, 0.0)}
            };

            for (int i = 0; i < 4; i++) {
               for (int q = -1; q <= 1; q++) {
                  RealWings.V d = ends[i][1];
                  RealWings.V w = v(d.x - 0.55 * q * d.y, d.y + 0.55 * q * d.x, 0.12 * q);
                  s.shard(looks[(i + q + 3) % 3], ends[i][0].add(d.norm(), -0.7), w, q == 0 ? 3.6 : 2.2, q == 0 ? 0.62 : 0.42, 0.9, 6, 0.3, i + q);
               }
            }
         }
      );
   }

   static RealWings own(int shape, int c, int edge) {
      int dark = ArtCapes.mix(c, -16777216, 0.55);
      int light = ArtCapes.mix(c, -1, 0.5);

      return switch (shape) {
         case 1 -> plumes(c, dark, light, true);
         case 2 -> crystal(c, light, ArtCapes.mix(c, -16777216, 0.5), 51);
         case 3 -> new RealWings(
            s -> dragon(
               s, new RealWings.Skin(ArtCapes.mix(c, -16777216, 0.6), ArtCapes.mix(c, -1, 0.12), dark, ArtCapes.mix(c, -16777216, 0.35), edge, 0, 0, 454)
            )
         );
         case 4 -> monarch(light, c, edge, light);
         case 5 -> fairy(light, c, ArtCapes.mix(edge, light, 0.5), edge);
         case 6 -> new RealWings(s -> feathers(s, spread(), new RealWings.Plume((f, p, a, l) -> {
            RealWings.V q = f.at(p);
            double n = ArtCapes.fbm(q.x * 0.42 + a * 0.4, q.y * 0.36, 701) * 0.7 + ArtCapes.fbm(q.x * 1.1 + a, q.y * 0.9, 702) * 0.3;
            int col = plain(c, light, dark).at(f, p, a, l);
            return ArtCapes.mix(col, -16119280, Math.max(0.0, 0.75 - 1.1 * n) * p);
         }, ArtCapes.mix(dark, -16777216, 0.4), light, light, 1.0, 0)));
         default -> plumes(c, dark, light, false);
      };
   }

   static RealWings mecha() {
      return new RealWings(s -> machine(s, -6641992, -14012352, -13639425));
   }

   static RealWings music() {
      return new RealWings(RealWings::equalizer);
   }

   private static double lerp(double a, double b, double t) {
      return a + (b - a) * t;
   }

   private static double smooth(double a, double b, double x) {
      double t = Math.max(0.0, Math.min(1.0, (x - a) / (b - a)));
      return t * t * (3.0 - 2.0 * t);
   }

   private static double frac(double x) {
      return x - Math.floor(x);
   }

   private static double saw(double x) {
      return Math.abs(frac(x) - 0.5) * 2.0;
   }

   private static double hash(int a, int b, int seed) {
      return ArtCapes.hash(a, b, seed);
   }

   private static double noise(double x, int seed) {
      int i = (int)Math.floor(x);
      double f = x - i;
      return lerp(hash(i, 17, seed), hash(i + 1, 17, seed), f * f * (3.0 - 2.0 * f));
   }

   private static int shade(int c, double f) {
      return ArtCapes.scale(c, f);
   }

   private static final class Feather {
      int row;
      int seed;
      double k;
      double len;
      double left;
      double right;
      RealWings.V[] spine;

      RealWings.V at(double s) {
         double f = Math.max(0.0, Math.min(1.0, s)) * (this.spine.length - 1);
         int i = Math.min(this.spine.length - 2, (int)f);
         return RealWings.between(this.spine[i], this.spine[i + 1], f - i);
      }
   }

   private record Lepid(int inner, int outer, int rim, int vein, int dots, int style) {
   }

   private interface Painter {
      int at(double var1, double var3, double[] var5);
   }

   private static final class Patch {
      final double w;
      final double h;
      final RealWings.Painter painter;
      int x;
      int y;
      int pw;
      int ph;

      Patch(double w, double h, RealWings.Painter painter) {
         this.w = w;
         this.h = h;
         this.painter = painter;
      }

      double u(double f) {
         return this.x + 0.5 + f * (this.pw - 1);
      }

      double v(double f) {
         return this.y + 0.5 + f * (this.ph - 1);
      }
   }

   private record Plume(RealWings.Tint tint, int shadow, int sheen, int quill, double contrast, int shape) {
   }

   private record Pose(RealWings.V[] arm, double[] angle, double[] length, double bend, int count, double width) {
   }

   private record Quad(RealWings.Patch patch, RealWings.V[] pos, RealWings.V[] nor, double[] uv) {
   }

   private static final class Sheet {
      int coarse;
      final ArtCapes.Canvas art = new ArtCapes.Canvas(768, 528);
      final ArtCapes.Canvas glow = new ArtCapes.Canvas(768, 528);
      final List<RealWings.Patch> patches = new ArrayList<>();
      final List<RealWings.Quad> quads = new ArrayList<>();

      RealWings.Patch patch(double w, double h, RealWings.Painter p) {
         RealWings.Patch r = new RealWings.Patch(w, h, p);
         this.patches.add(r);
         return r;
      }

      void finish() {
         List<RealWings.Patch> order = new ArrayList<>(this.patches);
         order.sort((a, b) -> Double.compare(b.h, a.h));
         double d = 40.0;

         while (d > 2.0 && !place(order, d)) {
            d *= 0.97;
         }

         double[] light = new double[1];

         for (RealWings.Patch p : this.patches) {
            for (int y = 0; y < p.ph; y++) {
               for (int x = 0; x < p.pw; x++) {
                  light[0] = 0.0;
                  int c = p.painter.at((x + 0.5) / p.pw, (y + 0.5) / p.ph, light);
                  if (c != 0) {
                     int i = (p.y + y) * 768 + p.x + x;
                     int g = (int)Math.round(255.0 * Math.max(0.0, Math.min(1.0, light[0])));
                     this.art.px[i] = c | 0xFF000000;
                     this.glow.px[i] = 0xFF000000 | g << 16 | g << 8 | g;
                  }
               }
            }
         }
      }

      private static boolean place(List<RealWings.Patch> order, double d) {
         int x = 1;
         int y = 1;
         int row = 0;

         for (RealWings.Patch p : order) {
            p.pw = Math.max(3, (int)Math.ceil(p.w * d));
            p.ph = Math.max(3, (int)Math.ceil(p.h * d));
            if (p.pw + 2 > 768) {
               return false;
            }

            if (x + p.pw + 1 > 768) {
               x = 1;
               y += row + 1;
               row = 0;
            }

            if (y + p.ph + 1 > 528) {
               return false;
            }

            p.x = x;
            p.y = y;
            x += p.pw + 1;
            row = Math.max(row, p.ph);
         }

         return true;
      }

      float[] array() {
         float[] out = new float[this.quads.size() * 4 * 9];
         int i = 0;

         for (RealWings.Quad q : this.quads) {
            for (int k = 0; k < 4; k++) {
               RealWings.V n = q.nor[k].norm();
               RealWings.V p = q.pos[k];
               out[i++] = (float)p.x;
               out[i++] = (float)p.y;
               out[i++] = (float)p.z;
               out[i++] = (float)q.patch.u(q.uv[k * 2]);
               out[i++] = (float)q.patch.v(q.uv[k * 2 + 1]);
               out[i++] = (float)n.x;
               out[i++] = (float)n.y;
               out[i++] = (float)n.z;
               out[i++] = (float)Math.min(1.1, Math.hypot(p.x, p.y) / 18.0);
            }
         }

         return out;
      }

      private void net(RealWings.Patch p, RealWings.V[][] g, RealWings.V[][] nor, double[] cols) {
         int n = g.length;
         int m = g[0].length;
         int[] rows = this.some(n);
         int[] across = this.some(m);

         for (int r = 0; r + 1 < rows.length; r++) {
            for (int c = 0; c + 1 < across.length; c++) {
               int i = rows[r];
               int j = across[c];
               int i2 = rows[r + 1];
               int j2 = across[c + 1];
               int[][] o = new int[][]{{i, j}, {i2, j}, {i2, j2}, {i, j2}};
               RealWings.V e = g[i2][j2].sub(g[i][j]).cross(g[i][j2].sub(g[i2][j]));
               boolean flip = e.dot(nor[i][j]) < 0.0;
               RealWings.V[] pos = new RealWings.V[4];
               RealWings.V[] ns = new RealWings.V[4];
               double[] uv = new double[8];

               for (int k = 0; k < 4; k++) {
                  int[] q = o[flip ? 3 - k : k];
                  pos[k] = g[q[0]][q[1]];
                  ns[k] = nor[q[0]][q[1]];
                  uv[k * 2] = cols != null ? cols[q[1]] : (double)q[1] / (m - 1);
                  uv[k * 2 + 1] = (double)q[0] / (n - 1);
               }

               this.quads.add(new RealWings.Quad(p, pos, ns, uv));
            }
         }
      }

      private int[] some(int n) {
         int k = n;

         for (int i = 0; i < this.coarse && k >= 4; i++) {
            k = Math.max(2, (k + 1) / 2);
         }

         int[] out = new int[k];

         for (int i = 0; i < k; i++) {
            out[i] = (int)Math.round(i * (n - 1.0) / (k - 1));
         }

         return out;
      }

      void grid(RealWings.Patch p, RealWings.V[][] g, double side, double[] cols) {
         int n = g.length;
         int m = g[0].length;
         RealWings.V[][] nor = new RealWings.V[n][m];

         for (int i = 0; i < n; i++) {
            for (int j = 0; j < m; j++) {
               RealWings.V a = g[Math.min(n - 1, i + 1)][j].sub(g[Math.max(0, i - 1)][j]);
               RealWings.V b = g[i][Math.min(m - 1, j + 1)].sub(g[i][Math.max(0, j - 1)]);
               RealWings.V c = a.cross(b);
               nor[i][j] = c.z * side < 0.0 ? c.mul(-1.0).norm() : c.norm();
            }
         }

         this.net(p, g, nor, cols);
      }

      void tube(RealWings.Patch p, RealWings.V[] line, double[] radius, int seg, int sides) {
         RealWings.V[][] ring = new RealWings.V[seg + 1][sides + 1];
         RealWings.V[][] nor = new RealWings.V[seg + 1][sides + 1];

         for (int i = 0; i <= seg; i++) {
            double t = (double)i / seg;
            RealWings.V c = RealWings.path(line, t);
            RealWings.V dir = RealWings.path(line, Math.min(1.0, t + 0.02)).sub(RealWings.path(line, Math.max(0.0, t - 0.02))).norm();
            RealWings.V help = Math.abs(dir.z) > 0.9 ? RealWings.v(0.0, 1.0, 0.0) : RealWings.v(0.0, 0.0, 1.0);
            RealWings.V a = dir.cross(help).norm();
            RealWings.V b = a.cross(dir).norm();
            double f = t * (radius.length - 1);
            int k = Math.min(radius.length - 2, (int)f);
            double r = RealWings.lerp(radius[k], radius[k + 1], f - k);
            double slope = (radius[k + 1] - radius[k]) * (radius.length - 1);
            double along = RealWings.path(line, 1.0).sub(RealWings.path(line, 0.0)).len();

            for (int j = 0; j <= sides; j++) {
               double w = (Math.PI * 2) * j / sides;
               RealWings.V n = a.mul(Math.cos(w)).add(b, Math.sin(w));
               ring[i][j] = c.add(n, r);
               nor[i][j] = n.add(dir, -slope / Math.max(0.5, along)).norm();
            }
         }

         this.net(p, ring, nor, null);
      }

      void shard(RealWings.Patch p, RealWings.V base, RealWings.V way, double len, double radius, double flat, int sides, double belly, double turn) {
         RealWings.V dir = way.norm();
         RealWings.V help = Math.abs(dir.z) > 0.9 ? RealWings.v(0.0, 1.0, 0.0) : RealWings.v(0.0, 0.0, 1.0);
         RealWings.V a = dir.cross(help).norm();
         RealWings.V b = a.cross(dir).norm();
         double shoulder = RealWings.lerp(belly, 1.0, 0.5);
         RealWings.V tip = base.add(dir, len);
         RealWings.V low = base.add(dir, len * belly);
         RealWings.V high = base.add(dir, len * shoulder);
         RealWings.V[] r1 = new RealWings.V[sides + 1];
         RealWings.V[] r2 = new RealWings.V[sides + 1];

         for (int j = 0; j <= sides; j++) {
            double w = (Math.PI * 2) * j / sides + turn;
            RealWings.V o = a.mul(Math.cos(w)).add(b, Math.sin(w) * flat);
            r1[j] = low.add(o, radius);
            r2[j] = high.add(o, radius * 0.74);
         }

         for (int j = 0; j < sides; j++) {
            double u0 = (double)j / sides;
            double u1 = (j + 1.0) / sides;
            double um = (u0 + u1) / 2.0;
            RealWings.V mid = r1[j].add(r1[j + 1]).mul(0.5).sub(low);
            this.face(p, new RealWings.V[]{base, r1[j], r1[j + 1], base}, new double[]{um, 0.0, u0, belly, u1, belly, um, 0.0}, mid);
            this.face(p, new RealWings.V[]{r1[j], r2[j], r2[j + 1], r1[j + 1]}, new double[]{u0, belly, u0, shoulder, u1, shoulder, u1, belly}, mid);
            this.face(p, new RealWings.V[]{r2[j], tip, tip, r2[j + 1]}, new double[]{u0, shoulder, um, 1.0, um, 1.0, u1, shoulder}, mid);
         }
      }

      void face(RealWings.Patch p, RealWings.V[] c, double[] uv, RealWings.V out) {
         RealWings.V n = c[2].sub(c[0]).cross(c[3].sub(c[1])).norm();
         if (n.dot(out) < 0.0) {
            n = n.mul(-1.0);
            c = new RealWings.V[]{c[3], c[2], c[1], c[0]};
            uv = new double[]{uv[6], uv[7], uv[4], uv[5], uv[2], uv[3], uv[0], uv[1]};
         }

         this.quads.add(new RealWings.Quad(p, c, new RealWings.V[]{n, n, n, n}, uv));
      }
   }

   private record Skin(int deep, int lit, int vein, int bone, int claw, int hot, int style, int seed) {
   }

   private interface Tint {
      int at(RealWings.Feather var1, double var2, double var4, double[] var6);
   }

   private record V(double x, double y, double z) {
      RealWings.V add(RealWings.V o) {
         return new RealWings.V(this.x + o.x, this.y + o.y, this.z + o.z);
      }

      RealWings.V add(RealWings.V o, double f) {
         return new RealWings.V(this.x + o.x * f, this.y + o.y * f, this.z + o.z * f);
      }

      RealWings.V sub(RealWings.V o) {
         return new RealWings.V(this.x - o.x, this.y - o.y, this.z - o.z);
      }

      RealWings.V mul(double f) {
         return new RealWings.V(this.x * f, this.y * f, this.z * f);
      }

      RealWings.V cross(RealWings.V o) {
         return new RealWings.V(this.y * o.z - this.z * o.y, this.z * o.x - this.x * o.z, this.x * o.y - this.y * o.x);
      }

      double dot(RealWings.V o) {
         return this.x * o.x + this.y * o.y + this.z * o.z;
      }

      double len() {
         return Math.sqrt(this.x * this.x + this.y * this.y + this.z * this.z);
      }

      RealWings.V norm() {
         double l = this.len();
         return l < 1.0E-9 ? new RealWings.V(0.0, 0.0, 1.0) : this.mul(1.0 / l);
      }
   }
}
